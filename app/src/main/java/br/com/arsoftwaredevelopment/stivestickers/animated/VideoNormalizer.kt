package br.com.arsoftwaredevelopment.stivestickers.animated

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Regrava um vídeo como MP4 comum (H.264, não fragmentado).
 *
 * Alguns MP4 — por exemplo os do X/Twitter, que são fragmentados — não são lidos pelo
 * MediaMetadataRetriever do Android (sem duração ou sem quadros). O Media3 lê esses
 * arquivos; regravar resolve, e quando o vídeo já é H.264 é só uma troca de contêiner (rápido).
 */
object VideoNormalizer {

    private const val TAG = "VideoNormalizer"

    @OptIn(UnstableApi::class)
    suspend fun normalize(context: Context, source: Uri): File {
        val dir = File(context.cacheDir, "normalized").apply { mkdirs() }
        withContext(Dispatchers.IO) { dir.listFiles()?.forEach { it.delete() } }
        val out = File(dir, "video_${System.currentTimeMillis()}.mp4")
        val edited = EditedMediaItem.Builder(MediaItem.fromUri(source)).build()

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
                            Log.w(TAG, "Falha ao regravar o vídeo", exportException)
                            if (cont.isActive) cont.resumeWithException(exportException)
                        }
                    })
                    .build()
                transformer.start(edited, out.absolutePath)
                cont.invokeOnCancellation { transformer.cancel(); out.delete() }
            }
        }
        return out
    }
}
