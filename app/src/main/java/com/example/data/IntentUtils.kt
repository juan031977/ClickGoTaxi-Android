package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object IntentUtils {

    /** Panama normalizes +50760001234 -> 60001234 */
    fun normalizePanamaPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 8) digits.takeLast(8) else digits
    }

    fun toWhatsApp507(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.isEmpty() -> ""
            digits.startsWith("507") && digits.length >= 11 -> digits
            digits.length == 8 -> "507$digits"
            digits.length >= 8 -> "507${digits.takeLast(8)}"
            else -> digits
        }
    }

    fun maskCedula(ced: String?): String {
        if (ced.isNullOrBlank()) return "Sin verificar"
        val parts = ced.split("-")
        return if (parts.size == 3) {
            "${parts[0]}-***-${parts[2]}"
        } else if (ced.length > 5) {
            "${ced.take(2)}***${ced.takeLast(3)}"
        } else {
            ced
        }
    }

    fun formatMoney(amount: Double): String = String.format(Locale.US, "B/. %.2f", amount)

    fun todayPanama(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("America/Panama")
        return sdf.format(Date())
    }

    fun dayLabel(dateStr: String): String {
        return try {
            val parts = dateStr.split("-")
            val cal = Calendar.getInstance()
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            val days = listOf("Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")
            val dayName = days[cal.get(Calendar.DAY_OF_WEEK) - 1]
            "$dayName (${dateStr.drop(5)})"
        } catch (_: Exception) {
            dateStr
        }
    }

    fun readableNow(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale("es", "PA"))
        sdf.timeZone = TimeZone.getTimeZone("America/Panama")
        return sdf.format(Date())
    }

    fun openWhatsApp(context: Context, phone: String, message: String = "") {
        val wa = toWhatsApp507(phone)
        if (wa.isEmpty()) {
            Toast.makeText(context, "Número de teléfono no disponible", Toast.LENGTH_SHORT).show()
            return
        }
        val query = if (message.isNotBlank()) "?text=${URLEncoder.encode(message, "UTF-8")}" else ""
        openUrl(context, "https://wa.me/$wa$query")
    }

    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, title: String, text: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir"))
        } catch (_: Exception) {
        }
    }

    fun compressUriToJpeg(context: Context, uri: Uri, maxDim: Int = 900, quality: Int = 72): ByteArray? {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return null
            val w = decoded.width
            val h = decoded.height
            val scaled = if (w > maxDim || h > maxDim) {
                val (nw, nh) = if (w >= h) {
                    maxDim to ((h.toFloat() * maxDim / w).toInt().coerceAtLeast(1))
                } else {
                    ((w.toFloat() * maxDim / h).toInt().coerceAtLeast(1)) to maxDim
                }
                Bitmap.createScaledBitmap(decoded, nw, nh, true)
            } else {
                decoded
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }
}
