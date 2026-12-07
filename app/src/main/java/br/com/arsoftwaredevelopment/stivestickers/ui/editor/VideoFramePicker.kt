package br.com.arsoftwaredevelopment.stivestickers.ui.editor

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

/** Formata milissegundos como m:ss.d (ex.: 0:03.2). */
internal fun formatClock(ms: Long): String {
    val tenths = (ms / 100) % 10
    val s = ms / 1000
    return String.format(Locale.ROOT, "%d:%02d.%d", s / 60, s % 60, tenths)
}

/**
 * Escolha de um quadro de vídeo (MP4 etc.) para virar figurinha estática.
 * Fecha [source] ao sair, seja confirmando ou cancelando.
 */
@Composable
internal fun VideoFramePicker(source: FrameSource, onPicked: (Bitmap) -> Unit, onDismiss: () -> Unit) {
    val lock = remember { Mutex() }
    var position by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }

    // Libera o leitor de vídeo só depois de qualquer leitura de quadro em andamento.
    fun close() {
        CoroutineScope(Dispatchers.IO).launch { lock.withLock { runCatching { source.close() } } }
    }

    LaunchedEffect(position) {
        loading = true
        if (frame != null) delay(180) // espera o dedo parar no slider
        val f = withContext(Dispatchers.IO) {
            lock.withLock { runCatching { source.frameAt(position.toLong()) }.getOrNull() }
        }
        if (f != null) frame = f
        loading = false
    }

    Dialog(
        onDismissRequest = { close(); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(20.dp)
                .pop(MaterialTheme.colorScheme.surfaceContainerLowest, popInk(), RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.frame_pick_title), style = MaterialTheme.typography.titleLarge)
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .stickerBackground()
                    .border(2.dp, popInk(), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                frame?.let {
                    Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Fit)
                }
                if (loading && frame == null) CircularProgressIndicator(Modifier.size(36.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Slider(
                    value = position,
                    onValueChange = { position = it },
                    valueRange = 0f..source.durationMs.toFloat().coerceAtLeast(1f),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    formatClock(position.toLong()),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(
                stringResource(R.string.frame_pick_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { close(); onDismiss() }) { Text(stringResource(R.string.cancel)) }
                Box(Modifier.weight(1f))
                PopButton(
                    text = stringResource(R.string.frame_pick_use),
                    icon = Icons.Rounded.Check,
                    enabled = frame != null,
                    onClick = {
                        val f = frame ?: return@PopButton
                        close()
                        onPicked(f)
                    },
                )
            }
        }
    }
}
