package com.example.studentmarket.ui.screens.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentmarket.model.Product
import com.example.studentmarket.ui.components.ProductCard
import com.example.studentmarket.viewmodel.ProductViewModel

private data class QuickNavItem(
    val title: String,
    val icon: ImageVector,
    val bgColor: Color,
    val iconTint: Color,
    val badge: String? = null,
    val categoryKeyword: String? = null
)

@Composable
fun HomeScreen(
    currentUserId: String,
    productViewModel: ProductViewModel,
    onProductClick: (String) -> Unit,
    onNotices: () -> Unit = {},
    cartCount: Int = 0,
    onCartClick: () -> Unit = {},
    onAddToCartClick: (Product) -> Unit = {}
) {
    var unread by remember(currentUserId) { mutableStateOf(0) }
    val noticesRepo = remember { com.example.studentmarket.repository.ActivityRepository() }
    DisposableEffect(currentUserId) {
        val listener = noticesRepo.observeUnread(currentUserId, { unread = it }, { unread = 0 })
        onDispose { listener.remove() }
    }
    val categories by productViewModel.categories.collectAsState()
    val favoriteIds by productViewModel.favoriteIds.collectAsState()
    val searchQuery by productViewModel.searchQuery.collectAsState()
    val selectedCategoryId by productViewModel.selectedCategoryId.collectAsState()
    val selectedCondition by productViewModel.selectedCondition.collectAsState()
    val isLoading by productViewModel.isLoading.collectAsState()

    LaunchedEffect(currentUserId) {
        productViewModel.loadMarketplaceData(currentUserId)
    }

    val approved by productViewModel.approvedProducts.collectAsState()
    val sort by productViewModel.sortOption.collectAsState()
    var maxPrice by remember { mutableStateOf<Double?>(null) }
    var minPrice by remember { mutableStateOf<Double?>(null) }
    val displayedProducts = remember(approved, sort, searchQuery, selectedCategoryId, selectedCondition, minPrice, maxPrice) {
        productViewModel.getFilteredProducts().filter { (minPrice == null || it.price >= minPrice!!) && (maxPrice == null || it.price <= maxPrice!!) }
    }
    var showPriceMenu by remember { mutableStateOf(false) }
    var showConditionMenu by remember { mutableStateOf(false) }
    var activeSortLabel by remember { mutableStateOf("Tổng hợp") }

    // Danh mục lấy từ Firebase; icon chỉ là cách trình bày.
    val quickItems = listOf(QuickNavItem("Tất cả", Icons.Default.Apps, Color(0xFFE3F2FD), Color(0xFF1565C0))) +
            categories.map { category ->
                val name = category.name.lowercase()
                val (icon, tint) = when {
                    "sách" in name || "giáo trình" in name -> Icons.Default.MenuBook to Color(0xFF1565C0)
                    "điện tử" in name || "laptop" in name -> Icons.Default.Laptop to Color(0xFFE65100)
                    "học tập" in name -> Icons.Default.Edit to Color(0xFF00897B)
                    "ktx" in name || "phòng" in name || "nội thất" in name -> Icons.Default.Home to Color(0xFF5C6BC0)
                    "phụ kiện" in name -> Icons.Default.Headphones to Color(0xFF00838F)
                    else -> Icons.Default.Category to Color(0xFF1565C0)
                }
                QuickNavItem(category.name, icon, tint.copy(alpha = 0.10f), tint, categoryKeyword = category.categoryId)
            }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F8FC)) // Nền xám xanh pastel siêu dịu
    ) {
        // PHẦN 1: HEADER + THANH TÌM KIẾM + LƯỚI ICON + BANNER + BỘ LỌC
        item(span = { GridItemSpan(2) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFD6EAFF),
                                Color(0xFFEBF4FF),
                                Color(0xFFF4F8FC)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // 1. Top Header: Tên app + Giỏ hàng + Thông báo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "StudentMarket",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Nút Giỏ hàng kèm số lượng sản phẩm
                        IconButton(onClick = onCartClick) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge {
                                            Text(if (cartCount > 99) "99+" else cartCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = "Giỏ hàng",
                                    tint = Color(0xFF1565C0)
                                )
                            }
                        }

                        // Nút Thông báo
                        IconButton(onClick = onNotices) {
                            BadgedBox(
                                badge = {
                                    if (unread > 0) {
                                        Badge {
                                            Text(if (unread > 99) "99+" else unread.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Thông báo",
                                    tint = Color(0xFF1565C0)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. Thanh tìm kiếm viền đậm bo tròn
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { productViewModel.updateSearchQuery(it) },
                    placeholder = { Text("Tìm giáo trình, laptop, đồ KTX...", fontSize = 13.sp, color = Color.Gray) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF1E293B))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { productViewModel.updateSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Xóa")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFF334155)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 3. Khung trắng bo góc chứa lưới danh mục nhanh
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        quickItems.chunked(3).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { item ->
                                    val selected = selectedCategoryId == item.categoryKeyword
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) Color(0xFFE3F2FD) else Color.Transparent)
                                            .clickable { productViewModel.selectCategory(item.categoryKeyword) }
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) Color(0xFF1565C0) else item.bgColor,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Icon(
                                                item.icon,
                                                contentDescription = null,
                                                tint = if (selected) Color.White else item.iconTint,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            item.title,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = Color(0xFF1E293B),
                                            textAlign = TextAlign.Center,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Banner ngang khu vực giao dịch sinh viên
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.School,
                                    contentDescription = null,
                                    tint = Color(0xFF90CAF9),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Điểm hẹn Ký túc xá & Giảng đường",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Xem hàng trực tiếp • Tiền mặt, QR & Quẹt thẻ",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 5. Tiêu đề "— SẢN PHẨM ĐANG BÁN —"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SẢN PHẨM ĐANG BÁN",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 6. Thanh 4 tab lọc ngang
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tab 1: Tổng hợp
                    Text(
                        text = activeSortLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            productViewModel.setSortOption("newest")
                            productViewModel.selectCategory(null)
                            productViewModel.selectCondition(null)
                            activeSortLabel = "Tổng hợp"
                            minPrice = null; maxPrice = null
                        }
                    )

                    // Tab 2: Giá
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showPriceMenu = true }
                        ) {
                            Text(
                                text = if (minPrice != null || maxPrice != null) "Đã lọc giá" else "Giá",
                                fontSize = 13.sp,
                                color = Color(0xFF334155),
                                fontWeight = FontWeight.Medium
                            )
                            Icon(Icons.Default.UnfoldMore, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                        }
                        DropdownMenu(expanded = showPriceMenu, onDismissRequest = { showPriceMenu = false }) {
                            listOf(
                                Triple("Mọi mức giá", null, null),
                                Triple("Dưới 100.000đ", null, 99999.0),
                                Triple("100.000–500.000đ", 100000.0, 500000.0),
                                Triple("Trên 500.000đ", 500001.0, null)
                            ).forEach { (label, low, high) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { minPrice = low; maxPrice = high; showPriceMenu = false })
                            }
                            DropdownMenuItem(
                                text = { Text("Giá thấp đến cao") },
                                onClick = {
                                    productViewModel.setSortOption("price_asc")
                                    activeSortLabel = "Giá tăng"
                                    showPriceMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Giá cao đến thấp") },
                                onClick = {
                                    productViewModel.setSortOption("price_desc")
                                    activeSortLabel = "Giá giảm"
                                    showPriceMenu = false
                                }
                            )
                        }
                    }

                    // Tab 3: Tình trạng
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showConditionMenu = true }
                        ) {
                            Text(
                                text = selectedCondition ?: "Tình trạng",
                                fontSize = 13.sp,
                                color = if (selectedCondition != null) MaterialTheme.colorScheme.primary else Color(0xFF334155),
                                fontWeight = if (selectedCondition != null) FontWeight.Bold else FontWeight.Medium
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                        }
                        DropdownMenu(expanded = showConditionMenu, onDismissRequest = { showConditionMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Tất cả tình trạng") },
                                onClick = { productViewModel.selectCondition(null); showConditionMenu = false }
                            )
                            listOf("Như mới", "Khá", "Cũ").forEach { cond ->
                                DropdownMenuItem(
                                    text = { Text(cond) },
                                    onClick = { productViewModel.selectCondition(cond); showConditionMenu = false }
                                )
                            }
                        }
                    }

                    // Tab 4: Đặt lại bộ lọc
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            productViewModel.selectCategory(null)
                            productViewModel.selectCondition(null)
                            productViewModel.setSortOption("newest")
                            activeSortLabel = "Tổng hợp"
                            minPrice = null; maxPrice = null
                        }
                    ) {
                        Text("Đặt lại", fontSize = 13.sp, color = Color(0xFF334155), fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                    }
                }
            }
        }

        // PHẦN 2: LƯỚI SẢN PHẨM 2 CỘT
        if (isLoading) {
            item(span = { GridItemSpan(2) }) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (displayedProducts.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.SearchOff, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Chưa có sản phẩm nào phù hợp", color = Color.Gray, fontSize = 14.sp)
                    }
                }
            }
        } else {
            items(displayedProducts, key = { it.productId }) { product ->
                Box(modifier = Modifier.padding(horizontal = 6.dp)) {
                    ProductCard(
                        product = product,
                        isFavorite = favoriteIds.contains(product.productId),
                        onFavoriteClick = { productViewModel.toggleFavorite(currentUserId, product.productId) },
                        onAddToCartClick = if (product.sellerId != currentUserId) {
                            { onAddToCartClick(product) }
                        } else null,
                        onClick = { onProductClick(product.productId) }
                    )
                }
            }
        }
    }
}