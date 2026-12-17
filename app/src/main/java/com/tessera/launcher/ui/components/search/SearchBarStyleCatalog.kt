package com.tessera.launcher.ui.components.search

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * Descrição imutável de um estilo da barra de pesquisa da Home (usado na galeria, no preview e na Home).
 */
@Immutable
data class SearchBarStyleOption(
    val key: String,
    val title: String,
    val description: String,
    val isPro: Boolean
)

/**
 * Fonte única da verdade dos estilos da Barra de Pesquisa:
 * 6 modelos FREE (os existentes, agora com formas distintas reais na doca) + 5 modelos PRO.
 */
object SearchBarStyleCatalog {
    const val SPLIT_PILL = "split_pill"
    const val PILL = "pill"
    const val SPLIT_ROUNDED = "split_rounded"
    const val ROUNDED = "rounded"
    const val SPLIT_SQUARE = "split_square"
    const val SQUARE = "square"

    // Modelos PRO
    const val MINIMAL_LINE = "minimal_line"
    const val FLOATING_GLASS = "floating_glass"
    const val NOTHING_DOT = "nothing_dot"
    const val EDITORIAL_MONO = "editorial_mono"
    const val ACCENT_GLOW = "accent_glow"

    const val DEFAULT = SPLIT_PILL

    val options: List<SearchBarStyleOption> = listOf(
        // FREE — estilos que já existiam no app
        SearchBarStyleOption(SPLIT_PILL, "Split Pill", "Pílula com botão de ajustes separado", isPro = false),
        SearchBarStyleOption(PILL, "Pill", "Cápsula contínua com ajustes integrados", isPro = false),
        SearchBarStyleOption(SPLIT_ROUNDED, "Split Rounded", "Cantos suaves com botão separado", isPro = false),
        SearchBarStyleOption(ROUNDED, "Rounded", "Barra única de cantos arredondados", isPro = false),
        SearchBarStyleOption(SPLIT_SQUARE, "Split Square", "Linhas retas com botão separado", isPro = false),
        SearchBarStyleOption(SQUARE, "Square", "Barra geométrica de cantos retos", isPro = false),
        // PRO — estilos autorais redesenhados
        SearchBarStyleOption(MINIMAL_LINE, "Linha Minimal", "Trilho translúcido limpo com traço inferior preciso", isPro = true),
        SearchBarStyleOption(FLOATING_GLASS, "Vidro Flutuante", "Cápsula cristalina com lente óptica e duplo aro", isPro = true),
        SearchBarStyleOption(NOTHING_DOT, "Dot Matrix", "Chassi pontilhado Nothing OS com LED e fonte mono", isPro = true),
        SearchBarStyleOption(EDITORIAL_MONO, "Editorial Mono", "Compartimentos com divisórias finas e fonte mono", isPro = true),
        SearchBarStyleOption(ACCENT_GLOW, "Neon Edge", "Halo luminoso perimétrico na cor do tema", isPro = true),
    )

    val freeOptions: List<SearchBarStyleOption> get() = options.filter { !it.isPro }
    val proOptions: List<SearchBarStyleOption> get() = options.filter { it.isPro }

    fun normalize(key: String?): String {
        val lower = key?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return if (options.any { it.key == lower }) lower else DEFAULT
    }

    fun find(key: String?): SearchBarStyleOption? {
        val normalized = normalize(key)
        return options.firstOrNull { it.key == normalized }
    }

    fun isPro(key: String?): Boolean = find(key)?.isPro == true

    fun indexOf(key: String?): Int = options.indexOfFirst { it.key == normalize(key) }.coerceAtLeast(0)

    /**
     * Estilo efetivo a renderizar considerando a licença. Se a assinatura Pro expirou,
     * volta para [DEFAULT] sem apagar a preferência salva (retorna ao renovar).
     */
    fun effective(key: String?, hasProAccess: Boolean): String {
        val normalized = normalize(key)
        return if (isPro(normalized) && !hasProAccess) DEFAULT else normalized
    }
}
