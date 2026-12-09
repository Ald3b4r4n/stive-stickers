package br.com.arsoftwaredevelopment.stivestickers.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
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

/** Aparência de um texto: só letras (com contorno, sombra ou nada), caixa ou um dos balões. */
enum class TextKind { OUTLINE, SHADOW, PLAIN, BOX, BUBBLE, OVAL, SQUARE, SHOUT, WHISPER, WAVY, THOUGHT }

/** Estilos com formato de balão (têm rabinho apontando para quem fala). */
val TextKind.isBalloon: Boolean get() = ordinal >= TextKind.BUBBLE.ordinal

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
    /** Ponta padrão do balão para a direita (false = esquerda), usada até o usuário arrastá-la. */
    val tailRight: Boolean = false,
    /** Ponta do balão no quadro (0–1), quando escolhida pelo usuário; fica parada ao mover o balão. */
    val tailX: Float? = null,
    val tailY: Float? = null,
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
        /** Corpo do balão (sem o rabinho). */
        val bubbleBody: RectF? = null,
    )

    fun layout(item: TextItem, size: Float): TextLayout {
        val textPx = item.size * size
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typeface(item.font, item.italic)
            textSize = textPx
            textAlign = Paint.Align.CENTER
            color = item.color
        }
        val boxed = item.kind == TextKind.BOX || item.kind.isBalloon
        val maxWidth = size * if (boxed) 0.78f else 0.94f
        val lines = wrap(item.text.trim(), paint, maxWidth)
        val lineHeight = textPx * 1.12f
        val textW = lines.maxOf { paint.measureText(it) }.coerceAtLeast(textPx * 0.5f)
        val textH = lineHeight * lines.size
        val textRect = RectF(-textW / 2, -textH / 2, textW / 2, textH / 2)
        val pad = textPx * 0.42f
        var bubble: Path? = null
        var bubbleBody: RectF? = null
        val bounds = when (item.kind) {
            TextKind.BOX -> RectF(textRect).apply { inset(-pad, -pad * 0.7f) }
            else -> if (!item.kind.isBalloon) RectF(textRect).apply { inset(-textPx * 0.12f, -textPx * 0.12f) } else {
                val kind = item.kind
                val elliptic = kind == TextKind.OVAL || kind == TextKind.SHOUT || kind == TextKind.WAVY || kind == TextKind.THOUGHT
                val body = when (kind) {
                    TextKind.SQUARE -> RectF(textRect).apply { inset(-pad, -pad * 0.8f) }
                    TextKind.THOUGHT -> RectF(textRect).apply { inset(-pad * 1.8f, -pad * 1.4f) }
                    TextKind.OVAL, TextKind.WAVY -> ellipseAround(textRect, pad, 1f)
                    TextKind.SHOUT -> ellipseAround(textRect, pad, 1.22f)
                    else -> RectF(textRect).apply { inset(-pad * 1.2f, -pad) }
                }
                val p = balloonBody(kind, body, textPx)
                val bodyBounds = RectF().also { p.computeBounds(it, true) }
                bubbleBody = body
                val tip = tailTip(item, size, body, textPx)
                val e = edgeTowards(body, tip, elliptic)
                if (e != null) {
                    val (edge, dir) = e
                    val (dx, dy) = dir
                    if (kind == TextKind.THOUGHT) {
                        fun at(f: Float) = PointF(edge.x + (tip.x - edge.x) * f, edge.y + (tip.y - edge.y) * f)
                        val c1 = at(0.3f); val c2 = at(0.68f)
                        p.addCircle(c1.x, c1.y, textPx * 0.24f, Path.Direction.CW)
                        p.addCircle(c2.x, c2.y, textPx * 0.16f, Path.Direction.CW)
                        p.addCircle(tip.x, tip.y, textPx * 0.09f, Path.Direction.CW)
                    } else {
                        // Base do rabinho um pouco para dentro do corpo, para emendar sem degrau.
                        val f = if (elliptic) 0.8f else 0.72f
                        val inner = PointF(body.centerX() + (edge.x - body.centerX()) * f, body.centerY() + (edge.y - body.centerY()) * f)
                        val baseW = min(min(body.width(), body.height()) * 0.5f, textPx * 0.95f)
                        val px = -dy * baseW / 2; val py = dx * baseW / 2
                        val tail = Path()
                        if (kind == TextKind.SHOUT) {
                            // Rabinho em zigue-zague, como um raio.
                            val len = kotlin.math.hypot(tip.x - edge.x, tip.y - edge.y)
                            tail.moveTo(inner.x + px, inner.y + py)
                            tail.lineTo(edge.x + dx * len * 0.5f + px * 0.9f, edge.y + dy * len * 0.5f + py * 0.9f)
                            tail.lineTo(edge.x + dx * len * 0.42f - px * 0.15f, edge.y + dy * len * 0.42f - py * 0.15f)
                            tail.lineTo(tip.x, tip.y)
                            tail.lineTo(inner.x - px, inner.y - py)
                            tail.close()
                        } else {
                            tail.moveTo(inner.x + px, inner.y + py)
                            // Lados levemente curvos, como nos quadrinhos.
                            tail.quadTo(edge.x + px * 0.35f, edge.y + py * 0.35f, tip.x, tip.y)
                            tail.quadTo(edge.x - px * 0.6f, edge.y - py * 0.6f, inner.x - px, inner.y - py)
                            tail.close()
                        }
                        p.op(tail, Path.Op.UNION)
                    }
                }
                bubble = p
                bodyBounds // o rabinho tem alça própria; tocar nele não seleciona
            }
        }
        return TextLayout(lines, paint, lineHeight, textRect, bounds, bubble, bubbleBody)
    }

    /** Ponta do balão em coordenadas locais (centro no texto, sem rotação). */
    private fun tailTip(item: TextItem, size: Float, body: RectF, textPx: Float): PointF {
        if (item.tailX == null || item.tailY == null) {
            val dir = if (item.tailRight) 1f else -1f
            return PointF(body.centerX() + dir * body.width() * 0.42f, body.bottom + textPx * 0.95f)
        }
        val dx = (item.tailX - item.x) * size
        val dy = (item.tailY - item.y) * size
        val a = Math.toRadians(-item.rotation.toDouble())
        return PointF((dx * cos(a) - dy * sin(a)).toFloat(), (dx * sin(a) + dy * cos(a)).toFloat())
    }

    /**
     * Ponto da borda de [body] (retângulo ou, com [elliptic], elipse inscrita) na direção de [tip]
     * e a direção unitária; null se a ponta está dentro do corpo.
     */
    private fun edgeTowards(body: RectF, tip: PointF, elliptic: Boolean = false): Pair<PointF, Pair<Float, Float>>? {
        val cx = body.centerX(); val cy = body.centerY()
        val a = body.width() / 2; val b = body.height() / 2
        val vx = tip.x - cx; val vy = tip.y - cy
        if (elliptic) {
            if ((vx / a) * (vx / a) + (vy / b) * (vy / b) <= 1f) return null
        } else if (body.contains(tip.x, tip.y)) return null
        val len = kotlin.math.hypot(vx, vy).takeIf { it > 0f } ?: return null
        val dx = vx / len; val dy = vy / len
        val t = if (elliptic) {
            (1.0 / kotlin.math.sqrt((dx / a).toDouble() * (dx / a) + (dy / b).toDouble() * (dy / b))).toFloat()
        } else min(
            if (dx != 0f) a / kotlin.math.abs(dx) else Float.MAX_VALUE,
            if (dy != 0f) b / kotlin.math.abs(dy) else Float.MAX_VALUE,
        )
        return PointF(cx + dx * t, cy + dy * t) to (dx to dy)
    }

    /** Elipse que envolve o retângulo do texto com folga; [grow] aumenta para o balão de grito. */
    private fun ellipseAround(text: RectF, pad: Float, grow: Float): RectF {
        val a = (text.width() / 2 * 1.36f + pad * 0.7f) * grow
        val b = (text.height() / 2 * 1.42f + pad * 0.75f) * (if (grow > 1f) grow * 1.08f else 1f)
        return RectF(text.centerX() - a, text.centerY() - b, text.centerX() + a, text.centerY() + b)
    }

    /** Corpo do balão (sem o rabinho) para cada estilo. */
    private fun balloonBody(kind: TextKind, body: RectF, textPx: Float): Path {
        val cx = body.centerX(); val cy = body.centerY()
        val a = body.width() / 2; val b = body.height() / 2
        return when (kind) {
            TextKind.THOUGHT -> cloud(body, textPx)
            TextKind.OVAL -> Path().apply { addOval(body, Path.Direction.CW) }
            TextKind.SQUARE -> Path().apply { addRoundRect(body, textPx * 0.18f, textPx * 0.18f, Path.Direction.CW) }
            TextKind.WAVY -> Path().apply {
                // Contorno tremido: elipse com ondinhas.
                val waves = max(10, ((a + b) * 1.6f / (textPx * 0.75f)).toInt())
                val n = waves * 12
                for (i in 0..n) {
                    val t = (2 * Math.PI * i / n).toFloat()
                    val f = 1f + 0.05f * sin(waves * t)
                    val x = cx + a * f * cos(t); val y = cy + b * f * sin(t)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            TextKind.SHOUT -> Path().apply {
                // Explosão: pontas alternando raio externo e interno, com leve irregularidade.
                val spikes = max(12, ((a + b) / (textPx * 0.42f)).toInt())
                for (i in 0 until spikes * 2) {
                    val t = (Math.PI * i / spikes).toFloat()
                    val f = if (i % 2 == 0) 1f + ((i * 53) % 5) / 5f * 0.14f else 0.76f + ((i * 37) % 7) / 7f * 0.06f
                    val x = cx + a * f * cos(t); val y = cy + b * f * sin(t)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            else -> {
                val r = min(body.height() / 2, textPx * 1.1f)
                Path().apply { addRoundRect(body, r, r, Path.Direction.CW) }
            }
        }
    }

    /** Ponta do balão no quadro (0–1), para desenhar a alça de arrastar; null se não for balão. */
    fun tailTipAbsolute(item: TextItem): PointF? {
        if (!item.kind.isBalloon) return null
        if (item.tailX != null && item.tailY != null) return PointF(item.tailX, item.tailY)
        val l = layout(item, 1f)
        val body = l.bubbleBody ?: return null
        val local = tailTip(item, 1f, body, item.size)
        val a = Math.toRadians(item.rotation.toDouble())
        return PointF(
            (item.x + local.x * cos(a) - local.y * sin(a)).toFloat(),
            (item.y + local.x * sin(a) + local.y * cos(a)).toFloat(),
        )
    }

    /**
     * Ponta do balão numa direção pronta ([ux], [uy] em -1, 0 ou 1; ex.: -1,1 = embaixo à esquerda),
     * em coordenadas do quadro (0–1).
     */
    fun tailPreset(item: TextItem, ux: Int, uy: Int): PointF {
        val base = item.copy(tailX = null, tailY = null)
        val body = layout(base, 1f).bubbleBody ?: RectF(-0.1f, -0.05f, 0.1f, 0.05f)
        val t = item.size
        val lx = when {
            ux < 0 && uy == 0 -> body.left - t * 1.1f
            ux > 0 && uy == 0 -> body.right + t * 1.1f
            ux < 0 -> body.centerX() - body.width() * 0.42f
            ux > 0 -> body.centerX() + body.width() * 0.42f
            else -> body.centerX()
        }
        val ly = when {
            uy > 0 -> body.bottom + t * 0.95f
            uy < 0 -> body.top - t * 0.95f
            else -> body.centerY() + body.height() * 0.15f
        }
        val a = Math.toRadians(item.rotation.toDouble())
        return PointF(
            (item.x + lx * cos(a) - ly * sin(a)).toFloat().coerceIn(0f, 1f),
            (item.y + lx * sin(a) + ly * cos(a)).toFloat().coerceIn(0f, 1f),
        )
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

    /** Desenha só um texto/balão; usado também nas miniaturas de estilo. */
    fun drawTextItem(canvas: Canvas, size: Float, item: TextItem) = drawText(canvas, size, item)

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
            else -> if (item.kind.isBalloon) l.bubble?.let {
                when (item.kind) {
                    TextKind.SHOUT -> shapeStroke.strokeWidth = textPx * 0.12f
                    TextKind.WHISPER -> {
                        shapeStroke.strokeWidth = textPx * 0.07f
                        shapeStroke.strokeCap = Paint.Cap.ROUND
                        shapeStroke.pathEffect = DashPathEffect(floatArrayOf(textPx * 0.22f, textPx * 0.2f), 0f)
                    }
                    else -> Unit
                }
                canvas.drawPath(it, shapeFill)
                canvas.drawPath(it, shapeStroke)
            }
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
