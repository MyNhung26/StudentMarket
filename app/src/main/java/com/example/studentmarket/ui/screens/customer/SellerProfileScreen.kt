package com.example.studentmarket.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentmarket.model.Product
import com.example.studentmarket.model.Review
import com.example.studentmarket.model.User
import com.example.studentmarket.repository.ReviewRepository
import com.example.studentmarket.ui.components.ProductCard
import com.example.studentmarket.viewmodel.ProductViewModel

@Composable
fun SellerProfileScreen(
    sellerId: String,
    currentUserId: String,
    productViewModel: ProductViewModel,
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onAddToCartClick: (Product) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showReport by remember(sellerId) { mutableStateOf(false) }
    val approvedProducts by productViewModel.approvedProducts.collectAsState()
    val favoriteIds by productViewModel.favoriteIds.collectAsState()

    var seller by remember { mutableStateOf<User?>(null) }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Sản phẩm đang bán, 1: Đánh giá

    val reviewRepo = remember { ReviewRepository() }

    LaunchedEffect(sellerId) {
        seller = productViewModel.getSellerInfo(sellerId)
        reviews = try {
            reviewRepo.getSellerReviews(sellerId)
        } catch (_: Exception) {
            emptyList()
        }
    }

    if (showReport) ReportDialog("seller", sellerId, seller?.fullName ?: "Người bán", { showReport = false }) {
        showReport = false
        android.widget.Toast.makeText(context, "Đã gửi báo cáo", android.widget.Toast.LENGTH_SHORT).show()
    }

    val sellerProducts = remember(approvedProducts, sellerId) {
        approvedProducts.filter { it.sellerId == sellerId }
    }

    Scaffold(
        containerColor = Color(0xFFF4F8FC),
        topBar = {
            Surface(
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        Text(
                            text = "Gian hàng sinh viên",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.weight(1f))
                        if (currentUserId.isNotBlank() && sellerId.isNotBlank() && currentUserId != sellerId) {
                            IconButton(onClick = { showReport = true }) { Icon(Icons.Default.Flag, "Báo cáo người bán", tint = Color.White) }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Thẻ thông tin người bán
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier.size(60.dp)
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = seller?.fullName ?: "Đang tải...",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = seller?.phone?.ifBlank { "Chưa cập nhật SĐT" } ?: "...",
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                val ratingText = if ((seller?.ratingCount ?: 0) > 0) {
                                    String.format(
                                        "%.1f sao (%d đánh giá)",
                                        seller?.ratingAvg ?: 0.0,
                                        seller?.ratingCount ?: 0
                                    )
                                } else {
                                    "Chưa có đánh giá"
                                }
                                Text(
                                    text = ratingText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2 Tab chuyển đổi: Sản phẩm đang bán / Đánh giá
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val tabs = listOf(
                            "Đang bán (${sellerProducts.size})",
                            "Đánh giá (${reviews.size})"
                        )
                        tabs.forEachIndexed { index, title ->
                            val isSelected = selectedTab == index
                            Surface(
                                onClick = { selectedTab = index },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (selectedTab == 0) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (sellerProducts.isEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Người bán hiện chưa có sản phẩm nào khác đang mở bán.",
                                color = Color.Gray,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(sellerProducts, key = { it.productId }) { product ->
                        ProductCard(
                            product = product,
                            isFavorite = favoriteIds.contains(product.productId),
                            onFavoriteClick = {
                                productViewModel.toggleFavorite(currentUserId, product.productId)
                            },
                            onAddToCartClick = if (product.sellerId != currentUserId) {
                                { onAddToCartClick(product) }
                            } else null,
                            onClick = { onProductClick(product.productId) }
                        )
                    }
                }
            }
        } else {
            // Tab danh sách đánh giá của người bán
            LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (reviews.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Chưa có nhận xét nào cho người bán này.",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(reviews, key = { it.reviewId }) { rev ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rev.reviewerName.ifBlank { "Sinh viên" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                    Row {
                                        repeat(rev.rating) {
                                            Icon(
                                                Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFFFB300),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                if (rev.productName.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Đã mua: ${rev.productName}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (rev.comment.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = rev.comment,
                                        fontSize = 13.sp,
                                        color = Color(0xFF334155)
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