package br.com.arsoftwaredevelopment.stivestickers.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand

/** Cor do contorno e da sombra chapada (tinta no claro, creme no escuro). */
@Composable
fun popInk(): Color = MaterialTheme.colorScheme.onBackground

/**
 * Bloco "figurinha": sombra chapada deslocada + contorno grosso + preenchimento liso.
 * A sombra é desenhada fora dos limites; deixe [shadow] de espaço à direita e abaixo.
 */
fun Modifier.pop(
    fill: Color,
    ink: Color,
    shape: Shape = RoundedCornerShape(18.dp),
    shadow: Dp = 3.dp,
    stroke: Dp = 2.dp,
): Modifier = this
    .drawBehind {
        if (shadow > 0.dp) {
            val o = shadow.toPx()
            val outline = shape.createOutline(size, layoutDirection, this)
            translate(o, o) { drawOutline(outline, ink) }
        }
    }
    .clip(shape)
    .background(fill)
    .border(stroke, ink, shape)

/** Botão principal: amarelo-limão com contorno, que "afunda" ao ser pressionado. */
@Composable
fun PopButton(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = Brand.Lemon,
    content: Color = Brand.Ink,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
) {
    val ink = popInk()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shadow by animateDpAsState(if (pressed || !enabled) 0.dp else 3.dp, tween(90), label = "shadow")
    val fill = if (enabled) container else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (enabled) content else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    Row(
        modifier = modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .offset(x = 3.dp - shadow, y = 3.dp - shadow)
            .height(52.dp)
            .pop(fill, if (enabled) ink else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp), shadow)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.size(10.dp))
        }
        Text(text, color = fg, style = textStyle, maxLines = 1)
    }
}

/** Nome do app com um traço de marca-texto amarelo por trás. */
@Composable
fun Wordmark(text: String, style: TextStyle = MaterialTheme.typography.titleLarge, modifier: Modifier = Modifier) {
    Box(
        modifier.drawBehind {
            val h = size.height
            drawRoundRect(
                color = Brand.Lemon,
                topLeft = Offset(-4.dp.toPx(), h * 0.52f),
                size = androidx.compose.ui.geometry.Size(size.width + 8.dp.toPx(), h * 0.38f),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
        },
    ) {
        Text(text, style = style, color = MaterialTheme.colorScheme.onBackground)
    }
}

/** Pequena figurinha decorativa (emoji num recorte branco com contorno), levemente girada. */
@Composable
fun DecoSticker(emoji: String, rotation: Float, modifier: Modifier = Modifier, size: Dp = 46.dp) {
    Box(
        modifier
            .rotate(rotation)
            .size(size)
            .pop(Brand.White, Brand.Ink, RoundedCornerShape(size * 0.32f), shadow = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
    }
}

/** Ícone dentro de um bloco colorido com contorno (estados vazios, cabeçalhos). */
@Composable
fun PopIconBlock(icon: ImageVector, modifier: Modifier = Modifier, fill: Color = Brand.Lemon, size: Dp = 96.dp) {
    Box(
        modifier
            .padding(end = 4.dp, bottom = 4.dp)
            .size(size)
            .pop(fill, popInk(), RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = Brand.Ink, modifier = Modifier.size(size * 0.46f))
    }
}

/** Chip no estilo do app: contorno fino, limão quando selecionado. */
@Composable
fun PopChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val ink = popInk()
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            labelColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = Brand.Lemon,
            selectedLabelColor = Brand.Ink,
            selectedLeadingIconColor = Brand.Ink,
        ),
        border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
            enabled = enabled, selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = ink,
            borderWidth = 1.5.dp, selectedBorderWidth = 2.dp,
        ),
    )
}

/** Cabeçalho de seção com contador opcional. */
@Composable
fun SectionHeader(title: String, count: Int? = null, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        if (count != null) {
            Spacer(Modifier.size(8.dp))
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = Brand.Ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brand.Lemon)
                    .border(1.5.dp, popInk(), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 1.dp),
            )
        }
    }
}
