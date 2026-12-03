package com.tessera.launcher.data.helper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Cache híbrido de alta velocidade para ícones de aplicativos:
 * - Nível 1: LruCache em RAM de [ImageBitmap] prontos para GPU/Compose (zero alocação em scroll)
 * - Nível 2: Cache persistente WebP em disco (`cacheDir/app_icons_v2`), invalidado automaticamente
 *   por `packageName + userSerial + lastUpdateTime + iconPack`.
 */
class AppIconCache(context: Context) {

    private val cacheDir: File = File(context.applicationContext.cacheDir, "app_icons_v2").apply {
        if (!exists()) mkdirs()
    }

    private val memoryCache = object : LruCache<String, ImageBitmap>(280) {}

    fun buildCacheKey(
        packageName: String,
        activityName: String,
        userSerial: Long,
        lastUpdateTime: Long,
        activePack: String?
    ): String {
        return "$packageName|$activityName|$userSerial|$lastUpdateTime|${activePack.orEmpty()}"
    }

    fun get(key: String): ImageBitmap? {
        memoryCache.get(key)?.let { return it }
        val file = diskFileFor(key)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
                ?.takeIf { !it.isRecycled }
                ?.asImageBitmap()
                ?.also { memoryCache.put(key, it) }
        }.getOrNull()
    }

    fun put(key: String, bitmap: Bitmap): ImageBitmap? {
        if (bitmap.isRecycled) return null
        val imageBitmap = runCatching { bitmap.asImageBitmap() }.getOrNull() ?: return null
        memoryCache.put(key, imageBitmap)
        runCatching {
            val tmpFile = File(cacheDir, "${sha256FileName(key)}.tmp")
            val finalFile = diskFileFor(key)
            FileOutputStream(tmpFile).use { out ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                bitmap.compress(format, 92, out)
            }
            tmpFile.renameTo(finalFile)
        }
        return imageBitmap
    }

    fun invalidateMemory() {
        memoryCache.evictAll()
    }

    fun clearAll() {
        memoryCache.evictAll()
        runCatching {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun diskFileFor(key: String): File = File(cacheDir, "${sha256FileName(key)}.webp")

    private fun sha256FileName(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return buildString(32) {
            for (i in 0 until 16) {
                append(((bytes[i].toInt() ushr 4) and 0xF).toString(16))
                append((bytes[i].toInt() and 0xF).toString(16))
            }
        }
    }
}
