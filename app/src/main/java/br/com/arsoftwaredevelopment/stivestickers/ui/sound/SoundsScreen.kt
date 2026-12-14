package br.com.arsoftwaredevelopment.stivestickers.ui.sound

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.data.Sticker
import br.com.arsoftwaredevelopment.stivestickers.data.StickerPack
import br.com.arsoftwaredevelopment.stivestickers.ui.components.AnimatedStickerImage
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PackInfoDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PackPickerDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopIconBlock
import br.com.arsoftwaredevelopment.stivestickers.ui.components.SectionHeader
import br.com.arsoftwaredevelopment.stivestickers.ui.components.StickerImage
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.home.lastPublisher
import br.com.arsoftwaredevelopment.stivestickers.ui.home.saveLastPublisher
import br.com.arsoftwaredevelopment.stivestickers.ui.pack.StickerSheet
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand

private data class Item(val pack: StickerPack, val sticker: Sticker) {
    val key get() = pack.id + "/" + sticker.fileName
}

private val fullLine: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

/** Seção só das figurinhas com som: ouvir as de todos os pacotes e criar novas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundsScreen(
    /** Pacote cuja última figurinha acabou de ser criada para receber um som. */
    newStickerPack: String?,
    onNewStickerShown: () -> Unit,
    onBack: () -> Unit,
    onOpenPack: (String) -> Unit,
    onFromVideo: (packId: String) -> Unit,
    onFromPhoto: (packId: String) -> Unit,
    onExportVideo: () -> Unit,
) {
    val context = LocalContext.current
    val packs by PackRepository.packs.collectAsStateWithLifecycle()
    val all = remember(packs) { packs.flatMap { p -> p.stickers.map { Item(p, it) } } }
    val withSound = all.filter { it.sticker.soundFileName != null }
    val silent = all.filter { it.sticker.soundFileName == null }

    val player = rememberSoundPlayer()
    var playingKey by remember { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    // Pacote a escolher (true = animado, false = estático) e, depois, a criar.
    var pickPack by remember { mutableStateOf<Boolean?>(null) }
    var createPack by remember { mutableStateOf<Boolean?>(null) }
    var pickSticker by remember { mutableStateOf(false) }

    LaunchedEffect(newStickerPack) {
        val pack = newStickerPack?.let { PackRepository.get(it) } ?: return@LaunchedEffect
        pack.stickers.lastOrNull()?.let { editing = Item(pack, it).key }
        onNewStickerShown()
    }

    fun edit(item: Item) { player.stop(); editing = item.key }
    fun listen(item: Item) {
        val same = player.playing && playingKey == item.key
        player.stop()
        if (same) return
        val sound = item.sticker.soundFileName ?: return
        playingKey = item.key
        player.toggle(Uri.fromFile(PackRepository.stickerFile(item.pack.id, sound)))
    }
    fun start(animated: Boolean, packId: String) = if (animated) onFromVideo(packId) else onFromPhoto(packId)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sounds_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.widthIn(max = 1000.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = fullLine) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.sounds_create), style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val tile = Modifier.weight(1f).fillMaxHeight()
                            CreateTile(Icons.Rounded.VideoLibrary, Brand.Sky, stringResource(R.string.sounds_from_video), stringResource(R.string.sounds_from_video_hint), tile) { pickPack = true }
                            CreateTile(Icons.Rounded.AddAPhoto, Brand.Coral, stringResource(R.string.sounds_from_photo), stringResource(R.string.sounds_from_photo_hint), tile) { pickPack = false }
                            CreateTile(Icons.Rounded.LibraryMusic, Brand.Mint, stringResource(R.string.sounds_from_sticker), stringResource(R.string.sounds_from_sticker_hint), tile, enabled = silent.isNotEmpty()) { pickSticker = true }
                        }
                    }
                }
                item(span = fullLine) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SectionHeader(stringResource(R.string.sounds_yours), count = withSound.size.takeIf { it > 0 })
                        if (withSound.isNotEmpty()) Text(
                            stringResource(R.string.sounds_listen_hint),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (withSound.isEmpty()) {
                    item(span = fullLine) { EmptySounds() }
                } else {
                    items(withSound, key = { it.key }) { item ->
                        SoundTile(
                            item, playing = player.playing && playingKey == item.key,
                            onListen = { listen(item) }, onEdit = { edit(item) },
                        )
                    }
                }
                item(span = fullLine) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onExportVideo).padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.snd_export_instead), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.snd_export_instead_hint),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    pickPack?.let { animated ->
        PackPickerDialog(
            title = stringResource(R.string.snd_pick_pack),
            packs = packs.filter { it.animated == animated && !it.isFull },
            onNewPack = { pickPack = null; createPack = animated },
            onPick = { pickPack = null; start(animated, it.id) },
            onDismiss = { pickPack = null },
        )
    }
    createPack?.let { animated ->
        PackInfoDialog(
            title = stringResource(R.string.new_pack),
            confirmLabel = stringResource(R.string.create),
            initialName = "",
            initialPublisher = lastPublisher(context),
            onDismiss = { createPack = null },
            onConfirm = { name, publisher, _ ->
                saveLastPublisher(context, publisher)
                createPack = null
                start(animated, PackRepository.createPack(name, publisher, animated).id)
            },
        )
    }
    if (pickSticker) SilentStickerPicker(silent, onDismiss = { pickSticker = false }, onPick = { pickSticker = false; edit(it) })

    all.firstOrNull { it.key == editing }?.let { item ->
        StickerSheet(
            pack = item.pack, sticker = item.sticker,
            onDismiss = { editing = null },
            onOpenPack = { editing = null; onOpenPack(item.pack.id) },
        )
    }
}

@Composable
private fun CreateTile(
    icon: ImageVector, color: Color, title: String, hint: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit,
) {
    val faded = if (enabled) 1f else 0.45f
    Column(
        modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .pop(MaterialTheme.colorScheme.surfaceContainerLowest, popInk(), RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = faded))
                .border(2.dp, popInk().copy(alpha = faded), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Brand.Ink, modifier = Modifier.size(22.dp)) }
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = faded))
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = faded))
    }
}

@Composable
private fun SoundTile(item: Item, playing: Boolean, onListen: () -> Unit, onEdit: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val file = PackRepository.stickerFile(item.pack.id, item.sticker.fileName)
    Column {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).stickerBackground()
                .border(if (playing) 3.dp else 1.5.dp, if (playing) Brand.Mint else MaterialTheme.colorScheme.outlineVariant, shape)
                .clickable(onClickLabel = stringResource(if (playing) R.string.snd_stop else R.string.snd_listen), onClick = onListen),
        ) {
            // A animada só se mexe enquanto toca, como no WhatsApp.
            if (playing && item.pack.animated) AnimatedStickerImage(file, Modifier.fillMaxSize())
            else StickerImage(file, Modifier.fillMaxSize())
            Badge(
                if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, Brand.Mint,
                Modifier.align(Alignment.BottomStart).padding(6.dp).size(28.dp),
            )
            Box(
                Modifier.align(Alignment.TopEnd).size(44.dp).clickable(onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) {
                Badge(Icons.Rounded.Edit, stringResource(R.string.sounds_edit), MaterialTheme.colorScheme.surfaceContainerLowest, Modifier.size(26.dp), MaterialTheme.colorScheme.onSurface)
            }
        }
        Text(
            item.pack.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        )
    }
}

@Composable
private fun Badge(icon: ImageVector, label: String?, fill: Color, modifier: Modifier, tint: Color = Brand.Ink) {
    Box(modifier.clip(CircleShape).background(fill).border(2.dp, popInk(), CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun EmptySounds() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PopIconBlock(Icons.Rounded.GraphicEq, fill = Brand.Mint)
        Text(stringResource(R.string.sounds_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.sounds_empty_text),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}

/** Figurinhas prontas que ainda não têm som. */
@Composable
private fun SilentStickerPicker(stickers: List<Item>, onDismiss: () -> Unit, onPick: (Item) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sounds_pick_sticker)) },
        text = {
            LazyVerticalGrid(
                GridCells.Adaptive(80.dp), Modifier.height(340.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(stickers, key = { it.key }) { item ->
                    StickerImage(
                        PackRepository.stickerFile(item.pack.id, item.sticker.fileName),
                        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).stickerBackground().clickable { onPick(item) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
