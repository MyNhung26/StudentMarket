package com.example.studentmarket.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studentmarket.model.User
import com.example.studentmarket.viewmodel.AdminViewModel
import com.example.studentmarket.viewmodel.ProductViewModel

private val AdminBlue = Color(0xFF1565C0)
private data class AccountChange(val user: User, val field: String, val value: String, val label: String)

@Composable
fun AdminMainScreen(currentUser: User, productViewModel: ProductViewModel,
                    onLogout: () -> Unit, adminViewModel: AdminViewModel = viewModel(), onReports: () -> Unit = {}) {
    val state by adminViewModel.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var accountRole by rememberSaveable { mutableStateOf("admin") }
    var change by remember { mutableStateOf<AccountChange?>(null) }
    var menu by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    LaunchedEffect(currentUser.uid, tab) { if (tab != 4) adminViewModel.refresh() }
    MaterialTheme(colorScheme = lightColorScheme(primary = AdminBlue, secondary = AdminBlue, background = Color(0xFFF3F6FB), surface = Color.White, onSurface = Color(0xFF172B45))) {
        Scaffold(containerColor = Color(0xFFF3F6FB), topBar = {
            Surface(color = Color.White) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("STUDENTMARKET ADMIN", style = MaterialTheme.typography.labelSmall, color = AdminBlue)
                        Text(listOf("Tổng quan hệ thống", "Quản lý tài khoản", "Quản lý sản phẩm", "Quản lý danh mục", "Theo dõi giao dịch")[tab], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Box {
                        FilledTonalIconButton(onClick = { menu = true }) { Icon(Icons.Default.Person, "Tài khoản quản trị") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Column { Text(currentUser.fullName, fontWeight = FontWeight.Bold); Text("Quản trị viên", style = MaterialTheme.typography.bodySmall) } }, onClick = { menu = false })
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text("Đăng xuất", color = MaterialTheme.colorScheme.error) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = MaterialTheme.colorScheme.error) }, onClick = { menu = false; confirmLogout = true })
                        }
                    }
                }
            }
        }, bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf("Tổng quan", "Tài khoản", "Sản phẩm", "Danh mục", "Giao dịch").forEachIndexed { index, label ->
                    NavigationBarItem(selected = tab == index, onClick = { tab = index },
                        icon = { Icon(when(index) { 0 -> Icons.Default.Dashboard; 1 -> Icons.Default.People; 2 -> Icons.Default.Inventory; 3 -> Icons.Default.Category; else -> Icons.Default.ShoppingBag }, null) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }, colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color(0xFFDCEEFF), selectedIconColor = AdminBlue, selectedTextColor = AdminBlue))
                }
            }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (tab == 4) {
                    AdminTradesScreen(onLogout)
                } else if (tab >= 2) {
                    AdminCatalogScreen(tab, state, adminViewModel, onLogout)
                } else {
                    Column(Modifier.fillMaxSize()) {
                        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (tab == 0) "Thống kê" else "Danh sách người dùng", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            IconButton(onClick = { adminViewModel.refresh() }, enabled = !state.busy) { Icon(Icons.Default.Refresh, "Tải lại") }
                        }
                        val error = state.error
                        val data = state.data
                        if (error != null) {
                            Text("Không thể đọc hoặc cập nhật dữ liệu: $error", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
                            Button(onClick = { adminViewModel.refresh() }, modifier = Modifier.padding(16.dp)) { Text("Thử lại") }
                        } else if (data != null) {
                            if (tab == 0) {
                                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        StatCard("Người dùng", data.users.size, Modifier.weight(1f))
                                        StatCard("Sản phẩm", data.products, Modifier.weight(1f))
                                    } }
                                    item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        StatCard("Chờ duyệt", data.pending, Modifier.weight(1f))
                                        StatCard("Đã bán", data.sold, Modifier.weight(1f))
                                    } }
                                    item { AdminShortcut("Quản lý người dùng", "Phân quyền và trạng thái", Icons.Default.People) { tab = 1 } }
                                    item { AdminShortcut("Quản lý sản phẩm", "Kiểm duyệt và bài đăng", Icons.Default.Inventory) { tab = 2 } }
                                    item { AdminShortcut("Quản lý danh mục", "Thêm, sửa, xóa danh mục", Icons.Default.Category) { tab = 3 } }
                                    item { AdminShortcut("Theo dõi giao dịch", "Theo dõi hoạt động mua bán", Icons.Default.ShoppingBag) { tab = 4 } }
                                    item { AdminShortcut("Quản lý báo cáo", "Kiểm tra và xử lý vi phạm", Icons.Default.Flag, onReports) }
                                }
                            } else {
                                OutlinedTextField(value = search, onValueChange = { search = it }, singleLine = true,
                                    label = { Text("Tìm theo tên hoặc email") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("admin" to "Admin", "customer" to "Customer").forEach { (role, label) ->
                                        val count = data.users.count { it.role == role }
                                        FilterChip(
                                            selected = accountRole == role,
                                            onClick = { accountRole = role },
                                            label = { Text("$label ($count)") },
                                            modifier = Modifier.weight(1f),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Color(0xFFDCEEFF),
                                                selectedLabelColor = AdminBlue
                                            )
                                        )
                                    }
                                }
                                val filtered = data.users.filter {
                                    it.role == accountRole && (it.fullName.contains(search.trim(), true) ||
                                            it.email.contains(search.trim(), true))
                                }
                                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (filtered.isEmpty()) item { Text("Không tìm thấy tài khoản") }
                                    items(filtered, key = { it.uid }) { user ->
                                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(user.fullName.ifBlank { "Chưa có tên" }, fontWeight = FontWeight.Bold)
                                                Text(user.email, style = MaterialTheme.typography.bodyMedium)
                                                Text("${if (user.role == "admin") "Admin · Quản trị viên" else "Customer · Sinh viên"}  •  ${if (user.status == "locked") "Đã khóa" else "Hoạt động"}", color = AdminBlue)
                                                if (user.uid == currentUser.uid) Text("Tài khoản đang đăng nhập", style = MaterialTheme.typography.bodySmall)
                                                else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    FilledTonalButton(enabled = !state.busy, onClick = {
                                                        val role = if (user.role == "admin") "customer" else "admin"
                                                        change = AccountChange(user, "role", role, "Chuyển quyền thành $role")
                                                    }, modifier = Modifier.weight(1f)) { Text(if (user.role == "admin") "Hạ quyền" else "Cấp Admin") }
                                                    OutlinedButton(colors = ButtonDefaults.outlinedButtonColors(contentColor = if (user.status == "locked") Color(0xFF167443) else MaterialTheme.colorScheme.error), enabled = !state.busy, onClick = {
                                                        val status = if (user.status == "locked") "active" else "locked"
                                                        change = AccountChange(user, "status", status, if (status == "active") "Mở khóa" else "Khóa tài khoản")
                                                    }, modifier = Modifier.weight(1f)) { Text(if (user.status == "locked") "Mở khóa" else "Khóa") }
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
        if (confirmLogout) AlertDialog(onDismissRequest = { confirmLogout = false }, title = { Text("Đăng xuất?") }, text = { Text("Bạn có muốn kết thúc phiên quản trị không?") }, confirmButton = { TextButton(onClick = { confirmLogout = false; onLogout() }) { Text("Đăng xuất", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Hủy") } })
        change?.let { request ->
            AlertDialog(onDismissRequest = { change = null }, title = { Text(request.label) },
                text = { Text("Xác nhận thay đổi tài khoản ${request.user.email}?") },
                confirmButton = { TextButton(onClick = {
                    change = null
                    adminViewModel.updateAccount(request.user.uid, request.field, request.value)
                }) { Text("Xác nhận") } },
                dismissButton = { TextButton(onClick = { change = null }) { Text("Hủy") } })
        }
    }

}

@Composable
private fun StatCard(label: String, number: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(when(label) { "Người dùng" -> Icons.Default.People; "Sản phẩm" -> Icons.Default.Inventory; "Chờ duyệt" -> Icons.Default.Schedule; else -> Icons.Default.CheckCircle }, null, tint = AdminBlue)
            Text(number.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = AdminBlue)
            Text(label, color = Color(0xFF24364A))
        }
    }
}

@Composable
private fun AdminShortcut(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = Color(0xFFE3F2FD), shape = RoundedCornerShape(12.dp)) { Icon(icon, null, Modifier.padding(12.dp), tint = AdminBlue) }
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(description, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B)) }
            Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF94A3B8))
        }
    }
}
