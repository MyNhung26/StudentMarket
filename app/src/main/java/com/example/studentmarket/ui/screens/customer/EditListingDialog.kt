package com.example.studentmarket.ui.screens.customer

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.studentmarket.model.Category
import com.example.studentmarket.model.Product

@Composable
fun EditListingDialog(product: Product, categories: List<Category>, busy: Boolean, message: String?,
                      dismiss: () -> Unit, save: (String, String, String, String, String, List<Uri>, Context) -> Unit) {
    val context = LocalContext.current
    var name by remember(product.productId) { mutableStateOf(product.name) }
    var price by remember(product.productId) { mutableStateOf(product.price.toLong().toString()) }
    var desc by remember(product.productId) { mutableStateOf(product.description) }
    var cat by remember(product.productId) { mutableStateOf(product.categoryId) }
    var condition by remember(product.productId) { mutableStateOf(product.condition) }
    var menu by remember { mutableStateOf(false) }
    var condMenu by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(3)) { if (it.isNotEmpty()) photos = it.take(3) }
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text("Chỉnh sửa bài đăng") }, text = {
        Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sau khi lưu, bài đăng sẽ chờ Admin duyệt lại.")
            OutlinedTextField(name, { name = it }, label = { Text("Tên sản phẩm") }, singleLine = true, enabled = !busy)
            OutlinedTextField(price, { price = it }, label = { Text("Giá (VNĐ)") }, singleLine = true, enabled = !busy)
            Box { OutlinedButton(onClick = { menu = true }, enabled = !busy) { Text(categories.find { it.categoryId == cat }?.name ?: "Chọn danh mục") }
                DropdownMenu(menu, { menu = false }) { categories.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { cat = c.categoryId; menu = false }) } } }
            Box { OutlinedButton(onClick = { condMenu = true }, enabled = !busy) { Text(condition) }
                DropdownMenu(condMenu, { condMenu = false }) { listOf("Như mới", "Khá", "Cũ").forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { condition = c; condMenu = false }) } } }
            OutlinedTextField(desc, { desc = it }, label = { Text("Mô tả") }, enabled = !busy)
            OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !busy) { Text(if (photos.isEmpty()) "Thay ảnh (giữ ảnh cũ nếu không chọn)" else "Đã chọn ${photos.size} ảnh mới") }
            if (photos.isNotEmpty()) TextButton(onClick = { photos = emptyList() }, enabled = !busy) { Text("Giữ ảnh cũ") }
            if (!message.isNullOrBlank()) Text(message, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { Button(onClick = { save(name, price, cat, condition, desc, photos, context) }, enabled = !busy) { Text(if (busy) "Đang lưu…" else "Lưu") } }, dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Hủy") } })
}
