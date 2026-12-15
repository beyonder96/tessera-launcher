package com.tessera.launcher.data.helper

import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.components.SettingsCatalog
import com.tessera.launcher.ui.state.SettingsSubScreen
import java.text.Normalizer

data class WakeWordMatch(
    val detected: Boolean,
    val trailingCommand: String
)

sealed interface VoiceAction {
    val isSensitive: Boolean
    val displayTitle: String
    val iconKey: String

    data class OpenApp(val app: AppInfo) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Abrir ${app.label}"
        override val iconKey: String = "app"
    }

    data class OpenSettings(val screen: SettingsSubScreen, val title: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Abrir $title"
        override val iconKey: String = "settings"
    }

    data class ToggleTorch(val desiredState: Boolean? = null) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = when (desiredState) {
            true -> "Ligar lanterna"
            false -> "Desligar lanterna"
            null -> "Alternar lanterna"
        }
        override val iconKey: String = "torch"
    }

    data class SetRingerMode(val mode: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = when (mode) {
            "SILENT" -> "Ativar modo silencioso"
            "VIBRATE" -> "Ativar modo vibrar"
            "NORMAL" -> "Ativar som normal"
            else -> "Alternar modo de som"
        }
        override val iconKey: String = "sound"
    }

    data class MediaControl(val command: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = when (command) {
            "NEXT" -> "Próxima música"
            "PREV" -> "Música anterior"
            else -> "Pausar / Continuar música"
        }
        override val iconKey: String = "media"
    }

    data class StartZenMode(val minutes: Int) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Ativar Modo Foco por ${minutes} min"
        override val iconKey: String = "zen"
    }

    data object StopZenMode : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Desativar Modo Foco"
        override val iconKey: String = "zen"
    }

    data object OpenStandBy : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Abrir Modo StandBy Pro"
        override val iconKey: String = "standby"
    }

    data class SetThemeMode(val mode: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = when (mode) {
            "LIGHT" -> "Mudar para tema claro"
            "AMOLED" -> "Mudar para preto AMOLED"
            "AUTO" -> "Mudar para tema automático"
            else -> "Mudar para tema escuro"
        }
        override val iconKey: String = "theme"
    }

    data class AddNote(val text: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Anotar: \"$text\""
        override val iconKey: String = "note"
    }

    data class SetTimer(val seconds: Int, val label: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Timer de $label"
        override val iconKey: String = "timer"
    }

    data class SetAlarm(val hour: Int, val minute: Int) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Alarme para %02d:%02d".format(hour, minute)
        override val iconKey: String = "alarm"
    }

    data object QueryWeather : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Consultar clima atual"
        override val iconKey: String = "weather"
    }

    data object QueryCalendar : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Consultar agenda"
        override val iconKey: String = "calendar"
    }

    data object QueryScreenTime : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = "Consultar tempo de tela"
        override val iconKey: String = "screentime"
    }

    data class ExternalSearch(val engine: String, val query: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = when (engine) {
            "YOUTUBE" -> "Buscar no YouTube: $query"
            "MAPS" -> "Rota no Mapas: $query"
            else -> "Buscar no Google: $query"
        }
        override val iconKey: String = "search"
    }

    data class LocalOmni(val omniResult: OmniResult) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = omniResult.primaryResult
        override val iconKey: String = "calc"
    }

    data class CoreBalance(val kind: String) : VoiceAction {
        override val isSensitive: Boolean = false
        override val displayTitle: String = if (kind == "VR") "Consultar saldo VR" else "Consultar saldo geral"
        override val iconKey: String = "core"
    }

    // Ações sensíveis (executam após contagem regressiva de 2s cancelável)
    data object LockScreen : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = "Bloquear a tela"
        override val iconKey: String = "lock"
    }

    data object DriveBackupNow : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = "Fazer backup no Google Drive"
        override val iconKey: String = "backup"
    }

    data class CallContact(val contactQuery: String) : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = "Ligar para \"$contactQuery\""
        override val iconKey: String = "call"
    }

    data class WhatsAppMessage(val contactQuery: String, val message: String?) : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = if (!message.isNullOrBlank()) {
            "WhatsApp para $contactQuery: \"$message\""
        } else {
            "Abrir WhatsApp com $contactQuery"
        }
        override val iconKey: String = "whatsapp"
    }

    data class CoreTransaction(
        val type: String,
        val amount: Double,
        val description: String
    ) : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = if (type == "INCOME") {
            "Registrar receita R$ %.2f (%s)".format(amount, description)
        } else {
            "Registrar gasto R$ %.2f (%s)".format(amount, description)
        }
        override val iconKey: String = "core"
    }

    data class CoreMarket(val items: String) : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = "Adicionar ao mercado: $items"
        override val iconKey: String = "market"
    }

    data object CorePunchClock : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = "Bater ponto no Tessera Core"
        override val iconKey: String = "core"
    }

    data class CoreWater(val ml: Int) : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = "Registrar +${ml} ml de água"
        override val iconKey: String = "water"
    }

    data class CoreWeight(val kg: Double) : VoiceAction {
        override val isSensitive: Boolean = true
        override val displayTitle: String = "Registrar peso ${kg} kg"
        override val iconKey: String = "weight"
    }
}

sealed interface VoiceRouteResult {
    data class Action(val action: VoiceAction) : VoiceRouteResult
    data class AskAi(val cleanPrompt: String) : VoiceRouteResult
    data class EmptyOrWakeOnly(val message: String = "") : VoiceRouteResult
    data class UnsupportedOffline(val transcript: String) : VoiceRouteResult
}

/**
 * Roteador puro PT-BR em camadas para a Assistente de Voz Tessera.
 * Camada 1 resolve comandos de launcher, sistema, apps, contatos, mídia, utilidades e Core
 * offline em < 10ms; apenas frases livres caem para Camada 2 (AiEngine).
 */
object VoiceIntentRouter {

    private val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()
    private val semanticIndex = AppSemanticIndex()

    private val WAKE_WORD_PREFIX_REGEX = Regex(
        """^(?:(?:ei|ok|oi|ola|fala|al[oô]|hey)\s+)?(?:tessera|tecera|tesera|tessara|tecer\s+a)\b[\s,!.:;-]*(.*)$""",
        RegexOption.IGNORE_CASE
    )

    private val WAKE_WORD_ANYWHERE_REGEX = Regex(
        """\b(?:(?:ei|ok|oi|ola|hey)\s+)?(?:tessera|tecera|tesera|tessara)\b[\s,!.:;-]*(.*)$""",
        RegexOption.IGNORE_CASE
    )

    private val POLITE_PREFIX_REGEX = Regex(
        """^(?:por\s+favor|pfv|pode|consegue|voce\s+pode|queria\s+que|me\s+ajuda\s+a|quero|bora|vai)\s+""",
        RegexOption.IGNORE_CASE
    )

    fun normalize(raw: String): String {
        return Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")
            .lowercase()
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun detectWakeWord(rawTranscript: String): WakeWordMatch? {
        val norm = normalize(rawTranscript)
        if (norm.isBlank()) return null
        val match = WAKE_WORD_ANYWHERE_REGEX.find(norm) ?: return null
        val trailing = match.groupValues.getOrNull(1).orEmpty().trim()
        return WakeWordMatch(detected = true, trailingCommand = trailing)
    }

    fun stripWakeWordAndFillers(raw: String): String {
        var current = raw.trim()
        val norm = normalize(current)
        val wake = WAKE_WORD_PREFIX_REGEX.find(norm)
        if (wake != null) {
            current = wake.groupValues.getOrNull(1).orEmpty().trim()
        }
        var normWork = normalize(current)
        repeat(2) {
            val replaced = normWork.replaceFirst(POLITE_PREFIX_REGEX, "").trim()
            if (replaced != normWork) {
                normWork = replaced
                current = current.replaceFirst(Regex("""^(?:por\s+favor|pfv|pode|consegue|você\s+pode|voce\s+pode|queria\s+que|me\s+ajuda\s+a|quero|bora|vai)\s+""", RegexOption.IGNORE_CASE), "").trim()
            }
        }
        return current
    }

    fun route(
        rawTranscript: String,
        installedApps: List<AppInfo>,
        allowAiFallback: Boolean = true,
        isCoreAvailable: Boolean = true
    ): VoiceRouteResult {
        val cleanedOriginal = stripWakeWordAndFillers(rawTranscript)
        val norm = normalize(cleanedOriginal)
        if (norm.isBlank()) {
            return VoiceRouteResult.EmptyOrWakeOnly("Estou ouvindo. Pode dizer o comando.")
        }

        // 1. Lanterna
        if (norm.contains("lanterna") || norm == "flash" || norm.contains("ligar flash")) {
            val turnOn = when {
                norm.contains("desliga") || norm.contains("apaga") || norm.contains("desativa") -> false
                norm.contains("liga") || norm.contains("acende") || norm.contains("ativa") -> true
                else -> null
            }
            return VoiceRouteResult.Action(VoiceAction.ToggleTorch(turnOn))
        }

        // 2. Bloquear tela
        if (Regex("""\b(bloqueia|bloquear|trava|travar|desliga|desligar)\b.*\btela\b""").containsMatchIn(norm)) {
            return VoiceRouteResult.Action(VoiceAction.LockScreen)
        }

        // 3. Som / Silencioso / Vibrar
        if (norm.contains("modo silencioso") || norm == "silencioso" || norm.contains("coloca no mudo") || norm.contains("silenciar")) {
            return VoiceRouteResult.Action(VoiceAction.SetRingerMode("SILENT"))
        }
        if (norm.contains("modo vibrar") || norm == "vibrar" || norm.contains("coloca no vibrar")) {
            return VoiceRouteResult.Action(VoiceAction.SetRingerMode("VIBRATE"))
        }
        if (norm.contains("som normal") || norm.contains("tirar do mudo") || norm.contains("ativar som")) {
            return VoiceRouteResult.Action(VoiceAction.SetRingerMode("NORMAL"))
        }

        // 4. Modo Foco / Zen
        if (norm.contains("parar foco") || norm.contains("desativar foco") || norm.contains("desliga o foco") ||
            norm.contains("sair do foco") || norm.contains("sair do modo foco") || norm.contains("desativar zen")
        ) {
            return VoiceRouteResult.Action(VoiceAction.StopZenMode)
        }
        val zenMatch = Regex("""(?:modo\s+)?(?:foco|zen)(?:.*?(\d+)\s*(?:min|minutos?|h|horas?))?""").find(norm)
        if (zenMatch != null && (norm.contains("ativa") || norm.contains("inicia") || norm.contains("liga") || norm.contains("modo foco") || norm.contains("modo zen"))) {
            val num = zenMatch.groupValues.getOrNull(1)?.toIntOrNull()
            val minutes = when {
                num == null -> 30
                norm.contains("hora") || Regex("""\d+\s*h\b""").containsMatchIn(norm) -> (num * 60).coerceIn(5, 480)
                else -> num.coerceIn(5, 480)
            }
            return VoiceRouteResult.Action(VoiceAction.StartZenMode(minutes))
        }

        // 5. StandBy & Backup Drive & Temas
        if (norm.contains("standby") || norm.contains("stand by") || norm.contains("modo repouso")) {
            return VoiceRouteResult.Action(VoiceAction.OpenStandBy)
        }
        if (norm.contains("backup") && (norm.contains("fazer") || norm.contains("drive") || norm.contains("nuvem") || norm.contains("salvar") || norm.contains("agora"))) {
            return VoiceRouteResult.Action(VoiceAction.DriveBackupNow)
        }
        if (norm.contains("tema claro") || norm.contains("modo claro")) {
            return VoiceRouteResult.Action(VoiceAction.SetThemeMode("LIGHT"))
        }
        if (norm.contains("amoled") || norm.contains("preto puro")) {
            return VoiceRouteResult.Action(VoiceAction.SetThemeMode("AMOLED"))
        }
        if (norm.contains("tema escuro") || norm.contains("modo escuro")) {
            return VoiceRouteResult.Action(VoiceAction.SetThemeMode("DARK"))
        }
        if (norm.contains("tema automatico") || norm.contains("tema do sistema")) {
            return VoiceRouteResult.Action(VoiceAction.SetThemeMode("AUTO"))
        }

        // 6. Mídia
        if (Regex("""^(pausa|pausar|para|parar|toca|tocar|continua|continuar|play|retomar)(\s+a)?(\s+(musica|som|faixa|midia))?$""").matches(norm) ||
            norm == "pausa a musica" || norm == "pausar musica" || norm == "tocar musica" || norm == "continuar musica"
        ) {
            return VoiceRouteResult.Action(VoiceAction.MediaControl("PLAY_PAUSE"))
        }
        if (norm.contains("proxima musica") || norm.contains("pular musica") || norm.contains("avancar musica") || norm == "proxima faixa" || norm == "pula musica") {
            return VoiceRouteResult.Action(VoiceAction.MediaControl("NEXT"))
        }
        if (norm.contains("musica anterior") || norm.contains("volta a musica") || norm.contains("voltar musica") || norm == "faixa anterior") {
            return VoiceRouteResult.Action(VoiceAction.MediaControl("PREV"))
        }

        // 7. Consultas de contexto (Clima, Agenda, Tempo de tela)
        if (norm.contains("clima") || norm.contains("previsao do tempo") || norm.contains("temperatura") || norm.contains("vai chover") || norm == "como esta o tempo") {
            return VoiceRouteResult.Action(VoiceAction.QueryWeather)
        }
        if (norm.contains("compromisso") || norm.contains("minha agenda") || norm.contains("eventos de hoje") || norm.contains("o que tenho hoje") || norm == "agenda") {
            return VoiceRouteResult.Action(VoiceAction.QueryCalendar)
        }
        if (norm.contains("tempo de tela") || norm.contains("quanto usei o celular") || norm.contains("uso de tela") || norm.contains("bem estar")) {
            return VoiceRouteResult.Action(VoiceAction.QueryScreenTime)
        }

        // 8. Notas rápidas
        val noteMatch = Regex("""^(?:anota|anotar|nova nota|criar nota|nota)(?:\s+(?:que|para))?\s+(.+)$""").find(norm)
        if (noteMatch != null) {
            val rawOffset = cleanedOriginal.replaceFirst(
                Regex("""^(?:anota|anotar|nova\s+nota|criar\s+nota|nota)(?:\s+(?:que|para))?\s+""", RegexOption.IGNORE_CASE),
                ""
            ).trim()
            if (rawOffset.isNotBlank()) {
                return VoiceRouteResult.Action(VoiceAction.AddNote(rawOffset))
            }
        }

        // 9. Buscas Externas (YouTube, Maps, Google)
        val ytMatch = Regex("""^(?:busca|buscar|pesquisa|pesquisar|procura|procurar|abre|toca)\s+(.+?)\s+no\s+youtube$""").find(norm)
        if (ytMatch != null) {
            val q = ytMatch.groupValues[1].trim()
            if (q.isNotBlank()) return VoiceRouteResult.Action(VoiceAction.ExternalSearch("YOUTUBE", q))
        }
        val mapsMatch = Regex("""^(?:rota\s+(?:para|pro|pra)|como\s+chegar\s+(?:em|na|no|ao)|navegar\s+para)\s+(.+)$""").find(norm)
        if (mapsMatch != null) {
            val q = mapsMatch.groupValues[1].trim()
            if (q.isNotBlank()) return VoiceRouteResult.Action(VoiceAction.ExternalSearch("MAPS", q))
        }
        val googleMatch = Regex("""^(?:busca|buscar|pesquisa|pesquisar|procura|procurar)\s+(.+?)\s+no\s+google$""").find(norm)
        if (googleMatch != null) {
            val q = googleMatch.groupValues[1].trim()
            if (q.isNotBlank()) return VoiceRouteResult.Action(VoiceAction.ExternalSearch("GOOGLE", q))
        }

        // 10. Comunicação: Ligar & WhatsApp
        val callMatch = Regex("""^(?:ligar|liga|chamar|chama|telefonar)\s+(?:para\s+|pro\s+|pra\s+)?(.+)$""").find(norm)
        if (callMatch != null) {
            val contact = callMatch.groupValues[1].trim()
            if (contact.isNotBlank()) {
                return VoiceRouteResult.Action(VoiceAction.CallContact(contact))
            }
        }
        val waWithMsgMatch = Regex(
            """^(?:manda|mandar|envia|enviar|abre|abrir)?\s*(?:um\s+)?(?:whatsapp|zap|mensagem\s+no\s+whatsapp)\s+(?:para\s+|pro\s+|pra\s+)?(.+?)\s+(?:dizendo|falando|com\s+o\s+texto|escrito)\s+(.+)$"""
        ).find(norm)
        if (waWithMsgMatch != null) {
            val contact = waWithMsgMatch.groupValues[1].trim()
            val msg = waWithMsgMatch.groupValues[2].trim()
            if (contact.isNotBlank()) {
                return VoiceRouteResult.Action(VoiceAction.WhatsAppMessage(contact, msg.ifBlank { null }))
            }
        }
        val waContactMatch = Regex(
            """^(?:manda|mandar|envia|enviar|abre|abrir)?\s*(?:um\s+)?(?:whatsapp|zap|mensagem\s+no\s+whatsapp)\s+(?:para\s+|pro\s+|pra\s+)?(.+)$"""
        ).find(norm)
        if (waContactMatch != null) {
            val contact = waContactMatch.groupValues[1].trim()
            if (contact.isNotBlank()) {
                return VoiceRouteResult.Action(VoiceAction.WhatsAppMessage(contact, null))
            }
        }

        // 11. Tessera Core & Finanças naturais
        if (isCoreAvailable) {
            if (norm == "bater ponto" || norm == "registrar ponto" || norm == "ponto") {
                return VoiceRouteResult.Action(VoiceAction.CorePunchClock)
            }
            if (norm.contains("meu saldo") || norm == "saldo") {
                return VoiceRouteResult.Action(VoiceAction.CoreBalance("BALANCE"))
            }
            if (norm.contains("saldo vr") || norm.contains("vale refeicao") || norm == "vr") {
                return VoiceRouteResult.Action(VoiceAction.CoreBalance("VR"))
            }

            val gastoMatch = Regex(
                """^(?:gastei|registrar\s+gasto|lanca\s+gasto|lancar\s+gasto)\s+(?:r\$\s*)?(\d+(?:[.,]\d{1,2})?)(?:\s*(?:reais|real))?(?:\s+(?:com|no|na|em|de|para)\s+|\s+)?(.*)$"""
            ).find(norm)
            if (gastoMatch != null) {
                val amount = gastoMatch.groupValues[1].replace(",", ".").toDoubleOrNull()
                val desc = gastoMatch.groupValues.getOrNull(2).orEmpty().trim().ifBlank { "Gasto" }
                if (amount != null && amount > 0) {
                    return VoiceRouteResult.Action(VoiceAction.CoreTransaction("EXPENSE", amount, desc))
                }
            }

            val receitaMatch = Regex(
                """^(?:recebi|registrar\s+receita|ganhei)\s+(?:r\$\s*)?(\d+(?:[.,]\d{1,2})?)(?:\s*(?:reais|real))?(?:\s+(?:de|com|no|na|por)\s+|\s+)?(.*)$"""
            ).find(norm)
            if (receitaMatch != null) {
                val amount = receitaMatch.groupValues[1].replace(",", ".").toDoubleOrNull()
                val desc = receitaMatch.groupValues.getOrNull(2).orEmpty().trim().ifBlank { "Receita" }
                if (amount != null && amount > 0) {
                    return VoiceRouteResult.Action(VoiceAction.CoreTransaction("INCOME", amount, desc))
                }
            }

            val marketMatch = Regex(
                """^(?:adiciona|adicionar|coloca|colocar|bota)\s+(.+?)\s+(?:na\s+lista\s+(?:de\s+compras|do\s+mercado)|no\s+mercado)$"""
            ).find(norm)
            if (marketMatch != null) {
                val items = marketMatch.groupValues[1].trim()
                if (items.isNotBlank()) return VoiceRouteResult.Action(VoiceAction.CoreMarket(items))
            }

            val waterMatch = Regex("""^(?:bebi|registrar|tomar|tomei)\s+(\d+)\s*(?:ml)?\s*(?:de\s+agua)?$""").find(norm)
            if (waterMatch != null && norm.contains("agua")) {
                val ml = waterMatch.groupValues[1].toIntOrNull()?.coerceIn(50, 5000) ?: 250
                return VoiceRouteResult.Action(VoiceAction.CoreWater(ml))
            }

            val weightMatch = Regex("""^(?:meu\s+peso\s+(?:e|eh|esta)|peso|registrar\s+peso)\s+(\d+(?:[.,]\d{1,2})?)\s*(?:kg|quilos?)?$""").find(norm)
            if (weightMatch != null) {
                val kg = weightMatch.groupValues[1].replace(",", ".").toDoubleOrNull()
                if (kg != null && kg in 20.0..350.0) {
                    return VoiceRouteResult.Action(VoiceAction.CoreWeight(kg))
                }
            }
        }

        // 12. Timer e Alarme por voz
        parseVoiceTimer(norm)?.let { return VoiceRouteResult.Action(it) }
        parseVoiceAlarm(norm)?.let { return VoiceRouteResult.Action(it) }

        // 13. OmniSearch natural (cálculos, moedas, medidas, fuso)
        evaluateSpokenOmni(norm)?.let { omni ->
            if (omni.category != OmniCategory.ECOSYSTEM) {
                return VoiceRouteResult.Action(VoiceAction.LocalOmni(omni))
            }
        }

        // 14. Abrir Configurações específicas do Tessera
        val settingsPrefix = Regex("""^(?:abrir|abre|ir\s+para|configurar|configuracoes(?:\s+de|\s+do|\s+da)?)\s+(.+)$""").find(norm)
        if (settingsPrefix != null && (norm.contains("configur") || norm.contains("permiss") || norm.contains("gesto") || norm.contains("personaliz"))) {
            val target = settingsPrefix.groupValues[1].trim()
            val settingMatch = SettingsCatalog.search(target, includeAi = true).firstOrNull()
            if (settingMatch != null) {
                return VoiceRouteResult.Action(VoiceAction.OpenSettings(settingMatch.targetSubScreen, settingMatch.title))
            }
        }

        // 15. Abrir App (com verbo explícito ou match direto de alta confiança)
        val openAppMatch = Regex("""^(?:abre|abrir|inicia|iniciar|roda|rodar|executa|entrar\s+no|entrar\s+na|vai\s+para)\s+(?:o\s+|a\s+|meu\s+|minha\s+|app\s+(?:de|do|da)\s+|aplicativo\s+(?:de|do|da)\s+)*(.+)$""").find(norm)
        if (openAppMatch != null) {
            val rawTarget = openAppMatch.groupValues[1].trim()
            findBestMatchingApp(rawTarget, installedApps, minScore = 5.0)?.let { app ->
                return VoiceRouteResult.Action(VoiceAction.OpenApp(app))
            }
        } else if (norm.split(" ").size <= 2) {
            // Frase curta só com o nome do app (ex.: "Spotify", "Nubank")
            findBestMatchingApp(norm, installedApps, minScore = 250.0)?.let { app ->
                return VoiceRouteResult.Action(VoiceAction.OpenApp(app))
            }
        }

        // 16. Fallback para IA (Groq / Gemini)
        return if (allowAiFallback) {
            VoiceRouteResult.AskAi(cleanedOriginal)
        } else {
            VoiceRouteResult.UnsupportedOffline(cleanedOriginal)
        }
    }

    private fun parseVoiceTimer(norm: String): VoiceAction.SetTimer? {
        val m = Regex(
            """^(?:(?:coloca|define|cria|inicia|faz|marca)\s+(?:um\s+)?)?(?:timer|temporizador|cronometro)\s+(?:de\s+|para\s+)?(\d+)\s*(s|seg|segundos?|m|min|minutos?|h|hr|horas?)$"""
        ).find(norm) ?: return null
        val amount = m.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: return null
        val unit = m.groupValues[2]
        val seconds = when {
            unit.startsWith("h") -> amount * 3600
            unit.startsWith("m") -> amount * 60
            else -> amount
        }
        val label = when {
            unit.startsWith("h") -> "${amount}h"
            unit.startsWith("m") -> "${amount} min"
            else -> "${amount}s"
        }
        return VoiceAction.SetTimer(seconds = seconds, label = label)
    }

    private fun parseVoiceAlarm(norm: String): VoiceAction.SetAlarm? {
        val m = Regex(
            """^(?:(?:coloca|define|cria|marca)\s+(?:um\s+)?)?(?:alarme|despertador|me\s+acorda)\s+(?:para\s+(?:as\s+)?|as\s+)?(\d{1,2})(?:[:h](\d{1,2})|\s*horas?(?:\s+e\s+(\d{1,2}))?)?$"""
        ).find(norm) ?: return null
        val hour = m.groupValues[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val minute = (m.groupValues[2].toIntOrNull() ?: m.groupValues[3].toIntOrNull() ?: 0).coerceIn(0, 59)
        return VoiceAction.SetAlarm(hour = hour, minute = minute)
    }

    private fun evaluateSpokenOmni(norm: String): OmniResult? {
        val stripped = norm
            .replaceFirst(Regex("""^(?:quanto\s+(?:e|eh|da|custa|vale)|calcula|calcular|converte|converter)\s+"""), "")
            .replace(" reais", " brl")
            .replace(" real", " brl")
            .replace(" dolares", " usd")
            .replace(" dolar", " usd")
            .replace(" euros", " eur")
            .replace(" euro", " eur")
            .replace(" por cento", "%")
            .replace(" vezes ", " * ")
            .replace(" dividido por ", " / ")
            .replace(" mais ", " + ")
            .replace(" menos ", " - ")
            .replace(Regex("""(\d+)\s+x\s+(\d+)"""), "$1 * $2")
            .trim()
        return OmniSearchEvaluator.evaluate(stripped, includeCommands = false)
    }

    fun findBestMatchingApp(
        rawQuery: String,
        installedApps: List<AppInfo>,
        minScore: Double = 50.0
    ): AppInfo? {
        val normQuery = normalize(rawQuery)
        if (normQuery.isBlank() || installedApps.isEmpty()) return null

        var bestApp: AppInfo? = null
        var bestScore = -1.0
        for (app in installedApps) {
            val match = AppSearchMatcher.scoreApp(
                app = app,
                rawQuery = rawQuery,
                normalizedQuery = normQuery,
                isExact = false,
                semanticIndex = semanticIndex
            )
            if (match != null && match.score >= minScore && match.score > bestScore) {
                bestScore = match.score
                bestApp = app
            }
        }
        return bestApp
    }
}
