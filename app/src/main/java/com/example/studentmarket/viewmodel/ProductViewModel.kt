package com.example.studentmarket.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmarket.model.Category
import com.example.studentmarket.model.Product
import com.example.studentmarket.model.User
import com.example.studentmarket.repository.AuthRepository
import com.example.studentmarket.repository.ProductRepository
import com.example.studentmarket.utils.ImageUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProductViewModel(
    private val productRepo: ProductRepository = ProductRepository(),
    private val authRepo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories

    private val _approvedProducts = MutableStateFlow<List<Product>>(emptyList())
    val approvedProducts: StateFlow<List<Product>> = _approvedProducts

    private val _pendingProducts = MutableStateFlow<List<Product>>(emptyList())
    val pendingProducts: StateFlow<List<Product>> = _pendingProducts

    private val _myProducts = MutableStateFlow<List<Product>>(emptyList())
    val myProducts: StateFlow<List<Product>> = _myProducts

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    // Bộ lọc tìm kiếm & sắp xếp
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId

    private val _selectedCondition = MutableStateFlow<String?>(null)
    val selectedCondition: StateFlow<String?> = _selectedCondition

    private val _sortOption = MutableStateFlow("newest") // "newest", "price_asc", "price_desc"
    val sortOption: StateFlow<String> = _sortOption

    private var categoryListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var categoryUserId: String? = null
    private fun watchCategories(userId: String?) {
        if (categoryListener != null && categoryUserId == userId) return
        categoryListener?.remove()
        categoryUserId = userId
        categoryListener = productRepo.observeCategories({ list ->
            _categories.value = list
            if (_selectedCategoryId.value != null && list.none { it.categoryId == _selectedCategoryId.value }) _selectedCategoryId.value = null
        }, { _statusMessage.value = it.localizedMessage ?: "Không tải được danh mục" })
    }
    override fun onCleared() { categoryListener?.remove(); super.onCleared() }

    fun loadMarketplaceData(userId: String?) {
        watchCategories(userId)
        viewModelScope.launch {
            _isLoading.value = true
            // Danh mục được đồng bộ qua snapshot listener; Admin quản lý danh mục.
            _approvedProducts.value = productRepo.getApprovedProducts()
            if (!userId.isNullOrBlank()) {
                _favoriteIds.value = productRepo.getUserFavoriteIds(userId)
                _myProducts.value = productRepo.getProductsBySeller(userId)
            }
            _isLoading.value = false
        }
    }

    fun loadFavorites(userId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            _favoriteIds.value = productRepo.getUserFavoriteIds(userId)
        }
    }

    fun loadPendingProducts() {
        viewModelScope.launch {
            _isLoading.value = true
            _pendingProducts.value = productRepo.getPendingProducts()
            _isLoading.value = false
        }
    }

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun selectCategory(categoryId: String?) { _selectedCategoryId.value = categoryId }
    fun selectCondition(condition: String?) { _selectedCondition.value = condition }
    fun setSortOption(option: String) { _sortOption.value = option }

    // Lọc & sắp xếp danh sách sản phẩm hiển thị
    fun getFilteredProducts(): List<Product> {
        val query = _searchQuery.value.trim().lowercase()
        val catId = _selectedCategoryId.value
        val cond = _selectedCondition.value

        val filtered = _approvedProducts.value.filter { product ->
            val matchQuery = query.isEmpty() ||
                    product.name.lowercase().contains(query) ||
                    product.description.lowercase().contains(query)
            val matchCat = catId == null || product.categoryId == catId
            val matchCond = cond == null || product.condition == cond
            matchQuery && matchCat && matchCond
        }

        return when (_sortOption.value) {
            "price_asc" -> filtered.sortedBy { it.price }
            "price_desc" -> filtered.sortedByDescending { it.price }
            else -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    // Đăng bán sản phẩm mới (Nén ảnh Base64 lưu thẳng Firestore, không cần Storage/Cloudinary)
    fun createProduct(
        context: Context,
        sellerId: String,
        name: String,
        priceText: String,
        categoryId: String,
        condition: String,
        description: String,
        imageUris: List<Uri>,
        onSuccess: () -> Unit
    ) {
        val price = priceText.toDoubleOrNull()
        when {
            name.trim().length !in 5..100 -> { _statusMessage.value = "Tên sản phẩm cần 5–100 ký tự"; return }
            description.trim().length !in 10..1000 -> { _statusMessage.value = "Mô tả cần 10–1000 ký tự"; return }
            _categories.value.none { it.categoryId == categoryId } -> { _statusMessage.value = "Vui lòng chọn danh mục"; return }
            price == null || !price.isFinite() || price <= 0 || price > 1000000000 || price % 1 != 0.0 -> { _statusMessage.value = "Giá bán phải lớn hơn 0đ"; return }
            imageUris.isEmpty() -> { _statusMessage.value = "Vui lòng chọn ít nhất 1 ảnh sản phẩm"; return }
            imageUris.size > 3 -> { _statusMessage.value = "Chỉ được chọn tối đa 3 ảnh"; return }
        }

        viewModelScope.launch {
            _isLoading.value = true
            val encodedUrls = imageUris.mapNotNull { uri ->
                ImageUtils.uriToBase64(context, uri)
            }

            if (encodedUrls.size != imageUris.size || encodedUrls.sumOf { it.length } > 750000) {
                _statusMessage.value = "Không thể xử lý hình ảnh đã chọn"
                _isLoading.value = false
                return@launch
            }

            productRepo.createProduct(
                sellerId = sellerId,
                categoryId = categoryId,
                name = name.trim(),
                description = description.trim(),
                price = price!!,
                condition = condition,
                imageUrls = encodedUrls
            ).onSuccess {
                _statusMessage.value = "Đăng bài thành công! Vui lòng chờ Admin duyệt."
                _myProducts.value = productRepo.getProductsBySeller(sellerId)
                onSuccess()
            }.onFailure {
                _statusMessage.value = "Lỗi lưu bài đăng: ${it.message}"
            }
            _isLoading.value = false
        }
    }

    fun editProduct(context: Context, sellerId: String, product: Product, name: String,
                    priceText: String, categoryId: String, condition: String, description: String,
                    replacement: List<Uri>, onSuccess: () -> Unit) {
        if (_isLoading.value) return
        val price = priceText.toDoubleOrNull()
        if (name.trim().length !in 5..100 || description.trim().length !in 10..1000 ||
            price == null || !price.isFinite() || price <= 0 || price > 1000000000 || price % 1 != 0.0 ||
            _categories.value.none { it.categoryId == categoryId } || replacement.size > 3) {
            _statusMessage.value = "Kiểm tra tên (5–100 ký tự), mô tả (10–1000), giá nguyên dương và danh mục."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val images = if (replacement.isEmpty()) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    replacement.mapNotNull { ImageUtils.uriToBase64(context, it) }
                }
                if (images != null && images.size != replacement.size) error("Không thể xử lý ảnh")
                productRepo.editProduct(sellerId, product.productId, categoryId, name.trim(), description.trim(), price, condition, images).getOrThrow()
                _myProducts.value = productRepo.getProductsBySeller(sellerId)
                _approvedProducts.value = productRepo.getApprovedProducts()
                _statusMessage.value = "Đã sửa bài đăng. Chờ Admin duyệt lại."
                onSuccess()
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { _statusMessage.value = e.localizedMessage ?: "Không thể sửa bài đăng" }
            finally { _isLoading.value = false }
        }
    }

    // Admin duyệt / từ chối sản phẩm
    fun reviewProduct(productId: String, approved: Boolean) {
        viewModelScope.launch {
            val newStatus = if (approved) "approved" else "rejected"
            productRepo.updateProductStatus(productId, newStatus).onSuccess {
                _pendingProducts.value = productRepo.getPendingProducts()
                _approvedProducts.value = productRepo.getApprovedProducts()
                _statusMessage.value = if (approved) "Đã duyệt sản phẩm!" else "Đã từ chối sản phẩm!"
            }
        }
    }

    // Ẩn / Hiện lại bài đăng cá nhân
    fun toggleHideProduct(sellerId: String, product: Product) {
        if (product.status == "reserved" || product.status == "sold" || product.activeTransactionId.isNotBlank()) { _statusMessage.value = "Sản phẩm đang có giao dịch hoặc đã bán"; return }
        if (product.status !in listOf("hidden", "approved")) return
        val nextStatus = if (product.status == "hidden") "pending" else "hidden"
        viewModelScope.launch {
            productRepo.updateProductStatus(product.productId, nextStatus).onSuccess {
                _myProducts.value = productRepo.getProductsBySeller(sellerId)
                _approvedProducts.value = productRepo.getApprovedProducts()
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Không thể cập nhật bài đăng" }
        }
    }

    // Xóa bài đăng cá nhân
    fun deleteMyProduct(sellerId: String, product: Product) {
        if (product.status == "reserved" || product.status == "sold" || product.activeTransactionId.isNotBlank()) { _statusMessage.value = "Sản phẩm đang có giao dịch hoặc đã bán"; return }
        viewModelScope.launch {
            productRepo.deleteProduct(product.productId).onSuccess {
                _myProducts.value = productRepo.getProductsBySeller(sellerId)
                _approvedProducts.value = productRepo.getApprovedProducts()
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Không thể xóa bài đăng" }
        }
    }

    // Thả tim / Bỏ tim sản phẩm
    fun toggleFavorite(userId: String, productId: String) {
        viewModelScope.launch {
            val isFav = _favoriteIds.value.contains(productId)
            try {
                productRepo.toggleFavorite(userId, productId, isFav)
                _favoriteIds.value = if (isFav) _favoriteIds.value - productId else _favoriteIds.value + productId
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { _statusMessage.value = e.localizedMessage ?: "Không thể cập nhật yêu thích" }
        }
    }

    suspend fun getSellerInfo(sellerId: String): User? = authRepo.getUserProfile(sellerId)

    fun clearMessage() { _statusMessage.value = null }
    fun clearStatusMessage() { _statusMessage.value = null }
}