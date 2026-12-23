package com.dohmazoor.app.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

/**
 * Compresses selected worker photos to a tiny square JPEG (<= ~32 KB binary, <= 45,000 base64 chars)
 * so avatars store cleanly inside Firestore documents on the free Starter Tier and load offline instantly.
 */
object ImageUtils {

    const val MAX_BASE64_LENGTH = 45_000
    private const val MAX_RAW_JPEG_BYTES = 32_000

    fun encodeCompressedPhoto(
        context: Context,
        uri: Uri,
        targetSizePx: Int = 200
    ): String? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val minSide = minOf(bounds.outWidth, bounds.outHeight)
            while (minSide / (sampleSize * 2) >= targetSizePx) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val squareSize = minOf(decoded.width, decoded.height)
            val cropX = (decoded.width - squareSize) / 2
            val cropY = (decoded.height - squareSize) / 2
            val cropped = Bitmap.createBitmap(decoded, cropX, cropY, squareSize, squareSize)
            if (cropped != decoded) decoded.recycle()

            val scaled = if (cropped.width != targetSizePx) {
                val s = Bitmap.createScaledBitmap(cropped, targetSizePx, targetSizePx, true)
                if (s != cropped) cropped.recycle()
                s
            } else {
                cropped
            }

            val baos = ByteArrayOutputStream()
            var quality = 70
            while (quality >= 35) {
                baos.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                if (baos.size() <= MAX_RAW_JPEG_BYTES) break
                quality -= 10
            }
            scaled.recycle()

            val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            encoded.takeIf { it.length <= MAX_BASE64_LENGTH }
        }.getOrNull()
    }

    fun decodePhotoBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    fun approximateKb(base64: String?): Int {
        if (base64.isNullOrBlank()) return 0
        return ((base64.length * 3) / 4 / 1024).coerceAtLeast(1)
    }
}
