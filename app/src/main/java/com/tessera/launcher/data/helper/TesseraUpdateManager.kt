package com.tessera.launcher.data.helper

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@Immutable
data class AppUpdateInfo(
    val hasUpdate: Boolean,
    val remoteVersion: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releaseUrl: String,
    val sha256ChecksumUrl: String? = null
)

object TesseraUpdateManager {

    private const val PREFS_NAME = "tessera_launcher_update_prefs"
    private const val KEY_LAST_CHECK = "last_check_timestamp"
    private const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    internal fun isAllowedDownloadUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val parsed = URL(trimmed)
            val host = parsed.host.lowercase(Locale.US)
            if (host !in ALLOWED_DOWNLOAD_HOSTS) return@runCatching false
            if (host == "github.com") {
                parsed.path.startsWith("/beyonder96/tessera-launcher/")
            } else {
                true
            }
        }.getOrDefault(false)
    }

    suspend fun checkForUpdates(
        context: Context,
        repoOwner: String = "beyonder96",
        repoName: String = "tessera-launcher",
        forceCheck: Boolean = false
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastCheck = prefs.getLong(KEY_LAST_CHECK, 0L)
            val now = System.currentTimeMillis()

            if (!forceCheck && (now - lastCheck < CHECK_INTERVAL_MS)) {
                return@withContext null
            }

            val currentVersion = try {
                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                pInfo.versionName ?: ""
            } catch (_: Exception) {
                ""
            }

            val url = URL("https://api.github.com/repos/$repoOwner/$repoName/releases/latest")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Tessera-Launcher-Android")
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 8000
                readTimeout = 8000
            }

            if (conn.responseCode != 200) {
                return@withContext null
            }

            val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(jsonText)
            val tagName = json.optString("tag_name", "").trim()
            val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
            val releaseNotes = json.optString("body", "Nova versão disponível com melhorias.")
            val defaultReleaseUrl = "https://github.com/$repoOwner/$repoName/releases/latest"
            val rawReleaseUrl = json.optString("html_url", defaultReleaseUrl)
            val releaseUrl = if (isAllowedDownloadUrl(rawReleaseUrl)) rawReleaseUrl else defaultReleaseUrl

            var downloadUrl = releaseUrl
            var sha256Url: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                var releaseApkUrl: String? = null
                var nonDebugApkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val assetName = asset.optString("name", "")
                    val assetUrl = asset.optString("browser_download_url", "")
                    if (!isAllowedDownloadUrl(assetUrl)) continue

                    when {
                        assetName.endsWith(".apk.sha256", ignoreCase = true) -> {
                            sha256Url = assetUrl
                        }
                        assetName.contains("debug", ignoreCase = true) -> {
                            // Ignora APKs debug em atualizações de usuários finais
                        }
                        assetName.contains("release", ignoreCase = true) && assetName.endsWith(".apk", ignoreCase = true) -> {
                            releaseApkUrl = assetUrl
                        }
                        assetName.endsWith(".apk", ignoreCase = true) && nonDebugApkUrl == null -> {
                            nonDebugApkUrl = assetUrl
                        }
                    }
                }
                downloadUrl = releaseApkUrl ?: nonDebugApkUrl ?: releaseUrl
            }

            prefs.edit().putLong(KEY_LAST_CHECK, now).apply()

            val hasUpdate = isNewerVersion(remoteVersion, currentVersion)
            AppUpdateInfo(
                hasUpdate = hasUpdate,
                remoteVersion = remoteVersion,
                releaseNotes = releaseNotes,
                downloadUrl = downloadUrl,
                releaseUrl = releaseUrl,
                sha256ChecksumUrl = sha256Url
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Comparação SemVer resiliente a sufixos de pré-lançamento (`4.2.0-beta.1` < `4.2.0`).
     */
    fun isNewerVersion(remote: String, current: String): Boolean {
        if (remote.isBlank() || current.isBlank()) return false
        val cleanRemote = remote.removePrefix("v").removePrefix("V").trim()
        val cleanCurrent = current.removePrefix("v").removePrefix("V").trim()

        val remoteCore = cleanRemote.substringBefore('-')
        val currentCore = cleanCurrent.substringBefore('-')
        val remotePre = cleanRemote.substringAfter('-', "")
        val currentPre = cleanCurrent.substringAfter('-', "")

        val pRemote = remoteCore.split(".").map { it.toIntOrNull() ?: 0 }
        val pCurrent = currentCore.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(pRemote.size, pCurrent.size)
        for (i in 0 until maxLen) {
            val r = pRemote.getOrElse(i) { 0 }
            val c = pCurrent.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }

        // Mesma versão base: release estável supera pré-release (`4.2.0` > `4.2.0-beta.1`)
        if (remotePre.isEmpty() && currentPre.isNotEmpty()) return true
        if (remotePre.isNotEmpty() && currentPre.isEmpty()) return false
        return remotePre > currentPre
    }

    fun launchDownload(context: Context, downloadUrl: String) {
        if (!isAllowedDownloadUrl(downloadUrl)) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
