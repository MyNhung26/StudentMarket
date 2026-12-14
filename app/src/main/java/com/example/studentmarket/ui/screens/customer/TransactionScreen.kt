package com.example.studentmarket.ui.screens.customer

import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentmarket.model.Transaction
import com.example.studentmarket.repository.ReviewRepository
import com.example.studentmarket.ui.components.ReviewDialog
import com.example.studentmarket.ui.components.formatVnd
import com.example.studentmarket.viewmodel.TransactionViewModel
import kotlinx.coroutines.launch

@Composable
fun TransactionScreen(uid: String, vm: TransactionViewModel, onChanged: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.state.collectAsState()

    var buying by remember(uid) { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Transaction?>(null) }
    var operation by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }

    val reviewRepo = remember { ReviewRepository() }
    var reviewingTx by remember { mutableStateOf<Transaction?>(null) }
    var reviewedTxIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(uid) { if (uid.isNotBlank()) vm.refresh() }
    val rows = state.items.filter { if (buying) it.buyerId == uid else it.sellerId == uid }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F8FC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = Color(0xFF1565C0), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Giao dịch",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Gặp trực tiếp · Thanh toán linh hoạt",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Icon(
                    Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = buying,
                onClick = { buying = true },
                label = { Text("Đơn mua (${state.items.count { it.buyerId == uid }})") },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFE3F2FD),
                    selectedLabelColor = Color(0xFF1565C0)
                )
            )
            FilterChip(
                selected = !buying,
                onClick = { buying = false },
                label = { Text("Đơn bán (${state.items.count { it.sellerId == uid }})") },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFE3F2FD),
                    selectedLabelColor = Color(0xFF1565C0)
                )
            )
            IconButton(onClick = { vm.refresh() }, enabled = !state.busy) {
                Icon(Icons.Default.Refresh, contentDescription = "Tải lại")
            }
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (rows.isEmpty() && !state.busy && state.error == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(color = Color(0xFFE3F2FD), shape = RoundedCornerShape(40.dp)) {
                        Icon(
                            Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = Color(0xFF1565C0),
                            modifier = Modifier.padding(20.dp).size(36.dp)
                        )
                    }
                    Text(if (buying) "Chưa có đơn mua" else "Chưa có đơn bán", fontWeight = FontWeight.Bold)
                    Text(
                        if (buying) "Khám phá sản phẩm ở trang Chợ và gửi yêu cầu mua."
                        else "Yêu cầu mua từ sinh viên khác sẽ xuất hiện tại đây.",
                        textAlign = TextAlign.Center,
                        color = Color(0xFF607D8B)
                    )
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(rows, key = { it.transactionId }) { trade ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(trade.productName.ifBlank { "Sản phẩm ${trade.productId}" }, fontWeight = FontWeight.Bold)

                            // Hiển thị giá thỏa thuận kèm nhãn Giá đề xuất
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = formatVnd(trade.agreedPrice),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = Color(0xFFFFF8E1),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Giá đề xuất",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFB45309),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            val statusColor = when (trade.status) {
                                "completed" -> Color(0xFF167443)
                                "cancelled", "rejected" -> Color(0xFFB3261E)
                                "requested", "accepted" -> Color(0xFF9A5900)
                                else -> Color(0xFF1565C0)
                            }
                            Surface(color = statusColor.copy(alpha = 0.10f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    tradeLabel(trade.status),
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            if (trade.meetingPlace.isNotBlank()) Text("Điểm gặp: ${trade.meetingPlace}")
                            if (trade.status == "accepted" || trade.status == "completed") {
                                Text("Người mua: ${if (trade.buyerConfirmed) "Đã xác nhận" else "Chưa xác nhận"}")
                                Text("Người bán: ${if (trade.sellerConfirmed) "Đã xác nhận" else "Chưa xác nhận"}")
                            }

                            fun choose(action: String) {
                                selected = trade
                                operation = action
                                place = ""
                            }

                            if (trade.status == "requested") {
                                if (buying) {
                                    OutlinedButton(onClick = { choose("cancel") }, enabled = !state.busy) {
                                        Text("Hủy yêu cầu")
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { choose("accept") }, enabled = !state.busy) {
                                            Text("Chấp nhận")
                                        }
                                        OutlinedButton(onClick = { choose("reject") }, enabled = !state.busy) {
                                            Text("Từ chối")
                                        }
                                    }
                                }
                            }

                            if (trade.status == "accepted") {
                                val confirmed = if (buying) trade.buyerConfirmed else trade.sellerConfirmed
                                if (!confirmed) {
                                    Button(
                                        onClick = { choose("confirm") },
                                        enabled = !state.busy,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Xác nhận đã giao nhận và thanh toán")
                                    }
                                }
                                if (!trade.buyerConfirmed && !trade.sellerConfirmed) {
                                    OutlinedButton(onClick = { choose("cancel") }, enabled = !state.busy) {
                                        Text("Hủy giao dịch")
                                    }
                                }
                                if (confirmed) Text("Đang chờ bên còn lại xác nhận")
                            }

                            // Nút Đánh giá sản phẩm & người bán sau khi đơn mua hoàn thành
                            if (buying && trade.status == "completed") {
                                var alreadyReviewed by remember(trade.transactionId, reviewedTxIds) {
                                    mutableStateOf(reviewedTxIds.contains(trade.transactionId))
                                }

                                LaunchedEffect(trade.transactionId) {
                                    if (!alreadyReviewed) {
                                        val exists = try {
                                            reviewRepo.hasReviewed(trade.transactionId)
                                        } catch (_: Exception) {
                                            false
                                        }
                                        if (exists) {
                                            alreadyReviewed = true
                                            reviewedTxIds = reviewedTxIds + trade.transactionId
                                        }
                                    }
                                }

                                if (alreadyReviewed) {
                                    Surface(
                                        color = Color(0xFFE8F5E9),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF2E7D32),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Đã đánh giá sản phẩm",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { reviewingTx = trade },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFFB300),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Đánh giá sản phẩm & người bán",
                                            fontWeight = FontWeight.Bold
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

    // Hộp thoại xác nhận thao tác giao dịch
    selected?.let { trade ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = {
                Text(
                    when (operation) {
                        "accept" -> "Chấp nhận yêu cầu"
                        "reject" -> "Từ chối yêu cầu"
                        "confirm" -> "Xác nhận hoàn tất"
                        else -> "Xác nhận hủy"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        when (operation) {
                            "accept" -> "Nhập điểm gặp để người mua biết nơi nhận hàng."
                            "confirm" -> "Chỉ xác nhận khi đã trực tiếp giao nhận hàng và thanh toán. Không thể hủy sau khi một bên xác nhận."
                            else -> "Bạn có chắc chắn muốn thực hiện thao tác này?"
                        }
                    )
                    if (operation == "accept") {
                        OutlinedTextField(
                            value = place,
                            onValueChange = { if (it.length <= 200) place = it },
                            label = { Text("Điểm gặp") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !state.busy && (operation != "accept" || place.trim().length >= 5),
                    onClick = {
                        vm.change(trade.transactionId, operation, place, onChanged)
                        selected = null
                    }
                ) { Text("Xác nhận") }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) { Text("Quay lại") }
            }
        )
    }

    // Hộp thoại chấm sao & nhận xét sản phẩm
    reviewingTx?.let { trade ->
        ReviewDialog(
            productName = trade.productName.ifBlank { "Sản phẩm ${trade.productId}" },
            onDismiss = { reviewingTx = null },
            onSubmit = { rating, comment ->
                val target = trade
                reviewingTx = null
                scope.launch {
                    try {
                        reviewRepo.submitReview(
                            transactionId = target.transactionId,
                            productId = target.productId,
                            productName = target.productName,
                            sellerId = target.sellerId,
                            rating = rating,
                            comment = comment
                        )
                        reviewedTxIds = reviewedTxIds + target.transactionId
                        onChanged()
                        Toast.makeText(context, "Cảm ơn bạn đã gửi đánh giá!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            e.message ?: "Không thể gửi đánh giá",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
}

private fun tradeLabel(status: String): String = when (status) {
    "requested" -> "Chờ người bán phản hồi"
    "accepted" -> "Đã đặt trước · Chờ giao nhận"
    "completed" -> "Hoàn thành"
    "rejected" -> "Đã từ chối"
    "cancelled" -> "Đã hủy"
    else -> status
}