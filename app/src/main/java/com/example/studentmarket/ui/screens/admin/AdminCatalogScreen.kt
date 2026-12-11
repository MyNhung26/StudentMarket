package com.example.studentmarket.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.studentmarket.model.Category
import com.example.studentmarket.model.Product
import com.example.studentmarket.utils.ImageUtils
import com.example.studentmarket.viewmodel.AdminUiState
import com.example.studentmarket.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.util.Locale

private val Blue = Color(0xFF1565C0)
private val statuses = linkedMapOf("all" to "Tất cả", "pending" to "Chờ duyệt", "approved" to "Đang bán", "rejected" to "Từ chối", "hidden" to "Đã ẩn", "reserved" to "Đặt trước", "sold" to "Đã bán")

@Composable
internal fun AdminCatalogScreen(tab: Int, state: AdminUiState, vm: AdminViewModel, onLogout: () -> Unit) {
    var query by remember(tab) { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Category?>(null) }
    var action by remember { mutableStateOf<Pair<Product, String>?>(null) }
    var detail by remember { mutableStateOf<Product?>(null) }
    val productsMode = tab == 2
    Column(Modifier.fillMaxSize()) {
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (productsMode) "Danh sách sản phẩm" else "Danh sách danh mục", Modifier.weight(1f), fontWeight = FontWeight.Bold)
            IconButton(onClick = { vm.refresh() }, enabled = !state.busy) { Icon(Icons.Default.Refresh, "Tải lại") }
        }
        val data = state.data
        if (state.error != null) {
            Text(state.error, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
            Button(onClick = { vm.refresh() }, modifier = Modifier.padding(16.dp)) { Text("Thử lại") }
        } else if (data != null) {
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true,
                label = { Text(if (productsMode) "Tìm sản phẩm" else "Tìm danh mục") }, leadingIcon = { Icon(Icons.Default.Search, null) })
            if (productsMode) {
                LazyRow(contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statuses.entries.toList()) { entry ->
                        FilterChip(selected = filter == entry.key, onClick = { filter = entry.key }, label = { Text(entry.value) })
                    }
                }
                val filtered = data.allProducts.filter { (filter == "all" || it.status == filter) && it.name.contains(query.trim(), true) }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (filtered.isEmpty()) item { Text("Không có sản phẩm phù hợp") }
                    items(filtered, key = { it.productId }) { product ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val image = product.imageUrls.firstOrNull()
                                    AsyncImage(model = remember(image) { ImageUtils.imageModel(image) }, contentDescription = product.name, modifier = Modifier.size(76.dp), contentScale = ContentScale.Crop)
                                    Column(Modifier.weight(1f)) {
                                        Text(product.name, fontWeight = FontWeight.Bold)
                                        Text(NumberFormat.getNumberInstance(Locale("vi", "VN")).format(product.price) + " đ", color = Blue)
                                        Text(statuses[product.status] ?: product.status, style = MaterialTheme.typography.bodySmall)
                                        Text(data.categories.find { it.categoryId == product.categoryId }?.name ?: "Chưa rõ danh mục", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                TextButton(onClick = { detail = product }) { Text("Xem chi tiết") }
                                if (product.status == "pending") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { action = product to "approved" }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text("Duyệt") }
                                    OutlinedButton(onClick = { action = product to "rejected" }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text("Từ chối") }
                                } else if (product.status == "approved") {
                                    OutlinedButton(onClick = { action = product to "hidden" }, enabled = !state.busy) { Text("Ẩn bài đăng") }
                                }
                            }
                        }
                    }
                }
            } else {
                Button(onClick = { editing = Category() }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().padding(16.dp)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Thêm danh mục") }
                val filtered = data.categories.filter { it.name.contains(query.trim(), true) }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (filtered.isEmpty()) item { Text("Không có danh mục phù hợp") }
                    items(filtered, key = { it.categoryId }) { category ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(category.name, fontWeight = FontWeight.Bold)
                                    Text(category.description, style = MaterialTheme.typography.bodySmall)
                                    Text("${data.allProducts.count { it.categoryId == category.categoryId }} sản phẩm", color = Blue)
                                }
                                IconButton(onClick = { editing = category }, enabled = !state.busy) { Icon(Icons.Default.Edit, "Chỉnh sửa") }
                                IconButton(onClick = { deleting = category }, enabled = !state.busy) {
                                    Icon(Icons.Default.Delete, "Xóa danh mục", tint = if (state.busy) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    editing?.let { category ->
        var name by remember(category) { mutableStateOf(category.name) }
        var description by remember(category) { mutableStateOf(category.description) }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(if (category.categoryId.isBlank()) "Thêm danh mục" else "Sửa danh mục") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Tên danh mục") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Mô tả") })
            }
        }, confirmButton = { TextButton(enabled = name.trim().length in 2..60 && description.trim().length <= 300 && !state.busy, onClick = {
            editing = null; vm.saveCategory(category.categoryId.takeIf { it.isNotBlank() }, name, description)
        }) { Text("Lưu") } }, dismissButton = { TextButton(onClick = { editing = null }) { Text("Hủy") } })
    }
    deleting?.let { category ->
        val count = state.data?.allProducts?.count { it.categoryId == category.categoryId } ?: 0
        val last = (state.data?.categories?.size ?: 0) <= 1
        val allowed = count == 0 && !last
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(if (allowed) "Xóa danh mục?" else "Không thể xóa") },
            text = { Text(when {
                count > 0 -> "Danh mục '${category.name}' còn $count sản phẩm. Hãy chuyển sản phẩm sang danh mục khác trước."
                last -> "Hệ thống phải giữ ít nhất một danh mục."
                else -> "Bạn có chắc muốn xóa danh mục '${category.name}'? Thao tác này không thể hoàn tác."
            }) },
            confirmButton = {
                if (allowed) TextButton(enabled = !state.busy, onClick = {
                    deleting = null
                    vm.deleteCategory(category.categoryId)
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
                else TextButton(onClick = { deleting = null }) { Text("Đóng") }
            },
            dismissButton = { if (allowed) TextButton(onClick = { deleting = null }) { Text("Hủy") } }
        )
    }
    action?.let { (product, next) ->
        AlertDialog(onDismissRequest = { action = null }, title = { Text("Xác nhận thao tác") }, text = { Text("Chuyển '${product.name}' sang trạng thái ${statuses[next]}?") }, confirmButton = { TextButton(onClick = { action = null; vm.moderateProduct(product.productId, next) }) { Text("Xác nhận") } }, dismissButton = { TextButton(onClick = { action = null }) { Text("Hủy") } })
    }
    detail?.let { product ->
        AlertDialog(onDismissRequest = { detail = null }, title = { Text(product.name) }, text = {
            LazyColumn(Modifier.heightIn(max = 350.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(product.imageUrls) { image -> AsyncImage(model = remember(image) { ImageUtils.imageModel(image) }, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(170.dp), contentScale = ContentScale.Fit) }
                item { Text("Tình trạng: ${product.condition}"); Text(product.description) }
            }
        }, confirmButton = { TextButton(onClick = { detail = null }) { Text("Đóng") } })
    }
}
