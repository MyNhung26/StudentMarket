package com.example.studentmarket.ui.screens.customer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.studentmarket.repository.ReportRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ReportDialog(type: String, targetId: String, targetName: String, onDismiss: () -> Unit, onSent: () -> Unit) {
    val repo = remember { ReportRepository() }
    val scope = rememberCoroutineScope()
    val reasons = remember(type) { ReportRepository.reasons(type) }
    var reason by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text("Báo cáo vi phạm") },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(targetName, style = MaterialTheme.typography.titleMedium)
                reasons.forEach { item -> Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = reason == item, onClick = { reason = item }, enabled = !busy)
                    Text(item)
                } }
                OutlinedTextField(value = description, onValueChange = { if (it.length <= 1000) description = it },
                    enabled = !busy, modifier = Modifier.fillMaxWidth(), label = { Text("Mô tả chi tiết") }, minLines = 3,
                    supportingText = { Text("${description.length}/1000 ký tự, tối thiểu 10") })
                Text("Không ghi mật khẩu hoặc thông tin cá nhân không cần thiết.", style = MaterialTheme.typography.bodySmall)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        }, confirmButton = {
            Button(enabled = !busy && reason.isNotBlank() && description.trim().length >= 10, onClick = {
                busy = true; error = ""
                scope.launch {
                    try { repo.submit(type, targetId, reason, description); onSent() }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = e.localizedMessage ?: "Không thể gửi báo cáo" }
                    finally { busy = false }
                }
            }) { Text(if (busy) "Đang gửi..." else "Gửi báo cáo") }
        }, dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Hủy") } })
}
