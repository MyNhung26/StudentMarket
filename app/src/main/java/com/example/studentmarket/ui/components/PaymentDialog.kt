package com.example.studentmarket.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.studentmarket.model.Product

@Composable
fun PaymentSelectionDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirmOrder: (paymentMethod: String, meetLocation: String, offeredPrice: Double) -> Unit
) {
    var selectedMethod by remember { mutableStateOf("cash") } // "cash", "qr", "card"
    var meetLocation by remember { mutableStateOf("Cổng chính / Thư viện trường") }

    // Trạng thái trả giá / đề xuất mức giá
    var priceInput by remember {
        mutableStateOf(if (product.price > 0) product.price.toLong().toString() else "")
    }
    var priceError by remember { mutableStateOf<String?>(null) }
    val parsedPrice = priceInput.toDoubleOrNull() ?: 0.0

    // Trạng thái nhập liệu cho Quẹt thẻ
    var cardNumber by remember { mutableStateOf("") }
    var cardHolder by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }
    var cardError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Tiêu đề
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phương thức thanh toán",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Tóm tắt số tiền
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Giá niêm yết:",
                                fontSize = 12.sp,
                                color = Color(0xFF475569)
                            )
                            Text(
                                text = formatVnd(product.price),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF475569)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tổng thanh toán:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = formatVnd(if (parsedPrice > 0) parsedPrice else product.price),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Khu vực Trả giá / Đề xuất mức giá
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { input ->
                            priceInput = input.filter { it.isDigit() }
                            priceError = null
                        },
                        label = { Text("Giá bạn đề xuất (VNĐ)") },
                        leadingIcon = { Icon(Icons.Default.LocalOffer, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (product.price >= 10000) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val suggestions = listOf(
                                "Giá gốc" to product.price.toLong(),
                                "-5%" to ((product.price * 0.95) / 1000).toLong() * 1000,
                                "-10%" to ((product.price * 0.90) / 1000).toLong() * 1000
                            )
                            suggestions.forEach { (label, valPrice) ->
                                FilterChip(
                                    selected = priceInput.toLongOrNull() == valPrice,
                                    onClick = {
                                        priceInput = valPrice.toString()
                                        priceError = null
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (priceError != null) {
                        Text(
                            text = priceError!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // 3 Lựa chọn thanh toán
                PaymentOptionItem(
                    icon = Icons.Default.Payments,
                    title = "Tiền mặt khi gặp mặt",
                    subtitle = "Kiểm tra hàng trực tiếp tại trường / KTX rồi trả tiền",
                    selected = selectedMethod == "cash",
                    onClick = { selectedMethod = "cash"; cardError = null }
                )

                PaymentOptionItem(
                    icon = Icons.Default.QrCodeScanner,
                    title = "Quét mã QR chuyển khoản",
                    subtitle = "Hỗ trợ VietQR, MoMo, ZaloPay và mọi app Ngân hàng",
                    selected = selectedMethod == "qr",
                    onClick = { selectedMethod = "qr"; cardError = null }
                )

                PaymentOptionItem(
                    icon = Icons.Default.CreditCard,
                    title = "Quẹt thẻ / Thẻ ngân hàng",
                    subtitle = "Thẻ ATM nội địa (Napas), Visa, MasterCard",
                    selected = selectedMethod == "card",
                    onClick = { selectedMethod = "card"; cardError = null }
                )

                // Khu vực hiển thị chi tiết tương ứng từng phương thức
                when (selectedMethod) {
                    "cash" -> {
                        OutlinedTextField(
                            value = meetLocation,
                            onValueChange = { meetLocation = it },
                            label = { Text("Địa điểm hẹn gặp giao dịch") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    "qr" -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Quét mã QR để thanh toán",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Box(
                                    modifier = Modifier
                                        .size(164.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White)
                                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SimulatedQrCodeCanvas(seed = product.productId.ifBlank { "STUDENTMARKET" })
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Nội dung CK: SM_${product.productId.takeLast(6).uppercase()}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "Mở app Ngân hàng hoặc Ví điện tử quét mã trên, sau đó bấm xác nhận bên dưới.",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    "card" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.secondary
                                            )
                                        )
                                    )
                                    .padding(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("STUDENT PAY CARD", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Icon(Icons.Default.Contactless, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    val formattedPreview = cardNumber.padEnd(16, '•')
                                        .chunked(4).joinToString(" ")
                                    Text(
                                        text = formattedPreview,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.5.sp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = cardHolder.ifBlank { "TEN CHU THE" }.uppercase(),
                                            color = Color.White.copy(alpha = 0.9f),
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = cardExpiry.ifBlank { "MM/YY" },
                                            color = Color.White.copy(alpha = 0.9f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = cardNumber,
                                onValueChange = {
                                    if (it.length <= 16 && it.all { c -> c.isDigit() }) {
                                        cardNumber = it
                                        cardError = null
                                    }
                                },
                                label = { Text("Số thẻ (16 chữ số) *") },
                                placeholder = { Text("9704 1234 5678 9012") },
                                leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = cardHolder,
                                onValueChange = { cardHolder = it; cardError = null },
                                label = { Text("Tên chủ thẻ (không dấu) *") },
                                placeholder = { Text("NGUYEN VAN A") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = cardExpiry,
                                    onValueChange = {
                                        if (it.length <= 5) {
                                            cardExpiry = it
                                            cardError = null
                                        }
                                    },
                                    label = { Text("Hết hạn *") },
                                    placeholder = { Text("08/28") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = cardCvv,
                                    onValueChange = {
                                        if (it.length <= 3 && it.all { c -> c.isDigit() }) {
                                            cardCvv = it
                                            cardError = null
                                        }
                                    },
                                    label = { Text("CVV *") },
                                    placeholder = { Text("123") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (cardError != null) {
                                Text(
                                    text = cardError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Nút Xác nhận thanh toán / Gửi yêu cầu
                Button(
                    onClick = {
                        if (parsedPrice <= 0.0) {
                            priceError = "Vui lòng nhập mức giá đề xuất hợp lệ"
                            return@Button
                        }
                        if (selectedMethod == "card") {
                            if (cardNumber.length < 12 || cardHolder.isBlank() || cardExpiry.isBlank() || cardCvv.length < 3) {
                                cardError = "Vui lòng nhập đầy đủ thông tin thẻ hợp lệ"
                                return@Button
                            }
                        }
                        onConfirmOrder(selectedMethod, meetLocation.trim(), parsedPrice)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = when (selectedMethod) {
                            "qr" -> Icons.Default.QrCode2
                            "card" -> Icons.Default.Verified
                            else -> Icons.AutoMirrored.Filled.Send
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (selectedMethod) {
                            "qr" -> "Xác nhận đã quét mã QR"
                            "card" -> "Thanh toán qua thẻ ngay"
                            else -> "Gửi yêu cầu mua tiền mặt"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentOptionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color(0xFFF8FAFC),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFE2E8F0)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(9.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 14.sp
                )
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}

@Composable
private fun SimulatedQrCodeCanvas(seed: String) {
    val hash = seed.hashCode()
    Canvas(modifier = Modifier.fillMaxSize()) {
        val gridSize = 15
        val cell = size.width / gridSize
        val dark = Color(0xFF0F172A)

        // Vẽ các ô dữ liệu QR giả lập theo mã sản phẩm
        for (row in 0 until gridSize) {
            for (col in 0 until gridSize) {
                val isFinderZone = (row < 4 && col < 4) ||
                        (row < 4 && col >= gridSize - 4) ||
                        (row >= gridSize - 4 && col < 4)
                if (!isFinderZone) {
                    val bit = ((row * 31 + col * 17 + hash) and 1) == 0
                    if (bit) {
                        drawRect(
                            color = dark,
                            topLeft = Offset(col * cell, row * cell),
                            size = Size(cell * 0.9f, cell * 0.9f)
                        )
                    }
                }
            }
        }

        // Vẽ 3 ô vuông định vị đặc trưng của mã QR ở 3 góc
        val finderCorners = listOf(
            Offset(0f, 0f),
            Offset((gridSize - 3) * cell, 0f),
            Offset(0f, (gridSize - 3) * cell)
        )
        finderCorners.forEach { topLeft ->
            drawRect(color = dark, topLeft = topLeft, size = Size(cell * 3, cell * 3))
            drawRect(
                color = Color.White,
                topLeft = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.5f),
                size = Size(cell * 2, cell * 2)
            )
            drawRect(
                color = dark,
                topLeft = Offset(topLeft.x + cell, topLeft.y + cell),
                size = Size(cell, cell)
            )
        }
    }
}