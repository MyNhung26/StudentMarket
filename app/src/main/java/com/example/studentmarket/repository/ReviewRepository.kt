package com.example.studentmarket.repository

import com.example.studentmarket.model.Review
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ReviewRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val reviews = db.collection("reviews")
    private val users = db.collection("users")
    private val transactions = db.collection("transactions")

    suspend fun submitReview(
        transactionId: String,
        productId: String,
        productName: String,
        sellerId: String,
        rating: Int,
        comment: String
    ) {
        val buyerId = auth.currentUser?.uid ?: error("Chưa đăng nhập")
        require(rating in 1..5) { "Số sao phải từ 1 đến 5" }
        require(sellerId != buyerId) { "Không thể tự đánh giá chính mình" }

        // Dùng transactionId làm documentId để đảm bảo mỗi giao dịch chỉ đánh giá 1 lần
        val reviewRef = reviews.document(transactionId)
        val sellerRef = users.document(sellerId)
        val buyerRef = users.document(buyerId)
        val txRef = transactions.document(transactionId)

        db.runTransaction { tx ->
            val txSnap = tx.get(txRef)
            check(txSnap.exists() && txSnap.getString("status") == "completed") {
                "Chỉ có thể đánh giá giao dịch đã hoàn thành"
            }
            check(txSnap.getString("buyerId") == buyerId) {
                "Bạn không phải người mua của giao dịch này"
            }
            check(!tx.get(reviewRef).exists()) {
                "Bạn đã đánh giá giao dịch này rồi"
            }

            val sellerSnap = tx.get(sellerRef)
            val buyerSnap = tx.get(buyerRef)
            val buyerName = buyerSnap.getString("fullName").orEmpty().ifBlank { "Sinh viên" }

            val oldCount = (sellerSnap.getLong("ratingCount") ?: 0L).toInt()
            val oldAvg = sellerSnap.getDouble("ratingAvg") ?: 0.0
            val newCount = oldCount + 1
            val newAvg = ((oldAvg * oldCount) + rating) / newCount

            tx.set(
                reviewRef,
                Review(
                    reviewId = transactionId,
                    transactionId = transactionId,
                    productId = productId,
                    productName = productName,
                    reviewerId = buyerId,
                    reviewerName = buyerName,
                    sellerId = sellerId,
                    rating = rating,
                    comment = comment.trim(),
                    createdAt = Timestamp.now()
                )
            )

            tx.update(
                sellerRef,
                mapOf(
                    "ratingAvg" to newAvg,
                    "ratingCount" to newCount
                )
            )
            Unit
        }.await()
    }

    suspend fun getSellerReviews(sellerId: String): List<Review> {
        if (sellerId.isBlank()) return emptyList()
        return reviews.whereEqualTo("sellerId", sellerId)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(Review::class.java) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    suspend fun getProductReviews(productId: String): List<Review> {
        if (productId.isBlank()) return emptyList()
        return reviews.whereEqualTo("productId", productId)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(Review::class.java) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    suspend fun hasReviewed(transactionId: String): Boolean {
        if (transactionId.isBlank()) return false
        return reviews.document(transactionId).get().await().exists()
    }
}