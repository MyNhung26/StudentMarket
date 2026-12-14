package com.example.studentmarket.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studentmarket.model.ViolationReport
import com.example.studentmarket.repository.ReportRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private fun reportStatus(status: String) = when (status) { "pending" -> "Chờ xử lý"; "resolved" -> "Đã xử lý"; "dismissed" -> "Bác bỏ"; else -> status }
private fun reportAction(action: String) = when (action) { "warn" -> "Cảnh cáo"; "hide" -> "Ẩn sản phẩm"; "dismiss" -> "Bác bỏ"; else -> "—" }

@Composable
fun ReportsScreen(admin: Boolean, onBack: () -> Unit) {
    val repo = remember { ReportRepository() }
    val scope = rememberCoroutineScope()
    var reports by remember { mutableStateOf<List<ViolationReport>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<ViolationReport?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(admin, refresh) {
        loading = true; error = ""
        try { reports = repo.load(admin) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { reports = emptyList(); error = e.localizedMessage ?: "Không thể tải báo cáo" }
        finally { loading = false }
    }
    val visible = reports.filter { (filter == "all" || it.status == filter) && (search.isBlank() || listOf(it.targetName, it.reason, it.reportId).any { s -> s.contains(search, ignoreCase = true) }) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("← Quay lại") }
            TextButton(onClick = { refresh++ }, enabled = !loading) { Text("Tải lại") }
        }
        Text(if (admin) "Quản lý báo cáo" else "Báo cáo của tôi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (admin) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tổng" to reports.size, "Chờ" to reports.count { it.status == "pending" }, "Đã xử lý" to reports.count { it.status != "pending" }).forEach { (label, number) ->
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))) {
                    Column(Modifier.padding(10.dp)) { Text(number.toString(), style = MaterialTheme.typography.titleLarge); Text(label, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Tìm đối tượng, lý do hoặc mã") })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("all" to "Tất cả", "pending" to "Chờ", "resolved" to "Xử lý", "dismissed" to "Bác bỏ").forEach { (key, label) ->
                FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label, style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.weight(1f))
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        if (!loading && error.isBlank() && visible.isEmpty()) Text("Không có báo cáo phù hợp")
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.reportId }) { r ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(r.targetName.ifBlank { "Đối tượng báo cáo" }, fontWeight = FontWeight.Bold)
                        Text("${if (r.type == "product") "Sản phẩm" else "Người bán"} • ${reportStatus(r.status)}", color = Color(0xFF1565C0))
                        Text(r.reason)
                        r.createdAt?.let { Text(SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(it.toDate()), style = MaterialTheme.typography.bodySmall) }
                        OutlinedButton(onClick = { selected = r }, modifier = Modifier.fillMaxWidth()) { Text("Xem chi tiết") }
                    }
                }
            }
        }
    }
    selected?.let { r ->
        ReportDetail(r, admin, onDismiss = { selected = null }, onResolve = { action, note, onError ->
            scope.launch {
                try { repo.resolve(r.reportId, action, note); selected = null; refresh++ }
                catch (e: CancellationException) { throw e }
                catch (e: Exception) { onError(e.localizedMessage ?: "Không thể xử lý báo cáo") }
            }
        })
    }
}

@Composable
private fun ReportDetail(r: ViolationReport, admin: Boolean, onDismiss: () -> Unit,
                         onResolve: (String, String, (String) -> Unit) -> Unit) {
    var action by remember(r.reportId) { mutableStateOf("") }
    var note by remember(r.reportId) { mutableStateOf("") }
    var busy by remember(r.reportId) { mutableStateOf(false) }
    var error by remember(r.reportId) { mutableStateOf("") }
    val canResolve = admin && r.status == "pending"
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text("Chi tiết báo cáo") }, text = {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(r.targetName, fontWeight = FontWeight.Bold)
            Text("Trạng thái: ${reportStatus(r.status)}")
            Text("Lý do: ${r.reason}")
            Text(r.description)
            if (admin) { Text("Người gửi: ${r.reporterId}"); Text("Người bị báo cáo: ${r.reportedUserId}"); if (r.productId.isNotBlank()) Text("Mã sản phẩm: ${r.productId}") }
            if (!canResolve && r.status != "pending") { Text("Kết quả: ${reportAction(r.actionTaken)}"); Text(r.adminNote) }
            if (canResolve) {
                HorizontalDivider()
                val actions = listOf("dismiss", "warn") + if (r.type == "product") listOf("hide") else emptyList()
                actions.forEach { a -> Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(selected = action == a, onClick = { action = a }, enabled = !busy); Text(reportAction(a))
                } }
                OutlinedTextField(note, { if (it.length <= 1000) note = it }, enabled = !busy, label = { Text("Kết luận gửi người báo cáo") }, minLines = 2)
                Text("Kiểm tra nội dung trước khi xác nhận. Không ghi thông tin riêng tư.", style = MaterialTheme.typography.bodySmall)
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        if (canResolve) Button(enabled = !busy && action.isNotBlank() && note.trim().length >= 10, onClick = {
            busy = true; error = ""; onResolve(action, note) { error = it; busy = false }
        }) { Text(if (busy) "Đang xử lý..." else "Xác nhận kết quả") }
        else TextButton(onClick = onDismiss) { Text("Đóng") }
    }, dismissButton = { if (canResolve) TextButton(enabled = !busy, onClick = onDismiss) { Text("Hủy") } })
}
