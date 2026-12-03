package com.tessera.launcher.data.model

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Normalizer

@Immutable
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable? = null,
    val bitmap: Bitmap? = null,
    val iconBitmap: ImageBitmap? = bitmap?.takeIf { !it.isRecycled }?.asImageBitmap(),
    val userSerialNumber: Long = 0L,
    val isWorkProfile: Boolean = false,
    val firstLetter: Char = computeFirstLetter(label),
    val normalizedLabel: String = normalize(label),
    val normalizedWords: List<String> = splitWords(normalizedLabel),
    val isShortcut: Boolean = false,
    val shortcutId: String? = null,
    val shortcutIntentUri: String? = null
) {
    val uniqueKey: String
        get() = if (isShortcut) {
            "shortcut_${packageName}_${shortcutId ?: label}"
        } else {
            "app_${packageName}_${activityName}_${userSerialNumber}"
        }

    companion object {
        private val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()
        private val WORD_SPLIT_REGEX = "[\\s\\-_.]+".toRegex()

        fun computeFirstLetter(label: String): Char {
            val normalized = normalize(label.trim())
            if (normalized.isEmpty()) return '#'
            val first = normalized.first().uppercaseChar()
            return if (first in 'A'..'Z') first else '#'
        }

        fun normalize(text: String): String {
            return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replace(DIACRITICS_REGEX, "")
                .lowercase()
        }

        fun splitWords(normalizedText: String): List<String> {
            if (normalizedText.isBlank()) return emptyList()
            return normalizedText.split(WORD_SPLIT_REGEX).filter { it.isNotEmpty() }
        }
    }
}
