package br.com.arsoftwaredevelopment.stivestickers.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.SystemClock
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.Segmenter
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Remoção de fundo no próprio aparelho. Nenhuma foto sai do celular.
 *
 * 1. **Subject Segmentation** (ML Kit, qualquer objeto): o modelo é entregue pelo Google
 *    Play Services sob demanda. Em alguns aparelhos esse download demora ou nunca acontece
 *    (Play Services desatualizado, ROMs sem certificação, rede restrita).
 * 2. **Selfie Segmentation** (ML Kit, embutido no APK): funciona offline e sem Play Services,
 *    otimizado para pessoas. Usado automaticamente quando o modelo 1 não fica pronto.
 */
object BackgroundRemover {

    enum class Engine { SUBJECT, SELFIE }

    sealed interface Result {
        data class Success(val bitmap: Bitmap, val engine: Engine) : Result
        data object NothingFound : Result
        data class Failure(val error: Throwable) : Result
    }

    sealed interface Status {
        /** Baixando o modelo do Play Services; [percent] é null enquanto o tamanho é desconhecido. */
        data class Downloading(val percent: Int?) : Status
        /** O modelo do Play Services não ficou pronto: usando o modelo embutido. */
        data object Fallback : Status
    }

    /** Tempo máximo sem nenhum progresso no download antes de desistir. */
    private const val DOWNLOAD_IDLE_TIMEOUT_MS = 25_000L
    /** Tempo máximo total do download. */
    private const val DOWNLOAD_MAX_MS = 120_000L
    private const val SELFIE_MAX_SIDE = 1024

    @Volatile private var subjectReady = false
    /** O modelo do Play Services falhou nesta sessão: não faz o usuário esperar de novo. */
    @Volatile private var subjectUnavailable = false

    private val subject: SubjectSegmenter by lazy {
        SubjectSegmentation.getClient(SubjectSegmenterOptions.Builder().enableForegroundBitmap().build())
    }

    private val selfie: Segmenter by lazy {
        Segmentation.getClient(
            SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build()
        )
    }

    private fun hasPlayServices(context: Context) = runCatching {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    }.getOrDefault(false)

    /** Pede a instalação antecipada do módulo (útil quando o APK não vem da Play Store). */
    fun prefetchModel(context: Context) {
        if (!hasPlayServices(context)) return
        runCatching {
            val client = ModuleInstall.getClient(context)
            client.areModulesAvailable(subject).addOnSuccessListener { r ->
                if (r.areModulesAvailable()) subjectReady = true
                else client.installModules(ModuleInstallRequest.newBuilder().addApi(subject).build())
            }
        }
    }

    suspend fun removeBackground(
        context: Context,
        source: Bitmap,
        onStatus: (Status) -> Unit = {},
    ): Result {
        if (!subjectUnavailable && hasPlayServices(context)) {
            // Qualquer erro do modelo do Play Services cai no modelo embutido, nunca derruba o app.
            val result = try {
                val ready = subjectReady || ensureSubjectModel(context, onStatus)
                if (ready) runSubject(source) else null
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                null
            }
            if (result != null) return result
            subjectUnavailable = true
            onStatus(Status.Fallback)
        }
        return runSelfie(source)
    }

    /** Garante o modelo do Play Services, acompanhando o progresso do download. */
    private suspend fun ensureSubjectModel(context: Context, onStatus: (Status) -> Unit): Boolean {
        val client = ModuleInstall.getClient(context)
        val available = withTimeoutOrNull(10_000) {
            runCatching { client.areModulesAvailable(subject).await().areModulesAvailable() }.getOrDefault(false)
        } ?: false
        if (available) { subjectReady = true; return true }

        onStatus(Status.Downloading(null))
        val state = AtomicInteger(ModuleInstallStatusUpdate.InstallState.STATE_UNKNOWN)
        val lastProgressAt = AtomicLong(SystemClock.elapsedRealtime())
        val listener = InstallStatusListener { update ->
            state.set(update.installState)
            lastProgressAt.set(SystemClock.elapsedRealtime())
            update.progressInfo?.let { p ->
                val pct = if (p.totalBytesToDownload > 0) (p.bytesDownloaded * 100 / p.totalBytesToDownload).toInt() else null
                onStatus(Status.Downloading(pct?.coerceIn(0, 100)))
            }
        }
        val request = ModuleInstallRequest.newBuilder().addApi(subject).setListener(listener).build()
        try {
            val response = withTimeoutOrNull(15_000) { client.installModules(request).await() } ?: return false
            if (response.areModulesAlreadyInstalled()) { subjectReady = true; return true }
            val started = SystemClock.elapsedRealtime()
            while (true) {
                when (state.get()) {
                    ModuleInstallStatusUpdate.InstallState.STATE_COMPLETED -> { subjectReady = true; return true }
                    ModuleInstallStatusUpdate.InstallState.STATE_FAILED,
                    ModuleInstallStatusUpdate.InstallState.STATE_CANCELED -> return false
                }
                val now = SystemClock.elapsedRealtime()
                if (now - lastProgressAt.get() > DOWNLOAD_IDLE_TIMEOUT_MS || now - started > DOWNLOAD_MAX_MS) return false
                delay(400)
            }
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            return false
        } finally {
            runCatching { client.unregisterListener(listener) }
        }
    }

    /** null = o modelo não respondeu (usar o embutido). */
    private suspend fun runSubject(source: Bitmap): Result? {
        repeat(4) {
            try {
                val result = subject.process(InputImage.fromBitmap(source, 0)).await()
                val fg = result.foregroundBitmap ?: return Result.NothingFound
                val scaled = if (fg.width != source.width || fg.height != source.height) {
                    Bitmap.createScaledBitmap(fg, source.width, source.height, true)
                } else fg
                return Result.Success(with(ImageUtils) { scaled.ensureArgb() }, Engine.SUBJECT)
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                // UNAVAILABLE = o módulo ainda está sendo preparado logo após o download.
                if (t is MlKitException && t.errorCode == MlKitException.UNAVAILABLE) delay(1500) else return null
            }
        }
        return null
    }

    /** Modelo embutido (pessoas): máscara de confiança aplicada como canal alfa suave. */
    private suspend fun runSelfie(source: Bitmap): Result = try {
        require(!source.isRecycled)
        val m = max(source.width, source.height)
        val input = if (m <= SELFIE_MAX_SIDE) source else Bitmap.createScaledBitmap(
            source,
            (source.width * SELFIE_MAX_SIDE / m.toFloat()).roundToInt().coerceAtLeast(1),
            (source.height * SELFIE_MAX_SIDE / m.toFloat()).roundToInt().coerceAtLeast(1),
            true,
        )
        val mask = selfie.process(InputImage.fromBitmap(input, 0)).await()
        withContext(Dispatchers.Default) {
            val w = mask.width
            val h = mask.height
            val buf = mask.buffer.apply { rewind() }
            val pixels = IntArray(w * h)
            var solid = 0
            for (i in 0 until w * h) {
                val c = buf.float
                // Transição suave entre 0,3 e 0,7 de confiança evita serrilhado na borda.
                val t = ((c - 0.3f) / 0.4f).coerceIn(0f, 1f)
                val a = t * t * (3 - 2 * t)
                if (a > 0.5f) solid++
                pixels[i] = (a * 255).roundToInt() shl 24
            }
            if (solid < w * h / 100) return@withContext Result.NothingFound
            val maskBmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
            val out = source.copy(Bitmap.Config.ARGB_8888, true)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            Canvas(out).drawBitmap(maskBmp, null, Rect(0, 0, out.width, out.height), paint)
            Result.Success(out, Engine.SELFIE)
        }
    } catch (t: Throwable) {
        if (t is kotlinx.coroutines.CancellationException) throw t
        Result.Failure(t)
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }
}
