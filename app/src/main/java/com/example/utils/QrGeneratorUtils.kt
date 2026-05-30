package com.example.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.Hashtable

object QrGeneratorUtils {

    /**
     * Standard local builder to generate a QR code bitmap given customization properties.
     */
    fun generateQrCodeBitmap(
        content: String,
        size: Int,
        fgColorHex: String,
        bgColorHex: String,
        errorCorrection: String,
        margin: Boolean
    ): Bitmap? {
        if (content.trim().isEmpty()) return null
        try {
            val hints = Hashtable<EncodeHintType, Any>()
            val ecl = when (errorCorrection.uppercase()) {
                "L" -> ErrorCorrectionLevel.L
                "Q" -> ErrorCorrectionLevel.Q
                "H" -> ErrorCorrectionLevel.H
                else -> ErrorCorrectionLevel.M
            }
            hints[EncodeHintType.ERROR_CORRECTION] = ecl
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            if (!margin) {
                hints[EncodeHintType.MARGIN] = 0
            } else {
                hints[EncodeHintType.MARGIN] = 2
            }

            val writer = MultiFormatWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)

            // Safe parsing of Hex colors
            val fgColor = try {
                Color.parseColor(fgColorHex)
            } catch (e: Exception) {
                Color.BLACK
            }
            val bgColor = try {
                Color.parseColor(bgColorHex)
            } catch (e: Exception) {
                Color.WHITE
            }

            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) fgColor else bgColor
                }
            }

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            return bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Format handlers for core types
     */
    fun formatWifi(ssid: String, pass: String, encryption: String): String {
        val escapedSsid = escapeWifiString(ssid)
        val escapedPass = escapeWifiString(pass)
        return "WIFI:S:$escapedSsid;T:$encryption;P:$escapedPass;;"
    }

    private fun escapeWifiString(str: String): String {
        return str.replace("\\", "\\\\")
                  .replace(";", "\\;")
                  .replace(",", "\\,")
                  .replace(":", "\\:")
                  .replace("\"", "\\\"")
    }

    fun formatEmail(email: String, subject: String, body: String): String {
        val encodedSubject = android.net.Uri.encode(subject)
        val encodedBody = android.net.Uri.encode(body)
        return "mailto:$email?subject=$encodedSubject&body=$encodedBody"
    }

    fun formatPhone(phone: String): String {
        return "tel:$phone"
    }

    fun formatWhatsApp(phone: String): String {
        // Strip any spaces, hyphens, plus signs
        val cleanPhone = phone.replace(Regex("[^0-9]"), "")
        return "https://wa.me/$cleanPhone"
    }

    fun formatContact(
        name: String,
        phone: String,
        email: String,
        website: String,
        org: String
    ): String {
        val lines = listOf(
            "BEGIN:VCARD",
            "VERSION:3.0",
            "N:;$name;;;",
            "FN:$name",
            if (org.isNotBlank()) "ORG:$org" else null,
            if (phone.isNotBlank()) "TEL;TYPE=CELL:$phone" else null,
            if (email.isNotBlank()) "EMAIL;TYPE=PREF,INTERNET:$email" else null,
            if (website.isNotBlank()) "URL:$website" else null,
            "END:VCARD"
        ).filterNotNull()
        return lines.joinToString(separator = "\r\n")
    }
}
