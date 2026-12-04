package br.com.arsoftwaredevelopment.stivestickers.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import br.com.arsoftwaredevelopment.stivestickers.data.StickerLimits
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object ImageUtils {

    private const val MAX_SOURCE_PX = 1600

    /** Abre uma imagem da galeria respeitando a rotação EXIF e limitando a resolução. */
    fun loadBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                val w = info.size.width
                val h = info.size.height
                val scale = MAX_SOURCE_PX.toFloat() / max(w, h)
                if (scale < 1f) decoder.setTargetSize((w * scale).roundToInt(), (h * scale).roundToInt())
            }.ensureArgb()
        } else {
            loadLegacy(context, uri)
        }
    }.getOrNull()

    private fun loadLegacy(context: Context, uri: Uri): Bitmap? {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SOURCE_PX) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample; inMutable = true }
        val bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val orientation = cr.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            else -> return bmp.ensureArgb()
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true).ensureArgb()
    }

    fun Bitmap.ensureArgb(): Bitmap =
        if (config == Bitmap.Config.ARGB_8888 && isMutable) this else copy(Bitmap.Config.ARGB_8888, true)

    /** Mantém apenas os pixels dentro do caminho (coordenadas do bitmap). */
    fun applyPathMask(src: Bitmap, path: Path): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawPath(path, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(src, 0f, 0f, p)
        return out
    }

    fun circleMask(src: Bitmap): Bitmap {
        val r = min(src.width, src.height) / 2f
        return applyPathMask(src, Path().apply { addCircle(src.width / 2f, src.height / 2f, r, Path.Direction.CW) })
    }

    fun squareMask(src: Bitmap): Bitmap {
        val s = min(src.width, src.height).toFloat()
        val l = (src.width - s) / 2f
        val t = (src.height - s) / 2f
        val radius = s * 0.08f
        return applyPathMask(src, Path().apply { addRoundRect(l, t, l + s, t + s, radius, radius, Path.Direction.CW) })
    }

    /** Recorta para a área com pixels visíveis. Retorna null se a imagem estiver vazia. */
    fun trimTransparent(src: Bitmap, alphaThreshold: Int = 8): Bitmap? {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w; var minY = h; var maxX = -1; var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if ((pixels[row + x] ushr 24) > alphaThreshold) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < 0) return null
        return Bitmap.createBitmap(src, minX, minY, maxX - minX + 1, maxY - minY + 1)
    }

    /**
     * Adiciona a borda clássica de figurinha ao redor do recorte: a silhueta é desenhada
     * colorida em vários deslocamentos circulares e a imagem original vai por cima.
     */
    fun addOutline(src: Bitmap, widthPx: Int, color: Int): Bitmap {
        if (widthPx <= 0) return src
        val out = Bitmap.createBitmap(src.width + widthPx * 2, src.height + widthPx * 2, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val silhouette = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        }
        val steps = 36
        val rings = listOf(widthPx.toFloat(), widthPx * 0.66f, widthPx * 0.33f)
        for (r in rings) {
            for (i in 0 until steps) {
                val a = Math.toRadians(i * 360.0 / steps)
                c.drawBitmap(src, widthPx + (cos(a) * r).toFloat(), widthPx + (sin(a) * r).toFloat(), silhouette)
            }
        }
        c.drawBitmap(src, widthPx.toFloat(), widthPx.toFloat(), silhouette)
        c.drawBitmap(src, widthPx.toFloat(), widthPx.toFloat(), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** Codifica a figurinha final (512x512) em WebP respeitando o limite de 100 KB. */
    fun encodeStickerWebp(bitmap: Bitmap): ByteArray {
        require(bitmap.width == StickerLimits.STICKER_SIZE_PX && bitmap.height == StickerLimits.STICKER_SIZE_PX)
        @Suppress("DEPRECATION")
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
        else Bitmap.CompressFormat.WEBP
        var quality = 92
        var bytes: ByteArray
        do {
            val bos = ByteArrayOutputStream()
            bitmap.compress(format, quality, bos)
            bytes = bos.toByteArray()
            quality -= 8
        } while (bytes.size > StickerLimits.STATIC_MAX_BYTES && quality > 10)
        return bytes
    }

    /** Ícone do pacote: PNG 96x96 (máx. 50 KB). */
    fun encodeTrayPng(sticker: Bitmap): ByteArray {
        val size = StickerLimits.TRAY_SIZE_PX
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(
            sticker, Rect(0, 0, sticker.width, sticker.height), Rect(0, 0, size, size),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
        )
        val bos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.PNG, 100, bos)
        return bos.toByteArray()
    }

    /** Lê uma figurinha salva (WebP estático ou o 1º quadro de um WebP animado). */
    fun decodeStickerFile(file: java.io.File): Bitmap? =
        BitmapFactory.decodeFile(file.absolutePath)
            ?: runCatching { br.com.arsoftwaredevelopment.stivestickers.animated.WebpAnimDecoder.parse(file.readBytes())?.firstFrame() }.getOrNull()

    fun contrastColor(color: Int): Int {
        val lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255
        return if (lum > 0.6) Color.BLACK else Color.WHITE
    }
}
