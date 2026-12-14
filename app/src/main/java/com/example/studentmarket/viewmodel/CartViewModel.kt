package com.example.studentmarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmarket.model.CartItem
import com.example.studentmarket.model.Product
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CartViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun loadCart(userId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snap = db.collection("users").document(userId)
                    .collection("cart")
                    .get()
                    .await()
                _cartItems.value = snap.documents
                    .mapNotNull { it.toObject(CartItem::class.java) }
                    .sortedByDescending { it.addedAt }
            } catch (_: Exception) {
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addToCart(userId: String, product: Product, quantityToAdd: Int = 1, onResult: (String) -> Unit) {
        if (userId.isBlank()) {
            onResult("Vui lòng đăng nhập để thêm vào giỏ hàng")
            return
        }
        if (product.sellerId == userId) {
            onResult("Không thể thêm sản phẩm của chính bạn vào giỏ")
            return
        }
        viewModelScope.launch {
            try {
                val docRef = db.collection("users").document(userId)
                    .collection("cart")
                    .document(product.productId)

                val existing = docRef.get().await().toObject(CartItem::class.java)
                val newQty = (existing?.quantity ?: 0) + quantityToAdd

                val item = CartItem(
                    productId = product.productId,
                    sellerId = product.sellerId,
                    productName = product.name,
                    productImage = product.imageUrls.firstOrNull() ?: "",
                    price = product.price,
                    condition = product.condition,
                    quantity = newQty,
                    addedAt = System.currentTimeMillis()
                )
                docRef.set(item).await()
                loadCart(userId)
                onResult("Đã thêm \"${product.name}\" (SL: $newQty) vào giỏ!")
            } catch (e: Exception) {
                onResult("Lỗi thêm giỏ hàng: ${e.message}")
            }
        }
    }

    fun updateQuantity(userId: String, productId: String, newQuantity: Int) {
        if (userId.isBlank()) return
        if (newQuantity <= 0) {
            removeFromCart(userId, productId)
            return
        }
        viewModelScope.launch {
            try {
                db.collection("users").document(userId)
                    .collection("cart")
                    .document(productId)
                    .update("quantity", newQuantity)
                    .await()

                _cartItems.value = _cartItems.value.map {
                    if (it.productId == productId) it.copy(quantity = newQuantity) else it
                }
            } catch (_: Exception) {
            }
        }
    }

    fun removeFromCart(userId: String, productId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            try {
                db.collection("users").document(userId)
                    .collection("cart")
                    .document(productId)
                    .delete()
                    .await()
                _cartItems.value = _cartItems.value.filterNot { it.productId == productId }
            } catch (_: Exception) {
            }
        }
    }

    fun clearCartItems(userId: String, productIds: List<String>) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            productIds.forEach { pid ->
                try {
                    db.collection("users").document(userId)
                        .collection("cart")
                        .document(pid)
                        .delete()
                        .await()
                } catch (_: Exception) {
                }
            }
            loadCart(userId)
        }
    }
}