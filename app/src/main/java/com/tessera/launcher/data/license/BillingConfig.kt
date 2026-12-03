package com.tessera.launcher.data.license

/**
 * Configuração centralizada da vitrine comercial, preços e checkout do Tessera Launcher.
 * Edite os links e valores abaixo a qualquer momento sem alterar a lógica do app.
 */
object BillingConfig {
    // Duração do período de testes gratuito (em dias e milissegundos)
    const val TRIAL_DAYS: Int = 3
    const val TRIAL_DURATION_MS: Long = TRIAL_DAYS * 24L * 60L * 60L * 1000L

    // Limites estritos para códigos de cortesia/promoção (TESS-GIFT-XXXX-XXXX)
    const val GIFT_MIN_DAYS: Int = 3
    const val GIFT_MAX_DAYS: Int = 7

    // Links de Checkout externos (opcionais; checkout integrado principal via Worker)
    var MONTHLY_CHECKOUT_URL: String = ""
    var SEMESTRAL_CHECKOUT_URL: String = ""
    var ANNUAL_CHECKOUT_URL: String = ""
    var LIFETIME_CHECKOUT_URL: String = ""

    // Canais Oficiais de Suporte, Feedback & Comunidade (Acesso Aberto)
    var SUPPORT_WHATSAPP_URL: String = "https://wa.me/5511991825388"
    var GITHUB_ISSUES_URL: String = "https://github.com/beyonder96/tessera-launcher/issues/new"
    var COMMUNITY_TELEGRAM_URL: String? = null // Preencher futuramente quando o grupo oficial abrir
    var SUPPORT_EMAIL: String? = null // Preencher futuramente para habilitar suporte por e-mail

    // Preços e selos exibidos na Vitrine Tessera Pro
    var MONTHLY_PRICE_LABEL: String = "R$ 4,90 / mês"
    var SEMESTRAL_PRICE_LABEL: String = "R$ 12,90 / 6 meses"
    var ANNUAL_PRICE_LABEL: String = "R$ 19,90 / ano"
    var ANNUAL_MONTHLY_EQUIVALENT: String = "R$ 1,65 / mês"
    var LIFETIME_PRICE_LABEL: String = "R$ 24,90"
    var LIFETIME_BADGE: String = "LOTE FUNDADOR"

    fun isCheckoutUrlConfigured(configuredUrl: String?): Boolean {
        val trimmed = configuredUrl?.trim().orEmpty()
        return trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.contains("seusite.com", ignoreCase = true)
    }

    fun isWhatsAppConfigured(): Boolean {
        val trimmed = SUPPORT_WHATSAPP_URL.trim()
        return trimmed.startsWith("https://wa.me/", ignoreCase = true) &&
            !trimmed.contains("SEUNUMERO", ignoreCase = true)
    }

    fun isTelegramConfigured(): Boolean {
        val trimmed = COMMUNITY_TELEGRAM_URL?.trim().orEmpty()
        return trimmed.startsWith("https://", ignoreCase = true)
    }

    fun isEmailConfigured(): Boolean = !SUPPORT_EMAIL.isNullOrBlank()

    fun buildWhatsAppPurchaseUrl(planTitle: String, priceLabel: String): String {
        val encodedText = android.net.Uri.encode(
            "Olá! Tenho interesse no Tessera Pro ($planTitle - $priceLabel) e gostaria de adquirir minha chave de ativação."
        )
        val base = SUPPORT_WHATSAPP_URL.trimEnd('/')
        return if (base.contains("?")) "$base&text=$encodedText" else "$base?text=$encodedText"
    }

    fun buildWhatsAppSupportUrl(contextSummary: String = "Suporte Acesso Aberto"): String {
        val encodedText = android.net.Uri.encode(
            "Olá! Estou usando o Tessera Launcher ($contextSummary) e gostaria de enviar um feedback / tirar uma dúvida."
        )
        val base = SUPPORT_WHATSAPP_URL.trimEnd('/')
        return if (base.contains("?")) "$base&text=$encodedText" else "$base?text=$encodedText"
    }

    fun buildGitHubIssueUrl(
        versionName: String,
        versionCode: Int,
        sdkInt: Int,
        deviceModel: String,
        crashSummary: String? = null
    ): String {
        val title = if (!crashSummary.isNullOrBlank()) {
            "[Bug v$versionName] Falha inesperada no dispositivo"
        } else {
            "[Feedback / Bug v$versionName] "
        }
        val body = buildString {
            appendLine("## Ambiente")
            appendLine("- **Versão:** $versionName ($versionCode)")
            appendLine("- **Aparelho:** $deviceModel")
            appendLine("- **Android SDK:** API $sdkInt")
            if (!crashSummary.isNullOrBlank()) {
                appendLine()
                appendLine("## Diagnóstico Automático")
                appendLine("```")
                appendLine(crashSummary.take(1200))
                appendLine("```")
            }
            appendLine()
            appendLine("## Descrição / Passos para reproduzir")
            appendLine("1. ")
        }
        return "$GITHUB_ISSUES_URL?title=${android.net.Uri.encode(title)}&body=${android.net.Uri.encode(body)}"
    }

    fun resolveCheckoutUrl(configuredUrl: String, planTitle: String, priceLabel: String): String {
        val trimmed = configuredUrl.trim()
        return if (!isCheckoutUrlConfigured(trimmed) && isWhatsAppConfigured()) {
            buildWhatsAppPurchaseUrl(planTitle, priceLabel)
        } else {
            trimmed
        }
    }
}
