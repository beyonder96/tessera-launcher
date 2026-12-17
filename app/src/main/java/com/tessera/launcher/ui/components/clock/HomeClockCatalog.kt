package com.tessera.launcher.ui.components.clock

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * Descrição imutável de um estilo de relógio da Home (usado na galeria, no preview e na Home).
 */
@Immutable
data class HomeClockOption(
    val key: String,
    val title: String,
    val description: String,
    val isPro: Boolean
)

/**
 * Fonte única da verdade dos relógios da Tela Inicial: chaves, nomes, tier FREE/PRO,
 * normalização de aliases legados e fallback quando a assinatura Pro expira.
 */
object HomeClockCatalog {
    const val NONE = "NONE"
    const val CUPERTINO_MINIMAL = "CUPERTINO_MINIMAL"
    const val EDITORIAL_ELEGANCE = "EDITORIAL_ELEGANCE"
    const val INLINE_GLANCE = "INLINE_GLANCE"
    const val NOTHING_DOT = "NOTHING_DOT"
    const val ANALOG_HALO = "ANALOG_HALO"
    const val WORD_CLOCK = "WORD_CLOCK"
    const val MONOLITH = "MONOLITH"
    const val DAY_ARC = "DAY_ARC"
    const val FLIP = "FLIP"
    const val OUTLINE_GIANT = "OUTLINE_GIANT"

    const val DEFAULT = CUPERTINO_MINIMAL

    val options: List<HomeClockOption> = listOf(
        // FREE — estilos que já existiam no app
        HomeClockOption(NONE, "Nenhum", "Tela 100% zen, sem relógio fixo", isPro = false),
        HomeClockOption(CUPERTINO_MINIMAL, "Cupertino Minimal", "Tipografia pura com data alinhada", isPro = false),
        HomeClockOption(EDITORIAL_ELEGANCE, "Editorial Elegance", "Proporção balanceada com pílula de vidro", isPro = false),
        HomeClockOption(INLINE_GLANCE, "Inline Glance", "Hora, bullet e data em uma linha", isPro = false),
        // PRO
        HomeClockOption(NOTHING_DOT, "Nothing Dot-Matrix", "Matriz de pontos inspirada no Nothing OS", isPro = true),
        HomeClockOption(ANALOG_HALO, "Analog Halo", "Mostrador analógico minimalista", isPro = true),
        HomeClockOption(WORD_CLOCK, "Palavras", "A hora escrita por extenso", isPro = true),
        HomeClockOption(MONOLITH, "Monolith", "Numerais gigantes empilhados", isPro = true),
        HomeClockOption(DAY_ARC, "Arco do Dia", "Anel com o progresso do dia", isPro = true),
        HomeClockOption(FLIP, "Flip", "Cartões flip com animação", isPro = true),
        HomeClockOption(OUTLINE_GIANT, "Outline", "Hora gigante só em contorno", isPro = true),
    )

    val freeOptions: List<HomeClockOption> get() = options.filter { !it.isPro }
    val proOptions: List<HomeClockOption> get() = options.filter { it.isPro }

    /** Converte aliases legados (STACKED_BOLD, OVERSIZED_THIN, MINIMAL...) para a chave canônica. */
    fun normalize(key: String?): String {
        val upper = key?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return when (upper) {
            "" -> DEFAULT
            "CLEAN_MINIMAL", "MINIMAL" -> CUPERTINO_MINIMAL
            "STACKED_BOLD" -> EDITORIAL_ELEGANCE
            "OVERSIZED_THIN" -> INLINE_GLANCE
            else -> if (options.any { it.key == upper }) upper else DEFAULT
        }
    }

    fun find(key: String?): HomeClockOption? {
        val normalized = normalize(key)
        return options.firstOrNull { it.key == normalized }
    }

    fun isPro(key: String?): Boolean = find(key)?.isPro == true

    fun indexOf(key: String?): Int = options.indexOfFirst { it.key == normalize(key) }.coerceAtLeast(0)

    /**
     * Estilo efetivo a renderizar considerando a licença. Se o usuário tinha um estilo Pro
     * e perdeu o acesso, mostra o padrão sem apagar a preferência (volta sozinho ao renovar).
     */
    fun effective(key: String?, hasProAccess: Boolean): String {
        val normalized = normalize(key)
        return if (isPro(normalized) && !hasProAccess) DEFAULT else normalized
    }
}

/**
 * Hora por extenso em pt-BR, arredondada para os 5 minutos mais próximos.
 * [accentLine] indica qual linha recebe a cor de destaque.
 */
@Immutable
data class WordClockText(val lines: List<String>, val accentLine: Int)

object WordClock {
    private val HOURS = arrayOf(
        "meia-noite", "uma", "duas", "três", "quatro", "cinco", "seis",
        "sete", "oito", "nove", "dez", "onze", "meio-dia"
    )
    private val MINUTES = mapOf(
        5 to "cinco", 10 to "dez", 15 to "quinze", 20 to "vinte", 25 to "vinte e cinco", 30 to "meia"
    )

    private fun hourName(hour24: Int): String {
        val h = ((hour24 % 24) + 24) % 24
        return when (h) {
            0 -> HOURS[0]
            12 -> HOURS[12]
            else -> HOURS[h % 12]
        }
    }

    private fun hourWithArticle(hour24: Int): String {
        val h = ((hour24 % 24) + 24) % 24
        return when {
            h == 0 -> "a meia-noite"
            h == 12 -> "o meio-dia"
            h % 12 == 1 -> "a uma"
            else -> "as ${hourName(h)}"
        }
    }

    fun toWords(hour24: Int, minute: Int): WordClockText {
        var h = hour24
        var m = ((minute + 2) / 5) * 5
        if (m == 60) {
            m = 0
            h += 1
        }
        h = ((h % 24) + 24) % 24
        return when {
            m == 0 && (h == 0 || h == 12) -> WordClockText(listOf(hourName(h)), accentLine = 0)
            m == 0 -> WordClockText(listOf(hourName(h), "em ponto"), accentLine = 1)
            m <= 30 -> WordClockText(listOf(hourName(h), "e ${MINUTES.getValue(m)}"), accentLine = 1)
            else -> WordClockText(
                listOf("${MINUTES.getValue(60 - m)} para", hourWithArticle(h + 1)),
                accentLine = 0
            )
        }
    }
}

@Immutable
data class ClockTimeParts(
    val hour24: Int,
    val minute: Int,
    val hourText: String,
    val minuteText: String,
    val formatted24: String
)

object HomeClockTimeParser {
    private val TIME_REGEX = Regex("""(\d{1,2})\s*:\s*(\d{1,2})""")

    fun parse(
        formattedTime: String,
        fallbackHour24: Int,
        fallbackMinute: Int
    ): ClockTimeParts {
        val match = TIME_REGEX.find(formattedTime)
        val rawHour = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        val rawMinute = match?.groupValues?.getOrNull(2)?.toIntOrNull()

        val validHour = rawHour?.takeIf { it in 0..23 }
        val validMinute = rawMinute?.takeIf { it in 0..59 }

        val h = validHour ?: ((fallbackHour24 % 24) + 24) % 24
        val m = validMinute ?: ((fallbackMinute % 60) + 60) % 60

        val hText = h.toString().padStart(2, '0')
        val mText = m.toString().padStart(2, '0')
        return ClockTimeParts(
            hour24 = h,
            minute = m,
            hourText = hText,
            minuteText = mText,
            formatted24 = "$hText:$mText"
        )
    }
}

