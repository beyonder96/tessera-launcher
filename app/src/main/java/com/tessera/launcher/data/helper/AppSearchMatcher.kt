package com.tessera.launcher.data.helper

import com.tessera.launcher.data.model.AppInfo
import kotlin.math.abs

/**
 * Motor puro de correspondência de apps com suporte a prefixo, tokens pré-computados,
 * índice semântico e tolerância Damerau-Levenshtein (distância <= 1) com alocação zero.
 */
object AppSearchMatcher {

    /**
     * Verifica em O(n) e zero alocações se [a] e [b] estão a no máximo 1 edição
     * (inserção, remoção, substituição ou transposição adjacente) de distância.
     */
    fun isDamerauLevenshteinAtMostOne(a: String, b: String): Boolean {
        val lenA = a.length
        val lenB = b.length
        if (abs(lenA - lenB) > 1) return false

        if (lenA == lenB) {
            var i = 0
            while (i < lenA && a[i] == b[i]) i++
            if (i == lenA) return true

            // Transposição adjacente (ex.: "spoitfy" vs "spotify")
            if (i + 1 < lenA && a[i] == b[i + 1] && a[i + 1] == b[i]) {
                var k = i + 2
                while (k < lenA) {
                    if (a[k] != b[k]) return false
                    k++
                }
                return true
            }

            // Substituição única
            var k = i + 1
            while (k < lenA) {
                if (a[k] != b[k]) return false
                k++
            }
            return true
        }

        // Inserção ou remoção única
        val shorter = if (lenA < lenB) a else b
        val longer = if (lenA < lenB) b else a
        var i = 0
        var j = 0
        var skipped = false
        while (i < shorter.length && j < longer.length) {
            if (shorter[i] != longer[j]) {
                if (skipped) return false
                skipped = true
                j++
            } else {
                i++
                j++
            }
        }
        return true
    }

    data class MatchScore(
        val score: Double,
        val isFuzzyOnly: Boolean
    )

    fun scoreApp(
        app: AppInfo,
        rawQuery: String,
        normalizedQuery: String,
        isExact: Boolean,
        semanticIndex: AppSemanticIndex? = null
    ): MatchScore? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty() || normalizedQuery.isEmpty()) return null

        val queryLower = trimmed.lowercase()
        val normLabel = app.normalizedLabel
        val rawLabel = app.label.lowercase()

        if (isExact) {
            val matched = normLabel.equals(normalizedQuery, ignoreCase = true) ||
                rawLabel.equals(trimmed, ignoreCase = true)
            return if (matched) MatchScore(1000.0, isFuzzyOnly = false) else null
        }

        val isSingleChar = normalizedQuery.length == 1
        var score = 0.0

        if (rawLabel == queryLower || normLabel == normalizedQuery) {
            score += 1000.0
        } else if (normLabel.startsWith(normalizedQuery) || rawLabel.startsWith(queryLower)) {
            score += 500.0
        } else if (app.normalizedWords.any { it.startsWith(normalizedQuery) }) {
            score += 250.0
        } else if (!isSingleChar && (normLabel.contains(normalizedQuery) || rawLabel.contains(queryLower))) {
            score += 50.0
        }

        if (!isSingleChar && semanticIndex != null) {
            val semanticScore = semanticIndex.scoreApp(app, trimmed, normalizedQuery)
            if (semanticScore > 0.0) {
                score += semanticScore
            }
        }

        if (score == 0.0 && normalizedQuery.length >= 3) {
            val pkg = app.packageName.lowercase()
            val segments = pkg.split('.')
            if (segments.any { it.startsWith(normalizedQuery) } || pkg.contains(normalizedQuery)) {
                score += 15.0
            }
        }

        if (score > 0.0) {
            return MatchScore(score, isFuzzyOnly = false)
        }

        // Tolerância a 1 erro de digitação apenas para queries com 4+ caracteres
        if (normalizedQuery.length >= 4) {
            val fuzzyFull = isDamerauLevenshteinAtMostOne(normalizedQuery, normLabel)
            val fuzzyWord = !fuzzyFull && app.normalizedWords.any { word ->
                word.length >= 3 && isDamerauLevenshteinAtMostOne(normalizedQuery, word)
            }
            if (fuzzyFull || fuzzyWord) {
                return MatchScore(if (fuzzyFull) 35.0 else 25.0, isFuzzyOnly = true)
            }
        }

        return null
    }
}
