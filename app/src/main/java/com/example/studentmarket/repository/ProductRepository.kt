package com.example.studentmarket.repository

import android.net.Uri
import com.example.studentmarket.model.Category
import com.example.studentmarket.model.Favorite
import com.example.studentmarket.model.Product
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ProductRepository {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private val categoriesRef = db.collection("categories")
    private val productsRef = db.collection("products")
    private val favoritesRef = db.collection("favorites")

    // Tự động khởi tạo 5 danh mục mặc định nếu Firestore chưa có
    suspend fun ensureDefaultCategories(): List<Category> {
        return try {
            val snapshot = categoriesRef.get().await()
            if (snapshot.isEmpty) {
                val defaults = listOf(
                    Category("cat_book", "Sách & Giáo trình", "Sách chuyên ngành, giáo trình, tài liệu ôn thi"),
                    Category("cat_tech", "Đồ điện tử", "Laptop, chuột, bàn phím, tai nghe, máy tính cầm tay"),
                    Category("cat_study", "Dụng cụ học tập", "Balo, bảng vẽ, dụng cụ kỹ thuật"),
                    Category("cat_room", "Đồ dùng KTX / Phòng trọ", "Bàn học gấp, đèn bàn, quạt mini, kệ sách"),
                    Category("cat_other", "Khác", "Quần áo đồng phục, phụ kiện sinh viên")
                )
                defaults.forEach { categoriesRef.document(it.categoryId).set(it).await() }
                defaults
            } else {
                snapshot.documents.mapNotNull { it.toObject(Category::class.java)?.copy(categoryId = it.id) }.sortedBy { it.name }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Upload danh sách 1-5 ảnh lên Firebase Storage và trả về danh sách URL
    suspend fun uploadProductImages(uris: List<Uri>): Result<List<String>> {
        return try {
            val downloadUrls = mutableListOf<String>()
            for (uri in uris) {
                val fileName = "products/${UUID.randomUUID()}.jpg"
                val ref = storage.reference.child(fileName)
                ref.putFile(uri).await()
                val url = ref.downloadUrl.await().toString()
                downloadUrls.add(url)
            }
            Result.success(downloadUrls)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Đăng bán sản phẩm mới (mặc định status = "pending")
    suspend fun createProduct(
        sellerId: String,
        categoryId: String,
        name: String,
        description: String,
        price: Double,
        condition: String,
        imageUrls: List<String>
    ): Result<Unit> {
        return try {
            require(categoriesRef.document(categoryId).get().await().exists()) { "Danh mục không còn tồn tại" }
            val docRef = productsRef.document()
            val product = Product(
                productId = docRef.id,
                sellerId = sellerId,
                categoryId = categoryId,
                name = name,
                description = description,
                price = price,
                condition = condition,
                imageUrls = imageUrls,
                status = "pending",
                createdAt = Timestamp.now()
            )
            docRef.set(product).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun editProduct(sellerId: String, productId: String, categoryId: String,
                            name: String, description: String, price: Double, condition: String,
                            replacementImages: List<String>?): Result<Unit> = runCatching {
        val actor = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        require(actor == sellerId && sellerId.isNotBlank()) { "Không có quyền chỉnh sửa" }
        val ref = productsRef.document(productId)
        db.runTransaction { tx ->
            val account = tx.get(db.collection("users").document(sellerId))
            val old = tx.get(ref).toObject(Product::class.java) ?: error("Sản phẩm không tồn tại")
            val category = tx.get(categoriesRef.document(categoryId))
            check(account.getString("status") == "active" && account.getString("role") == "customer") { "Tài khoản không có quyền" }
            check(old.sellerId == sellerId && old.activeTransactionId.isBlank() && old.status in listOf("pending", "approved", "rejected", "hidden")) { "Không thể sửa sản phẩm này" }
            check(category.exists()) { "Danh mục không còn tồn tại" }
            val images = replacementImages ?: old.imageUrls
            require(images.isNotEmpty() && images.size <= 3 && images.sumOf { it.length } <= 750000) { "Ảnh không hợp lệ hoặc quá lớn" }
            tx.update(ref, mapOf("name" to name, "description" to description, "price" to price,
                "categoryId" to categoryId, "condition" to condition, "imageUrls" to images,
                "status" to "pending"))
        }.await()
        Unit
    }

    fun observeCategories(onChange: (List<Category>) -> Unit, onError: (Exception) -> Unit) =
        categoriesRef.addSnapshotListener { snapshot, error ->
            if (error != null) onError(error)
            else if (snapshot != null) onChange(snapshot.documents.mapNotNull {
                it.toObject(Category::class.java)?.copy(categoryId = it.id)
            }.sortedBy { it.name })
        }

    // Lấy toàn bộ sản phẩm đang hiển thị (status == "approved")
    suspend fun getApprovedProducts(): List<Product> {
        return try {
            productsRef
                .whereEqualTo("status", "approved")
                .get()
                .await()
                .toObjects(Product::class.java)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Lấy sản phẩm chờ duyệt cho Admin (status == "pending")
    suspend fun getPendingProducts(): List<Product> {
        return try {
            productsRef
                .whereEqualTo("status", "pending")
                .get()
                .await()
                .toObjects(Product::class.java)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Admin duyệt hoặc từ chối bài đăng
    suspend fun updateProductStatus(productId: String, newStatus: String): Result<Unit> {
        return try {
            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: error("Chưa đăng nhập")
            val ref = productsRef.document(productId)
            db.runTransaction { tx ->
                val account = tx.get(db.collection("users").document(uid))
                val old = tx.get(ref).toObject(Product::class.java) ?: error("Sản phẩm không tồn tại")
                check(account.getString("status") == "active" && old.activeTransactionId.isBlank()) { "Sản phẩm đang có yêu cầu mua hoặc tài khoản bị khóa" }
                val role = account.getString("role")
                check((role == "admin" && old.status == "pending" && newStatus in listOf("approved", "rejected")) ||
                        (role == "customer" && old.sellerId == uid && ((old.status == "approved" && newStatus == "hidden") || (old.status == "hidden" && newStatus == "pending")))) { "Không được cập nhật trạng thái này" }
                tx.update(ref, "status", newStatus)
                Unit
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Lấy danh sách bài đăng của cá nhân người bán
    suspend fun getProductsBySeller(sellerId: String): List<Product> {
        return try {
            productsRef
                .whereEqualTo("sellerId", sellerId)
                .get()
                .await()
                .toObjects(Product::class.java)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Xóa bài đăng (chỉ khi chưa giao dịch)
    suspend fun deleteProduct(productId: String): Result<Unit> {
        return try {
            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: error("Chưa đăng nhập")
            val ref = productsRef.document(productId)
            db.runTransaction { tx ->
                val account = tx.get(db.collection("users").document(uid))
                val old = tx.get(ref).toObject(Product::class.java) ?: error("Sản phẩm không tồn tại")
                check(account.getString("role") == "customer" && account.getString("status") == "active" && old.sellerId == uid && old.activeTransactionId.isBlank() && old.status !in listOf("reserved", "sold")) { "Không thể xóa sản phẩm này" }
                tx.delete(ref)
                Unit
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Lấy danh sách ID sản phẩm đã yêu thích của user
    suspend fun getUserFavoriteIds(userId: String): Set<String> {
        return try {
            favoritesRef
                .whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(Favorite::class.java)
                .map { it.productId }
                .toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    // Thêm / Bỏ yêu thích
    suspend fun toggleFavorite(userId: String, productId: String, isCurrentlyFav: Boolean) {
        val docId = "${userId}_${productId}"
        if (isCurrentlyFav) {
            favoritesRef.document(docId).delete().await()
        } else {
            favoritesRef.document(docId).set(Favorite(docId, userId, productId)).await()
        }
    }
}