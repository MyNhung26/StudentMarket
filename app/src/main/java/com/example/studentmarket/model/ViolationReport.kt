package com.example.studentmarket.model

import com.google.firebase.Timestamp

data class ViolationReport(
    val reportId: String = "",
    val reporterId: String = "",
    val reportedUserId: String = "",
    val productId: String = "",
    val targetName: String = "",
    val type: String = "",
    val reason: String = "",
    val description: String = "",
    val status: String = "pending",
    val createdAt: Timestamp? = null,
    val resolvedAt: Timestamp? = null,
    val handledBy: String = "",
    val adminNote: String = "",
    val actionTaken: String = ""
)
