
package com.example.studentmarket.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

object ImageUtils {

    // Chuyển ảnh sang Base64 để lưu vào Firestore
    fun uriToBase64(context: Context, uri: Uri): String? {
        return try {
            val originalBitmap = context.contentResolver
                .openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return null

            val maxDimension = 600

            val ratio = minOf(
                maxDimension.toFloat() / originalBitmap.width,
                maxDimension.toFloat() / originalBitmap.height,
                1f
            )

            val width = (originalBitmap.width * ratio)
                .toInt().coerceAtLeast(1)

            val height = (originalBitmap.height * ratio)
                .toInt().coerceAtLeast(1)

            val resizedBitmap = Bitmap.createScaledBitmap(
                originalBitmap, width, height, true
            )

            val outputStream = ByteArrayOutputStream()

            resizedBitmap.compress(
                Bitmap.CompressFormat.JPEG,
                70,
                outputStream
            )

            val byteArray = outputStream.toByteArray()

            val base64String = Base64.encodeToString(
                byteArray,
                Base64.NO_WRAP
            )

            "data:image/jpeg;base64,$base64String"

        } catch (e: Exception) {
            null
        }
    }

    // Giải mã ảnh Base64 để hiển thị trên giao diện
    fun imageModel(value: String?): Any? {
        if (value.isNullOrBlank()) return null

        if (!value.startsWith("data:image/")) {
            return value
        }

        return try {
            val bytes = Base64.decode(
                value.substringAfter(";base64,"),
                Base64.DEFAULT
            )

            BitmapFactory.decodeByteArray(
                bytes, 0, bytes.size
            )

        } catch (e: Exception) {
            null
        }
    }
}
