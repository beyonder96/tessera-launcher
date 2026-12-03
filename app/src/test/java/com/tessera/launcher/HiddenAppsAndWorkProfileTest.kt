package com.tessera.launcher

import com.tessera.launcher.data.model.AppCategory
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.data.preference.SecureVaultPreferences
import com.tessera.launcher.ui.viewmodel.delegates.SearchAndDrawerDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class HiddenAppsAndWorkProfileTest {

    @Test
    fun `work profile and personal apps with identical packageName have distinct uniqueKeys`() {
        val personalSlack = AppInfo(
            label = "Slack",
            packageName = "com.Slack",
            activityName = "com.Slack.MainActivity",
            userSerialNumber = 0L,
            isWorkProfile = false
        )
        val workSlack = AppInfo(
            label = "Slack",
            packageName = "com.Slack",
            activityName = "com.Slack.MainActivity",
            userSerialNumber = 10L,
            isWorkProfile = true
        )

        assertNotEquals(personalSlack.uniqueKey, workSlack.uniqueKey)
        assertTrue(workSlack.isWorkProfile)
        assertFalse(personalSlack.isWorkProfile)
    }

    @Test
    fun `hidden apps stay retained in full catalog and reveal strictly when PIN unlocked`() {
        val delegate = SearchAndDrawerDelegate()
        val bank = AppInfo(label = "Banco Inter", packageName = "br.com.intermedium", activityName = ".Main")
        val calc = AppInfo(label = "Calculadora", packageName = "com.android.calculator2", activityName = ".Calc")
        val workMail = AppInfo(
            label = "Gmail (Trabalho)",
            packageName = "com.google.android.gm",
            activityName = ".Mail",
            userSerialNumber = 12L,
            isWorkProfile = true
        )
        val allApps = listOf(bank, calc, workMail)
        val hiddenPkgs = setOf("br.com.intermedium")

        // Locked: hidden app must not leak into drawer or query results
        val lockedResult = delegate.filterApps(
            allApps = allApps,
            query = "",
            hiddenAppsPackages = hiddenPkgs,
            isPinUnlocked = false,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = false,
            matchingSettingsCount = 0
        )
        assertEquals(2, lockedResult.filteredApps.size)
        assertFalse(lockedResult.filteredApps.any { it.packageName == "br.com.intermedium" })

        val lockedSearch = delegate.filterApps(
            allApps = allApps,
            query = "Banco",
            hiddenAppsPackages = hiddenPkgs,
            isPinUnlocked = false,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = false,
            matchingSettingsCount = 0
        )
        assertTrue(lockedSearch.filteredApps.isEmpty())

        // Unlocked via PIN: same retained list surfaces hidden app immediately
        val unlockedResult = delegate.filterApps(
            allApps = allApps,
            query = "Banco",
            hiddenAppsPackages = hiddenPkgs,
            isPinUnlocked = true,
            isExactSearch = false,
            isZenModeActive = false,
            zenModeAllowedApps = emptySet(),
            isAppCategoriesEnabled = false,
            selectedCategory = AppCategory.ALL,
            isAutoLaunchEnabled = false,
            matchingSettingsCount = 0
        )
        assertEquals(1, unlockedResult.filteredApps.size)
        assertEquals("br.com.intermedium", unlockedResult.filteredApps.first().packageName)
    }

    @Test
    fun `pbkdf2 pin hashing is salted and verifies matching candidate in constant time`() {
        val salt1 = ByteArray(16) { it.toByte() }
        val salt2 = ByteArray(16) { (it + 1).toByte() }

        val hash1 = SecureVaultPreferences.hashPinPbkdf2("1357", salt1)
        val hash1Repeat = SecureVaultPreferences.hashPinPbkdf2("1357", salt1)
        val wrongHash = SecureVaultPreferences.hashPinPbkdf2("1358", salt1)
        val diffSaltHash = SecureVaultPreferences.hashPinPbkdf2("1357", salt2)

        assertTrue(MessageDigest.isEqual(hash1, hash1Repeat))
        assertFalse(MessageDigest.isEqual(hash1, wrongHash))
        assertFalse(MessageDigest.isEqual(hash1, diffSaltHash))
        assertEquals(32, hash1.size)
    }
}
