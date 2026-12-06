package com.tessera.launcher.ui.viewmodel.delegates

import com.tessera.launcher.data.helper.AppCategoryClassifier
import com.tessera.launcher.data.helper.AppSearchMatcher
import com.tessera.launcher.data.helper.AppSemanticIndex
import com.tessera.launcher.data.model.AppCategory
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.components.SettingIndexItem
import com.tessera.launcher.ui.components.SettingsCatalog
import com.tessera.launcher.ui.state.AppsListState

/**
 * Delegado puro e testável responsável pela filtragem da gaveta, busca tolerante a erros,
 * indexação alfabética A-Z, atalhos de configuração e elegibilidade segura de auto-launch.
 */
class SearchAndDrawerDelegate(
    private val semanticIndex: AppSemanticIndex = AppSemanticIndex()
) {
    data class FilterResult(
        val appsState: AppsListState,
        val filteredApps: List<AppInfo>,
        val letterIndexMap: Map<Char, Int>,
        val availableLetters: List<Char>,
        val autoLaunchCandidate: AppInfo?
    )

    fun filterApps(
        allApps: List<AppInfo>,
        query: String,
        hiddenAppsPackages: Set<String>,
        isPinUnlocked: Boolean,
        isExactSearch: Boolean,
        isZenModeActive: Boolean,
        zenModeAllowedApps: Set<String>,
        isAppCategoriesEnabled: Boolean,
        selectedCategory: AppCategory,
        isAutoLaunchEnabled: Boolean,
        matchingSettingsCount: Int,
        matchingFoldersCount: Int = 0,
        categoryClassifier: ((AppInfo) -> AppCategory)? = null
    ): FilterResult {
        val trimmed = query.trim()
        val hiddenPkgs = if (isPinUnlocked) emptySet() else hiddenAppsPackages
        var visibleApps = allApps.filterNot { hiddenPkgs.contains(it.packageName) }

        if (isZenModeActive && zenModeAllowedApps.isNotEmpty()) {
            visibleApps = visibleApps.filter { zenModeAllowedApps.contains(it.packageName) }
        }

        var singleResultIsFuzzyOnly = false
        val filtered = if (trimmed.isEmpty()) {
            if (isAppCategoriesEnabled && selectedCategory != AppCategory.ALL && categoryClassifier != null) {
                visibleApps.filter { categoryClassifier(it) == selectedCategory }
            } else {
                visibleApps
            }
        } else {
            val normalizedQuery = AppInfo.normalize(trimmed)
            val scored = visibleApps.mapNotNull { app ->
                val match = AppSearchMatcher.scoreApp(
                    app = app,
                    rawQuery = trimmed,
                    normalizedQuery = normalizedQuery,
                    isExact = isExactSearch,
                    semanticIndex = semanticIndex
                )
                if (match != null) app to match else null
            }.sortedWith(
                compareByDescending<Pair<AppInfo, AppSearchMatcher.MatchScore>> { it.second.score }
                    .thenBy { it.first.label.length }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.first.label }
            )
            if (scored.size == 1) {
                singleResultIsFuzzyOnly = scored.first().second.isFuzzyOnly
            }
            scored.map { it.first }
        }

        val letterMap = mutableMapOf<Char, Int>()
        val availableLetters = mutableListOf<Char>()
        filtered.forEachIndexed { index, app ->
            val letter = app.firstLetter
            if (!letterMap.containsKey(letter)) {
                letterMap[letter] = index
                availableLetters.add(letter)
            }
        }

        val appsState = when {
            allApps.isEmpty() -> AppsListState.Loading
            filtered.isEmpty() -> AppsListState.Empty(query = query)
            else -> AppsListState.Success(filtered)
        }

        val autoLaunchCandidate = if (
            isAutoLaunchEnabled &&
            trimmed.isNotEmpty() &&
            filtered.size == 1 &&
            !singleResultIsFuzzyOnly &&
            matchingSettingsCount == 0 &&
            matchingFoldersCount == 0
        ) {
            filtered.first()
        } else {
            null
        }

        return FilterResult(
            appsState = appsState,
            filteredApps = filtered,
            letterIndexMap = letterMap,
            availableLetters = availableLetters,
            autoLaunchCandidate = autoLaunchCandidate
        )
    }

    fun searchSettingsShortcuts(
        query: String,
        includeAi: Boolean,
        isCommandQuery: Boolean
    ): List<SettingIndexItem> {
        val trimmed = query.trim()
        if (isCommandQuery || trimmed.length < 2) return emptyList()
        return SettingsCatalog.search(trimmed, includeAi = includeAi).take(2)
    }
}
