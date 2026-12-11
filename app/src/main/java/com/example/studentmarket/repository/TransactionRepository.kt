package com.example.studentmarket.repository

import com.example.studentmarket.model.Product
import com.example.studentmarket.model.Transaction
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

class TransactionRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val transactions = db.collection("transactions")
    private val products = db.collection("products")
    private val users = db.collection("users")

    private fun uid() = auth.currentUser?.uid ?: error("Chưa đăng nhập")

    suspend fun load(): List<Transaction> {
        val id = uid()
        val account = users.document(id).get(Source.SERVER).await()
        check(account.getString("role") == "customer" && account.getString("status") == "active") { "Tài khoản không có quyền giao dịch" }
        val buying = transactions.whereEqualTo("buyerId", id).get(Source.SERVER).await()
        val selling = transactions.whereEqualTo("sellerId", id).get(Source.SERVER).await()
        return (buying.documents + selling.documents).distinctBy { it.id }
            .mapNotNull { it.toObject(Transaction::class.java)?.copy(transactionId = it.id) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    suspend fun request(productId: String) {
        val buyer = uid()
        val productRef = products.document(productId)
        val requestRef = transactions.document()
        db.runTransaction { tx ->
            val account = tx.get(users.document(buyer))
            val product = tx.get(productRef).toObject(Product::class.java)
                ?: error("Sản phẩm không tồn tại")
            val seller = tx.get(users.document(product.sellerId))
            check(account.getString("role") == "customer" && account.getString("status") == "active") { "Tài khoản không có quyền giao dịch" }
            check(seller.getString("role") == "customer" && seller.getString("status") == "active") { "Người bán không khả dụng" }
            check(product.sellerId != buyer) { "Không thể mua sản phẩm của mình" }
            check(product.status == "approved" && product.activeTransactionId.isBlank()) { "Sản phẩm không còn nhận yêu cầu mua" }
            check(product.price > 0 && product.price.isFinite()) { "Giá sản phẩm không hợp lệ" }
            tx.set(requestRef, Transaction(transactionId = requestRef.id, productId = productId,
                buyerId = buyer, sellerId = product.sellerId, status = "requested",
                agreedPrice = product.price, createdAt = Timestamp.now(), productName = product.name))
            tx.update(productRef, "activeTransactionId", requestRef.id)
            addNotice(db, tx, product.sellerId, "Yêu cầu mua mới", "Có người muốn mua ${product.name}")
            Unit
        }.await()
    }

    suspend fun change(id: String, action: String, meetingPlace: String = "") {
        val actor = uid()
        val ref = transactions.document(id)
        db.runTransaction { tx ->
            val account = tx.get(users.document(actor))
            val item = tx.get(ref).toObject(Transaction::class.java) ?: error("Giao dịch không tồn tại")
            val productRef = products.document(item.productId)
            val product = tx.get(productRef).toObject(Product::class.java) ?: error("Sản phẩm không tồn tại")
            check(account.getString("status") == "active" && account.getString("role") == "customer") { "Tài khoản không có quyền" }
            val buyer = item.buyerId == actor
            val seller = item.sellerId == actor
            check(buyer || seller) { "Không có quyền xử lý giao dịch" }
            check(product.activeTransactionId == id && product.sellerId == item.sellerId) { "Giao dịch không còn hiệu lực" }
            when (action) {
                "accept" -> {
                    check(seller && item.status == "requested" && product.status == "approved") { "Không thể chấp nhận yêu cầu này" }
                    val place = meetingPlace.trim()
                    require(place.length in 5..200) { "Điểm gặp phải từ 5 đến 200 ký tự" }
                    tx.update(ref, mapOf("status" to "accepted", "meetingPlace" to place))
                    tx.update(productRef, "status", "reserved")
                    addNotice(db, tx, item.buyerId, "Yêu cầu mua được chấp nhận", "${item.productName} · Điểm gặp: $place")
                }
                "reject" -> {
                    check(seller && item.status == "requested") { "Không thể từ chối yêu cầu này" }
                    tx.update(ref, "status", "rejected")
                    addNotice(db, tx, item.buyerId, "Yêu cầu mua bị từ chối", item.productName)
                    tx.update(productRef, "activeTransactionId", "")
                }
                "cancel" -> {
                    check((buyer && item.status == "requested") || (item.status == "accepted" && !item.buyerConfirmed && !item.sellerConfirmed)) { "Không thể hủy giao dịch này" }
                    tx.update(ref, "status", "cancelled")
                    addNotice(db, tx, if (buyer) item.sellerId else item.buyerId, "Giao dịch đã hủy", item.productName)
                    if (item.status == "accepted") {
                        check(product.status == "reserved") { "Trạng thái sản phẩm không hợp lệ" }
                        tx.update(productRef, mapOf("status" to "approved", "activeTransactionId" to ""))
                    } else tx.update(productRef, "activeTransactionId", "")
                }
                "confirm" -> {
                    check(item.status == "accepted" && product.status == "reserved") { "Giao dịch chưa được chấp nhận" }
                    check(!(buyer && item.buyerConfirmed) && !(seller && item.sellerConfirmed)) { "Bạn đã xác nhận" }
                    val buyerConfirmed = item.buyerConfirmed || buyer
                    val sellerConfirmed = item.sellerConfirmed || seller
                    val complete = buyerConfirmed && sellerConfirmed
                    tx.update(ref, mapOf("buyerConfirmed" to buyerConfirmed, "sellerConfirmed" to sellerConfirmed,
                        "status" to if (complete) "completed" else "accepted"))
                    if (complete) {
                        tx.update(productRef, mapOf("status" to "sold", "activeTransactionId" to ""))
                        addNotice(db, tx, item.buyerId, "Giao dịch hoàn thành", item.productName)
                        addNotice(db, tx, item.sellerId, "Giao dịch hoàn thành", item.productName)
                    } else addNotice(db, tx, if (buyer) item.sellerId else item.buyerId, "Chờ bạn xác nhận giao dịch", item.productName)
                }
                else -> error("Thao tác không hợp lệ")
            }
            Unit
        }.await()
    }
}
