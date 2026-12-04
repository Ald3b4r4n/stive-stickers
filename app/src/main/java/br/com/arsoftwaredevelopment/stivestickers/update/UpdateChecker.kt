package br.com.arsoftwaredevelopment.stivestickers.update

import br.com.arsoftwaredevelopment.stivestickers.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Sistema de versões: compara a versão instalada (SemVer de version.properties)
 * com a última release publicada no GitHub.
 */
object UpdateChecker {

    data class Release(
        val version: String,
        val pageUrl: String,
        val apkUrl: String?,
        val notes: String,
        /** Arquivo .sha256 publicado junto do APK (para conferir o download). */
        val sha256Url: String? = null,
        val apkSize: Long = 0,
    )

    sealed interface Status {
        data object UpToDate : Status
        data class Available(val release: Release) : Status
        data class Error(val error: Throwable) : Status
    }

    /** Último resultado conhecido (compartilhado entre a tela inicial e a tela Sobre). */
    val latest = kotlinx.coroutines.flow.MutableStateFlow<Status?>(null)

    suspend fun check(currentVersion: String = BuildConfig.VERSION_NAME): Status = withContext(Dispatchers.IO) {
        try {
            val release = fetchLatest()
            if (compare(release.version, currentVersion) > 0) Status.Available(release) else Status.UpToDate
        } catch (t: Throwable) {
            Status.Error(t)
        }
    }.also { if (it !is Status.Error || latest.value == null) latest.value = it }

    private fun fetchLatest(): Release {
        val conn = URL("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest")
            .openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "StiveStickers-Android")
        try {
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val assets = json.optJSONArray("assets")
            var apk: String? = null
            var sha: String? = null
            var size = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name")
                    when {
                        name.endsWith(".apk") && apk == null -> {
                            apk = a.optString("browser_download_url"); size = a.optLong("size")
                        }
                        name.endsWith(".apk.sha256") -> sha = a.optString("browser_download_url")
                    }
                }
            }
            return Release(
                version = json.getString("tag_name").removePrefix("v"),
                pageUrl = json.optString("html_url"),
                apkUrl = apk,
                notes = json.optString("body"),
                sha256Url = sha,
                apkSize = size,
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Compara versões SemVer "1.2.3" (sufixos como "-debug" são ignorados). */
    fun compare(a: String, b: String): Int {
        fun parts(v: String) = v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val pa = parts(a)
        val pb = parts(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = (pa.getOrElse(i) { 0 }).compareTo(pb.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }
}
