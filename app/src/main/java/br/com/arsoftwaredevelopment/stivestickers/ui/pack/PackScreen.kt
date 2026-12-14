package br.com.arsoftwaredevelopment.stivestickers.ui.pack

import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopChip
import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.arsoftwaredevelopment.stivestickers.BuildConfig
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.data.Sticker
import br.com.arsoftwaredevelopment.stivestickers.data.StickerLimits
import br.com.arsoftwaredevelopment.stivestickers.data.StickerPack
import br.com.arsoftwaredevelopment.stivestickers.ui.components.ConfirmDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PackInfoDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.AnimatedStickerImage
import br.com.arsoftwaredevelopment.stivestickers.ui.components.StickerImage
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.editor.EmojiPicker
import br.com.arsoftwaredevelopment.stivestickers.ui.sound.StickerSoundSection
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.GraphicEq
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import br.com.arsoftwaredevelopment.stivestickers.whatsapp.WhatsAppHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackScreen(
    packId: String,
    onBack: () -> Unit,
    onNewSticker: () -> Unit,
    onNewStickerFrom: (android.net.Uri) -> Unit,
    onNewAnimated: () -> Unit,
    onNewAnimatedFrom: (android.net.Uri) -> Unit,
    onSearchGifs: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val packs by PackRepository.packs.collectAsStateWithLifecycle()
    val pack = packs.firstOrNull { it.id == packId }
    val snackbar = remember { SnackbarHostState() }

    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var chooseWhatsApp by remember { mutableStateOf<List<String>?>(null) }
    var selected by remember { mutableStateOf<Sticker?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var addedToWhatsApp by remember { mutableStateOf(false) }
    var chooseSource by remember { mutableStateOf(false) }
    // Seleção de várias figurinhas (null = fora do modo de seleção).
    var picking by remember { mutableStateOf<Set<String>?>(null) }
    var confirmDeleteMany by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    fun openPicked(uri: android.net.Uri) { if (pack?.animated == true) onNewAnimatedFrom(uri) else onNewStickerFrom(uri) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) openPicked(uri)
    }
    // App de galeria do próprio celular (ACTION_PICK), com o seletor do Android como reserva.
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.data?.let(::openPicked)
    }
    fun openGallery(video: Boolean) {
        val target = if (video) android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        else android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val intent = android.content.Intent(android.content.Intent.ACTION_PICK, target)
            .setType(if (video) "video/*" else "image/*")
            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            galleryPicker.launch(intent)
        } catch (e: android.content.ActivityNotFoundException) {
            if (pack?.animated == true) onNewAnimated() else onNewSticker()
        }
    }

    val msgOk = stringResource(R.string.whatsapp_added_ok)
    val msgCancel = stringResource(R.string.whatsapp_add_cancelled)
    val msgFailFmt = stringResource(R.string.whatsapp_add_failed)
    val msgNotInstalled = stringResource(R.string.whatsapp_not_installed)
    val msgOldWhatsApp = stringResource(R.string.snd_old_whatsapp)
    val msgSilent = stringResource(R.string.snd_added_silent)
    // WhatsApp que recebeu o último pedido e o que recusou o pacote por causa do som.
    var lastTarget by rememberSaveable { mutableStateOf(WhatsAppHelper.CONSUMER) }
    var soundRefusedBy by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        refreshTick++
        scope.launch {
            when (result.resultCode) {
                Activity.RESULT_OK -> snackbar.showSnackbar(
                    when {
                        pack?.hasSounds != true -> msgOk
                        WhatsAppHelper.soundsTurnedOff(context, lastTarget) -> msgSilent
                        !WhatsAppHelper.supportsSounds(context, lastTarget) -> msgOldWhatsApp
                        else -> msgOk
                    }
                )
                else -> {
                    val err = result.data?.getStringExtra(WhatsAppHelper.EXTRA_VALIDATION_ERROR)
                    if (err != null && pack?.hasSounds == true && !WhatsAppHelper.soundsTurnedOff(context, lastTarget)) {
                        soundRefusedBy = lastTarget
                        return@launch
                    }
                    snackbar.showSnackbar(if (err != null) msgFailFmt.format(err) else msgCancel)
                }
            }
        }
    }

    LifecycleResumeEffect(packId) {
        refreshTick++
        onPauseOrDispose { }
    }
    LaunchedEffect(packId, refreshTick, pack?.imageDataVersion) {
        addedToWhatsApp = withContext(Dispatchers.IO) { WhatsAppHelper.isPackAddedAnywhere(context, packId) }
    }

    if (pack == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    BackHandler(enabled = picking != null) { picking = null }
    // Figurinhas excluídas por outro caminho saem da seleção.
    LaunchedEffect(pack.stickers) {
        val sel = picking ?: return@LaunchedEffect
        val existing = pack.stickers.map { it.fileName }.toSet()
        if (!existing.containsAll(sel)) picking = sel intersect existing
        if (existing.isEmpty()) picking = null
    }

    fun launchAdd(pkg: String) {
        lastTarget = pkg
        runCatching { launcher.launch(WhatsAppHelper.buildAddIntent(pack, pkg)) }
            .onFailure { scope.launch { snackbar.showSnackbar(msgNotInstalled) } }
    }

    fun addToWhatsApp() {
        val apps = WhatsAppHelper.installedApps(context)
        when (apps.size) {
            0 -> scope.launch { snackbar.showSnackbar(msgNotInstalled) }
            1 -> launchAdd(apps.first())
            else -> chooseWhatsApp = apps
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            val sel = picking
            if (sel != null) TopAppBar(
                title = { Text(pluralStringResource(R.plurals.stickers_selected, sel.size, sel.size)) },
                navigationIcon = {
                    IconButton(onClick = { picking = null }) { Icon(Icons.Rounded.Close, stringResource(R.string.cancel)) }
                },
                actions = {
                    val all = pack.stickers.map { it.fileName }.toSet()
                    TextButton(onClick = { picking = if (sel.size == all.size) emptySet() else all }) {
                        Text(stringResource(if (sel.size == all.size && all.isNotEmpty()) R.string.select_none else R.string.select_all))
                    }
                    IconButton(onClick = { confirmDeleteMany = true }, enabled = sel.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Delete, stringResource(R.string.delete_selected),
                            tint = if (sel.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Lemon.copy(alpha = 0.35f)),
            ) else TopAppBar(
                title = { Text(pack.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                actions = {
                    if (pack.stickers.isNotEmpty()) {
                        IconButton(onClick = { picking = emptySet() }) { Icon(Icons.Rounded.Checklist, stringResource(R.string.select_stickers)) }
                    }
                    IconButton(onClick = { showEdit = true }) { Icon(Icons.Rounded.Edit, stringResource(R.string.edit_pack)) }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more_options)) }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (pack.stickers.isNotEmpty()) DropdownMenuItem(
                                text = { Text(stringResource(R.string.select_stickers)) },
                                leadingIcon = { Icon(Icons.Rounded.Checklist, null) },
                                onClick = { menuOpen = false; picking = emptySet() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete_pack), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menuOpen = false; showDelete = true },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.widthIn(max = 1100.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    PackHeader(
                        pack = pack,
                        added = addedToWhatsApp,
                        onAddToWhatsApp = ::addToWhatsApp,
                    )
                }
                if (picking == null && pack.stickers.size >= 2) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.select_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (picking == null) item {
                    AddTile(
                        enabled = !pack.isFull,
                        onClick = { chooseSource = true },
                    )
                }
                if (pack.stickers.isEmpty()) {
                    item(span = { GridItemSpan(maxOf(1, maxLineSpan - 1)) }) { EmptyPackTip() }
                }
                items(pack.stickers, key = { it.fileName }) { s ->
                    val sel = picking
                    val isPicked = sel != null && s.fileName in sel
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = {
                                    if (sel == null) selected = s
                                    else picking = if (isPicked) sel - s.fileName else sel + s.fileName
                                },
                                onLongClick = {
                                    picking = (sel ?: emptySet()).let { if (isPicked) it - s.fileName else it + s.fileName }
                                },
                            ),
                    ) {
                        Box(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).stickerBackground().border(
                                if (isPicked) 3.dp else 1.5.dp,
                                if (isPicked) popInk() else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(18.dp),
                            )
                        ) {
                            val f = PackRepository.stickerFile(pack.id, s.fileName)
                            if (pack.animated) AnimatedStickerImage(f, Modifier.fillMaxSize())
                            else StickerImage(f, Modifier.fillMaxSize())
                            if (s.emojis.isNotEmpty()) {
                                Text(
                                    s.emojis.first(),
                                    fontSize = 14.sp,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                                )
                            }
                            if (s.soundFileName != null) {
                                Box(
                                    Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp).clip(CircleShape)
                                        .background(Brand.Mint).border(2.dp, popInk(), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, stringResource(R.string.snd_badge), tint = Brand.Ink, modifier = Modifier.size(14.dp))
                                }
                            }
                            if (sel != null) {
                                if (!isPicked) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.35f)))
                                // Marcador de seleção
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape)
                                        .background(if (isPicked) Brand.Lemon else Color.White.copy(alpha = 0.85f))
                                        .border(2.dp, popInk(), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isPicked) Icon(Icons.Rounded.Check, null, tint = Brand.Ink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        PackInfoDialog(
            title = stringResource(R.string.edit_pack),
            confirmLabel = stringResource(R.string.save),
            initialName = pack.name,
            initialPublisher = pack.publisher,
            onDismiss = { showEdit = false },
            onConfirm = { n, p, _ -> PackRepository.updatePackInfo(pack.id, n, p); showEdit = false },
        )
    }
    if (chooseSource) {
        @Composable
        fun Source(title: Int, hint: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, onPick: () -> Unit) {
            androidx.compose.material3.ListItem(
                headlineContent = { Text(stringResource(title)) },
                supportingContent = { Text(stringResource(hint)) },
                leadingContent = { Icon(icon, null) },
                modifier = Modifier.clickable { chooseSource = false; onPick() },
            )
        }
        AlertDialog(
            onDismissRequest = { chooseSource = false },
            title = { Text(stringResource(R.string.add_sticker)) },
            text = {
                Column {
                    if (pack.animated) {
                        Source(R.string.src_gallery_video, R.string.src_gallery_video_anim_hint, Icons.Rounded.VideoLibrary) { openGallery(video = true) }
                        Source(R.string.anim_source_file, R.string.anim_source_file_hint, Icons.Rounded.FolderOpen) {
                            runCatching { filePicker.launch(arrayOf("video/*", "image/gif", "image/webp")) }
                        }
                        Source(R.string.anim_source_web, R.string.anim_source_web_hint, androidx.compose.material.icons.Icons.Rounded.Gif) { onSearchGifs() }
                    } else {
                        Source(R.string.src_gallery_photo, R.string.src_gallery_photo_hint, Icons.Rounded.Image) { openGallery(video = false) }
                        Source(R.string.src_gallery_video, R.string.src_gallery_video_static_hint, Icons.Rounded.VideoLibrary) { openGallery(video = true) }
                        Source(R.string.src_file, R.string.src_file_hint, Icons.Rounded.FolderOpen) {
                            runCatching { filePicker.launch(arrayOf("image/*", "video/*")) }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { chooseSource = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (showDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.delete_pack_confirm, pack.name),
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { showDelete = false },
            onConfirm = { showDelete = false; PackRepository.deletePack(pack.id); onBack() },
        )
    }
    chooseWhatsApp?.let { apps ->
        AlertDialog(
            onDismissRequest = { chooseWhatsApp = null },
            title = { Text(stringResource(R.string.choose_whatsapp)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    apps.forEach { pkg ->
                        OutlinedButton(
                            onClick = { chooseWhatsApp = null; launchAdd(pkg) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(if (pkg == WhatsAppHelper.BUSINESS) R.string.whatsapp_business else R.string.whatsapp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { chooseWhatsApp = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    soundRefusedBy?.let { pkg ->
        ConfirmDialog(
            title = stringResource(R.string.snd_refused_title),
            message = stringResource(
                R.string.snd_refused_text,
                stringResource(if (pkg == WhatsAppHelper.BUSINESS) R.string.whatsapp_business else R.string.whatsapp),
            ),
            confirmLabel = stringResource(R.string.snd_send_silent),
            onDismiss = { soundRefusedBy = null },
            onConfirm = {
                soundRefusedBy = null
                WhatsAppHelper.turnSoundsOff(context, pkg)
                launchAdd(pkg)
            },
        )
    }
    if (confirmDeleteMany) {
        val sel = picking.orEmpty()
        val remaining = pack.stickers.size - sel.size
        val msgDeleted = pluralStringResource(R.plurals.stickers_deleted, sel.size, sel.size)
        ConfirmDialog(
            title = pluralStringResource(R.plurals.delete_stickers_confirm, sel.size, sel.size),
            message = buildString {
                append(stringResource(R.string.cannot_undo))
                if (remaining in 1 until StickerLimits.MIN_STICKERS) append("\n\n").append(stringResource(R.string.delete_below_min, remaining))
                if (remaining == 0) append("\n\n").append(stringResource(R.string.delete_all_stickers_note))
            },
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { confirmDeleteMany = false },
            onConfirm = {
                confirmDeleteMany = false
                picking = null
                scope.launch {
                    withContext(Dispatchers.IO) { PackRepository.deleteStickers(pack.id, sel) }
                    snackbar.showSnackbar(msgDeleted)
                }
            },
        )
    }
    selected?.let { s ->
        StickerSheet(
            pack = pack,
            sticker = pack.stickers.firstOrNull { it.fileName == s.fileName } ?: s,
            onDismiss = { selected = null },
        )
    }
}

@Composable
private fun PackHeader(pack: StickerPack, added: Boolean, onAddToWhatsApp: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth > 640.dp
        val info: @Composable (Modifier) -> Unit = { mod ->
            Row(mod, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.padding(end = 3.dp, bottom = 3.dp).size(72.dp)
                        .pop(Brand.Lemon, popInk(), RoundedCornerShape(18.dp), shadow = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pack.trayFileName != null) {
                        StickerImage(PackRepository.stickerFile(pack.id, pack.trayFileName), Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.Image, null, tint = Brand.Ink, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(pack.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(pack.publisher, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${pack.stickers.size}/${StickerLimits.MAX_STICKERS} · " +
                            pluralStringResource(R.plurals.stickers_count, pack.stickers.size, pack.stickers.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
        val action: @Composable (Modifier) -> Unit = { mod ->
            Column(mod, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PopButton(
                    text = stringResource(R.string.add_to_whatsapp),
                    icon = Icons.Rounded.Add,
                    enabled = pack.canSendToWhatsApp,
                    onClick = onAddToWhatsApp,
                    container = Brand.Mint,
                    modifier = Modifier.fillMaxWidth(),
                )
                when {
                    !pack.canSendToWhatsApp -> {
                        // Uma "casinha" por figurinha mínima (3), preenchida conforme o pacote cresce.
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            repeat(StickerLimits.MIN_STICKERS) { i ->
                                val filled = i < pack.stickers.size
                                Box(
                                    Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(50))
                                        .background(if (filled) Brand.Mint else MaterialTheme.colorScheme.surfaceContainer)
                                        .border(1.5.dp, if (filled) popInk() else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50)),
                                )
                            }
                        }
                        Text(
                            stringResource(R.string.pack_need_min, pack.stickers.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    added -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = Brand.Mint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.added_to_whatsapp), style = MaterialTheme.typography.bodySmall)
                    }
                    pack.isFull -> Text(stringResource(R.string.pack_full), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 10.dp)
                .pop(MaterialTheme.colorScheme.surfaceContainerLowest, popInk(), RoundedCornerShape(22.dp)),
        ) {
            if (wide) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    info(Modifier.weight(1f))
                    Spacer(Modifier.size(18.dp))
                    action(Modifier.widthIn(max = 340.dp).weight(0.8f))
                }
            } else {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    info(Modifier.fillMaxWidth())
                    action(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun AddTile(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) Brand.Lemon else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .aspectRatio(1f)
            .border(2.dp, popInk(), RoundedCornerShape(18.dp)),
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Add, null, tint = Brand.Ink, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.add_sticker),
                style = MaterialTheme.typography.labelMedium,
                color = Brand.Ink,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StickerSheet(
    pack: StickerPack, sticker: Sticker, onDismiss: () -> Unit,
    /** Mostra o atalho para o pacote, quando a folha é aberta fora dele. */
    onOpenPack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = 20.dp).padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val file = PackRepository.stickerFile(pack.id, sticker.fileName)
            val previewModifier = Modifier.size(160.dp).clip(RoundedCornerShape(24.dp)).stickerBackground()
            if (pack.animated) AnimatedStickerImage(file, previewModifier) else StickerImage(file, previewModifier)
            StickerSoundSection(pack.id, sticker)
            if (onOpenPack != null) PopButton(stringResource(R.string.sounds_open_pack, pack.name), null, onOpenPack, Modifier.fillMaxWidth())
            Text(stringResource(R.string.emoji), style = MaterialTheme.typography.labelLarge)
            EmojiPicker(
                selected = sticker.emojis,
                onChange = { PackRepository.updateEmojis(pack.id, sticker.fileName, it) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { shareSticker(context, pack, sticker) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp)); Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.share), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { PackRepository.setTrayFromSticker(pack.id, sticker.fileName); onDismiss() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Image, null, Modifier.size(18.dp)); Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.set_as_tray), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            PopChip(
                selected = false,
                onClick = { confirmDelete = true },
                label = { Text(stringResource(R.string.delete)) },
                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
            )
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_sticker_confirm),
            message = null,
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                PackRepository.deleteSticker(pack.id, sticker.fileName)
                onDismiss()
            },
        )
    }
}

private fun shareSticker(context: Context, pack: StickerPack, sticker: Sticker) {
    runCatching {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val out = File(dir, sticker.fileName)
        PackRepository.stickerFile(pack.id, sticker.fileName).copyTo(out, overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.files", out)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/webp"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, context.getString(R.string.share)))
    }
}

/** Dica ao lado do botão de adicionar quando o pacote ainda não tem figurinhas. */
@Composable
private fun EmptyPackTip() {
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(2f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "← " + stringResource(R.string.pack_empty_tip_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Black),
        )
        Spacer(Modifier.size(4.dp))
        Text(
            stringResource(R.string.pack_empty_tip_text),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
