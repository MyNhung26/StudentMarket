package com.example.studentmarket.repository

import com.example.studentmarket.model.User
import com.example.studentmarket.model.Category
import com.example.studentmarket.model.Product
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

data class AdminOverview(val users: List<User>, val products: Int, val pending: Int, val sold: Int,
                         val allProducts: List<Product>, val categories: List<Category>)

class AdminRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val users = db.collection("users")

    suspend fun loadOverview(): AdminOverview {
        val uid = auth.currentUser?.uid ?: error("Chưa đăng nhập")
        val actor = users.document(uid).get(Source.SERVER).await()
        check(actor.getString("role") == "admin" && actor.getString("status") == "active") {
            "Bạn không có quyền quản trị"
        }
        val accounts = users.get(Source.SERVER).await().documents.mapNotNull { doc ->
            doc.toObject(User::class.java)?.copy(uid = doc.id)
        }
        val products = db.collection("products").get(Source.SERVER).await().documents
        return AdminOverview(accounts, products.size,
            products.count { it.getString("status") == "pending" },
            products.count { it.getString("status") == "sold" },
            products.mapNotNull { it.toObject(Product::class.java)?.copy(productId = it.id) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L },
            db.collection("categories").get(Source.SERVER).await().documents.mapNotNull {
                it.toObject(Category::class.java)?.copy(categoryId = it.id)
            }.sortedBy { it.name })
    }

    suspend fun updateAccount(targetId: String, field: String, value: String) {
        val uid = auth.currentUser?.uid ?: error("Chưa đăng nhập")
        require(targetId != uid) { "Không thể thay đổi quyền hoặc khóa chính mình" }
        require((field == "role" && value in listOf("admin", "customer")) ||
                (field == "status" && value in listOf("active", "locked")))
        val actorRef = users.document(uid)
        val targetRef = users.document(targetId)
        db.runTransaction { tx ->
            val actor = tx.get(actorRef)
            val target = tx.get(targetRef)
            check(actor.getString("role") == "admin" && actor.getString("status") == "active") {
                "Bạn không có quyền quản trị"
            }
            check(target.exists()) { "Tài khoản không tồn tại" }
            tx.update(targetRef, field, value)
            Unit
        }.await()
    }
    suspend fun saveCategory(id: String?, name: String, description: String) {
        val cleanName = name.trim()
        require(cleanName.length in 2..60) { "Tên danh mục phải từ 2 đến 60 ký tự" }
        require(description.trim().length <= 300) { "Mô tả tối đa 300 ký tự" }
        val uid = auth.currentUser?.uid ?: error("Chưa đăng nhập")
        val categories = db.collection("categories")
        val ref = if (id == null) categories.document() else categories.document(id)
        val existing = categories.get(Source.SERVER).await()
        require(existing.documents.none { it.id != ref.id && it.getString("name")?.trim()?.equals(cleanName, true) == true }) {
            "Tên danh mục đã tồn tại"
        }
        db.runTransaction { tx ->
            val actor = tx.get(users.document(uid))
            val target = tx.get(ref)
            check(actor.getString("role") == "admin" && actor.getString("status") == "active") { "Không có quyền quản trị" }
            check(id == null || target.exists()) { "Danh mục không tồn tại" }
            if (id == null) tx.set(ref, Category(ref.id, cleanName, description.trim()))
            else tx.update(ref, mapOf("name" to cleanName, "description" to description.trim()))
            Unit
        }.await()
    }

    suspend fun deleteCategory(id: String) {
        require(id.isNotBlank()) { "Danh mục không hợp lệ" }
        val uid = auth.currentUser?.uid ?: error("Chưa đăng nhập")
        val categories = db.collection("categories")
        val ref = categories.document(id)
        val actor = users.document(uid).get(Source.SERVER).await()
        check(actor.getString("role") == "admin" && actor.getString("status") == "active") {
            "Không có quyền quản trị"
        }
        check(categories.get(Source.SERVER).await().size() > 1) {
            "Phải giữ ít nhất một danh mục"
        }
        val linked = db.collection("products").whereEqualTo("categoryId", id)
            .limit(1).get(Source.SERVER).await()
        check(linked.isEmpty) { "Không thể xóa danh mục còn sản phẩm" }
        db.runTransaction { tx ->
            val currentActor = tx.get(users.document(uid))
            val target = tx.get(ref)
            check(currentActor.getString("role") == "admin" && currentActor.getString("status") == "active") {
                "Không có quyền quản trị"
            }
            check(target.exists()) { "Danh mục không tồn tại" }
            tx.delete(ref)
            Unit
        }.await()
    }

    suspend fun moderateProduct(id: String, next: String) {
        val uid = auth.currentUser?.uid ?: error("Chưa đăng nhập")
        val ref = db.collection("products").document(id)
        db.runTransaction { tx ->
            val actor = tx.get(users.document(uid))
            val product = tx.get(ref)
            check(actor.getString("role") == "admin" && actor.getString("status") == "active") { "Không có quyền quản trị" }
            check(product.exists()) { "Sản phẩm không tồn tại" }
            check(product.getString("activeTransactionId").isNullOrBlank()) { "Sản phẩm đang có giao dịch" }
            val old = product.getString("status")
            check((old == "pending" && next in listOf("approved", "rejected")) ||
                    (old == "approved" && next == "hidden")) { "Trạng thái sản phẩm đã thay đổi, hãy tải lại" }
            tx.update(ref, "status", next)
            addNotice(db, tx, product.getString("sellerId") ?: error("Thiếu người bán"), when(next) { "approved" -> "Bài đăng đã được duyệt"; "rejected" -> "Bài đăng bị từ chối"; else -> "Bài đăng đã bị ẩn" }, product.getString("name").orEmpty())
            Unit
        }.await()
    }
}
