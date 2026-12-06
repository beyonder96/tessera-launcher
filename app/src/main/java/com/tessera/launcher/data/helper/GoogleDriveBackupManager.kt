package com.tessera.launcher.data.helper

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DriveBackupMetadata(
    val fileId: String,
    val name: String,
    val modifiedTimeIso: String?,
    val sizeBytes: Long?
)

sealed interface DriveAuthResult {
    data class Authorized(
        val accessToken: String,
        val accountEmail: String? = null
    ) : DriveAuthResult

    data class NeedsResolution(
        val pendingIntent: PendingIntent
    ) : DriveAuthResult

    data class Error(
        val message: String
    ) : DriveAuthResult
}

/**
 * Gerenciador de backup automático na nuvem via Google Drive REST API v3 (`appDataFolder`).
 * Utiliza `Identity.getAuthorizationClient` (OAuth2 nativo via Play Services) + `HttpURLConnection`.
 */
object GoogleDriveBackupManager {

    const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
    const val BACKUP_FILE_NAME = "tessera_launcher_backup.json"
    const val AUTO_BACKUP_INTERVAL_MS = 24L * 60L * 60L * 1000L

    private const val DRIVE_FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    suspend fun requestDriveAccessToken(
        context: Context,
        accountEmail: String? = null
    ): DriveAuthResult {
        return try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(SCOPE_DRIVE_APPDATA)))
            val cleanEmail = accountEmail?.trim()?.takeIf { it.isNotBlank() }
            if (cleanEmail != null) {
                builder.setAccount(Account(cleanEmail, "com.google"))
            }
            val result = Identity.getAuthorizationClient(context)
                .authorize(builder.build())
                .awaitResult()
            mapAuthorizationResult(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            DriveAuthResult.Error(
                "Não foi possível autorizar o Google Drive (código ${e.statusCode}). Verifique os Serviços do Google Play."
            )
        } catch (t: Throwable) {
            DriveAuthResult.Error(
                t.localizedMessage ?: "Falha inesperada ao conectar ao Google Drive."
            )
        }
    }

    fun extractAuthFromIntent(context: Context, data: Intent?): DriveAuthResult {
        if (data == null) {
            return DriveAuthResult.Error("Autorização do Google Drive cancelada.")
        }
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            mapAuthorizationResult(result)
        } catch (e: ApiException) {
            DriveAuthResult.Error(
                "Falha ao concluir autorização do Google Drive (código ${e.statusCode})."
            )
        } catch (t: Throwable) {
            DriveAuthResult.Error(
                t.localizedMessage ?: "Erro ao processar resposta do Google Drive."
            )
        }
    }

    private fun mapAuthorizationResult(result: AuthorizationResult): DriveAuthResult {
        if (result.hasResolution()) {
            val pendingIntent = result.pendingIntent
            if (pendingIntent != null) {
                return DriveAuthResult.NeedsResolution(pendingIntent)
            }
        }
        val token = result.accessToken?.takeIf { it.isNotBlank() }
            ?: return DriveAuthResult.Error("Google Drive não retornou um token de acesso válido.")
        val email = result.toGoogleSignInAccount()?.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        return DriveAuthResult.Authorized(accessToken = token, accountEmail = email)
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun findLatestBackupFile(accessToken: String): Result<DriveBackupMetadata?> = withContext(Dispatchers.IO) {
        runCatching {
            val query = URLEncoder.encode(
                "name='$BACKUP_FILE_NAME' and trashed=false",
                Charsets.UTF_8.name()
            )
            val fields = URLEncoder.encode("files(id,name,modifiedTime,size)", Charsets.UTF_8.name())
            val orderBy = URLEncoder.encode("modifiedTime desc", Charsets.UTF_8.name())
            val url = "$DRIVE_FILES_ENDPOINT?spaces=appDataFolder&q=$query&fields=$fields&orderBy=$orderBy&pageSize=1"

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                val body = readHttpStream(conn, code)
                if (code !in 200..299) {
                    throw IllegalStateException(parseDriveErrorMessage(body, code))
                }
                parseDriveFilesListResponse(body)
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun uploadBackup(accessToken: String, backupJson: String): Result<DriveBackupMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = findLatestBackupFile(accessToken).getOrThrow()
            if (existing != null) {
                patchExistingBackup(accessToken, existing.fileId, backupJson)
            } else {
                createNewBackup(accessToken, backupJson)
            }
        }
    }

    suspend fun downloadLatestBackup(accessToken: String): Result<Pair<DriveBackupMetadata, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val metadata = findLatestBackupFile(accessToken).getOrThrow()
                ?: throw IllegalStateException("Nenhum backup do Tessera foi encontrado no seu Google Drive.")
            val url = "$DRIVE_FILES_ENDPOINT/${metadata.fileId}?alt=media"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                val code = conn.responseCode
                val body = readHttpStream(conn, code)
                if (code !in 200..299) {
                    throw IllegalStateException(parseDriveErrorMessage(body, code))
                }
                metadata to body
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun patchExistingBackup(
        accessToken: String,
        fileId: String,
        backupJson: String
    ): DriveBackupMetadata {
        val fields = URLEncoder.encode("id,name,modifiedTime,size", Charsets.UTF_8.name())
        val url = "$DRIVE_UPLOAD_ENDPOINT/$fileId?uploadType=media&fields=$fields"
        val payload = backupJson.toByteArray(Charsets.UTF_8)
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setFixedLengthStreamingMode(payload.size)
        }
        try {
            conn.outputStream.use { it.write(payload) }
            val code = conn.responseCode
            val body = readHttpStream(conn, code)
            if (code !in 200..299) {
                throw IllegalStateException(parseDriveErrorMessage(body, code))
            }
            return parseDriveSingleFileResponse(body)
                ?: DriveBackupMetadata(fileId = fileId, name = BACKUP_FILE_NAME, modifiedTimeIso = null, sizeBytes = payload.size.toLong())
        } finally {
            conn.disconnect()
        }
    }

    private fun createNewBackup(
        accessToken: String,
        backupJson: String
    ): DriveBackupMetadata {
        val boundary = "tessera_drive_boundary_${System.currentTimeMillis()}"
        val payload = buildMultipartCreateBody(boundary, BACKUP_FILE_NAME, backupJson)
        val fields = URLEncoder.encode("id,name,modifiedTime,size", Charsets.UTF_8.name())
        val url = "$DRIVE_UPLOAD_ENDPOINT?uploadType=multipart&fields=$fields"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            setFixedLengthStreamingMode(payload.size)
        }
        try {
            conn.outputStream.use { it.write(payload) }
            val code = conn.responseCode
            val body = readHttpStream(conn, code)
            if (code !in 200..299) {
                throw IllegalStateException(parseDriveErrorMessage(body, code))
            }
            return parseDriveSingleFileResponse(body)
                ?: throw IllegalStateException("Google Drive não retornou metadados do arquivo criado.")
        } finally {
            conn.disconnect()
        }
    }

    private fun readHttpStream(conn: HttpURLConnection, responseCode: Int): String {
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    internal fun buildMultipartCreateBody(
        boundary: String,
        fileName: String,
        jsonPayload: String
    ): ByteArray {
        val metadataJson = """{"name":"${escapeJsonValue(fileName)}","parents":["appDataFolder"],"mimeType":"application/json"}"""
        val out = ByteArrayOutputStream()
        val header = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
        }
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(jsonPayload.toByteArray(Charsets.UTF_8))
        out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        return out.toByteArray()
    }

    internal fun parseDriveFilesListResponse(jsonStr: String): DriveBackupMetadata? {
        val root = runCatching { SimpleJson.parse(jsonStr) as? Map<*, *> }.getOrNull() ?: return null
        val files = root["files"] as? List<*> ?: return null
        val first = files.firstOrNull() as? Map<*, *> ?: return null
        return mapToMetadata(first)
    }

    internal fun parseDriveSingleFileResponse(jsonStr: String): DriveBackupMetadata? {
        val root = runCatching { SimpleJson.parse(jsonStr) as? Map<*, *> }.getOrNull() ?: return null
        return mapToMetadata(root)
    }

    internal fun parseDriveErrorMessage(body: String, httpCode: Int): String {
        if (httpCode == 401) {
            return "Sessão do Google Drive expirada. Autorize novamente para sincronizar."
        }
        val root = runCatching { SimpleJson.parse(body) as? Map<*, *> }.getOrNull()
        val errorObj = root?.get("error") as? Map<*, *>
        val msg = errorObj?.get("message") as? String
        return if (!msg.isNullOrBlank()) {
            "Google Drive ($httpCode): $msg"
        } else {
            "Falha ao comunicar com Google Drive (HTTP $httpCode)."
        }
    }

    internal fun shouldRunAutoBackup(
        enabled: Boolean,
        lastBackupAtMs: Long,
        nowMs: Long,
        minIntervalMs: Long = AUTO_BACKUP_INTERVAL_MS
    ): Boolean {
        if (!enabled) return false
        if (lastBackupAtMs <= 0L) return true
        return (nowMs - lastBackupAtMs) >= minIntervalMs
    }

    private fun mapToMetadata(obj: Map<*, *>): DriveBackupMetadata? {
        val id = obj["id"] as? String ?: return null
        val name = (obj["name"] as? String) ?: BACKUP_FILE_NAME
        val modifiedTime = obj["modifiedTime"] as? String
        val sizeBytes = when (val rawSize = obj["size"]) {
            is Number -> rawSize.toLong()
            is String -> rawSize.toLongOrNull()
            else -> null
        }
        return DriveBackupMetadata(
            fileId = id,
            name = name,
            modifiedTimeIso = modifiedTime,
            sizeBytes = sizeBytes
        )
    }

    private fun escapeJsonValue(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { ex ->
            if (cont.isActive) cont.resumeWithException(ex)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}
