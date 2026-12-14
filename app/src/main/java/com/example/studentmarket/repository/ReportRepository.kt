package com.example.studentmarket.repository

import com.example.studentmarket.model.ViolationReport
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

class ReportRepository {
    private val db = FirebaseFirestore.getInstance()
    private val reports = db.collection("reports")
    private val users = db.collection("users")
    private fun uid() = FirebaseAuth.getInstance().currentUser?.uid ?: error("Chưa đăng nhập")

    suspend fun submit(type: String, targetId: String, reason: String, description: String) {
        val actorId = uid()
        require(type == "product" || type == "seller")
        require(targetId.isNotBlank() && !targetId.contains('/'))
        require(reason in reasons(type)) { "Lý do không hợp lệ" }
        require(description.trim().length in 10..1000) { "Mô tả phải từ 10 đến 1.000 ký tự" }
        // Một hồ sơ cho mỗi người gửi và đối tượng; giữ nguyên lịch sử xử lý.
        val id = "${actorId}_${type}_${targetId}"
        val ref = reports.document(id)
        db.runTransaction { tx ->
            val actor = tx.get(users.document(actorId))
            check(actor.getString("role") == "customer" && actor.getString("status") == "active") { "Tài khoản không có quyền báo cáo" }
            val target = tx.get(if (type == "product") db.collection("products").document(targetId) else users.document(targetId))
            check(target.exists()) { "Đối tượng không còn tồn tại" }
            val sellerId = if (type == "product") target.getString("sellerId").orEmpty() else targetId
            check(sellerId.isNotBlank() && sellerId != actorId) { "Không thể báo cáo chính mình" }
            val seller = tx.get(users.document(sellerId))
            check(seller.exists() && seller.getString("role") == "customer") { "Người bán không hợp lệ" }
            check(!tx.get(ref).exists()) { "Bạn đã gửi báo cáo cho đối tượng này. Xem Báo cáo của tôi." }
            tx.set(ref, ViolationReport(reportId = id, reporterId = actorId, reportedUserId = sellerId,
                productId = if (type == "product") targetId else "", type = type,
                targetName = target.getString(if (type == "product") "name" else "fullName").orEmpty(),
                reason = reason, description = description.trim(), createdAt = Timestamp.now()))
            Unit
        }.await()
    }

    suspend fun load(admin: Boolean): List<ViolationReport> {
        val actorId = uid()
        val actor = users.document(actorId).get(Source.SERVER).await()
        check(actor.getString("status") == "active" && actor.getString("role") == (if (admin) "admin" else "customer")) { "Không có quyền truy cập" }
        val query = if (admin) reports else reports.whereEqualTo("reporterId", actorId)
        return query.get(Source.SERVER).await().documents.mapNotNull {
            it.toObject(ViolationReport::class.java)?.copy(reportId = it.id)
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    suspend fun resolve(reportId: String, action: String, note: String) {
        val actorId = uid()
        require(action in listOf("dismiss", "warn", "hide"))
        require(note.trim().length in 10..1000) { "Nhập kết luận từ 10 đến 1.000 ký tự" }
        val ref = reports.document(reportId)
        db.runTransaction { tx ->
            val actor = tx.get(users.document(actorId))
            check(actor.getString("role") == "admin" && actor.getString("status") == "active") { "Không có quyền xử lý" }
            val report = tx.get(ref).toObject(ViolationReport::class.java) ?: error("Báo cáo không tồn tại")
            check(report.status == "pending") { "Báo cáo đã được xử lý" }
            val productRef = if (action == "hide") {
                check(report.type == "product" && report.productId.isNotBlank()) { "Chỉ ẩn được báo cáo sản phẩm" }
                db.collection("products").document(report.productId)
            } else null
            if (productRef != null) {
                val product = tx.get(productRef)
                check(product.exists() && product.getString("sellerId") == report.reportedUserId) { "Sản phẩm không còn hợp lệ" }
                check(product.getString("status") == "approved" && product.getString("activeTransactionId").isNullOrBlank()) { "Chỉ ẩn sản phẩm đang bán và không có giao dịch" }
                tx.update(productRef, "status", "hidden")
            }
            val status = if (action == "dismiss") "dismissed" else "resolved"
            tx.update(ref, mapOf("status" to status, "actionTaken" to action, "adminNote" to note.trim(), "handledBy" to actorId, "resolvedAt" to Timestamp.now()))
            addNotice(db, tx, report.reporterId, "Kết quả báo cáo", "${report.targetName}: ${if (action == "dismiss") "Báo cáo bị bác bỏ" else "Đã xử lý vi phạm"}. ${note.trim()}")
            if (action != "dismiss") addNotice(db, tx, report.reportedUserId, "Thông báo vi phạm", if (action == "hide") "Một bài đăng đã bị ẩn do vi phạm. Liên hệ quản trị viên để biết thêm." else "Bạn nhận được cảnh cáo vi phạm. Liên hệ quản trị viên để biết thêm.")
            Unit
        }.await()
    }

    companion object {
        fun reasons(type: String): List<String> = if (type == "product") listOf("Không đúng mô tả", "Có dấu hiệu lừa đảo", "Sản phẩm bị cấm", "Spam hoặc nội dung không phù hợp", "Lý do khác") else listOf("Có dấu hiệu lừa đảo", "Xúc phạm hoặc quấy rối", "Không thực hiện đúng thỏa thuận", "Giả mạo tài khoản", "Lý do khác")
    }
}
