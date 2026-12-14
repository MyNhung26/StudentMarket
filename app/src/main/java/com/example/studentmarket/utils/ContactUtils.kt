package com.example.studentmarket.utils


import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object ContactUtils {
    private fun normalizePhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return if (digits.startsWith("84") && digits.length >= 11) {
            "0" + digits.drop(2)
        } else {
            digits
        }
    }

    fun dialPhone(context: Context, rawPhone: String) {
        val phone = normalizePhone(rawPhone)
        if (phone.length < 9) {
            Toast.makeText(context, "Người bán chưa cập nhật số điện thoại hợp lệ", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Không thể mở ứng dụng gọi điện", Toast.LENGTH_SHORT).show()
        }
    }

    fun openZaloOrSms(context: Context, rawPhone: String, productName: String = "") {
        val phone = normalizePhone(rawPhone)
        if (phone.length < 9) {
            Toast.makeText(context, "Người bán chưa cập nhật số điện thoại hợp lệ", Toast.LENGTH_SHORT).show()
            return
        }

        val defaultMsg = if (productName.isNotBlank()) {
            "Chào bạn, mình quan tâm sản phẩm \"$productName\" trên StudentMarket. Đồ còn không bạn?"
        } else {
            "Chào bạn, mình liên hệ từ ứng dụng StudentMarket."
        }

        try {
            // Ưu tiên mở trực tiếp Zalo theo số điện thoại
            val zaloIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://zalo.me/$phone"))
            context.startActivity(zaloIntent)
        } catch (_: Exception) {
            // Dự phòng mở ứng dụng nhắn tin SMS kèm sẵn nội dung
            try {
                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
                    putExtra("sms_body", defaultMsg)
                }
                context.startActivity(smsIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "Không tìm thấy ứng dụng nhắn tin", Toast.LENGTH_SHORT).show()
            }
        }
    }
}