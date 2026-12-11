package com.example.studentmarket.repository

import com.example.studentmarket.model.Transaction
import com.example.studentmarket.model.NotificationItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

data class ActivityNotice(val title: String, val content: String)

class ActivityRepository {
    private val db = FirebaseFirestore.getInstance()
    private suspend fun checkRole(role: String): String {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Chưa đăng nhập")
        val user = db.collection("users").document(uid).get(Source.SERVER).await()
        check(user.getString("role") == role && user.getString("status") == "active") { "Không có quyền truy cập" }
        return uid
    }
    suspend fun adminTrades(): List<Transaction> {
        checkRole("admin")
        return db.collection("transactions").get(Source.SERVER).await().documents
            .mapNotNull { it.toObject(Transaction::class.java)?.copy(transactionId = it.id) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    suspend fun notices(): List<NotificationItem> {
        val uid = checkRole("customer")
        return db.collection("notifications").whereEqualTo("userId", uid).get(Source.SERVER).await().documents
            .mapNotNull { it.toObject(NotificationItem::class.java)?.copy(notificationId = it.id) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    suspend fun markRead(id: String) {
        val uid = checkRole("customer")
        val ref = db.collection("notifications").document(id)
        db.runTransaction { tx ->
            val notice = tx.get(ref)
            check(notice.getString("userId") == uid) { "Không có quyền" }
            tx.update(ref, "isRead", true)
            Unit
        }.await()
    }
    fun observeUnread(uid: String, onCount: (Int) -> Unit, onError: () -> Unit): com.google.firebase.firestore.ListenerRegistration =
        db.collection("notifications").whereEqualTo("userId", uid).addSnapshotListener { snapshot, error ->
            if (error != null) onError() else onCount(snapshot?.documents?.count { it.getBoolean("isRead") != true } ?: 0)
        }
}
