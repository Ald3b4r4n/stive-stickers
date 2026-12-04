package br.com.arsoftwaredevelopment.stivestickers.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Cache simples de miniaturas lidas do disco. */
object BitmapCache {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun load(file: File): Bitmap? {
        val key = file.absolutePath + ":" + file.lastModified()
        cache.get(key)?.let { return it }
        val bmp = br.com.arsoftwaredevelopment.stivestickers.image.ImageUtils.decodeStickerFile(file) ?: return null
        cache.put(key, bmp)
        return bmp
    }
}

@Composable
fun rememberFileBitmap(file: File?): Bitmap? {
    val state by produceState<Bitmap?>(initialValue = null, file?.absolutePath) {
        value = file?.let { withContext(Dispatchers.IO) { BitmapCache.load(it) } }
    }
    return state
}

/** Fundo xadrez que indica transparência. */
fun Modifier.checkerboard(cell: Dp = 10.dp, light: Color, dark: Color): Modifier = drawBehind {
    val c = cell.toPx()
    drawRect(light)
    val cols = (size.width / c).toInt() + 1
    val rows = (size.height / c).toInt() + 1
    for (y in 0 until rows) for (x in 0 until cols) {
        if ((x + y) % 2 == 1) drawRect(dark, Offset(x * c, y * c), Size(c, c))
    }
}

@Composable
fun Modifier.stickerBackground(): Modifier {
    val dark = MaterialTheme.colorScheme.surfaceContainerHigh
    val light = MaterialTheme.colorScheme.surfaceContainer
    return checkerboard(8.dp, light, dark)
}

@Composable
fun StickerImage(file: File?, modifier: Modifier = Modifier) {
    val bmp = rememberFileBitmap(file)
    Box(modifier, contentAlignment = Alignment.Center) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.padding(6.dp),
            )
        }
    }
}

@Composable
fun GradientButton(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brand.gradient)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
        }
        Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun PackInfoDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialPublisher: String,
    onDismiss: () -> Unit,
    /** null = não mostra a escolha; true/false = valor inicial do tipo "animado". */
    animatedOption: Boolean? = null,
    onConfirm: (name: String, publisher: String, animated: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var publisher by remember { mutableStateOf(initialPublisher) }
    var animated by remember { mutableStateOf(animatedOption ?: false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 128) name = it },
                    label = { Text(stringResource(R.string.pack_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = publisher,
                    onValueChange = { if (it.length <= 128) publisher = it },
                    label = { Text(stringResource(R.string.pack_author)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (animatedOption != null) {
                    Text(stringResource(R.string.pack_type), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.FilterChip(
                            selected = !animated, onClick = { animated = false },
                            label = { Text(stringResource(R.string.pack_type_static)) },
                        )
                        androidx.compose.material3.FilterChip(
                            selected = animated, onClick = { animated = true },
                            label = { Text(stringResource(R.string.pack_type_animated)) },
                        )
                    }
                    Text(
                        stringResource(R.string.pack_type_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && publisher.isNotBlank(),
                onClick = { onConfirm(name, publisher, animated) },
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String?,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = message?.let { { Text(it) } },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Exibe a figurinha animada (Android 9+); em versões antigas mostra o 1º quadro. */
@Composable
fun AnimatedStickerImage(file: File?, modifier: Modifier = Modifier) {
    if (file == null || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) {
        StickerImage(file, modifier); return
    }
    val key = file.absolutePath + ":" + file.lastModified()
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            android.widget.ImageView(ctx).apply {
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                val pad = (6 * ctx.resources.displayMetrics.density).toInt()
                setPadding(pad, pad, pad, pad)
            }
        },
        update = { iv ->
            if (iv.tag != key) {
                iv.tag = key
                runCatching {
                    val d = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(file))
                    iv.setImageDrawable(d)
                    (d as? android.graphics.drawable.AnimatedImageDrawable)?.start()
                }
            }
        },
        modifier = modifier,
    )
}

/** Escolha de pacote (com opção de criar um novo). */
@Composable
fun PackPickerDialog(
    title: String,
    packs: List<br.com.arsoftwaredevelopment.stivestickers.data.StickerPack>,
    onNewPack: () -> Unit,
    onPick: (br.com.arsoftwaredevelopment.stivestickers.data.StickerPack) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(Modifier.height(320.dp)) {
                item {
                    androidx.compose.material3.ListItem(
                        headlineContent = { Text(stringResource(R.string.new_pack)) },
                        leadingContent = { Icon(Icons.Rounded.Add, null) },
                        modifier = Modifier.clickable(onClick = onNewPack),
                    )
                }
                items(packs.size) { i ->
                    val p = packs[i]
                    androidx.compose.material3.ListItem(
                        headlineContent = { Text(p.name, maxLines = 1) },
                        supportingContent = {
                            Text(androidx.compose.ui.res.pluralStringResource(R.plurals.stickers_count, p.stickers.size, p.stickers.size))
                        },
                        leadingContent = {
                            StickerImage(
                                p.trayFileName?.let { br.com.arsoftwaredevelopment.stivestickers.data.PackRepository.stickerFile(p.id, it) },
                                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).stickerBackground(),
                            )
                        },
                        modifier = Modifier.clickable { onPick(p) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
