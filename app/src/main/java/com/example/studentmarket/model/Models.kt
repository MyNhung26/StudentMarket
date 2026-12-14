package com.example.studentmarket.model

import com.google.firebase.Timestamp

data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "customer", // "customer" hoặc "admin"
    val status: String = "active", // "active" hoặc "locked"
    val avatarUrl: String = "",
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0
)

data class Category(
    val categoryId: String = "",
    val name: String = "",
    val description: String = ""
)

data class Product(
    val productId: String = "",
    val sellerId: String = "",
    val categoryId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val condition: String = "Khá", // "Như mới", "Khá", "Cũ"
    val imageUrls: List<String> = emptyList(),
    val status: String = "pending", // "pending", "approved", "rejected", "reserved", "sold", "hidden"
    val createdAt: Timestamp? = null,
    val activeTransactionId: String = ""
)

data class Transaction(
    val transactionId: String = "",
    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val buyerId: String = "",
    val sellerId: String = "",
    val status: String = "requested",
    val agreedPrice: Double = 0.0,
    val price: Double = 0.0,
    val meetingPlace: String = "",
    val meetLocation: String = "",
    val paymentMethod: String = "cash", // "cash", "qr", "card"
    val buyerConfirmed: Boolean = false,
    val sellerConfirmed: Boolean = false,
    val createdAt: Timestamp? = null
)

data class Favorite(
    val favoriteId: String = "",
    val userId: String = "",
    val productId: String = ""
)

data class NotificationItem(
    val notificationId: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val isRead: Boolean = false,
    val createdAt: Timestamp? = null
)
data class CartItem(
    val productId: String = "",
    val sellerId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val price: Double = 0.0,
    val condition: String = "",
    val quantity: Int = 1,
    val addedAt: Long = System.currentTimeMillis()
)

data class Review(
    val reviewId: String = "",
    val transactionId: String = "",
    val productId: String = "",
    val productName: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val sellerId: String = "",
    val rating: Int = 5, // 1 đến 5 sao
    val comment: String = "",
    val createdAt: Timestamp? = null
)