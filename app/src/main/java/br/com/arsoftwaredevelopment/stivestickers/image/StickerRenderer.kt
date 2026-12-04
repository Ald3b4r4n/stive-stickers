package br.com.arsoftwaredevelopment.stivestickers.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import br.com.arsoftwaredevelopment.stivestickers.data.StickerLimits
import kotlin.math.max

/** Posição/zoom/rotação da imagem e camada de texto, em unidades relativas ao quadro. */
data class StickerSpec(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val text: String = "",
    val textColor: Int = android.graphics.Color.WHITE,
    val textSize: Float = 0.13f,
    val textX: Float = 0.5f,
    val textY: Float = 0.84f,
)

/**
 * Desenha a figurinha. O mesmo código é usado na pré-visualização (Compose) e no
 * arquivo final de 512x512, garantindo que o resultado seja idêntico ao que se vê.
 */
object StickerRenderer {

    private const val BASE_FILL = 0.92f

    fun draw(canvas: Canvas, size: Float, layer: Bitmap?, spec: StickerSpec) {
        if (layer != null) {
            val base = BASE_FILL * size / max(layer.width, layer.height)
            canvas.save()
            canvas.translate(size * (0.5f + spec.offsetX), size * (0.5f + spec.offsetY))
            canvas.rotate(spec.rotation)
            canvas.scale(base * spec.scale, base * spec.scale)
            canvas.drawBitmap(
                layer, -layer.width / 2f, -layer.height / 2f,
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
            )
            canvas.restore()
        }
        if (spec.text.isNotBlank()) drawText(canvas, size, spec)
    }

    private fun drawText(canvas: Canvas, size: Float, spec: StickerSpec) {
        val textPx = spec.textSize * size
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = textPx
            textAlign = Paint.Align.CENTER
            color = spec.textColor
        }
        val stroke = Paint(fill).apply {
            style = Paint.Style.STROKE
            strokeWidth = textPx * 0.2f
            strokeJoin = Paint.Join.ROUND
            color = ImageUtils.contrastColor(spec.textColor)
        }
        val lines = spec.text.trim().lines()
        val lineHeight = textPx * 1.1f
        val cx = spec.textX * size
        var y = spec.textY * size - (lines.size - 1) * lineHeight / 2f - (fill.ascent() + fill.descent()) / 2f
        for (line in lines) {
            canvas.drawText(line, cx, y, stroke)
            canvas.drawText(line, cx, y, fill)
            y += lineHeight
        }
    }

    fun renderFinal(layer: Bitmap?, spec: StickerSpec): Bitmap {
        val px = StickerLimits.STICKER_SIZE_PX
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        draw(Canvas(out), px.toFloat(), layer, spec)
        return out
    }
}
