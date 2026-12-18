package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object ImageUtils {
    fun encodeUriToCompressedBase64(context: Context, uri: Uri): String? {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            val original = stream.use { BitmapFactory.decodeStream(it) } ?: return null
            val maxDim = 560f
            val scale = minOf(maxDim / original.width, maxDim / original.height, 1f)
            val targetW = (original.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (original.height * scale).roundToInt().coerceAtLeast(1)
            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else {
                original
            }
            val out = ByteArrayOutputStream()
            var quality = 82
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 240_000 && quality > 45) {
                out.reset()
                quality -= 10
                resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}

object FormatUtils {
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }
    private val inrDecimalFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
    }

    fun formatRupees(amount: Double): String {
        return if (amount % 1.0 == 0.0) inrFormat.format(amount) else inrDecimalFormat.format(amount)
    }

    fun formatDate(date: Date?): String {
        if (date == null) return "Aaj"
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(date)
    }

    fun formatShortDate(date: Date?): String {
        val target = date ?: Date()
        return SimpleDateFormat("dd/MM/yyyy", Locale.US).format(target)
    }

    fun numberToIndianWords(amount: Double): String {
        val rupees = amount.roundToInt().coerceAtLeast(0)
        if (rupees == 0) return "Rupees Zero Only"
        return "Rupees ${convertIntToWords(rupees)} Only"
    }

    private val units = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
        "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
    )
    private val tens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    private fun convertIntToWords(n: Int): String {
        if (n < 20) return units[n]
        if (n < 100) return tens[n / 10] + if (n % 10 != 0) " " + units[n % 10] else ""
        if (n < 1000) return units[n / 100] + " Hundred" + if (n % 100 != 0) " " + convertIntToWords(n % 100) else ""
        if (n < 100000) return convertIntToWords(n / 1000) + " Thousand" + if (n % 1000 != 0) " " + convertIntToWords(n % 1000) else ""
        if (n < 10000000) return convertIntToWords(n / 100000) + " Lakh" + if (n % 100000 != 0) " " + convertIntToWords(n % 100000) else ""
        return convertIntToWords(n / 10000000) + " Crore" + if (n % 10000000 != 0) " " + convertIntToWords(n % 10000000) else ""
    }
}
