package com.example.studentmarket.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.studentmarket.model.Product
import com.example.studentmarket.ui.components.PaymentSelectionDialog
import com.example.studentmarket.ui.components.formatVnd
import com.example.studentmarket.viewmodel.CartViewModel
import com.example.studentmarket.viewmodel.TransactionViewModel
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    currentUserId: String,
    cartViewModel: CartViewModel,
    transactionViewModel: TransactionViewModel,
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onCheckoutSuccess: () -> Unit
) {
    val context = LocalContext.current
    val cartItems by cartViewModel.cartItems.collectAsState()
    val isLoading by cartViewModel.isLoading.collectAsState()

    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var showCheckoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentUserId) {
        cartViewModel.loadCart(currentUserId)
    }

    LaunchedEffect(cartItems) {
        val currentIds = cartItems.map { it.productId }.toSet()
        selectedIds = if (selectedIds.isEmpty()) currentIds else selectedIds.intersect(currentIds)
    }

    val chosenItems = cartItems.filter { selectedIds.contains(it.productId) }
    val totalQuantity = chosenItems.sumOf { it.quantity }
    val totalAmount = chosenItems.sumOf { it.price * it.quantity }

    if (showCheckoutDialog && chosenItems.isNotEmpty()) {
        val summaryProduct = Product(
            productId = chosenItems.first().productId,
            name = if (chosenItems.size == 1) "${chosenItems.first().productName} (x${chosenItems.first().quantity})"
            else "${chosenItems.size} loại sản phẩm ($totalQuantity món)",
            price = totalAmount
        )

        PaymentSelectionDialog(
            product = summaryProduct,
            onDismiss = { showCheckoutDialog = false },
            onConfirmOrder = { paymentMethod, meetLocation, _ ->
                showCheckoutDialog = false
                val targetIds = chosenItems.map { it.productId }
                targetIds.forEachIndexed { index, productId ->
                    transactionViewModel.request(productId) {
                        if (currentUserId.isNotBlank()) {
                            FirebaseFirestore.getInstance()
                                .collection("transactions")
                                .whereEqualTo("productId", productId)
                                .whereEqualTo("buyerId", currentUserId)
                                .get()
                                .addOnSuccessListener { snap ->
                                    snap.documents.lastOrNull()?.reference?.update(
                                        mapOf(
                                            "paymentMethod" to paymentMethod,
                                            "meetLocation" to meetLocation
                                        )
                                    )
                                }
                        }

                        if (index == targetIds.lastIndex) {
                            cartViewModel.clearCartItems(currentUserId, targetIds)
                            val methodLabel = when (paymentMethod) {
                                "qr" -> "Quét mã QR"
                                "card" -> "Quẹt thẻ"
                                else -> "Tiền mặt"
                            }
                            Toast.makeText(
                                context,
                                "Đã gửi yêu cầu mua $totalQuantity sản phẩm ($methodLabel)!",
                                Toast.LENGTH_SHORT
                            ).show()
                            onCheckoutSuccess()
                        }
                    }
                }
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFFF4F8FC),
        topBar = {
            Surface(
                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Giỏ hàng sinh viên",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "${cartItems.sumOf { it.quantity }} sản phẩm trong giỏ",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
                Surface(
                    color = Color.White,
                    shadowElevation = 10.dp,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Tổng cộng ($totalQuantity món)",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = formatVnd(totalAmount),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            enabled = chosenItems.isNotEmpty(),
                            onClick = { showCheckoutDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Thanh toán ($totalQuantity)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.size(86.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCartCheckout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Giỏ hàng của bạn đang trống",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hãy chọn những món đồ ưng ý ở trang Chợ và bấm biểu tượng Giỏ hàng nhé!",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cartItems, key = { it.productId }) { item ->
                    val isChecked = selectedIds.contains(item.productId)
                    Card(
                        onClick = { onProductClick(item.productId) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(
                            1.dp,
                            if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + item.productId
                                    else selectedIds - item.productId
                                }
                            )

                            AsyncImage(
                                model = item.productImage,
                                contentDescription = item.productName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.productName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = Color(0xFF0F172A),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { cartViewModel.removeFromCart(currentUserId, item.productId) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Xóa sản phẩm",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = formatVnd(item.price),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // Bộ điều chỉnh số lượng (- 1 +)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            cartViewModel.updateQuantity(
                                                currentUserId,
                                                item.productId,
                                                item.quantity - 1
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFF1F5F9),
                                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Giảm số lượng",
                                                modifier = Modifier.size(16.dp),
                                                tint = Color(0xFF0F172A)
                                            )
                                        }
                                    }

                                    Text(
                                        text = item.quantity.toString(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF0F172A),
                                        modifier = Modifier.widthIn(min = 20.dp),
                                        textAlign = TextAlign.Center
                                    )

                                    Surface(
                                        onClick = {
                                            cartViewModel.updateQuantity(
                                                currentUserId,
                                                item.productId,
                                                item.quantity + 1
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Tăng số lượng",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}