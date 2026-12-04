package br.com.arsoftwaredevelopment.stivestickers.ui.home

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
import br.com.arsoftwaredevelopment.stivestickers.ui.components.GradientButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PackInfoDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.StickerImage
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.GradientTitle

private const val PREFS = "stive_prefs"
private const val KEY_PUBLISHER = "last_publisher"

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
    onSoundSticker: () -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    val packs by PackRepository.packs.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    // Quando o pacote é criado a partir de uma imagem compartilhada, abre direto o editor.
    var createForShared by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge.merge(GradientTitle)) },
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
                    HeroCard(
                        onNewPack = { createForShared = false; showCreate = true },
                        onSearchGifs = onSearchGifs,
                        onSoundSticker = onSoundSticker,
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        stringResource(R.string.home_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 10.dp, start = 4.dp),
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
            onDismiss = { showCreate = false; createForShared = false },
            // Mídia animada recebida: o pacote precisa ser animado (sem escolha).
            animatedOption = if (createForShared && sharedIsAnimated) null else false,
            onConfirm = { name, publisher, animatedChoice ->
                saveLastPublisher(context, publisher)
                val animated = if (createForShared && sharedIsAnimated) true else animatedChoice
                val pack = PackRepository.createPack(name, publisher, animated)
                showCreate = false
                if (createForShared && sharedImage != null) {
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

    if (sharedImage != null && !showCreate) {
        AlertDialog(
            onDismissRequest = onSharedImageConsumed,
            title = {
                Text(stringResource(if (sharedIsAnimated) R.string.pick_animated_pack_title else R.string.pick_pack_title))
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
                    items(packs.filter { !it.isFull && it.animated == sharedIsAnimated }, key = { it.id }) { p ->
                        ListItem(
                            headlineContent = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = { Text(pluralStringResource(R.plurals.stickers_count, p.stickers.size, p.stickers.size)) },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCard(onNewPack: () -> Unit, onSearchGifs: () -> Unit, onSoundSticker: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brand.gradient)
            .padding(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text("WhatsApp Stickers", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
            }
            Text(
                stringResource(R.string.home_hero_title),
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                stringResource(R.string.home_hero_subtitle),
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.widthIn(max = 520.dp),
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onNewPack,
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                ) {
                    Row(
                        Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Brand.VioletDeep)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.new_pack), color = Brand.VioletDeep, style = MaterialTheme.typography.titleMedium)
                    }
                }
                HeroGhostButton(Icons.Rounded.Gif, stringResource(R.string.home_search_gifs), onSearchGifs)
                HeroGhostButton(Icons.Rounded.GraphicEq, stringResource(R.string.home_sound_sticker), onSoundSticker)
            }
        }
    }
}

@Composable
private fun HeroGhostButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.16f),
        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = Color.White)
            Spacer(Modifier.size(8.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(Brand.gradientSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Collections, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
        }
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
    ) {
        Column(Modifier.padding(10.dp)) {
            // Prévia 2x2
            Column(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .stickerBackground()
                    .padding(4.dp),
            ) {
                val preview = pack.stickers.take(4)
                for (row in 0 until 2) {
                    Row(Modifier.weight(1f)) {
                        for (col in 0 until 2) {
                            val s = preview.getOrNull(row * 2 + col)
                            StickerImage(
                                s?.let { PackRepository.stickerFile(pack.id, it.fileName) },
                                Modifier.weight(1f).fillMaxSize(),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                pack.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pluralStringResource(R.plurals.stickers_count, pack.stickers.size, pack.stickers.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (pack.animated) {
                    Icon(
                        Icons.Rounded.Movie, stringResource(R.string.pack_type_animated),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp).padding(end = 2.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                }
                if (pack.canSendToWhatsApp) {
                    Icon(
                        Icons.Rounded.CheckCircle, null,
                        tint = Brand.Lime,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
