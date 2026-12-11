package com.example.studentmarket.repository

import com.example.studentmarket.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val usersRef = db.collection("users")

    fun getCurrentUid(): String? = auth.currentUser?.uid

    // Đăng ký tài khoản mới (mặc định role = customer, status = active)
    suspend fun register(fullName: String, email: String, phone: String, password: String): Result<User> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid ?: throw Exception("Không lấy được mã tài khoản")
            val newUser = User(
                uid = uid,
                fullName = fullName,
                email = email,
                phone = phone,
                role = "customer",
                status = "active"
            )
            usersRef.document(uid).set(newUser).await()
            Result.success(newUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Đăng nhập & kiểm tra trạng thái khóa tài khoản
    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid ?: throw Exception("Lỗi xác thực")
            val user = getUserProfile(uid) ?: throw Exception("Không tìm thấy dữ liệu người dùng")

            if (user.status == "locked") {
                auth.signOut()
                throw Exception("Tài khoản của bạn đã bị khóa bởi quản trị viên.")
            }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Lấy thông tin User từ Firestore
    suspend fun getUserProfile(uid: String): User? {
        return try {
            usersRef.document(uid).get().await().toObject(User::class.java)
        } catch (e: Exception) {
            null
        }
    }

    // Cập nhật họ tên & số điện thoại cá nhân
    suspend fun updateProfile(uid: String, fullName: String, phone: String): Result<Unit> {
        return try {
            usersRef.document(uid).update(
                mapOf(
                    "fullName" to fullName,
                    "phone" to phone
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Gửi email đặt lại mật khẩu
    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }
}