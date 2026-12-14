package br.com.arsoftwaredevelopment.stivestickers.ui.home

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.foundation.layout.IntrinsicSize

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.LaunchedEffect
import br.com.arsoftwaredevelopment.stivestickers.update.UpdateChecker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.data.StickerPack
import br.com.arsoftwaredevelopment.stivestickers.ui.components.DecoSticker
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopIconBlock
import br.com.arsoftwaredevelopment.stivestickers.ui.components.SectionHeader
import br.com.arsoftwaredevelopment.stivestickers.ui.components.Wordmark
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PackInfoDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PackPickerDialog
import androidx.compose.material.icons.rounded.VideoLibrary
import br.com.arsoftwaredevelopment.stivestickers.ui.components.StickerImage
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand

private const val PREFS = "stive_prefs"
private const val KEY_PUBLISHER = "last_publisher"
private const val KEY_LAST_UPDATE_CHECK = "last_update_check"

fun lastPublisher(context: Context): String =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PUBLISHER, "") ?: ""

fun saveLastPublisher(context: Context, value: String) =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_PUBLISHER, value).apply()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    sharedImage: Uri?,
    /** true quando a mídia recebida é vídeo/GIF (vai para um pacote animado). */
    sharedIsAnimated: Boolean,
    onSharedImageConsumed: () -> Unit,
    onOpenPack: (String) -> Unit,
    onCreateSticker: (packId: String, media: Uri?, animated: Boolean) -> Unit,
    onSearchGifs: () -> Unit,
    /** Pacote que recebe a figurinha com som; null = só preparar o vídeo na galeria. */
    onSoundSticker: (packId: String?) -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    val packs by PackRepository.packs.collectAsStateWithLifecycle()
    val updateStatus by UpdateChecker.latest.collectAsStateWithLifecycle()
    // Verificação automática discreta (no máximo a cada 6 horas).
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0)
        if (UpdateChecker.latest.value == null && System.currentTimeMillis() - last > 6 * 3600_000L) {
            if (UpdateChecker.check() !is UpdateChecker.Status.Error) {
                prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, System.currentTimeMillis()).apply()
            }
        }
    }
    var showCreate by remember { mutableStateOf(false) }
    // Quando o pacote é criado a partir de uma imagem compartilhada, abre direto o editor.
    var createForShared by remember { mutableStateOf(false) }
    var pickForSound by remember { mutableStateOf(false) }
    var createForSound by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Wordmark(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onAbout) {
                        Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.about))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 168.dp),
                modifier = Modifier.widthIn(max = 1200.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HeroCard(onNewPack = { createForShared = false; showCreate = true })
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    QuickActions(onSearchGifs = onSearchGifs, onSoundSticker = { pickForSound = true })
                }
                (updateStatus as? UpdateChecker.Status.Available)?.let { av ->
                    item(span = { GridItemSpan(maxLineSpan) }) { UpdateBanner(av.release.version, onAbout) }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(
                        stringResource(R.string.home_title),
                        count = packs.size.takeIf { it > 0 },
                        modifier = Modifier.padding(top = 8.dp, start = 2.dp),
                    )
                }
                if (packs.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { EmptyState() }
                } else {
                    items(packs, key = { it.id }) { pack ->
                        PackCard(pack, onClick = { onOpenPack(pack.id) })
                    }
                }
            }
        }
    }

    if (showCreate) {
        PackInfoDialog(
            title = stringResource(R.string.new_pack),
            confirmLabel = stringResource(R.string.create),
            initialName = "",
            initialPublisher = lastPublisher(context),
            onDismiss = { showCreate = false; createForShared = false; createForSound = false },
            // Vídeo/GIF recebido: pode virar pacote animado (padrão) ou estático (escolhe um quadro).
            // Foto recebida: o pacote só pode ser estático.
            animatedOption = when {
                createForSound -> null
                !createForShared -> false
                sharedIsAnimated -> true
                else -> null
            },
            onConfirm = { name, publisher, animatedChoice ->
                saveLastPublisher(context, publisher)
                val animated = if (createForSound) true else if (createForShared && !sharedIsAnimated) false else animatedChoice
                val pack = PackRepository.createPack(name, publisher, animated)
                showCreate = false
                if (createForSound) {
                    createForSound = false
                    onSoundSticker(pack.id)
                } else if (createForShared && sharedImage != null) {
                    val img = sharedImage
                    onSharedImageConsumed()
                    onCreateSticker(pack.id, img, pack.animated)
                } else {
                    onOpenPack(pack.id)
                }
                createForShared = false
            },
        )
    }

    if (pickForSound) {
        PackPickerDialog(
            title = stringResource(R.string.snd_pick_pack),
            packs = packs.filter { it.animated && !it.isFull },
            onNewPack = { pickForSound = false; createForSound = true; showCreate = true },
            onPick = { pickForSound = false; onSoundSticker(it.id) },
            onDismiss = { pickForSound = false },
            footer = {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.snd_export_instead)) },
                    supportingContent = { Text(stringResource(R.string.snd_export_instead_hint)) },
                    leadingContent = { Icon(Icons.Rounded.VideoLibrary, null) },
                    modifier = Modifier.clickable { pickForSound = false; onSoundSticker(null) },
                )
            },
        )
    }
    if (sharedImage != null && !showCreate) {
        AlertDialog(
            onDismissRequest = onSharedImageConsumed,
            title = {
                Text(stringResource(R.string.pick_pack_title))
            },
            text = {
                LazyColumn(Modifier.height(320.dp)) {
                    item {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.new_pack)) },
                            leadingContent = { Icon(Icons.Rounded.Add, null) },
                            modifier = Modifier.clickable { createForShared = true; showCreate = true },
                        )
                    }
                    // Vídeo/GIF vale para os dois tipos: no estático, escolhe-se um quadro.
                    items(packs.filter { !it.isFull && (sharedIsAnimated || !it.animated) }, key = { it.id }) { p ->
                        ListItem(
                            headlineContent = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                val count = pluralStringResource(R.plurals.stickers_count, p.stickers.size, p.stickers.size)
                                Text(if (sharedIsAnimated) count + " · " + stringResource(if (p.animated) R.string.pack_type_animated else R.string.pack_type_static) else count)
                            },
                            leadingContent = {
                                StickerImage(
                                    p.trayFileName?.let { PackRepository.stickerFile(p.id, it) },
                                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).stickerBackground(),
                                )
                            },
                            modifier = Modifier.clickable {
                                val img = sharedImage
                                onSharedImageConsumed()
                                onCreateSticker(p.id, img, p.animated)
                            },
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onSharedImageConsumed) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun HeroCard(onNewPack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(end = 3.dp, bottom = 3.dp)
            .pop(Brand.Lemon, popInk(), RoundedCornerShape(24.dp))
    ) {
        // Colagem de figurinhas no canto
        Box(Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 16.dp).size(width = 92.dp, height = 96.dp)) {
            DecoSticker("😂", rotation = -10f, size = 44.dp, modifier = Modifier.align(Alignment.TopStart).padding(top = 4.dp))
            DecoSticker("🔥", rotation = 12f, size = 40.dp, modifier = Modifier.align(Alignment.TopEnd))
            DecoSticker("😎", rotation = 4f, size = 48.dp, modifier = Modifier.align(Alignment.BottomCenter))
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.home_hero_title),
                color = Brand.Ink,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(end = 104.dp),
            )
            Text(
                stringResource(R.string.home_hero_subtitle),
                color = Brand.Ink.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 96.dp).widthIn(max = 480.dp),
            )
            Spacer(Modifier.height(6.dp))
            PopButton(
                stringResource(R.string.new_pack), Icons.Rounded.Add, onNewPack,
                container = Brand.Ink, content = Brand.Lemon,
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            )
        }
    }
}

@Composable
private fun QuickActions(onSearchGifs: () -> Unit, onSoundSticker: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickAction(
            Icons.Rounded.Gif, Brand.Sky,
            stringResource(R.string.home_search_gifs), stringResource(R.string.home_search_gifs_hint),
            onSearchGifs, Modifier.weight(1f).fillMaxHeight(),
        )
        QuickAction(
            Icons.Rounded.GraphicEq, Brand.Mint,
            stringResource(R.string.home_sound_sticker), stringResource(R.string.home_sound_sticker_hint),
            onSoundSticker, Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .pop(MaterialTheme.colorScheme.surfaceContainerLowest, popInk(), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color)
                .border(2.dp, popInk(), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Brand.Ink, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.size(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Black), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UpdateBanner(version: String, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
            .pop(Brand.Mint, popInk(), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.SystemUpdate, null, tint = Brand.Ink)
        Spacer(Modifier.size(12.dp))
        Text(
            stringResource(R.string.home_update_banner, version),
            color = Brand.Ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(R.string.home_update_action),
            color = Brand.Lemon, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Brand.Ink).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun EmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PopIconBlock(Icons.Rounded.Collections, fill = Brand.Sky)
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PackCard(pack: StickerPack, onClick: () -> Unit) {
    Column(
        Modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .pop(MaterialTheme.colorScheme.surfaceContainerLowest, popInk(), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            if (pack.stickers.isEmpty()) {
                // Pacote vazio: convite em vez de um xadrez vazio.
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Brand.Lemon)
                            .border(2.dp, popInk(), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Add, null, tint = Brand.Ink) }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.pack_empty_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // Prévia 2x2
                Column(Modifier.fillMaxSize().padding(4.dp)) {
                    val preview = pack.stickers.take(4)
                    for (row in 0 until 2) {
                        Row(Modifier.weight(1f)) {
                            for (col in 0 until 2) {
                                val st = preview.getOrNull(row * 2 + col)
                                StickerImage(
                                    st?.let { PackRepository.stickerFile(pack.id, it.fileName) },
                                    Modifier.weight(1f).fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
            if (pack.animated) {
                Text(
                    "GIF",
                    style = MaterialTheme.typography.labelSmall,
                    color = Brand.Ink,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        .clip(RoundedCornerShape(6.dp)).background(Brand.Sky)
                        .border(1.5.dp, Brand.Ink, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            pack.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Row(Modifier.padding(horizontal = 2.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.stickers_count, pack.stickers.size, pack.stickers.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (pack.canSendToWhatsApp) {
                Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF0B7A66), modifier = Modifier.size(16.dp))
            }
        }
    }
}
