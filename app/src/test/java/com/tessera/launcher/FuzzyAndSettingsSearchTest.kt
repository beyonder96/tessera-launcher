package com.tessera.launcher

import com.tessera.launcher.data.helper.AppSearchMatcher
import com.tessera.launcher.data.model.AppCategory
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.components.SettingsCatalog
import com.tessera.launcher.ui.state.SettingsSubScreen
import com.tessera.launcher.ui.viewmodel.delegates.SearchAndDrawerDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzyAndSettingsSearchTest {

    @Test
    fun `damerau levenshtein accepts 1 typo and rejects distance greater than 1`() {
        assertTrue(AppSearchMatcher.isDamerauLevenshteinAtMostOne("spotify", "spotify"))
        assertTrue(AppSearchMatcher.isDamerauLevenshteinAtMostOne("spotfy", "spotify"))   // 1 deletion
        assertTrue(AppSearchMatcher.isDamerauLevenshteinAtMostOne("watsapp", "whatsapp")) // 1 deletion
        assertTrue(AppSearchMatcher.isDamerauLevenshteinAtMostOne("spoitfy", "spotify"))  // adjacent transposition
        assertTrue(AppSearchMatcher.isDamerauLevenshteinAtMostOne("spitify", "spotify"))  // 1 substitution

        assertFalse(AppSearchMatcher.isDamerauLevenshteinAtMostOne("sptfy", "spotify"))   // 2 deletions
        assertFalse(AppSearchMatcher.isDamerauLevenshteinAtMostOne("spotxx", "spotify"))
    }

    @Test
    fun `delegate matches accented labels and typos while keeping auto-launch safe`() {
        val delegate = SearchAndDrawerDelegate()
        val spotify = AppInfo(label = "Spotify", packageName = "com.spotify.music", activityName = ".Main")
        val music = AppInfo(label = "Música", packageName = "com.android.music", activityName = ".Music")
        val calc = AppInfo(label = "Cálculo", packageName = "com.tessera.calc", activityName = ".Calc")
        val whatsapp = AppInfo(label = "WhatsApp", packageName = "com.whatsapp", activityName = ".Home")
        val catalog = listOf(spotify, music, calc, whatsapp)

        // Diacritic-insensitive search matches & triggers auto-launch when unambiguous
        val cleanResult = delegate.filterApps(
            allApps = catalog,
            query = "calculo",
            hiddenAppsPackages = emptySet(),
            isPinUnlocked = false,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = true,
            matchingSettingsCount = 0
        )
        assertEquals(listOf("com.tessera.calc"), cleanResult.filteredApps.map { it.packageName })
        assertNotNull(cleanResult.autoLaunchCandidate)

        // Semantic search ("musica") ranks exact accented label first and also surfaces Spotify
        val semanticResult = delegate.filterApps(
            allApps = catalog,
            query = "musica",
            hiddenAppsPackages = emptySet(),
            isPinUnlocked = false,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = true,
            matchingSettingsCount = 0
        )
        assertEquals(listOf("com.android.music", "com.spotify.music"), semanticResult.filteredApps.map { it.packageName })
        assertNull(semanticResult.autoLaunchCandidate)

        // Typo (fuzzy-only) finds Spotify cleanly, but does NOT surprise-auto-launch
        val fuzzyResult = delegate.filterApps(
            allApps = catalog,
            query = "spotfy",
            hiddenAppsPackages = emptySet(),
            isPinUnlocked = false,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = true,
            matchingSettingsCount = 0
        )
        assertEquals(listOf("com.spotify.music"), fuzzyResult.filteredApps.map { it.packageName })
        assertNull(fuzzyResult.autoLaunchCandidate)

        // Concurrent Settings match suppresses auto-launch
        val withSettingsResult = delegate.filterApps(
            allApps = catalog,
            query = "calculo",
            hiddenAppsPackages = emptySet(),
            isPinUnlocked = false,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = true,
            matchingSettingsCount = 1
        )
        assertNull(withSettingsResult.autoLaunchCandidate)
    }

    @Test
    fun `settings catalog indexes open access support and respects Master AI visibility`() {
        val bugResults = SettingsCatalog.search("bug whatsapp", includeAi = false)
        assertTrue(bugResults.isNotEmpty())
        assertEquals("feedback_support", bugResults.first().id)
        assertEquals(SettingsSubScreen.TRANSPARENCY, bugResults.first().targetSubScreen)

        val aiHidden = SettingsCatalog.search("gemini groq ia", includeAi = false)
        assertFalse(aiHidden.any { it.isAiOnly })

        val aiVisible = SettingsCatalog.search("gemini groq ia", includeAi = true)
        assertTrue(aiVisible.any { it.isAiOnly })

        val commandsHidden = SettingsCatalog.search("comandos prefixos", includeAi = false)
        assertFalse(commandsHidden.any { it.id == "commands_manage" })

        val commandsVisible = SettingsCatalog.search("comandos prefixos", includeAi = true)
        assertTrue(commandsVisible.any { it.id == "commands_manage" })

        val devHiddenForUser = SettingsCatalog.search("depuracao diagnostico", includeAi = false)
        assertFalse(devHiddenForUser.any { it.id == "developer_updates" })

        val aboutVisibleForUser = SettingsCatalog.search("sobre mim", includeAi = false)
        assertTrue(aboutVisibleForUser.any { it.id == "about_me" })

        val devVisibleForMaster = SettingsCatalog.search("desenvolvedor diagnostico", includeAi = true)
        assertTrue(devVisibleForMaster.any { it.id == "developer_updates" })

        val voiceHiddenForUser = SettingsCatalog.search("assistente voz tessera", includeAi = false)
        assertFalse(voiceHiddenForUser.any { it.id == "voice_assistant" })

        val voiceVisibleForMaster = SettingsCatalog.search("assistente voz tessera", includeAi = true)
        assertTrue(voiceVisibleForMaster.any { it.id == "voice_assistant" })
    }

    @Test
    fun `omni search gates at-commands to master while keeping natural calculations open`() {
        assertNull(com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate("@calc 2+2", includeCommands = false))
        assertNull(com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate("@wa joao", includeCommands = false))
        assertNull(com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate("@gasto 25 almoco", includeCommands = false))

        assertNotNull(com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate("2+2", includeCommands = false))
        assertNotNull(com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate("@calc 2+2", includeCommands = true))
        assertNotNull(com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate("@wa joao", includeCommands = true))
        assertNotNull(com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate("@gasto 25 almoco", includeCommands = true))
    }
}
