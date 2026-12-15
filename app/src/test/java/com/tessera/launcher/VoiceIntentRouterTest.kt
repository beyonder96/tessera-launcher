package com.tessera.launcher

import com.tessera.launcher.data.helper.VoiceAction
import com.tessera.launcher.data.helper.VoiceIntentRouter
import com.tessera.launcher.data.helper.VoiceRouteResult
import com.tessera.launcher.data.model.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceIntentRouterTest {

    private val apps = listOf(
        AppInfo(label = "Spotify", packageName = "com.spotify.music", activityName = ".Main"),
        AppInfo(label = "Nubank", packageName = "com.nu.production", activityName = ".Main"),
        AppInfo(label = "WhatsApp", packageName = "com.whatsapp", activityName = ".Home")
    )

    @Test
    fun `wake word detection handles bare wake word and trailing commands`() {
        val bare = VoiceIntentRouter.detectWakeWord("Ei Tessera")
        assertNotNull(bare)
        assertTrue(bare!!.detected)
        assertEquals("", bare.trailingCommand)

        val inline = VoiceIntentRouter.detectWakeWord("Ok Técera abre o Spotify")
        assertNotNull(inline)
        assertEquals("abre o spotify", inline!!.trailingCommand)

        assertNull(VoiceIntentRouter.detectWakeWord("Abrir Spotify"))
    }

    @Test
    fun `routes safe offline commands immediately`() {
        val openApp = VoiceIntentRouter.route("Tessera por favor abre o Spotify", apps)
        assertTrue(openApp is VoiceRouteResult.Action)
        val appAction = (openApp as VoiceRouteResult.Action).action as VoiceAction.OpenApp
        assertEquals("com.spotify.music", appAction.app.packageName)
        assertFalse(appAction.isSensitive)

        val semanticBank = VoiceIntentRouter.route("abre meu banco", apps)
        assertTrue(semanticBank is VoiceRouteResult.Action)
        assertEquals("com.nu.production", ((semanticBank as VoiceRouteResult.Action).action as VoiceAction.OpenApp).app.packageName)

        val torch = VoiceIntentRouter.route("liga a lanterna", apps)
        assertTrue(torch is VoiceRouteResult.Action)
        val torchAction = (torch as VoiceRouteResult.Action).action as VoiceAction.ToggleTorch
        assertEquals(true, torchAction.desiredState)
        assertFalse(torchAction.isSensitive)

        val zen = VoiceIntentRouter.route("ativa modo foco por 45 minutos", apps)
        assertTrue(zen is VoiceRouteResult.Action)
        assertEquals(45, ((zen as VoiceRouteResult.Action).action as VoiceAction.StartZenMode).minutes)

        val timer = VoiceIntentRouter.route("timer de 10 minutos", apps)
        assertTrue(timer is VoiceRouteResult.Action)
        assertEquals(600, ((timer as VoiceRouteResult.Action).action as VoiceAction.SetTimer).seconds)

        val alarm = VoiceIntentRouter.route("alarme para 07:30", apps)
        assertTrue(alarm is VoiceRouteResult.Action)
        val alarmAction = (alarm as VoiceRouteResult.Action).action as VoiceAction.SetAlarm
        assertEquals(7, alarmAction.hour)
        assertEquals(30, alarmAction.minute)
    }

    @Test
    fun `routes sensitive actions with 2s countdown flag`() {
        val call = VoiceIntentRouter.route("ligar para João Silva", apps)
        assertTrue(call is VoiceRouteResult.Action)
        val callAction = (call as VoiceRouteResult.Action).action as VoiceAction.CallContact
        assertTrue(callAction.isSensitive)
        assertEquals("joao silva", callAction.contactQuery)

        val wa = VoiceIntentRouter.route("manda whatsapp para Maria dizendo cheguei", apps)
        assertTrue(wa is VoiceRouteResult.Action)
        val waAction = (wa as VoiceRouteResult.Action).action as VoiceAction.WhatsAppMessage
        assertTrue(waAction.isSensitive)
        assertEquals("maria", waAction.contactQuery)
        assertEquals("cheguei", waAction.message)

        val gasto = VoiceIntentRouter.route("gastei 45,90 no almoço", apps, isCoreAvailable = true)
        assertTrue(gasto is VoiceRouteResult.Action)
        val tx = (gasto as VoiceRouteResult.Action).action as VoiceAction.CoreTransaction
        assertTrue(tx.isSensitive)
        assertEquals("EXPENSE", tx.type)
        assertEquals(45.90, tx.amount, 0.001)
        assertEquals("almoco", tx.description)

        val lock = VoiceIntentRouter.route("bloqueia a tela", apps)
        assertTrue(lock is VoiceRouteResult.Action)
        assertTrue((lock as VoiceRouteResult.Action).action.isSensitive)
    }

    @Test
    fun `falls back to AI or offline unsupported appropriately`() {
        val ai = VoiceIntentRouter.route("qual a distancia da terra ate a lua?", apps, allowAiFallback = true)
        assertTrue(ai is VoiceRouteResult.AskAi)

        val offline = VoiceIntentRouter.route("qual a distancia da terra ate a lua?", apps, allowAiFallback = false)
        assertTrue(offline is VoiceRouteResult.UnsupportedOffline)
    }
}
