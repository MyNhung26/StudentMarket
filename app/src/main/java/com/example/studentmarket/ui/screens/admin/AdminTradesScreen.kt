package com.example.studentmarket.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.studentmarket.model.Transaction
import com.example.studentmarket.repository.ActivityRepository
import kotlinx.coroutines.CancellationException

@Composable
fun AdminTradesScreen(onLogout: () -> Unit) {
    var items by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }
    val repo = remember { ActivityRepository() }
    val labels = linkedMapOf("all" to "Tất cả", "requested" to "Chờ phản hồi", "accepted" to "Đặt trước", "completed" to "Hoàn thành", "rejected" to "Từ chối", "cancelled" to "Đã hủy")
    LaunchedEffect(reload) {
        loading = true; error = null
        try { items = repo.adminTrades() }
        catch(e: CancellationException) { throw e }
        catch(e: Exception) { error = e.localizedMessage ?: "Không thể tải giao dịch" }
        finally { loading = false }
    }
    Column(Modifier.fillMaxSize()) {
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("${items.size} giao dịch", Modifier.weight(1f))
            TextButton(onClick = { reload++ }, enabled = !loading) { Text("Tải lại") }
        }
        OutlinedTextField(query, { query = it }, label = { Text("Tìm tên sản phẩm hoặc mã giao dịch") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
        var expanded by remember { mutableStateOf(false) }
        Box(Modifier.padding(12.dp)) {
            OutlinedButton(onClick = { expanded = true }) { Text(labels[filter] ?: "Tất cả") }
            DropdownMenu(expanded, { expanded = false }) {
                labels.forEach { (key, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { filter = key; expanded = false }) }
            }
        }
        val visible = items.filter { (filter == "all" || it.status == filter) && (it.productName.contains(query.trim(), true) || it.transactionId.contains(query.trim(), true)) }
        if (error != null) Text(error.orEmpty(), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
        else if (!loading && visible.isEmpty()) Text("Không có giao dịch phù hợp", Modifier.padding(16.dp))
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.transactionId }) { t ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t.productName.ifBlank { t.productId }, style = MaterialTheme.typography.titleMedium)
                        Text("${java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("vi-VN")).format(t.agreedPrice)} đ", color = Color(0xFF1565C0))
                        Text(labels[t.status] ?: t.status)
                        Text("Mã: ${t.transactionId}", style = MaterialTheme.typography.bodySmall)
                        Text("Người mua: ${t.buyerId}", style = MaterialTheme.typography.bodySmall)
                        Text("Người bán: ${t.sellerId}", style = MaterialTheme.typography.bodySmall)
                        if(t.meetingPlace.isNotBlank()) Text("Điểm gặp: ${t.meetingPlace}")
                        if(t.status in listOf("accepted", "completed")) Text("Xác nhận: người mua ${if(t.buyerConfirmed) "✓" else "—"}, người bán ${if(t.sellerConfirmed) "✓" else "—"}")
                    }
                }
            }
        }
    }
}
