package br.com.arsoftwaredevelopment.stivestickers.ui.editor

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.image.isBalloon
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.image.StickerRenderer
import br.com.arsoftwaredevelopment.stivestickers.image.StickerSpec
import br.com.arsoftwaredevelopment.stivestickers.image.TextFont
import br.com.arsoftwaredevelopment.stivestickers.image.TextItem
import br.com.arsoftwaredevelopment.stivestickers.image.TextKind
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopChip
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ------------------------------------------------------------------------------------
// Quadro de composição: imagem + textos, com seleção por toque
// ------------------------------------------------------------------------------------

/**
 * Prévia da figurinha. Tocar num texto o seleciona; arrastar, fazer pinça e girar com dois
 * dedos ajusta o item tocado (texto ou imagem). O X vermelho do texto selecionado o exclui.
 * [selectedId] null = imagem selecionada.
 */
@Composable
internal fun ComposeStage(
    layer: android.graphics.Bitmap?,
    spec: StickerSpec,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onSpec: (StickerSpec) -> Unit,
    modifier: Modifier,
    lockImageRotation: Boolean = false,
) {
    val currentSpec by rememberUpdatedState(spec)
    val currentSel by rememberUpdatedState(selectedId)
    val select by rememberUpdatedState(onSelect)
    val update by rememberUpdatedState(onSpec)
    Box(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .stickerBackground()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat()
                        var s = currentSpec
                        // Toque no X do texto selecionado: exclui.
                        val sel = s.texts.firstOrNull { it.id == currentSel }
                        if (sel != null) {
                            val h = deleteHandle(sel, w)
                            if (hypot(down.position.x - h.x, down.position.y - h.y) <= 22.dp.toPx()) {
                                down.consume()
                                update(s.copy(texts = s.texts.filterNot { it.id == sel.id }))
                                select(null)
                                do { val e = awaitPointerEvent() } while (e.changes.any { it.pressed })
                                return@awaitEachGesture
                            }
                        }
                        // Alça da ponta do balão: arrastar muda a direção do rabinho.
                        val tip = sel?.let { StickerRenderer.tailTipAbsolute(it) }
                        if (sel != null && tip != null &&
                            hypot(down.position.x - tip.x * w, down.position.y - tip.y * w) <= 26.dp.toPx()
                        ) {
                            down.consume()
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed) break
                                val nx = (c.position.x / w).coerceIn(0f, 1f)
                                val ny = (c.position.y / w).coerceIn(0f, 1f)
                                s = s.copy(texts = s.texts.map { if (it.id == sel.id) it.copy(tailX = nx, tailY = ny) else it })
                                update(s)
                                c.consume()
                            }
                            return@awaitEachGesture
                        }
                        val target = StickerRenderer.hitText(s, w, down.position.x, down.position.y, 10.dp.toPx())?.id
                        if (target != currentSel) select(target)
                        var moving = false
                        var travel = Offset.Zero
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.none { it.pressed }) break
                            val zoom = ev.calculateZoom()
                            val rot = ev.calculateRotation()
                            val pan = ev.calculatePan()
                            if (!moving) {
                                travel += pan
                                moving = travel.getDistance() > viewConfiguration.touchSlop || abs(zoom - 1f) > 0.02f || abs(rot) > 2f
                            }
                            if (!moving) continue
                            s = if (target == null) s.copy(
                                offsetX = (s.offsetX + pan.x / w).coerceIn(-1f, 1f),
                                offsetY = (s.offsetY + pan.y / w).coerceIn(-1f, 1f),
                                scale = (s.scale * zoom).coerceIn(0.15f, 5f),
                                rotation = if (lockImageRotation) 0f else s.rotation + rot,
                            ) else s.copy(texts = s.texts.map {
                                if (it.id != target) it else it.copy(
                                    x = (it.x + pan.x / w).coerceIn(0f, 1f),
                                    y = (it.y + pan.y / w).coerceIn(0f, 1f),
                                    size = (it.size * zoom).coerceIn(0.04f, 0.4f),
                                    rotation = it.rotation + rot,
                                )
                            })
                            update(s)
                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                }
        ) {
            drawIntoCanvas { c ->
                val canvas = c.nativeCanvas
                StickerRenderer.draw(canvas, size.width, layer, spec)
                spec.texts.firstOrNull { it.id == selectedId && it.text.isNotBlank() }?.let { item ->
                    drawSelection(canvas, item, size.width, density)
                }
            }
        }
        if (layer == null) CircularProgressIndicator(Modifier.align(Alignment.Center))
    }
}

/** Centro do botão de excluir (canto superior direito da área do texto, já girado). */
private fun deleteHandle(item: TextItem, size: Float): Offset {
    val b = StickerRenderer.layout(item, size).bounds
    val a = Math.toRadians(item.rotation.toDouble())
    val lx = b.right
    val ly = b.top
    return Offset(
        (item.x * size + lx * cos(a) - ly * sin(a)).toFloat(),
        (item.y * size + lx * sin(a) + ly * cos(a)).toFloat(),
    )
}

private fun drawSelection(canvas: android.graphics.Canvas, item: TextItem, size: Float, density: Float) {
    val b = RectF(StickerRenderer.layout(item, size).bounds).apply { inset(-4 * density, -4 * density) }
    canvas.save()
    canvas.translate(item.x * size, item.y * size)
    canvas.rotate(item.rotation)
    val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3.5f * density; color = 0x99000000.toInt()
    }
    val light = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1.8f * density; color = android.graphics.Color.WHITE
        pathEffect = DashPathEffect(floatArrayOf(8 * density, 5 * density), 0f)
    }
    canvas.drawRoundRect(b, 6 * density, 6 * density, dark)
    canvas.drawRoundRect(b, 6 * density, 6 * density, light)
    // Botão excluir
    val r = 11 * density
    canvas.drawCircle(b.right + 4 * density, b.top - 4 * density, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Brand.Coral.toArgb() })
    canvas.drawCircle(b.right + 4 * density, b.top - 4 * density, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2 * density; color = Brand.Ink.toArgb()
    })
    val x = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2.2f * density; color = android.graphics.Color.WHITE; strokeCap = Paint.Cap.ROUND }
    val cx = b.right + 4 * density
    val cy = b.top - 4 * density
    val d = 4.5f * density
    canvas.drawLine(cx - d, cy - d, cx + d, cy + d, x)
    canvas.drawLine(cx - d, cy + d, cx + d, cy - d, x)
    canvas.restore()
    // Alça da ponta do balão
    StickerRenderer.tailTipAbsolute(item)?.let { t ->
        val tx = t.x * size; val ty = t.y * size
        canvas.drawCircle(tx, ty, 11 * density, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Brand.Lemon.toArgb() })
        canvas.drawCircle(tx, ty, 11 * density, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2.5f * density; color = Brand.Ink.toArgb()
        })
        canvas.drawCircle(tx, ty, 3 * density, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Brand.Ink.toArgb() })
    }
}

// ------------------------------------------------------------------------------------
// Controles: camadas, ferramentas de texto e de imagem
// ------------------------------------------------------------------------------------

/** Novo texto ou balão, posicionado para não cair em cima dos anteriores. */
internal fun newTextItem(spec: StickerSpec, text: String, balloon: Boolean): TextItem {
    val id = (spec.texts.maxOfOrNull { it.id } ?: 0L) + 1
    val n = spec.texts.size
    return if (balloon) TextItem(
        id = id, text = text, x = 0.5f, y = (0.2f + n * 0.07f).coerceAtMost(0.8f), size = 0.085f,
        color = android.graphics.Color.BLACK, accent = android.graphics.Color.WHITE, kind = TextKind.BUBBLE,
    ) else TextItem(id = id, text = text, y = (0.84f - n * 0.1f).coerceAtLeast(0.12f))
}

/** Direções prontas para a ponta do balão (seta e direção x,y). */
private val TAIL_PRESETS = listOf(
    "↙" to (-1 to 1), "↓" to (0 to 1), "↘" to (1 to 1), "←" to (-1 to 0),
    "→" to (1 to 0), "↖" to (-1 to -1), "↑" to (0 to -1), "↗" to (1 to -1),
)

private val TextKind.boxed get() = this == TextKind.BOX || isBalloon

/** Troca o estilo; ao passar entre "letras" e "caixa/balão", usa as cores padrão do grupo. */
private fun TextItem.withKind(k: TextKind): TextItem {
    val wasBoxed = kind.boxed
    val isBoxed = k.boxed
    return when {
        wasBoxed == isBoxed -> copy(kind = k)
        isBoxed -> copy(kind = k, color = android.graphics.Color.BLACK, accent = android.graphics.Color.WHITE)
        else -> copy(kind = k, color = android.graphics.Color.WHITE, accent = android.graphics.Color.BLACK)
    }
}

/** Linha de camadas: Imagem, cada texto e os botões para adicionar texto ou balão. */
@Composable
internal fun LayerRow(
    spec: StickerSpec,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onAdd: (balloon: Boolean) -> Unit,
    showImage: Boolean = true,
) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showImage) {
            PopChip(
                selected = selectedId == null, onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.move_image)) },
                leadingIcon = { Icon(Icons.Rounded.Image, null, Modifier.size(18.dp)) },
            )
        }
        spec.texts.forEach { t ->
            PopChip(
                selected = selectedId == t.id, onClick = { onSelect(t.id) },
                label = { Text(t.text.lines().first().take(14).ifBlank { "…" }, maxLines = 1) },
                leadingIcon = {
                    Icon(if (t.kind.isBalloon) Icons.Rounded.AddComment else Icons.Rounded.TextFields, null, Modifier.size(18.dp))
                },
            )
        }
        PopChip(
            selected = false, onClick = { onAdd(false) },
            label = { Text(stringResource(R.string.add_text_short)) },
            leadingIcon = { Icon(Icons.Rounded.TextFields, null, Modifier.size(18.dp), tint = Brand.Coral) },
        )
        PopChip(
            selected = false, onClick = { onAdd(true) },
            label = { Text(stringResource(R.string.add_balloon)) },
            leadingIcon = { Icon(Icons.Rounded.AddComment, null, Modifier.size(18.dp), tint = Brand.Coral) },
        )
    }
}

/** Ferramentas do texto selecionado: conteúdo, estilo, fonte, cores, tamanho, giro, excluir. */
@Composable
internal fun TextTools(
    item: TextItem,
    onChange: (TextItem) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            PopChip(
                selected = true, onClick = onEdit,
                label = { Text(stringResource(R.string.edit_text)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp)) },
            )
            TextButton(onClick = onDuplicate) {
                Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp)); Text("  " + stringResource(R.string.duplicate))
            }
            TextButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp), tint = Brand.Coral)
                Text("  " + stringResource(R.string.delete), color = Brand.Coral)
            }
        }

        Label(R.string.text_style)
        ChipRow(
            TextKind.entries.filterNot { it.isBalloon },
            selected = item.kind,
            label = { stringResource(kindLabel(it)) },
        ) { onChange(item.withKind(it)) }
        Label(R.string.balloon_style)
        BalloonGallery(item) { onChange(item.withKind(it)) }

        Label(R.string.text_font)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextFont.entries.forEach { f ->
                PopChip(
                    selected = item.font == f, onClick = { onChange(item.copy(font = f)) },
                    label = {
                        Text(
                            stringResource(
                                when (f) {
                                    TextFont.BOLD -> R.string.font_bold
                                    TextFont.HEAVY -> R.string.font_heavy
                                    TextFont.CONDENSED -> R.string.font_condensed
                                    TextFont.SERIF -> R.string.font_serif
                                    TextFont.MONO -> R.string.font_mono
                                    TextFont.HAND -> R.string.font_hand
                                }
                            ),
                            fontFamily = FontFamily(StickerRenderer.typeface(f)),
                        )
                    },
                )
            }
            PopChip(
                selected = item.italic, onClick = { onChange(item.copy(italic = !item.italic)) },
                label = { Text(stringResource(R.string.font_italic), fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) },
            )
        }

        Label(R.string.text_color)
        ColorRow(Color(item.color)) { onChange(item.copy(color = it.toArgb())) }
        val accentLabel = when (item.kind) {
            TextKind.OUTLINE -> R.string.accent_outline
            TextKind.SHADOW -> R.string.accent_shadow
            TextKind.BOX -> R.string.accent_box
            TextKind.PLAIN -> null
            else -> R.string.accent_bubble
        }
        if (accentLabel != null) {
            Label(accentLabel)
            ColorRow(Color(item.accent)) { onChange(item.copy(accent = it.toArgb())) }
        }
        if (item.kind.isBalloon) {
            Label(R.string.bubble_tail)
            Text(
                stringResource(R.string.bubble_tail_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TAIL_PRESETS.forEach { (arrow, dir) ->
                    PopChip(
                        selected = false,
                        onClick = {
                            val t = StickerRenderer.tailPreset(item, dir.first, dir.second)
                            onChange(item.copy(tailX = t.x, tailY = t.y))
                        },
                        label = { Text(arrow, style = MaterialTheme.typography.titleMedium) },
                    )
                }
            }
        }

        Label(R.string.text_size)
        Slider(value = item.size, onValueChange = { onChange(item.copy(size = it)) }, valueRange = 0.04f..0.3f)
        Label(R.string.rotate)
        Slider(
            value = normalizeAngle(item.rotation), onValueChange = { onChange(item.copy(rotation = snapAngle(it))) },
            valueRange = -180f..180f,
        )
    }
}

private fun kindLabel(k: TextKind) = when (k) {
    TextKind.OUTLINE -> R.string.style_outline
    TextKind.SHADOW -> R.string.style_shadow
    TextKind.PLAIN -> R.string.style_plain
    TextKind.BOX -> R.string.style_box
    TextKind.BUBBLE -> R.string.style_bubble
    TextKind.OVAL -> R.string.style_oval
    TextKind.SQUARE -> R.string.style_square
    TextKind.SHOUT -> R.string.style_shout
    TextKind.WHISPER -> R.string.style_whisper
    TextKind.WAVY -> R.string.style_wavy
    TextKind.THOUGHT -> R.string.style_thought
}

/** Galeria de formatos de balão, cada um desenhado em miniatura com as cores do texto. */
@Composable
private fun BalloonGallery(item: TextItem, onPick: (TextKind) -> Unit) {
    val ink = popInk()
    // Fora de balão, as miniaturas usam as cores padrão de balão (texto preto em fundo branco).
    val fg = if (item.kind.isBalloon) item.color else android.graphics.Color.BLACK
    val bg = if (item.kind.isBalloon) item.accent else android.graphics.Color.WHITE
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextKind.entries.filter { it.isBalloon }.forEach { k ->
            val sel = item.kind == k
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) Brand.Lemon.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) ink else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .clickable { onPick(k) }
                        .drawBehind {
                            val preview = TextItem(
                                id = 0, text = "Olá!", x = 0.54f, y = 0.4f, size = 0.16f,
                                color = fg, accent = bg, kind = k, font = item.font, italic = item.italic,
                                tailX = 0.3f, tailY = 0.86f,
                            )
                            drawIntoCanvas { StickerRenderer.drawTextItem(it.nativeCanvas, size.minDimension, preview) }
                        },
                )
                Text(
                    stringResource(kindLabel(k)),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** Ajustes da imagem: tamanho (zoom), giro e posição. */
@Composable
internal fun ImageTools(spec: StickerSpec, onSpec: (StickerSpec) -> Unit, allowRotation: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label(R.string.image_size)
        Slider(value = spec.scale.coerceIn(0.2f, 4f), onValueChange = { onSpec(spec.copy(scale = it)) }, valueRange = 0.2f..4f)
        if (allowRotation) {
            Label(R.string.rotate)
            Slider(
                value = normalizeAngle(spec.rotation), onValueChange = { onSpec(spec.copy(rotation = snapAngle(it))) },
                valueRange = -180f..180f,
            )
        }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            TextButton(onClick = { onSpec(spec.copy(offsetX = 0f, offsetY = 0f)) }) {
                Icon(Icons.Rounded.CenterFocusStrong, null, Modifier.size(18.dp)); Text("  " + stringResource(R.string.image_center))
            }
            if (allowRotation) {
                TextButton(onClick = { onSpec(spec.copy(rotation = normalizeAngle(spec.rotation + 90f))) }) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, null, Modifier.size(18.dp)); Text("  " + stringResource(R.string.rotate_90))
                }
            }
            TextButton(onClick = { onSpec(spec.copy(offsetX = 0f, offsetY = 0f, scale = 1f, rotation = 0f)) }) {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp)); Text("  " + stringResource(R.string.image_reset))
            }
        }
    }
}

@Composable
private fun Label(res: Int) {
    Text(stringResource(res), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> ChipRow(options: List<T>, selected: T, label: @Composable (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> PopChip(selected = o == selected, onClick = { onPick(o) }, label = { Text(label(o)) }) }
    }
}

private fun normalizeAngle(a: Float): Float {
    var x = a % 360f
    if (x > 180f) x -= 360f
    if (x < -180f) x += 360f
    return x
}

/** Gruda em 0°, ±90° e 180° quando passa perto, para alinhar fácil. */
private fun snapAngle(a: Float): Float {
    for (t in floatArrayOf(-180f, -90f, 0f, 90f, 180f)) if (abs(a - t) < 4f) return t
    return a
}

/** Diálogo para digitar ou editar um texto (várias linhas). */
@Composable
internal fun TextDialog(initial: String, balloon: Boolean = false, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initial.isNotBlank()) R.string.edit_text else if (balloon) R.string.add_balloon_title else R.string.add_text))
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { if (it.length <= 120) value = it },
                placeholder = { Text(stringResource(R.string.text_hint)) },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Texto sendo criado ([id] null) ou editado. */
internal data class TextEdit(val id: Long?, val balloon: Boolean = false)

/** Mostra o diálogo de [edit] e aplica o resultado em [spec]. */
@Composable
internal fun TextEditHost(
    edit: TextEdit?,
    spec: StickerSpec,
    onSpec: (StickerSpec) -> Unit,
    onSelect: (Long?) -> Unit,
    onDone: () -> Unit,
) {
    if (edit == null) return
    val existing = spec.texts.firstOrNull { it.id == edit.id }
    TextDialog(initial = existing?.text.orEmpty(), balloon = edit.balloon, onDismiss = onDone) { txt ->
        if (existing != null) {
            onSpec(spec.copy(texts = spec.texts.map { if (it.id == existing.id) it.copy(text = txt) else it }))
        } else {
            val item = newTextItem(spec, txt, edit.balloon)
            onSpec(spec.copy(texts = spec.texts + item))
            onSelect(item.id)
        }
        onDone()
    }
}

/**
 * Bloco de edição usado nos dois editores: linha de camadas e, abaixo, as ferramentas do
 * texto selecionado ou, com a imagem selecionada, [imageTools].
 */
@Composable
internal fun LayerTools(
    spec: StickerSpec,
    onSpec: (StickerSpec) -> Unit,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onEdit: (TextEdit) -> Unit,
    imageTools: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LayerRow(spec, selectedId, onSelect, onAdd = { onEdit(TextEdit(null, it)) })
        Text(
            stringResource(R.string.gesture_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val item = spec.texts.firstOrNull { it.id == selectedId }
        if (item != null) {
            TextTools(
                item = item,
                onChange = { n -> onSpec(spec.copy(texts = spec.texts.map { if (it.id == n.id) n else it })) },
                onEdit = { onEdit(TextEdit(item.id)) },
                onDuplicate = {
                    val c = item.copy(
                        id = (spec.texts.maxOfOrNull { it.id } ?: 0L) + 1,
                        x = (item.x + 0.05f).coerceAtMost(0.95f),
                        y = (item.y + 0.06f).coerceAtMost(0.95f),
                    )
                    onSpec(spec.copy(texts = spec.texts + c))
                    onSelect(c.id)
                },
                onDelete = { onSpec(spec.copy(texts = spec.texts.filterNot { it.id == item.id })); onSelect(null) },
            )
        } else {
            imageTools()
        }
    }
}
