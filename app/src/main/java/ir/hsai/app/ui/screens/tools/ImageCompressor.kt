package ir.hsai.app.ui.screens.tools

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Base64
import kotlin.math.max
import kotlin.math.roundToInt

data class CompressedImage(
    val base64: String,
    val mimeType: String = "image/jpeg",
    val sizeBytes: Int,
    val width: Int = 0,
    val height: Int = 0
)

object ImageCompressor {
    const val MAX_EDGE_PX = 1600
    const val MAX_BYTES = 1_500_000
    const val DEFAULT_JPEG_QUALITY = 80
    const val FALLBACK_JPEG_QUALITY = 65
    private const val MAX_RAW_INPUT_BYTES = 25 * 1024 * 1024

    fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        maxEdgePx: Int = MAX_EDGE_PX
    ): Int {
        if (rawWidth <= 0 || rawHeight <= 0 || maxEdgePx <= 0) return 1
        var inSampleSize = 1L
        val longest = max(rawWidth, rawHeight).toLong()
        val target = maxEdgePx.toLong()
        while ((longest + inSampleSize - 1L) / inSampleSize > target && inSampleSize <= (1L shl 29)) {
            inSampleSize *= 2L
        }
        return inSampleSize.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
    }

    fun compressUri(
        contentResolver: ContentResolver,
        uri: Uri,
        maxEdgePx: Int = MAX_EDGE_PX,
        maxSizeBytes: Int = MAX_BYTES
    ): Result<CompressedImage> {
        return try {
            contentResolver.openInputStream(uri).use { stream ->
                compressInputStream(stream, maxEdgePx = maxEdgePx, maxSizeBytes = maxSizeBytes)
            }
        } catch (_: SecurityException) {
            Result.failure(SecurityException("دسترسی به تصویر انتخاب‌شده منقضی شده یا مجاز نیست؛ لطفاً دوباره تصویر را انتخاب کنید."))
        } catch (_: IOException) {
            Result.failure(IOException("خطا در خواندن فایل تصویر از حافظه دستگاه."))
        } catch (_: OutOfMemoryError) {
            Result.failure(IllegalStateException("حجم تصویر برای پردازش بیش از حد زیاد است."))
        } catch (e: IllegalArgumentException) {
            Result.failure(IllegalArgumentException(e.message ?: "فایل انتخاب‌شده معتبر نیست."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("خطا در پردازش تصویر: ${e.localizedMessage ?: "نامشخص"}"))
        }
    }

    fun compressInputStream(
        stream: InputStream?,
        maxEdgePx: Int = MAX_EDGE_PX,
        maxSizeBytes: Int = MAX_BYTES
    ): Result<CompressedImage> {
        if (stream == null) {
            return Result.failure(IllegalArgumentException("فایل تصویر قابل خواندن نیست."))
        }
        return try {
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(chunk)
                if (read <= 0) break
                total += read
                if (total > MAX_RAW_INPUT_BYTES) {
                    return Result.failure(IllegalArgumentException("حجم فایل ورودی بسیار زیاد است (حداکثر ۲۵ مگابایت)."))
                }
                buffer.write(chunk, 0, read)
            }
            compressBytes(buffer.toByteArray(), maxEdgePx = maxEdgePx, maxSizeBytes = maxSizeBytes)
        } catch (_: SecurityException) {
            Result.failure(SecurityException("مجوز خواندن تصویر وجود ندارد."))
        } catch (_: IOException) {
            Result.failure(IOException("خطا در خواندن جریان داده تصویر."))
        } catch (_: OutOfMemoryError) {
            Result.failure(IllegalStateException("حافظه کافی برای پردازش این تصویر وجود ندارد."))
        } catch (e: IllegalArgumentException) {
            Result.failure(IllegalArgumentException(e.message ?: "فایل تصویر نامعتبر است."))
        }
    }

    fun compressBytes(
        rawBytes: ByteArray,
        maxEdgePx: Int = MAX_EDGE_PX,
        maxSizeBytes: Int = MAX_BYTES
    ): Result<CompressedImage> {
        if (rawBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("فایل تصویر خالی یا نامعتبر است."))
        }
        return try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) {
                return Result.failure(IllegalArgumentException("فرمت تصویر پشتیبانی نمی‌شود یا فایل آسیب دیده است."))
            }

            val sampleSize = calculateInSampleSize(rawW, rawH, maxEdgePx)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            var bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: BitmapFactory.decodeByteArray(
                    rawBytes,
                    0,
                    rawBytes.size,
                    BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                )
                ?: return Result.failure(IllegalArgumentException("امکان رمزگشایی تصویر وجود ندارد."))

            val currentLongest = max(bitmap.width, bitmap.height)
            if (currentLongest > maxEdgePx && maxEdgePx > 0) {
                val scale = maxEdgePx.toFloat() / currentLongest.toFloat()
                val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                if (scaled !== bitmap) {
                    bitmap.recycle()
                    bitmap = scaled
                }
            }

            var outBytes = encodeJpeg(bitmap, DEFAULT_JPEG_QUALITY)
            if (outBytes.size > maxSizeBytes) {
                outBytes = encodeJpeg(bitmap, 72)
            }
            if (outBytes.size > maxSizeBytes) {
                outBytes = encodeJpeg(bitmap, FALLBACK_JPEG_QUALITY)
            }
            if (outBytes.size > maxSizeBytes && bitmap.width > 800 && bitmap.height > 800) {
                val smaller = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * 0.75f).roundToInt().coerceAtLeast(1),
                    (bitmap.height * 0.75f).roundToInt().coerceAtLeast(1),
                    true
                )
                if (smaller !== bitmap) {
                    bitmap.recycle()
                    bitmap = smaller
                }
                outBytes = encodeJpeg(bitmap, FALLBACK_JPEG_QUALITY)
            }

            val finalWidth = bitmap.width
            val finalHeight = bitmap.height
            bitmap.recycle()

            if (outBytes.isEmpty()) {
                return Result.failure(IllegalStateException("فشرده‌سازی تصویر نتیجه‌ای نداشت."))
            }
            if (outBytes.size > maxSizeBytes) {
                return Result.failure(IllegalArgumentException("حجم تصویر پس از فشرده‌سازی همچنان بیش از ۱.۵ مگابایت است."))
            }

            val encoded = Base64.getEncoder().encodeToString(outBytes)
            Result.success(
                CompressedImage(
                    base64 = encoded,
                    mimeType = "image/jpeg",
                    sizeBytes = outBytes.size,
                    width = finalWidth,
                    height = finalHeight
                )
            )
        } catch (_: OutOfMemoryError) {
            Result.failure(IllegalStateException("حجم تصویر بیش از ظرفیت حافظه دستگاه است."))
        } catch (_: SecurityException) {
            Result.failure(SecurityException("دسترسی به تصویر مجاز نیست."))
        } catch (e: IllegalArgumentException) {
            Result.failure(IllegalArgumentException(e.message ?: "تصویر نامعتبر است."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("خطا در فشرده‌سازی تصویر: ${e.localizedMessage ?: "نامشخص"}"))
        }
    }

    fun decodeThumbnail(
        contentResolver: ContentResolver,
        uri: Uri,
        maxEdgePx: Int = 360
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun encodeJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(10, 100), baos)
        return baos.toByteArray()
    }
}
