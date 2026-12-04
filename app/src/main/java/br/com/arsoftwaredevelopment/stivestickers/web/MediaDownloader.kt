package br.com.arsoftwaredevelopment.stivestickers.web

import android.content.Context
import android.util.Base64
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** Baixa a mídia escolhida no navegador interno para o cache do app. */
object MediaDownloader {

    private const val MAX_BYTES = 30 * 1024 * 1024

    /** Ajusta URLs conhecidas para a variante animada mais compatível. */
    fun normalize(url: String): String {
        var u = url.trim()
        if (u.startsWith("//")) u = "https:$u"
        // GIPHY: miniaturas estáticas (_s) -> versão animada
        if (u.contains("giphy.com/media", ignoreCase = true)) {
            u = u.replace(Regex("/(\\w+)_s\\.(gif|webp)"), "/$1.$2")
        }
        return u
    }

    suspend fun download(context: Context, rawUrl: String, referer: String?, userAgent: String?): File =
        withContext(Dispatchers.IO) {
            val url = normalize(rawUrl)
            val dir = File(context.cacheDir, "imports").apply { mkdirs() }
            dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 3600_000L }?.forEach { it.delete() }

            if (url.startsWith("data:")) {
                val comma = url.indexOf(',')
                require(comma > 0 && url.substring(0, comma).contains("base64")) { "Formato de dados não suportado" }
                val bytes = Base64.decode(url.substring(comma + 1), Base64.DEFAULT)
                return@withContext File(dir, UUID.randomUUID().toString() + extFromMime(url.substring(5, comma))).apply { writeBytes(bytes) }
            }
            require(url.startsWith("http://") || url.startsWith("https://")) { "Endereço não suportado" }

            var current = URL(url)
            var conn: HttpURLConnection
            var redirects = 0
            while (true) {
                conn = (current.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    userAgent?.let { setRequestProperty("User-Agent", it) }
                    referer?.let { setRequestProperty("Referer", it) }
                    CookieManager.getInstance().getCookie(current.toString())?.let { setRequestProperty("Cookie", it) }
                }
                val code = conn.responseCode
                if (code in 300..399 && redirects < 5) {
                    val loc = conn.getHeaderField("Location") ?: break
                    current = URL(current, loc)
                    conn.disconnect()
                    redirects++
                    continue
                }
                break
            }
            try {
                require(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }
                val len = conn.contentLengthLong
                require(len <= MAX_BYTES) { "Arquivo grande demais" }
                val file = File(dir, UUID.randomUUID().toString() + extFromMime(conn.contentType ?: ""))
                conn.inputStream.use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var total = 0
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > MAX_BYTES) { file.delete(); error("Arquivo grande demais") }
                            out.write(buf, 0, n)
                        }
                    }
                }
                file
            } finally {
                conn.disconnect()
            }
        }

    private fun extFromMime(mime: String): String = when {
        mime.contains("gif") -> ".gif"
        mime.contains("webp") -> ".webp"
        mime.contains("mp4") -> ".mp4"
        mime.contains("webm") -> ".webm"
        mime.contains("video") -> ".mp4"
        else -> ".bin"
    }
}
