package com.tessera.launcher.data.helper

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

@Immutable
data class AppUpdateInfo(
    val hasUpdate: Boolean,
    val remoteVersion: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releaseUrl: String,
    val sha256ChecksumUrl: String? = null
) {
    val hasDirectApk: Boolean
        get() = downloadUrl.endsWith(".apk", ignoreCase = true) &&
            TesseraUpdateManager.isAllowedDownloadUrl(downloadUrl)
}

object TesseraUpdateManager {

    private const val PREFS_NAME = "tessera_launcher_update_prefs"
    private const val KEY_LAST_CHECK = "last_check_timestamp"
    private const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L
    private const val UPDATES_CACHE_DIR = "updates"
    private const val MAX_REDIRECT_HOPS = 6
    private val SHA256_REGEX = Regex("\\b([a-fA-F0-9]{64})\\b")

    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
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

    internal fun parseSha256Hex(rawText: String): String? {
        return SHA256_REGEX.find(rawText.trim())?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
    }

    internal fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun sanitizeVersionToken(version: String): String {
        val cleaned = version.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return cleaned.ifBlank { "latest" }
    }

    private fun updatesCacheDir(context: Context): File =
        File(context.cacheDir, UPDATES_CACHE_DIR).apply { if (!exists()) mkdirs() }

    private fun targetApkFile(context: Context, remoteVersion: String): File =
        File(updatesCacheDir(context), "tessera-update-${sanitizeVersionToken(remoteVersion)}.apk")

    private fun isApkPackageValid(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || apkFile.length() <= 0L) return false
        val archiveInfo = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }.getOrNull() ?: return false
        return archiveInfo.packageName == context.packageName
    }

    private fun openValidatedHttpsConnection(
        initialUrl: String,
        acceptHeader: String? = null,
        connectTimeoutMs: Int = 12_000,
        readTimeoutMs: Int = 30_000
    ): HttpURLConnection {
        var currentUrl = initialUrl.trim()
        repeat(MAX_REDIRECT_HOPS + 1) {
            if (!isAllowedDownloadUrl(currentUrl)) {
                throw SecurityException("URL de atualização não autorizada.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Tessera-Launcher-Android")
                if (!acceptHeader.isNullOrBlank()) {
                    setRequestProperty("Accept", acceptHeader)
                }
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
            }
            val code = conn.responseCode
            if (code in setOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308
                )
            ) {
                val location = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                if (location.isBlank()) {
                    throw IllegalStateException("Redirecionamento inválido ao baixar atualização.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Muitos redirecionamentos ao baixar atualização.")
    }

    private suspend fun fetchExpectedSha256(sha256Url: String): String? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = openValidatedHttpsConnection(sha256Url, connectTimeoutMs = 8_000, readTimeoutMs = 10_000)
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseSha256Hex(body)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun getCachedValidApk(
        context: Context,
        updateInfo: AppUpdateInfo
    ): File? = withContext(Dispatchers.IO) {
        val candidate = targetApkFile(context, updateInfo.remoteVersion)
        if (!isApkPackageValid(context, candidate)) return@withContext null
        val shaUrl = updateInfo.sha256ChecksumUrl
        if (!shaUrl.isNullOrBlank() && isAllowedDownloadUrl(shaUrl)) {
            val expected = runCatching { fetchExpectedSha256(shaUrl) }.getOrNull()
            if (expected != null) {
                val actual = runCatching { computeFileSha256(candidate) }.getOrNull()
                if (!expected.equals(actual, ignoreCase = true)) {
                    candidate.delete()
                    return@withContext null
                }
            }
        }
        candidate
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        updateInfo: AppUpdateInfo,
        onDownloadProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit,
        onVerifying: () -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!updateInfo.hasDirectApk) {
            return@withContext Result.failure(IllegalStateException("APK direto não encontrado nesta release."))
        }

        val cacheDir = updatesCacheDir(context)
        val finalFile = targetApkFile(context, updateInfo.remoteVersion)
        val partFile = File(cacheDir, "${finalFile.name}.part")

        var conn: HttpURLConnection? = null
        try {
            // Reaproveita APK já baixado e íntegro para a mesma versão
            getCachedValidApk(context, updateInfo)?.let { cached ->
                return@withContext Result.success(cached)
            }

            // Limpa arquivos antigos de atualizações anteriores
            cacheDir.listFiles()?.forEach { existing ->
                if (existing.name != finalFile.name) {
                    existing.delete()
                }
            }
            if (partFile.exists()) partFile.delete()

            conn = openValidatedHttpsConnection(
                initialUrl = updateInfo.downloadUrl,
                acceptHeader = "application/vnd.android.package-archive, application/octet-stream"
            )
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(
                    IllegalStateException("Falha no download (HTTP ${conn.responseCode}).")
                )
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
            var downloaded = 0L
            var lastNotifyMs = 0L
            onDownloadProgress(0L, totalBytes)

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        if (read > 0) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastNotifyMs >= 90L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastNotifyMs = now
                                onDownloadProgress(downloaded, totalBytes)
                            }
                        }
                    }
                    output.flush()
                }
            }
            onDownloadProgress(downloaded, totalBytes)

            currentCoroutineContext().ensureActive()
            onVerifying()

            // Valida SHA-256 quando publicado junto à release
            val shaUrl = updateInfo.sha256ChecksumUrl
            if (!shaUrl.isNullOrBlank() && isAllowedDownloadUrl(shaUrl)) {
                val expectedSha = fetchExpectedSha256(shaUrl)
                if (expectedSha != null) {
                    val actualSha = computeFileSha256(partFile)
                    if (!expectedSha.equals(actualSha, ignoreCase = true)) {
                        partFile.delete()
                        return@withContext Result.failure(
                            SecurityException("Falha na verificação de integridade (SHA-256) do pacote.")
                        )
                    }
                }
            }

            // Valida se o arquivo é um APK autêntico do Tessera Launcher
            if (!isApkPackageValid(context, partFile)) {
                partFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("O pacote baixado não é um APK válido do Tessera Launcher.")
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            Result.success(finalFile)
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (e: Exception) {
            partFile.delete()
            Result.failure(
                IllegalStateException(
                    e.message?.takeIf { it.isNotBlank() } ?: "Não foi possível baixar a atualização.",
                    e
                )
            )
        } finally {
            conn?.disconnect()
        }
    }

    fun cleanupPartialDownloads(context: Context) {
        runCatching {
            updatesCacheDir(context).listFiles()?.forEach { file ->
                if (file.name.endsWith(".part")) {
                    file.delete()
                }
            }
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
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
