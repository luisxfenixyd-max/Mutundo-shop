package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AngolaUtils {

  const val ADMIN_EMAIL = "luisxfenixyd@gmail.com"
  const val DEFAULT_WHATSAPP_MESSAGE =
    "Olá! Encontrei o seu produto no Mutundo Shop e gostaria de saber se ainda está disponível."

  fun formatKz(amount: Long): String {
    val formatter = NumberFormat.getIntegerInstance(Locale("pt", "AO"))
    return "${formatter.format(amount)} Kz"
  }

  /**
   * Normalizes Angolan national or international phone numbers to digits with 244 prefix.
   * Examples:
   * - "923 111 222" -> "244923111222"
   * - "0923111222" -> "244923111222"
   * - "+244 923-111-222" -> "244923111222"
   * - "244923111222" -> "244923111222"
   */
  fun normalizeAngolaPhone(raw: String): String {
    var digits = raw.filter { it.isDigit() }
    if (digits.startsWith("00244")) {
      digits = digits.removePrefix("00")
    }
    if (digits.startsWith("0") && digits.length == 10) {
      digits = digits.removePrefix("0")
    }
    if (digits.startsWith("244") && digits.length >= 12) {
      return digits
    }
    return if (digits.length == 9) "244$digits" else if (digits.isNotEmpty()) "244$digits" else ""
  }

  fun formatDisplayPhone(raw: String): String {
    val normalized = normalizeAngolaPhone(raw)
    return if (normalized.startsWith("244") && normalized.length == 12) {
      val local = normalized.removePrefix("244")
      "+244 ${local.substring(0, 3)} ${local.substring(3, 6)} ${local.substring(6, 9)}"
    } else if (raw.isNotBlank()) {
      raw
    } else {
      "Não indicado"
    }
  }

  fun openWhatsApp(context: Context, rawPhone: String, productName: String? = null) {
    val normalized = normalizeAngolaPhone(rawPhone)
    if (normalized.length < 9) {
      Toast.makeText(context, "Número de WhatsApp inválido.", Toast.LENGTH_SHORT).show()
      return
    }
    val msg = if (!productName.isNullOrBlank()) {
      "Olá! Encontrei o seu produto \"$productName\" no Mutundo Shop e gostaria de saber se ainda está disponível."
    } else {
      DEFAULT_WHATSAPP_MESSAGE
    }
    val encoded = Uri.encode(msg)
    val uri = Uri.parse("https://wa.me/$normalized?text=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      Toast.makeText(context, "Não foi possível abrir o WhatsApp ou navegador.", Toast.LENGTH_SHORT).show()
    }
  }

  fun dialPhone(context: Context, rawPhone: String) {
    val normalized = normalizeAngolaPhone(rawPhone)
    if (normalized.isBlank()) {
      Toast.makeText(context, "Número de telefone indisponível.", Toast.LENGTH_SHORT).show()
      return
    }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+$normalized")).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      Toast.makeText(context, "Aplicação de chamadas indisponível.", Toast.LENGTH_SHORT).show()
    }
  }

  fun formatDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Recente"
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale("pt", "PT"))
    return fmt.format(date)
  }

  suspend fun compressUriToDataUri(
    context: Context,
    uri: Uri,
    maxDimension: Int = 520,
    jpegQuality: Int = 60,
  ): String? = withContext(Dispatchers.IO) {
    try {
      val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
      }
      val origW = boundsOptions.outWidth
      val origH = boundsOptions.outHeight
      if (origW <= 0 || origH <= 0) return@withContext null

      var sampleSize = 1
      while (origW / sampleSize > maxDimension * 2 || origH / sampleSize > maxDimension * 2) {
        sampleSize *= 2
      }
      val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
      } ?: return@withContext null

      val scale = minOf(maxDimension.toFloat() / decoded.width, maxDimension.toFloat() / decoded.height, 1f)
      val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
      val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
      val resized = if (targetW != decoded.width || targetH != decoded.height) {
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
          if (it != decoded) decoded.recycle()
        }
      } else {
        decoded
      }

      val out = ByteArrayOutputStream()
      resized.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
      resized.recycle()
      val bytes = out.toByteArray()
      val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
      "data:image/jpeg;base64,$base64"
    } catch (_: Exception) {
      null
    }
  }
}
