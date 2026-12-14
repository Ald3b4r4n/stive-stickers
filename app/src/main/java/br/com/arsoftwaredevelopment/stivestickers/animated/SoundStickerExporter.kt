package br.com.arsoftwaredevelopment.stivestickers.animated

import android.content.ContentValues
import android.content.Context
import android.graphics.RectF
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import br.com.arsoftwaredevelopment.stivestickers.image.StickerSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max

/**
 * Caminho alternativo da "figurinha com som", para quem usa um WhatsApp que ainda não aceita
 * som em pacotes de outros apps: prepara o vídeo — trecho de até 5 s, quadrado 512x512, com o
 * áudio original — e salva na galeria, pronto para o criador de figurinhas do próprio WhatsApp.
 * O caminho principal (som dentro do pacote) está no pacote `sound`.
 */
object SoundStickerExporter {

    /** O criador de figurinhas do WhatsApp aproveita no máximo 5 s do som de um vídeo. */
    const val MAX_DURATION_MS = 5_000L

    /**
     * Converte o enquadramento do editor (StickerSpec sobre um quadro w x h) na área
     * visível do vídeo, normalizada de 0 a 1 (rotação é ignorada).
     */
    fun visibleRegion(frameW: Int, frameH: Int, spec: StickerSpec): RectF {
        val size = 1f
        val base = 0.92f * size / max(frameW, frameH)
        val s = base * spec.scale
        val cx = size * (0.5f + spec.offsetX)
        val cy = size * (0.5f + spec.offsetY)
        fun fx(x: Float) = (x - cx) / s + frameW / 2f
        fun fy(y: Float) = (y - cy) / s + frameH / 2f
        return RectF(
            (fx(0f) / frameW).coerceIn(0f, 1f), (fy(0f) / frameH).coerceIn(0f, 1f),
            (fx(size) / frameW).coerceIn(0f, 1f), (fy(size) / frameH).coerceIn(0f, 1f),
        )
    }

    @OptIn(UnstableApi::class)
    suspend fun export(context: Context, source: Uri, startMs: Long, endMs: Long, region: RectF): Uri {
        val dir = File(context.cacheDir, "sound").apply { mkdirs() }
        val out = File(dir, "stive_sound_${System.currentTimeMillis()}.mp4")
        val end = minOf(endMs, startMs + MAX_DURATION_MS)

        val item = MediaItem.Builder()
            .setUri(source)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder().setStartPositionMs(startMs).setEndPositionMs(end).build()
            )
            .build()
        // Coordenadas normalizadas do Media3: x e y de -1 a 1, y para cima.
        val crop = Crop(
            region.left * 2 - 1, region.right * 2 - 1,
            1 - region.bottom * 2, 1 - region.top * 2,
        )
        val edited = EditedMediaItem.Builder(item)
            .setEffects(Effects(emptyList(), listOf(crop, Presentation.createForWidthAndHeight(512, 512, Presentation.LAYOUT_SCALE_TO_FIT))))
            .build()

        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) cont.resume(Unit)
                        }

                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            if (cont.isActive) cont.resumeWithException(exportException)
                        }
                    })
                    .build()
                transformer.start(edited, out.absolutePath)
                cont.invokeOnCancellation { transformer.cancel() }
            }
        }
        return withContext(Dispatchers.IO) { saveToGallery(context, out).also { out.delete() } }
    }

    private fun saveToGallery(context: Context, file: File): Uri {
        val name = "StiveStickers_${System.currentTimeMillis()}.mp4"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Stive Stickers")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: error("Falha ao salvar na galeria")
            resolver.openOutputStream(uri)?.use { os -> file.inputStream().use { it.copyTo(os) } }
            values.clear(); values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Stive Stickers").apply { mkdirs() }
            val dest = File(dir, name)
            file.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf("video/mp4"), null)
            return Uri.fromFile(dest)
        }
    }
}
