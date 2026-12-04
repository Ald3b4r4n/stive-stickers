package br.com.arsoftwaredevelopment.stivestickers.image

import android.content.Context
import android.graphics.Bitmap
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Remoção de fundo no próprio aparelho com ML Kit Subject Segmentation
 * (mesma tecnologia encontrada nos dois apps de referência).
 * O modelo é entregue pelo Google Play Services; nenhuma foto sai do celular.
 */
object BackgroundRemover {

    sealed interface Result {
        data class Success(val bitmap: Bitmap) : Result
        data object NothingFound : Result
        data class Failure(val error: Throwable) : Result
    }

    private val segmenter: SubjectSegmenter by lazy {
        SubjectSegmentation.getClient(
            SubjectSegmenterOptions.Builder().enableForegroundBitmap().build()
        )
    }

    /** Pede a instalação antecipada do módulo (útil quando o APK não vem da Play Store). */
    fun prefetchModel(context: Context) {
        runCatching {
            ModuleInstall.getClient(context)
                .installModules(ModuleInstallRequest.newBuilder().addApi(segmenter).build())
        }
    }

    suspend fun removeBackground(
        context: Context,
        source: Bitmap,
        onDownloading: () -> Unit = {},
    ): Result {
        var lastError: Throwable? = null
        repeat(20) { attempt ->
            try {
                val result = segmenter.process(InputImage.fromBitmap(source, 0)).await()
                val fg = result.foregroundBitmap ?: return Result.NothingFound
                val scaled = if (fg.width != source.width || fg.height != source.height) {
                    Bitmap.createScaledBitmap(fg, source.width, source.height, true)
                } else fg
                return Result.Success(with(ImageUtils) { scaled.ensureArgb() })
            } catch (t: Throwable) {
                lastError = t
                // Modelo ainda não baixado: solicita e tenta novamente.
                if (attempt == 0) {
                    onDownloading()
                    runCatching {
                        ModuleInstall.getClient(context)
                            .installModules(ModuleInstallRequest.newBuilder().addApi(segmenter).build())
                            .await()
                    }
                }
                delay(2500)
            }
        }
        return Result.Failure(lastError ?: IllegalStateException("Falha desconhecida"))
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }
}
