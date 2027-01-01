package com.tessera.launcher.data.helper

import android.content.Context
import androidx.compose.runtime.Immutable
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val isInstrumental: Boolean = false
)

@Immutable
data class TrackLyrics(
    val signature: String,
    val trackName: String,
    val artistName: String,
    val isSynced: Boolean,
    val isInstrumental: Boolean = false,
    val lines: List<LyricLine>
)

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Loaded(val lyrics: TrackLyrics) : LyricsUiState
    data object Unavailable : LyricsUiState
}

/**
 * Busca e cacheia letras sincronizadas (LRC) via LRCLIB (HTTPS público, sem dependências extras).
 * Todas as chamadas de rede e disco executam estritamente em Dispatchers.IO.
 */
object LyricsHelper {
    private const val API_BASE = "https://lrclib.net/api"
    private const val USER_AGENT = "TesseraLauncher/4.4 (https://github.com/beyonder96/tessera-launcher)"
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 6_000
    private const val CACHE_DIR_NAME = "standby_lyrics"
    private const val MAX_MEMORY_CACHE = 40
    private const val NOT_FOUND_SENTINEL = "__TESSERA_LYRICS_NOT_FOUND__"

    private val lrcTimestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val enhancedWordTagRegex = Regex("""<\d{1,2}:\d{2}(?:[.:]\d{1,3})?>""")
    private val noisyTitleRegex = Regex(
        """\s*[\(\[](?:remaster(?:ed)?|live|ao vivo|official\s*(?:video|audio|music\s*video|lyric\s*video)|lyrics?|feat\.?[^\)\]]*|ft\.?[^\)\]]*|explicit|deluxe|bonus\s*track|radio\s*edit|acoustic|acústico|version|versão|\d{4})[^\)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val featDashSuffixRegex = Regex("""\s+-\s+(?:remaster|live|ao vivo|acoustic|acústico|radio edit|feat\.|ft\.).*$""", RegexOption.IGNORE_CASE)

    private val memoryCacheLock = Any()
    private val memoryCache = object : LinkedHashMap<String, TrackLyrics?>(MAX_MEMORY_CACHE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TrackLyrics?>?): Boolean {
            return size > MAX_MEMORY_CACHE
        }
    }

    fun buildTrackSignature(title: String, artist: String, durationMs: Long): String {
        val durationSec = (durationMs / 1000L).coerceAtLeast(0L)
        return "${title.trim().lowercase()}|${artist.trim().lowercase()}|$durationSec"
    }

    fun cleanTrackTitle(raw: String): String {
        return raw
            .replace(noisyTitleRegex, "")
            .replace(featDashSuffixRegex, "")
            .trim()
            .ifBlank { raw.trim() }
    }

    fun cleanArtistName(raw: String): String {
        return raw
            .split(",", ";", " feat. ", " ft. ", " & ", " x ")
            .firstOrNull()
            ?.trim()
            .orEmpty()
            .ifBlank { raw.trim() }
    }

    fun parseLrc(lrcRaw: String): List<LyricLine> {
        if (lrcRaw.isBlank()) return emptyList()
        val parsed = mutableListOf<LyricLine>()

        lrcRaw.lineSequence().forEach { rawLine ->
            val matches = lrcTimestampRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) return@forEach

            val text = rawLine
                .replace(lrcTimestampRegex, "")
                .replace(enhancedWordTagRegex, "")
                .trim()

            matches.forEach { match ->
                val min = match.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = match.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = (min * 60_000L) + (sec * 1_000L) + millis
                parsed.add(
                    LyricLine(
                        timestampMs = totalMs,
                        text = text,
                        isInstrumental = text.isBlank()
                    )
                )
            }
        }

        val sorted = parsed.sortedBy { it.timestampMs }
        val result = mutableListOf<LyricLine>()
        for (i in sorted.indices) {
            val line = sorted[i]
            if (line.text.isNotBlank()) {
                result.add(line)
            } else {
                // Mantém pausa instrumental apenas quando houver intervalo relevante (>= 5s)
                val nextTs = sorted.getOrNull(i + 1)?.timestampMs
                if (nextTs != null && (nextTs - line.timestampMs) >= 5_000L) {
                    result.add(line.copy(text = "•••", isInstrumental = true))
                }
            }
        }
        return result
    }

    fun parsePlainLyrics(plainRaw: String): List<LyricLine> {
        if (plainRaw.isBlank()) return emptyList()
        return plainRaw
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line -> LyricLine(timestampMs = idx * 4_000L, text = line) }
            .toList()
    }

    fun findActiveLyricIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        if (positionMs < lines.first().timestampMs) return -1

        var low = 0
        var high = lines.lastIndex
        var ans = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= positionMs) {
                ans = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return ans
    }

    suspend fun fetchLyrics(
        context: Context,
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ): TrackLyrics? = withContext(Dispatchers.IO) {
        val trimmedTitle = title.trim()
        val trimmedArtist = artist.trim()
        if (trimmedTitle.isBlank() ||
            trimmedTitle.equals("Spotify", ignoreCase = true) ||
            trimmedTitle.equals("Mídia em Reprodução", ignoreCase = true)
        ) {
            return@withContext null
        }

        val signature = buildTrackSignature(trimmedTitle, trimmedArtist, durationMs)

        synchronized(memoryCacheLock) {
            if (memoryCache.containsKey(signature)) {
                return@withContext memoryCache[signature]
            }
        }

        readFromDiskCache(context, signature)?.let { cached ->
            synchronized(memoryCacheLock) { memoryCache[signature] = cached }
            return@withContext cached
        }
        if (isNegativeCachedOnDisk(context, signature)) {
            synchronized(memoryCacheLock) { memoryCache[signature] = null }
            return@withContext null
        }

        val durationSec = if (durationMs > 0L) (durationMs / 1000.0).roundToLong() else 0L

        val fetched = runCatching {
            // 1. Busca exata
            queryExactGet(
                signature = signature,
                title = trimmedTitle,
                artist = trimmedArtist,
                album = album.trim(),
                durationSec = durationSec
            )
                // 2. Fallback: busca aproximada com título/artista limpos
                ?: querySearchFallback(
                    signature = signature,
                    title = cleanTrackTitle(trimmedTitle),
                    artist = cleanArtistName(trimmedArtist),
                    durationSec = durationSec
                )
        }.getOrNull()

        // Cacheia resultado em memória; em disco salva apenas hits (ou miss recente por 12h)
        synchronized(memoryCacheLock) {
            memoryCache[signature] = fetched
        }
        if (fetched != null) {
            writeToDiskCache(context, signature, fetched)
        } else {
            writeNegativeCacheOnDisk(context, signature)
        }
        fetched
    }

    private fun queryExactGet(
        signature: String,
        title: String,
        artist: String,
        album: String,
        durationSec: Long
    ): TrackLyrics? {
        val params = buildList {
            add("track_name=${encode(title)}")
            if (artist.isNotBlank()) add("artist_name=${encode(artist)}")
            if (album.isNotBlank()) add("album_name=${encode(album)}")
            if (durationSec > 0L) add("duration=$durationSec")
        }.joinToString("&")

        val body = httpGet("$API_BASE/get?$params") ?: return null
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        return jsonToTrackLyrics(signature, title, artist, json)
    }

    private fun querySearchFallback(
        signature: String,
        title: String,
        artist: String,
        durationSec: Long
    ): TrackLyrics? {
        val params = buildList {
            add("track_name=${encode(title)}")
            if (artist.isNotBlank()) add("artist_name=${encode(artist)}")
        }.joinToString("&")

        val body = httpGet("$API_BASE/search?$params") ?: return null
        val arr = runCatching { JSONArray(body) }.getOrNull() ?: return null
        if (arr.length() == 0) return null

        var bestSynced: Pair<Long, JSONObject>? = null
        var bestPlain: Pair<Long, JSONObject>? = null

        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val itemDur = item.optDouble("duration", -1.0).roundToLong()
            val durDiff = if (durationSec > 0L && itemDur > 0L) abs(itemDur - durationSec) else 0L
            if (durationSec > 0L && itemDur > 0L && durDiff > 12L) continue

            val hasSynced = item.optString("syncedLyrics").isNotBlank()
            val hasPlain = item.optString("plainLyrics").isNotBlank()
            if (hasSynced) {
                if (bestSynced == null || durDiff < bestSynced.first) {
                    bestSynced = durDiff to item
                }
            } else if (hasPlain) {
                if (bestPlain == null || durDiff < bestPlain.first) {
                    bestPlain = durDiff to item
                }
            }
        }

        val chosen = (bestSynced ?: bestPlain)?.second ?: return null
        return jsonToTrackLyrics(signature, title, artist, chosen)
    }

    private fun jsonToTrackLyrics(
        signature: String,
        fallbackTitle: String,
        fallbackArtist: String,
        json: JSONObject
    ): TrackLyrics? {
        val isInstrumental = json.optBoolean("instrumental", false)
        val syncedRaw = json.optString("syncedLyrics").takeIf { it != "null" }.orEmpty()
        val plainRaw = json.optString("plainLyrics").takeIf { it != "null" }.orEmpty()

        val syncedLines = parseLrc(syncedRaw)
        if (syncedLines.isNotEmpty()) {
            return TrackLyrics(
                signature = signature,
                trackName = json.optString("trackName").ifBlank { fallbackTitle },
                artistName = json.optString("artistName").ifBlank { fallbackArtist },
                isSynced = true,
                isInstrumental = false,
                lines = syncedLines
            )
        }

        val plainLines = parsePlainLyrics(plainRaw)
        if (plainLines.isNotEmpty()) {
            return TrackLyrics(
                signature = signature,
                trackName = json.optString("trackName").ifBlank { fallbackTitle },
                artistName = json.optString("artistName").ifBlank { fallbackArtist },
                isSynced = false,
                isInstrumental = false,
                lines = plainLines
            )
        }

        if (isInstrumental) {
            return TrackLyrics(
                signature = signature,
                trackName = json.optString("trackName").ifBlank { fallbackTitle },
                artistName = json.optString("artistName").ifBlank { fallbackArtist },
                isSynced = true,
                isInstrumental = true,
                lines = listOf(LyricLine(0L, "♪ Instrumental", isInstrumental = true))
            )
        }

        return null
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun cacheFile(context: Context, signature: String): File {
        val dir = File(context.cacheDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(signature.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return File(dir, "$hash.json")
    }

    private fun readFromDiskCache(context: Context, signature: String): TrackLyrics? = runCatching {
        val file = cacheFile(context, signature)
        if (!file.exists()) return@runCatching null
        val text = file.readText()
        if (text == NOT_FOUND_SENTINEL) return@runCatching null
        val json = JSONObject(text)
        val linesArr = json.optJSONArray("lines") ?: return@runCatching null
        val lines = buildList {
            for (i in 0 until linesArr.length()) {
                val obj = linesArr.optJSONObject(i) ?: continue
                add(
                    LyricLine(
                        timestampMs = obj.optLong("t", 0L),
                        text = obj.optString("x", ""),
                        isInstrumental = obj.optBoolean("i", false)
                    )
                )
            }
        }
        if (lines.isEmpty()) return@runCatching null
        TrackLyrics(
            signature = signature,
            trackName = json.optString("trackName", ""),
            artistName = json.optString("artistName", ""),
            isSynced = json.optBoolean("isSynced", false),
            isInstrumental = json.optBoolean("isInstrumental", false),
            lines = lines
        )
    }.getOrNull()

    private fun isNegativeCachedOnDisk(context: Context, signature: String): Boolean = runCatching {
        val file = cacheFile(context, signature)
        if (!file.exists()) return@runCatching false
        val ageMs = System.currentTimeMillis() - file.lastModified()
        if (ageMs > 12L * 60L * 60L * 1000L) return@runCatching false
        file.readText() == NOT_FOUND_SENTINEL
    }.getOrDefault(false)

    private fun writeToDiskCache(context: Context, signature: String, lyrics: TrackLyrics) {
        runCatching {
            val linesArr = JSONArray().apply {
                lyrics.lines.forEach { line ->
                    put(
                        JSONObject().apply {
                            put("t", line.timestampMs)
                            put("x", line.text)
                            put("i", line.isInstrumental)
                        }
                    )
                }
            }
            val json = JSONObject().apply {
                put("trackName", lyrics.trackName)
                put("artistName", lyrics.artistName)
                put("isSynced", lyrics.isSynced)
                put("isInstrumental", lyrics.isInstrumental)
                put("lines", linesArr)
            }
            cacheFile(context, signature).writeText(json.toString())
        }
    }

    private fun writeNegativeCacheOnDisk(context: Context, signature: String) {
        runCatching {
            cacheFile(context, signature).writeText(NOT_FOUND_SENTINEL)
        }
    }
}
