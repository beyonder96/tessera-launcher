package com.tessera.launcher

import com.tessera.launcher.data.model.AppCategory
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.viewmodel.delegates.SearchAndDrawerDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoldersBehaviorTest {

    @Test
    fun `auto launch is suppressed when a folder also matches the search query`() {
        val delegate = SearchAndDrawerDelegate()
        val apps = listOf(
            AppInfo(label = "Play Games", packageName = "com.google.android.play.games", activityName = ".Main"),
            AppInfo(label = "WhatsApp", packageName = "com.whatsapp", activityName = ".Home")
        )

        val result = delegate.filterApps(
            allApps = apps,
            query = "Games",
            hiddenAppsPackages = emptySet(),
            isPinUnlocked = false,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = true,
            matchingSettingsCount = 0,
            matchingFoldersCount = 1
        )

        assertEquals(1, result.filteredApps.size)
        assertNull(result.autoLaunchCandidate)
    }
}
