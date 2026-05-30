package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.util.Hashtable

object ExportUtils {

    /**
     * Save bitmap to device's Pictures/SmartQRStudio directory as a PNG.
     */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, title: String): Boolean {
        val cleanTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "QR_${cleanTitle}_${System.currentTimeMillis()}.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SmartQRStudio")
            }
        }
        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return false
        return try {
            resolver.openOutputStream(imageUri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Generate mathematically perfect vectorized SVG element directly from the raw string.
     */
    fun generateQrSvgString(
        content: String,
        errorCorrection: String,
        margin: Boolean,
        fgColorHex: String,
        bgColorHex: String
    ): String {
        try {
            val hints = Hashtable<EncodeHintType, Any>()
            val ecl = when (errorCorrection.uppercase()) {
                "L" -> ErrorCorrectionLevel.L
                "Q" -> ErrorCorrectionLevel.Q
                "H" -> ErrorCorrectionLevel.H
                else -> ErrorCorrectionLevel.M
            }
            hints[EncodeHintType.ERROR_CORRECTION] = ecl
            hints[EncodeHintType.MARGIN] = if (margin) 2 else 0

            val writer = MultiFormatWriter()
            // Generate a 35x35 module matrix for high-quality relative path calculations
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 35, 35, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height

            val sb = StringBuilder()
            sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 $width $height\" shape-rendering=\"crispEdges\">\n")
            sb.append("  <rect width=\"$width\" height=\"$height\" fill=\"$bgColorHex\"/>\n")
            sb.append("  <path fill=\"$fgColorHex\" d=\"")
            for (y in 0 until height) {
                for (x in 0 until width) {
                    if (bitMatrix.get(x, y)) {
                        sb.append("M$x ${y}h1v1h-1z ")
                    }
                }
            }
            sb.append("\"/>\n")
            sb.append("</svg>")
            return sb.toString()
        } catch (e: Exception) {
            e.printStackTrace()
            return ""
        }
    }

    /**
     * Save an SVG string representation to the device's Downloads directory.
     */
    fun saveSvgToGallery(context: Context, svgString: String, title: String): Boolean {
        if (svgString.isEmpty()) return false
        val cleanTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "QR_${cleanTitle}_${System.currentTimeMillis()}.svg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/svg+xml")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SmartQRStudio")
            }
        }

        val targetUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        } else {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        } ?: return false

        return try {
            resolver.openOutputStream(targetUri)?.use { out ->
                out.write(svgString.toByteArray())
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Share the generated bitmap via native Android ACTION_SEND chooser.
     */
    fun shareQrCode(context: Context, bitmap: Bitmap, title: String) {
        try {
            val cachePath = File(context.cacheDir, "shared_images")
            cachePath.mkdirs()
            val file = File(cachePath, "shared_qr.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            if (contentUri != null) {
                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    setDataAndType(contentUri, "image/png")
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, "Generated with Smart QR Studio - Generate beautiful QR codes instantly.")
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share QR Code"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
