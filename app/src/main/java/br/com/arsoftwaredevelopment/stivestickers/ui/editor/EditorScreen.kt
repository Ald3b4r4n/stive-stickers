package br.com.arsoftwaredevelopment.stivestickers.ui.editor

import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopChip
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopIconBlock
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertPhoto
import androidx.compose.material.icons.rounded.FolderOpen
import br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource
import androidx.compose.material.icons.rounded.PanoramaFishEye
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.data.StickerLimits
import br.com.arsoftwaredevelopment.stivestickers.image.BackgroundRemover
import br.com.arsoftwaredevelopment.stivestickers.image.ImageUtils
import br.com.arsoftwaredevelopment.stivestickers.image.StickerRenderer
import br.com.arsoftwaredevelopment.stivestickers.image.StickerSpec
import br.com.arsoftwaredevelopment.stivestickers.ui.components.ConfirmDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.min

enum class CutMode { ORIGINAL, AUTO, LASSO, CIRCLE, SQUARE, ERASER, CROP }

internal val PALETTE = listOf(
    Color.White, Color.Black, Color(0xFFFFD60A), Color(0xFFFF3B30),
    Color(0xFFFF4D8D), Color(0xFF8B5CF6), Color(0xFF22D3EE), Color(0xFFA3E635),
    Color(0xFFFF9500), Color(0xFF34C759), Color(0xFF007AFF), Color(0xFF8E8E93),
)

/** Formatos de corte: null = livre. */
internal val CROP_ASPECTS: List<Pair<String, Float?>> = listOf(
    "free" to null, "1:1" to 1f, "4:3" to 4f / 3f, "3:4" to 3f / 4f, "16:9" to 16f / 9f, "9:16" to 9f / 16f,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(packId: String, initialImage: Uri?, onClose: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var source by remember { mutableStateOf<Bitmap?>(null) }
    var working by remember { mutableStateOf<Bitmap?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    // Desfazer guarda a imagem original e a recortada (corte e giro mudam as duas).
    val undoStack = remember { ArrayDeque<Pair<Bitmap, Bitmap>>() }
    var mode by remember { mutableStateOf(CutMode.ORIGINAL) }
    var brushDp by remember { mutableFloatStateOf(28f) }
    var busy by remember { mutableStateOf<String?>(null) }
    var step by remember { mutableIntStateOf(0) }

    var cutout by remember { mutableStateOf<Bitmap?>(null) }
    var outlined by remember { mutableStateOf<Bitmap?>(null) }
    var outlineOn by remember { mutableStateOf(true) }
    var outlineColor by remember { mutableStateOf(Color.White) }
    var outlineWidth by remember { mutableFloatStateOf(0.035f) }
    var spec by remember { mutableStateOf(StickerSpec()) }
    var selectedText by remember { mutableStateOf<Long?>(null) }
    var emojis by remember { mutableStateOf(listOf("😀")) }
    var textEdit by remember { mutableStateOf<TextEdit?>(null) }
    var crop by remember { mutableStateOf(RectF(0f, 0f, 1f, 1f)) }
    var cropAspect by remember { mutableStateOf<Float?>(null) }
    var modeBeforeCrop by remember { mutableStateOf(CutMode.ORIGINAL) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var videoFrames by remember { mutableStateOf<FrameSource?>(null) }

    val msgLoadFailed = stringResource(R.string.image_load_failed)
    val msgAiProcessing = stringResource(R.string.ai_processing)
    val msgAiDownloading = stringResource(R.string.ai_downloading)
    val msgAiFailed = stringResource(R.string.ai_failed)
    val msgAiNothing = stringResource(R.string.ai_nothing)
    val msgAiProgressFmt = stringResource(R.string.ai_downloading_progress)
    val msgAiFallback = stringResource(R.string.ai_fallback)
    val msgAiOfflineDone = stringResource(R.string.ai_offline_done)
    var aiJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val msgEmpty = stringResource(R.string.empty_cutout)
    val msgSaving = stringResource(R.string.saving)
    val msgSaved = stringResource(R.string.sticker_saved)

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun setSource(bmp: Bitmap) {
        source = bmp
        working = bmp.copy(Bitmap.Config.ARGB_8888, true)
        undoStack.clear()
        mode = CutMode.ORIGINAL
        step = 0
        revision++
    }

    fun loadUri(uri: Uri) {
        scope.launch {
            busy = ""
            val isVideo = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().startsWith("video/")
            val bmp = if (isVideo) null else withContext(Dispatchers.IO) { ImageUtils.loadBitmap(context, uri) }
            if (bmp != null) { busy = null; setSource(bmp); return@launch }
            // Vídeo (MP4 etc.): escolhe um quadro para virar a figurinha.
            val video = try {
                FrameSource.openRobust(context, uri)
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (t: Throwable) {
                null
            }
            busy = null
            if (video == null) toast(msgLoadFailed) else videoFrames = video
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) loadUri(uri) else if (source == null) onClose()
    }
    fun pickImage() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
    // Arquivos fora da galeria (Downloads, WhatsApp, Drive...): fotos e vídeos MP4.
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) loadUri(uri)
    }
    fun pickFile() = runCatching { filePicker.launch(arrayOf("image/*", "video/*")) }.let { }

    LaunchedEffect(Unit) {
        if (initialImage != null) loadUri(initialImage) else pickImage()
    }

    fun pushUndo() {
        val src = source ?: return
        working?.let { undoStack.addLast(src to it.copy(Bitmap.Config.ARGB_8888, true)) }
        while (undoStack.size > 8) undoStack.removeFirst()
    }

    fun undo() {
        undoStack.removeLastOrNull()?.let { (src, w) ->
            source = src; working = w; revision++
            if (mode == CutMode.CROP) { mode = modeBeforeCrop; crop = RectF(0f, 0f, 1f, 1f) }
        }
    }

    /** Maior retângulo central (normalizado) com a proporção [aspect] (largura/altura em pixels). */
    fun fitCrop(aspect: Float?): RectF {
        val w = working ?: return RectF(0f, 0f, 1f, 1f)
        if (aspect == null) return RectF(0f, 0f, 1f, 1f)
        val imgAspect = w.width.toFloat() / w.height
        return if (aspect > imgAspect) {
            val h = imgAspect / aspect
            RectF(0f, (1 - h) / 2, 1f, (1 + h) / 2)
        } else {
            val ww = aspect / imgAspect
            RectF((1 - ww) / 2, 0f, (1 + ww) / 2, 1f)
        }
    }

    fun applyCrop() {
        val src = source ?: return
        val cur = working ?: return
        val r = crop
        fun part(b: Bitmap): Bitmap {
            val x = (r.left * b.width).roundToInt().coerceIn(0, b.width - 1)
            val y = (r.top * b.height).roundToInt().coerceIn(0, b.height - 1)
            val w = (r.width() * b.width).roundToInt().coerceIn(1, b.width - x)
            val h = (r.height() * b.height).roundToInt().coerceIn(1, b.height - y)
            return Bitmap.createBitmap(b, x, y, w, h).copy(Bitmap.Config.ARGB_8888, true)
        }
        pushUndo()
        source = part(src)
        working = part(cur)
        revision++
        mode = modeBeforeCrop
        crop = RectF(0f, 0f, 1f, 1f)
    }

    fun rotate90() {
        val src = source ?: return
        val cur = working ?: return
        val m = android.graphics.Matrix().apply { postRotate(90f) }
        pushUndo()
        source = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        working = Bitmap.createBitmap(cur, 0, 0, cur.width, cur.height, m, true).copy(Bitmap.Config.ARGB_8888, true)
        revision++
        crop = fitCrop(cropAspect)
    }

    fun applyMode(m: CutMode) {
        val src = source ?: return
        val cur = working ?: return
        if (m == CutMode.CROP) {
            if (mode != CutMode.CROP) modeBeforeCrop = mode
            mode = m
            crop = fitCrop(cropAspect)
            return
        }
        mode = m
        when (m) {
            CutMode.ORIGINAL -> { pushUndo(); working = src.copy(Bitmap.Config.ARGB_8888, true); revision++ }
            CutMode.CIRCLE -> { pushUndo(); working = ImageUtils.circleMask(cur); revision++ }
            CutMode.SQUARE -> { pushUndo(); working = ImageUtils.squareMask(cur); revision++ }
            CutMode.AUTO -> aiJob = scope.launch {
                busy = msgAiProcessing
                val result = try {
                    BackgroundRemover.removeBackground(context, src) { status ->
                        busy = when (status) {
                            is BackgroundRemover.Status.Downloading ->
                                status.percent?.let { msgAiProgressFmt.format(it) } ?: msgAiDownloading
                            BackgroundRemover.Status.Fallback -> msgAiFallback
                        }
                    }
                } finally {
                    busy = null
                    aiJob = null
                }
                when (result) {
                    is BackgroundRemover.Result.Success -> {
                        pushUndo(); working = result.bitmap; revision++
                        if (result.engine == BackgroundRemover.Engine.SELFIE) toast(msgAiOfflineDone)
                    }
                    BackgroundRemover.Result.NothingFound -> toast(msgAiNothing)
                    is BackgroundRemover.Result.Failure -> { toast(msgAiFailed); mode = CutMode.LASSO }
                }
            }
            CutMode.LASSO, CutMode.ERASER, CutMode.CROP -> Unit
        }
    }

    fun goToEdit() {
        val w = working ?: return
        scope.launch {
            busy = ""
            val trimmed = withContext(Dispatchers.Default) { ImageUtils.trimTransparent(w) }
            busy = null
            if (trimmed == null) { toast(msgEmpty); return@launch }
            cutout = trimmed
            spec = StickerSpec(texts = spec.texts)
            step = 1
        }
    }

    LaunchedEffect(cutout, outlineOn, outlineColor, outlineWidth) {
        val c = cutout ?: return@LaunchedEffect
        outlined = withContext(Dispatchers.Default) {
            if (outlineOn) ImageUtils.addOutline(c, (max(c.width, c.height) * outlineWidth).toInt(), outlineColor.toArgb()) else c
        }
    }

    fun save() {
        val layer = outlined ?: return
        scope.launch {
            busy = msgSaving
            val result = runCatching {
                val bytes = withContext(Dispatchers.Default) {
                    ImageUtils.encodeStickerWebp(StickerRenderer.renderFinal(layer, spec))
                }
                withContext(Dispatchers.IO) { PackRepository.addSticker(packId, bytes, emojis) }
            }
            busy = null
            if (result.isSuccess) { toast(msgSaved); onSaved() } else toast(result.exceptionOrNull()?.message ?: "Erro")
        }
    }

    BackHandler {
        when {
            busy != null -> aiJob?.cancel()
            step == 1 -> step = 0
            source != null -> confirmDiscard = true
            else -> onClose()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.editor_title))
                        Text(
                            stringResource(if (step == 0) R.string.step_cutout else R.string.step_edit),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            step == 1 -> step = 0
                            source != null -> confirmDiscard = true
                            else -> onClose()
                        }
                    }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                actions = {
                    if (step == 0 && source != null) {
                        IconButton(onClick = ::undo, enabled = undoStack.isNotEmpty() || revision < 0) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo))
                        }
                        IconButton(onClick = ::pickImage) { Icon(Icons.Rounded.InsertPhoto, stringResource(R.string.pick_image)) }
                        IconButton(onClick = ::pickFile) { Icon(Icons.Rounded.FolderOpen, stringResource(R.string.pick_file)) }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val wide = maxWidth >= 720.dp
            val src = source
            if (src == null) {
                EmptyPicker(onPick = ::pickImage, onPickFile = ::pickFile)
            } else if (step == 0) {
                val stage: @Composable (Modifier) -> Unit = { mod ->
                    CutoutStage(
                        bitmap = working,
                        revision = revision,
                        mode = mode,
                        brushPx = with(LocalDensity.current) { brushDp.dp.toPx() },
                        onBeforeStroke = ::pushUndo,
                        onLasso = { path ->
                            working?.let { pushUndo(); working = ImageUtils.applyPathMask(it, path); revision++ }
                        },
                        onErased = { revision++ },
                        crop = crop,
                        cropAspect = cropAspect,
                        onCrop = { crop = it },
                        modifier = mod,
                    )
                }
                val controls: @Composable (Modifier) -> Unit = { mod ->
                    CutoutControls(
                        mode = mode,
                        brushDp = brushDp,
                        onBrush = { brushDp = it },
                        onMode = ::applyMode,
                        onReset = { applyMode(CutMode.ORIGINAL) },
                        onNext = ::goToEdit,
                        cropAspect = cropAspect,
                        onCropAspect = { cropAspect = it; crop = fitCrop(it) },
                        onApplyCrop = ::applyCrop,
                        onCancelCrop = { mode = modeBeforeCrop; crop = RectF(0f, 0f, 1f, 1f) },
                        onRotate = ::rotate90,
                        modifier = mod,
                    )
                }
                if (wide) Row(Modifier.fillMaxSize()) {
                    stage(Modifier.weight(1f).fillMaxHeight().padding(16.dp))
                    controls(Modifier.width(380.dp).fillMaxHeight())
                } else Column(Modifier.fillMaxSize()) {
                    stage(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp))
                    controls(Modifier.fillMaxWidth())
                }
            } else {
                val stageSize = if (wide) min(maxWidth.value - 420f, maxHeight.value - 32f).dp
                else min(maxWidth.value - 32f, maxHeight.value * 0.5f).dp
                val stage: @Composable () -> Unit = {
                    ComposeStage(
                        layer = outlined,
                        spec = spec,
                        selectedId = selectedText,
                        onSelect = { selectedText = it },
                        onSpec = { spec = it },
                        modifier = Modifier.size(stageSize),
                    )
                }
                val controls: @Composable (Modifier) -> Unit = { mod ->
                    EditControls(
                        selectedId = selectedText, onSelect = { selectedText = it },
                        spec = spec, onSpec = { spec = it },
                        onEditText = { textEdit = it },
                        outlineOn = outlineOn, onOutlineOn = { outlineOn = it },
                        outlineColor = outlineColor, onOutlineColor = { outlineColor = it },
                        outlineWidth = outlineWidth, onOutlineWidth = { outlineWidth = it },
                        emojis = emojis, onEmojis = { emojis = it },
                        onSave = ::save,
                        modifier = mod,
                    )
                }
                if (wide) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { stage() }
                    controls(Modifier.width(400.dp).fillMaxHeight())
                } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.padding(vertical = 8.dp)) { stage() }
                    controls(Modifier.weight(1f).fillMaxWidth())
                }
            }

            busy?.let { msg ->
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(enabled = true, onClick = {}),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(
                            Modifier.padding(28.dp).width(220.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator()
                            if (msg.isNotEmpty()) Text(msg, textAlign = TextAlign.Center)
                            if (aiJob != null) {
                                androidx.compose.material3.TextButton(onClick = { aiJob?.cancel() }) {
                                    Text(stringResource(R.string.cancel))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    TextEditHost(textEdit, spec, onSpec = { spec = it }, onSelect = { selectedText = it }, onDone = { textEdit = null })
    videoFrames?.let { v ->
        VideoFramePicker(
            source = v,
            onPicked = { bmp -> videoFrames = null; setSource(bmp) },
            onDismiss = { videoFrames = null },
        )
    }
    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.discard_title),
            message = null,
            confirmLabel = stringResource(R.string.discard),
            onDismiss = { confirmDiscard = false },
            onConfirm = { confirmDiscard = false; onClose() },
        )
    }
}

// ------------------------------------------------------------------------------------
// Etapa 1: recorte
// ------------------------------------------------------------------------------------

@Composable
private fun CutoutStage(
    bitmap: Bitmap?,
    revision: Int,
    mode: CutMode,
    brushPx: Float,
    onBeforeStroke: () -> Unit,
    onLasso: (Path) -> Unit,
    onErased: () -> Unit,
    crop: RectF,
    cropAspect: Float?,
    onCrop: (RectF) -> Unit,
    modifier: Modifier,
) {
    if (bitmap == null) return
    val currentCrop by rememberUpdatedState(crop)
    val setCrop by rememberUpdatedState(onCrop)
    val density = LocalDensity.current
    val primary = MaterialTheme.colorScheme.primary
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val viewW = constraints.maxWidth.toFloat()
        val viewH = constraints.maxHeight.toFloat()
        // Reserva espaço para a moldura (contorno + sombra) ficar dentro da área
        val inset = with(density) { 10.dp.toPx() }
        val scale = min((viewW - 2 * inset) / bitmap.width, (viewH - 2 * inset) / bitmap.height)
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val left = (viewW - dw) / 2f
        val top = (viewH - dh) / 2f
        val lasso = remember { mutableStateListOf<Offset>() }
        var cursor by remember { mutableStateOf<Offset?>(null) }

        // Moldura de figurinha (contorno + sombra chapada) um pouco maior que a imagem
        val ink = popInk()
        Box(
            Modifier
                .offset { IntOffset((left - 5.dp.toPx()).toInt(), (top - 5.dp.toPx()).toInt()) }
                .size(with(density) { dw.toDp() + 10.dp }, with(density) { dh.toDp() + 10.dp })
                .align(Alignment.TopStart)
                .pop(MaterialTheme.colorScheme.surfaceContainerLowest, ink, RoundedCornerShape(8.dp), shadow = 4.dp)
        )
        // Fundo xadrez só na área da imagem
        Box(
            Modifier
                .offset { IntOffset(left.toInt(), top.toInt()) }
                .size(with(density) { dw.toDp() }, with(density) { dh.toDp() })
                .align(Alignment.TopStart)
                .clip(RoundedCornerShape(3.dp))
                .stickerBackground()
        )

        fun toBitmap(p: Offset) = Offset((p.x - left) / scale, (p.y - top) / scale)

        val eraser = remember {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(mode, bitmap, scale, cropAspect) {
                    when (mode) {
                        CutMode.LASSO -> detectDragGestures(
                            onDragStart = { lasso.clear(); lasso.add(it) },
                            onDrag = { change, _ -> lasso.add(change.position); change.consume() },
                            onDragEnd = {
                                if (lasso.size > 8) {
                                    val path = Path()
                                    lasso.forEachIndexed { i, p ->
                                        val b = toBitmap(p)
                                        if (i == 0) path.moveTo(b.x, b.y) else path.lineTo(b.x, b.y)
                                    }
                                    path.close()
                                    onLasso(path)
                                }
                                lasso.clear()
                            },
                            onDragCancel = { lasso.clear() },
                        )
                        CutMode.ERASER -> detectDragGestures(
                            onDragStart = { onBeforeStroke(); cursor = it },
                            onDrag = { change, _ ->
                                val a = toBitmap(change.previousPosition)
                                val b = toBitmap(change.position)
                                eraser.strokeWidth = brushPx / scale
                                android.graphics.Canvas(bitmap).drawLine(a.x, a.y, b.x, b.y, eraser)
                                cursor = change.position
                                change.consume()
                                onErased()
                            },
                            onDragEnd = { cursor = null },
                            onDragCancel = { cursor = null },
                        )
                        CutMode.CROP -> {
                            val grab = 28.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val start = RectF(currentCrop)
                                val vl = left + start.left * dw; val vt = top + start.top * dh
                                val vr = left + start.right * dw; val vb = top + start.bottom * dh
                                val p = down.position
                                fun near(a: Float, b: Float) = kotlin.math.abs(a - b) <= grab
                                val corner = when {
                                    near(p.x, vl) && near(p.y, vt) -> 0
                                    near(p.x, vr) && near(p.y, vt) -> 1
                                    near(p.x, vr) && near(p.y, vb) -> 2
                                    near(p.x, vl) && near(p.y, vb) -> 3
                                    else -> -1
                                }
                                val inY = p.y in vt..vb
                                val inX = p.x in vl..vr
                                val edge = if (corner >= 0 || cropAspect != null) -1 else when {
                                    near(p.x, vl) && inY -> 0
                                    near(p.y, vt) && inX -> 1
                                    near(p.x, vr) && inY -> 2
                                    near(p.y, vb) && inX -> 3
                                    else -> -1
                                }
                                val inside = corner < 0 && edge < 0 && inX && inY
                                if (corner < 0 && edge < 0 && !inside) return@awaitEachGesture
                                down.consume()
                                // Proporção em unidades normalizadas (altura = largura * k).
                                val k = cropAspect?.let { bitmap.width / (it * bitmap.height) }
                                val minN = 0.08f
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!c.pressed) break
                                    val dx = (c.position.x - p.x) / dw
                                    val dy = (c.position.y - p.y) / dh
                                    val r = RectF(start)
                                    when {
                                        inside -> {
                                            val ox = dx.coerceIn(-start.left, 1f - start.right)
                                            val oy = dy.coerceIn(-start.top, 1f - start.bottom)
                                            r.offset(ox, oy)
                                        }
                                        edge >= 0 -> when (edge) {
                                            0 -> r.left = (start.left + dx).coerceIn(0f, start.right - minN)
                                            1 -> r.top = (start.top + dy).coerceIn(0f, start.bottom - minN)
                                            2 -> r.right = (start.right + dx).coerceIn(start.left + minN, 1f)
                                            else -> r.bottom = (start.bottom + dy).coerceIn(start.top + minN, 1f)
                                        }
                                        else -> {
                                            // Canto oposto fica parado.
                                            val ax = if (corner == 0 || corner == 3) start.right else start.left
                                            val ay = if (corner == 0 || corner == 1) start.bottom else start.top
                                            val px = (if (corner == 0 || corner == 3) start.left else start.right) + dx
                                            val py = (if (corner == 0 || corner == 1) start.top else start.bottom) + dy
                                            val sx = if (px < ax) -1f else 1f
                                            val sy = if (py < ay) -1f else 1f
                                            val maxW = if (sx < 0) ax else 1f - ax
                                            val maxH = if (sy < 0) ay else 1f - ay
                                            var w = kotlin.math.abs(px - ax)
                                            var h = kotlin.math.abs(py - ay)
                                            if (k != null) {
                                                w = max(w, h / k)
                                                w = w.coerceIn(minN, min(maxW, maxH / k))
                                                h = w * k
                                            } else {
                                                w = w.coerceIn(minN, maxW); h = h.coerceIn(minN, maxH)
                                            }
                                            r.set(min(ax, ax + sx * w), min(ay, ay + sy * h), max(ax, ax + sx * w), max(ay, ay + sy * h))
                                        }
                                    }
                                    setCrop(r)
                                    c.consume()
                                }
                            }
                        }
                        else -> Unit
                    }
                }
        ) {
            revision.let { } // redesenha quando o bitmap muda
            drawImage(
                image = bitmap.asImageBitmap(),
                dstOffset = IntOffset(left.toInt(), top.toInt()),
                dstSize = IntSize(dw.toInt(), dh.toInt()),
            )
            if (lasso.size > 1) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(lasso[0].x, lasso[0].y)
                    for (i in 1 until lasso.size) lineTo(lasso[i].x, lasso[i].y)
                }
                drawPath(p, Color.Black.copy(alpha = 0.5f), style = Stroke(width = 6f, cap = StrokeCap.Round))
                drawPath(
                    p, Color.White,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))),
                )
            }
            cursor?.let { drawCircle(primary, radius = brushPx / 2f, center = it, style = Stroke(width = 3f)) }
            if (mode == CutMode.CROP) {
                val l = left + crop.left * dw; val t = top + crop.top * dh
                val r = left + crop.right * dw; val b = top + crop.bottom * dh
                val dim = Color.Black.copy(alpha = 0.55f)
                drawRect(dim, Offset(left, top), androidx.compose.ui.geometry.Size(dw, t - top))
                drawRect(dim, Offset(left, b), androidx.compose.ui.geometry.Size(dw, top + dh - b))
                drawRect(dim, Offset(left, t), androidx.compose.ui.geometry.Size(l - left, b - t))
                drawRect(dim, Offset(r, t), androidx.compose.ui.geometry.Size(left + dw - r, b - t))
                val thin = 1.dp.toPx()
                for (i in 1..2) {
                    val gx = l + (r - l) * i / 3f
                    val gy = t + (b - t) * i / 3f
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(gx, t), Offset(gx, b), thin)
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(l, gy), Offset(r, gy), thin)
                }
                drawRect(Color.White, Offset(l, t), androidx.compose.ui.geometry.Size(r - l, b - t), style = Stroke(2.dp.toPx()))
                val hl = 22.dp.toPx()
                val hw = 5.dp.toPx()
                for ((cx, cy) in listOf(l to t, r to t, r to b, l to b)) {
                    val sx = if (cx == l) 1f else -1f
                    val sy = if (cy == t) 1f else -1f
                    drawLine(Brand.Lemon, Offset(cx, cy), Offset(cx + sx * hl, cy), hw, cap = StrokeCap.Square)
                    drawLine(Brand.Lemon, Offset(cx, cy), Offset(cx, cy + sy * hl), hw, cap = StrokeCap.Square)
                }
            }
        }
    }
}

@Composable
private fun CutoutControls(
    mode: CutMode,
    brushDp: Float,
    onBrush: (Float) -> Unit,
    onMode: (CutMode) -> Unit,
    onReset: () -> Unit,
    onNext: () -> Unit,
    cropAspect: Float?,
    onCropAspect: (Float?) -> Unit,
    onApplyCrop: () -> Unit,
    onCancelCrop: () -> Unit,
    onRotate: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground),
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(vertical = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ModeChip(CutMode.AUTO, mode, Icons.Rounded.AutoFixHigh, R.string.mode_auto, onMode, highlight = true)
                ModeChip(CutMode.CROP, mode, Icons.Rounded.Crop, R.string.mode_crop, onMode)
                ModeChip(CutMode.LASSO, mode, Icons.Rounded.Gesture, R.string.mode_lasso, onMode)
                ModeChip(CutMode.ERASER, mode, Icons.Rounded.CleaningServices, R.string.mode_eraser, onMode)
                ModeChip(CutMode.CIRCLE, mode, Icons.Rounded.PanoramaFishEye, R.string.mode_circle, onMode)
                ModeChip(CutMode.SQUARE, mode, Icons.Rounded.CropSquare, R.string.mode_square, onMode)
                ModeChip(CutMode.ORIGINAL, mode, Icons.Rounded.Image, R.string.mode_original, onMode)
            }
            val hint = when (mode) {
                CutMode.LASSO -> stringResource(R.string.lasso_hint)
                CutMode.ERASER -> stringResource(R.string.eraser_hint)
                CutMode.CROP -> stringResource(R.string.crop_hint)
                else -> null
            }
            hint?.let {
                Text(
                    it, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            if (mode == CutMode.ERASER) {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(stringResource(R.string.brush_size), style = MaterialTheme.typography.labelMedium)
                    Slider(value = brushDp, onValueChange = onBrush, valueRange = 8f..72f)
                }
            }
            if (mode == CutMode.CROP) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CROP_ASPECTS.forEach { (name, a) ->
                        PopChip(
                            selected = cropAspect == a, onClick = { onCropAspect(a) },
                            label = { Text(if (a == null) stringResource(R.string.crop_free) else name) },
                        )
                    }
                }
                Row(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onRotate) { Icon(Icons.AutoMirrored.Rounded.RotateRight, stringResource(R.string.rotate_90)) }
                    TextButton(onClick = onCancelCrop) { Text(stringResource(R.string.cancel)) }
                    PopButton(
                        text = stringResource(R.string.crop_apply),
                        icon = Icons.Rounded.Crop,
                        onClick = onApplyCrop,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onReset) {
                    Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.reset))
                }
                PopButton(
                    text = stringResource(R.string.next),
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ModeChip(
    m: CutMode,
    current: CutMode,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: Int,
    onMode: (CutMode) -> Unit,
    highlight: Boolean = false,
) {
    PopChip(
        selected = m == current,
        onClick = { onMode(m) },
        label = { Text(stringResource(label)) },
        leadingIcon = {
            Icon(icon, null, Modifier.size(18.dp), tint = if (highlight && m != current) Brand.Coral else LocalContentColor.current)
        },
    )
}

@Composable
private fun LocalContentColorFallback(): Color = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
internal fun EmptyPicker(onPick: () -> Unit, onPickFile: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PopIconBlock(Icons.Rounded.InsertPhoto, fill = Brand.Lemon, size = 120.dp)
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.pick_image_hint), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(18.dp))
        PopButton(stringResource(R.string.pick_image), Icons.Rounded.InsertPhoto, onPick)
        if (onPickFile != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onPickFile) {
                Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.pick_file))
            }
        }
    }
}

// ------------------------------------------------------------------------------------
// Etapa 2: composição (posição, texto, borda, emoji)
// ------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditControls(
    selectedId: Long?, onSelect: (Long?) -> Unit,
    spec: StickerSpec, onSpec: (StickerSpec) -> Unit,
    onEditText: (TextEdit) -> Unit,
    outlineOn: Boolean, onOutlineOn: (Boolean) -> Unit,
    outlineColor: Color, onOutlineColor: (Color) -> Unit,
    outlineWidth: Float, onOutlineWidth: (Float) -> Unit,
    emojis: List<String>, onEmojis: (List<String>) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground),
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LayerTools(
                    spec = spec, onSpec = onSpec,
                    selectedId = selectedId, onSelect = onSelect,
                    onEdit = onEditText,
                    imageTools = { ImageTools(spec, onSpec) },
                )

                // Borda
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(stringResource(R.string.outline), Modifier.weight(1f))
                    Switch(checked = outlineOn, onCheckedChange = onOutlineOn)
                }
                if (outlineOn) {
                    ColorRow(outlineColor, onOutlineColor)
                    Text(stringResource(R.string.outline_width), style = MaterialTheme.typography.labelMedium)
                    Slider(value = outlineWidth, onValueChange = onOutlineWidth, valueRange = 0.01f..0.08f)
                }

                // Emoji
                SectionTitle(stringResource(R.string.emoji))
                EmojiPicker(selected = emojis, onChange = onEmojis)
            }
            PopButton(
                text = stringResource(R.string.save_sticker),
                icon = Icons.Rounded.Check,
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall, modifier = modifier)
}

@Composable
internal fun ColorRow(selected: Color, onSelect: (Color) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PALETTE.forEach { c ->
            val isSel = c.toArgb() == selected.toArgb()
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (isSel) 3.dp else 1.dp,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(c) }
            )
        }
    }
}

private val EMOJIS = listOf(
    "😀", "😂", "🤣", "😍", "🥰", "😎", "😜", "🤔", "😴", "😭", "😡", "😱",
    "🥳", "🤡", "👀", "👍", "👏", "🙏", "🙌", "💪", "❤️", "🔥", "✨", "💯",
    "🎉", "😅", "🤯", "🥺", "😏", "🤝", "☕", "🍕",
)

/** Seleção de até 3 emojis (o WhatsApp usa para sugerir a figurinha). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiPicker(selected: List<String>, onChange: (List<String>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EMOJIS.forEach { e ->
            val isSel = e in selected
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable {
                        onChange(
                            when {
                                isSel -> selected - e
                                selected.size >= StickerLimits.MAX_EMOJIS -> selected.drop(1) + e
                                else -> selected + e
                            }
                        )
                    },
                contentAlignment = Alignment.Center,
            ) { Text(e, fontSize = 20.sp) }
        }
    }
}
