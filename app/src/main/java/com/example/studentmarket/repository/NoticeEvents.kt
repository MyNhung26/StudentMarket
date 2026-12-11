package com.example.studentmarket.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction

internal fun addNotice(db: FirebaseFirestore, tx: Transaction, uid: String, title: String, content: String) {
    val ref = db.collection("notifications").document()
    tx.set(ref, mapOf("notificationId" to ref.id, "userId" to uid, "title" to title,
        "content" to content, "isRead" to false, "createdAt" to Timestamp.now()))
}
