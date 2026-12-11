package com.example.studentmarket.model

import com.google.firebase.Timestamp

data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "customer", // "customer" hoặc "admin"
    val status: String = "active", // "active" hoặc "locked"
    val avatarUrl: String = ""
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
    val buyerId: String = "",
    val sellerId: String = "",
    val status: String = "requested", // "requested", "accepted", "rejected", "completed", "cancelled"
    val agreedPrice: Double = 0.0,
    val createdAt: Timestamp? = null,
    val productName: String = "",
    val meetingPlace: String = "",
    val buyerConfirmed: Boolean = false,
    val sellerConfirmed: Boolean = false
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