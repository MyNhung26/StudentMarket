package com.example.studentmarket.ui.screens.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.studentmarket.model.NotificationItem
import com.example.studentmarket.repository.ActivityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ActivityNoticeScreen(onBack: () -> Unit) {
    val repo = remember { ActivityRepository() }
    val scope = rememberCoroutineScope()
    var notices by remember { mutableStateOf<List<NotificationItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var onlyUnread by remember { mutableStateOf(false) }
    var marking by remember { mutableStateOf(false) }
    LaunchedEffect(reload) {
        loading = true; error = null
        try { notices = repo.notices() }
        catch(e: CancellationException) { throw e }
        catch(e: Exception) { error = e.localizedMessage ?: "Không thể tải thông báo" }
        finally { loading = false }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F6FB))) {
        Surface(color = Color.White) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("←") }
                Text("Thông báo", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { reload++ }, enabled = !loading && !marking) { Icon(Icons.Default.Refresh, "Tải lại") }
            }
        }
        if (loading || marking) LinearProgressIndicator(Modifier.fillMaxWidth())
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!onlyUnread, { onlyUnread = false }, label = { Text("Tất cả") })
            FilterChip(onlyUnread, { onlyUnread = true }, label = { Text("Chưa đọc (${notices.count { !it.isRead }})") })
        }
        error?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
        val visible = notices.filter { !onlyUnread || !it.isRead }
        if (!loading && visible.isEmpty() && error == null) Text("Chưa có thông báo", Modifier.padding(16.dp))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.notificationId }) { n ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (n.isRead) Color.White else Color(0xFFE3F2FD))) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.Notifications, null, tint = Color(0xFF1565C0))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(n.title, style = MaterialTheme.typography.titleMedium)
                            Text(n.content)
                            n.createdAt?.let { Text(java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.forLanguageTag("vi-VN")).format(it.toDate()), style = MaterialTheme.typography.bodySmall) }
                            if (!n.isRead) TextButton(enabled = !marking && !loading, onClick = {
                                marking = true; error = null
                                scope.launch {
                                    try { repo.markRead(n.notificationId); notices = notices.map { if (it.notificationId == n.notificationId) it.copy(isRead = true) else it } }
                                    catch(e: CancellationException) { throw e }
                                    catch(e: Exception) { error = e.localizedMessage ?: "Không thể đánh dấu đã đọc" }
                                    finally { marking = false }
                                }
                            }) { Text("Đánh dấu đã đọc") }
                        }
                    }
                }
            }
        }
    }
}
