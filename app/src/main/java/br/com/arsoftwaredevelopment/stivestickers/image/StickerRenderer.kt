package br.com.arsoftwaredevelopment.stivestickers.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Typeface
import br.com.arsoftwaredevelopment.stivestickers.data.StickerLimits
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Aparência de um texto: só letras (com contorno, sombra ou nada), caixa ou balão. */
enum class TextKind { OUTLINE, SHADOW, PLAIN, BOX, BUBBLE, THOUGHT }

/** Fontes do sistema disponíveis em qualquer Android. */
enum class TextFont { BOLD, HEAVY, CONDENSED, SERIF, MONO, HAND }

/**
 * Um texto da figurinha. Posição ([x], [y]) e tamanho ([size]) são relativos ao lado do quadro.
 * [accent] é a cor do contorno, da sombra, da caixa ou do fundo do balão, conforme [kind].
 */
data class TextItem(
    val id: Long,
    val text: String,
    val x: Float = 0.5f,
    val y: Float = 0.84f,
    val size: Float = 0.13f,
    val rotation: Float = 0f,
    val color: Int = Color.WHITE,
    val accent: Int = Color.BLACK,
    val kind: TextKind = TextKind.OUTLINE,
    val font: TextFont = TextFont.BOLD,
    val italic: Boolean = false,
    /** Ponta do balão para a direita (false = esquerda). */
    val tailRight: Boolean = false,
)

/** Posição/zoom/rotação da imagem e os textos por cima, em unidades relativas ao quadro. */
data class StickerSpec(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val texts: List<TextItem> = emptyList(),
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
        spec.texts.forEach { if (it.text.isNotBlank()) drawText(canvas, size, it) }
    }

    fun typeface(font: TextFont, italic: Boolean = false): Typeface {
        val style = if (italic) Typeface.BOLD_ITALIC else Typeface.BOLD
        return when (font) {
            TextFont.BOLD -> Typeface.create(Typeface.SANS_SERIF, style)
            TextFont.HEAVY -> Typeface.create(Typeface.create("sans-serif-black", Typeface.NORMAL), if (italic) Typeface.ITALIC else Typeface.NORMAL)
            TextFont.CONDENSED -> Typeface.create("sans-serif-condensed", style)
            TextFont.SERIF -> Typeface.create(Typeface.SERIF, style)
            TextFont.MONO -> Typeface.create(Typeface.MONOSPACE, style)
            TextFont.HAND -> Typeface.create("cursive", style)
        }
    }

    /** Geometria de um texto em coordenadas locais (centro no ponto do texto, sem rotação). */
    class TextLayout(
        val lines: List<String>,
        val paint: Paint,
        val lineHeight: Float,
        /** Retângulo das letras. */
        val textRect: RectF,
        /** Área ocupada (inclui caixa/balão); usada para tocar e selecionar. */
        val bounds: RectF,
        val bubble: Path?,
    )

    fun layout(item: TextItem, size: Float): TextLayout {
        val textPx = item.size * size
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typeface(item.font, item.italic)
            textSize = textPx
            textAlign = Paint.Align.CENTER
            color = item.color
        }
        val boxed = item.kind == TextKind.BOX || item.kind == TextKind.BUBBLE || item.kind == TextKind.THOUGHT
        val maxWidth = size * if (boxed) 0.78f else 0.94f
        val lines = wrap(item.text.trim(), paint, maxWidth)
        val lineHeight = textPx * 1.12f
        val textW = lines.maxOf { paint.measureText(it) }.coerceAtLeast(textPx * 0.5f)
        val textH = lineHeight * lines.size
        val textRect = RectF(-textW / 2, -textH / 2, textW / 2, textH / 2)
        val pad = textPx * 0.42f
        var bubble: Path? = null
        val bounds = when (item.kind) {
            TextKind.BOX -> RectF(textRect).apply { inset(-pad, -pad * 0.7f) }
            TextKind.BUBBLE -> {
                val body = RectF(textRect).apply { inset(-pad * 1.2f, -pad) }
                val radius = min(body.height() / 2, textPx * 1.1f)
                val p = Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) }
                val dir = if (item.tailRight) 1f else -1f
                val baseX = body.centerX() + dir * body.width() * 0.18f
                val baseW = min(body.width() * 0.16f, textPx * 0.9f)
                val tip = PointF(body.centerX() + dir * body.width() * 0.42f, body.bottom + textPx * 0.95f)
                val tail = Path().apply {
                    moveTo(baseX - baseW / 2, body.bottom - 2f)
                    lineTo(tip.x, tip.y)
                    lineTo(baseX + baseW / 2, body.bottom - 2f)
                    close()
                }
                p.op(tail, Path.Op.UNION)
                bubble = p
                RectF(body).apply { union(tip.x, tip.y) }
            }
            TextKind.THOUGHT -> {
                val body = RectF(textRect).apply { inset(-pad * 1.8f, -pad * 1.4f) }
                val p = cloud(body, textPx)
                val dir = if (item.tailRight) 1f else -1f
                val c1 = PointF(body.centerX() + dir * body.width() * 0.28f, body.bottom + textPx * 0.35f)
                val c2 = PointF(body.centerX() + dir * body.width() * 0.40f, body.bottom + textPx * 0.85f)
                p.addCircle(c1.x, c1.y, textPx * 0.24f, Path.Direction.CW)
                p.addCircle(c2.x, c2.y, textPx * 0.14f, Path.Direction.CW)
                bubble = p
                RectF().also { p.computeBounds(it, true) }
            }
            else -> RectF(textRect).apply { inset(-textPx * 0.12f, -textPx * 0.12f) }
        }
        return TextLayout(lines, paint, lineHeight, textRect, bounds, bubble)
    }

    /** Contorno "nuvem" de balão de pensamento: elipse com bordas arredondadas em ondas. */
    private fun cloud(body: RectF, textPx: Float): Path {
        val p = Path().apply { addOval(body, Path.Direction.CW) }
        val cx = body.centerX(); val cy = body.centerY()
        val rx = body.width() / 2; val ry = body.height() / 2
        val bumps = max(8, ((rx + ry) / (textPx * 0.55f)).toInt())
        val r = min(rx, ry) * 0.34f + textPx * 0.12f
        for (i in 0 until bumps) {
            val a = (2 * Math.PI * i / bumps).toFloat()
            val bump = Path().apply {
                addCircle(cx + (rx - r * 0.55f) * cos(a), cy + (ry - r * 0.55f) * sin(a), r, Path.Direction.CW)
            }
            p.op(bump, Path.Op.UNION)
        }
        return p
    }

    /** Quebra por palavras para caber em [maxWidth]; respeita as quebras de linha digitadas. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = ArrayList<String>()
        for (raw in text.lines()) {
            var line = ""
            for (word in raw.split(' ').filter { it.isNotEmpty() }) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (line.isNotEmpty() && paint.measureText(candidate) > maxWidth) { out += line; line = word } else line = candidate
            }
            out += line
        }
        return out.ifEmpty { listOf("") }
    }

    private fun drawText(canvas: Canvas, size: Float, item: TextItem) {
        val l = layout(item, size)
        val textPx = item.size * size
        canvas.save()
        canvas.translate(item.x * size, item.y * size)
        canvas.rotate(item.rotation)

        val shapeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.accent }
        val shapeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = textPx * 0.09f
            strokeJoin = Paint.Join.ROUND
            color = ImageUtils.contrastColor(item.accent)
        }
        when (item.kind) {
            TextKind.BOX -> {
                val r = textPx * 0.3f
                canvas.drawRoundRect(l.bounds, r, r, shapeFill)
            }
            TextKind.BUBBLE, TextKind.THOUGHT -> {
                l.bubble?.let { canvas.drawPath(it, shapeFill); canvas.drawPath(it, shapeStroke) }
            }
            else -> Unit
        }

        val fill = l.paint
        var y = l.textRect.top + l.lineHeight / 2 - (fill.ascent() + fill.descent()) / 2f
        for (line in l.lines) {
            when (item.kind) {
                TextKind.OUTLINE -> canvas.drawText(line, 0f, y, Paint(fill).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = textPx * 0.2f
                    strokeJoin = Paint.Join.ROUND
                    color = item.accent
                })
                TextKind.SHADOW -> canvas.drawText(line, textPx * 0.07f, y + textPx * 0.08f, Paint(fill).apply {
                    color = item.accent
                    alpha = 190
                })
                else -> Unit
            }
            canvas.drawText(line, 0f, y, fill)
            y += l.lineHeight
        }
        canvas.restore()
    }

    /** Texto do topo (desenhado por último) sob o ponto [px],[py] do quadro, ou null. */
    fun hitText(spec: StickerSpec, size: Float, px: Float, py: Float, slop: Float): TextItem? =
        spec.texts.lastOrNull { item ->
            if (item.text.isBlank()) return@lastOrNull false
            val b = layout(item, size).bounds
            val dx = px - item.x * size
            val dy = py - item.y * size
            val a = Math.toRadians(-item.rotation.toDouble())
            val lx = (dx * cos(a) - dy * sin(a)).toFloat()
            val ly = (dx * sin(a) + dy * cos(a)).toFloat()
            lx >= b.left - slop && lx <= b.right + slop && ly >= b.top - slop && ly <= b.bottom + slop
        }

    fun renderFinal(layer: Bitmap?, spec: StickerSpec): Bitmap {
        val px = StickerLimits.STICKER_SIZE_PX
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        draw(Canvas(out), px.toFloat(), layer, spec)
        return out
    }
}
