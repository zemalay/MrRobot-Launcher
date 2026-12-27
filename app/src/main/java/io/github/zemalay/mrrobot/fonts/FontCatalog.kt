package io.github.zemalay.mrrobot.fonts

import kotlin.math.abs

enum class Category { SYSTEM, DEVELOPER, TERMINAL, MODERN, CYBERPUNK, MINIMALIST, CUSTOM }

sealed interface Weights {
    fun nearest(wanted: Int): Int

    /** A variable font: any weight in between. */
    data class Range(val all: IntRange) : Weights {
        override fun nearest(wanted: Int) = wanted.coerceIn(all)
    }

    data class Steps(val all: List<Int>) : Weights {
        constructor(vararg all: Int) : this(all.toList())
        override fun nearest(wanted: Int) = all.minBy { abs(it - wanted) }
    }
}

/**
 * [files] in assets/fonts by weight; a variable font has one. [usual] is the weight it looks best in.
 * [ligatures]: it draws signs such as "->" as one. Fonts that only join "fi" are left as they are.
 */
class BuiltInFont(
    val id: String, val name: String, val category: Category, val usual: Int,
    val weights: Weights, val files: Map<Int, String>, val ligatures: Boolean = false,
)

private fun variable(file: String) = mapOf(0 to file)

/** To add a font: its file in assets/fonts, its license in assets/licenses, and an entry here. Never change an id. */
val builtInFonts = listOf(
    BuiltInFont(
        "builtin:jetbrains-mono", "JetBrains Mono", Category.DEVELOPER, 500,
        Weights.Range(100..800), variable("jetbrains_mono.ttf"), ligatures = true,
    ),
    BuiltInFont(
        "builtin:fira-code", "Fira Code", Category.DEVELOPER, 500,
        Weights.Range(300..700), variable("fira_code.ttf"), ligatures = true,
    ),
    BuiltInFont(
        "builtin:ibm-plex-mono", "IBM Plex Mono", Category.TERMINAL, 500, Weights.Steps(400, 500, 700),
        listOf(400, 500, 700).associateWith { "ibm_plex_mono_$it.ttf" },
    ),
    BuiltInFont(
        "builtin:space-mono", "Space Mono", Category.TERMINAL, 400, Weights.Steps(400, 700),
        listOf(400, 700).associateWith { "space_mono_$it.ttf" },
    ),
    BuiltInFont(
        "builtin:vt323", "VT323", Category.TERMINAL, 400,
        Weights.Steps(400), mapOf(400 to "vt323.ttf"),
    ),
    BuiltInFont(
        "builtin:space-grotesk", "Space Grotesk", Category.MODERN, 500,
        Weights.Range(300..700), variable("space_grotesk.ttf"),
    ),
    BuiltInFont(
        "builtin:outfit", "Outfit", Category.MODERN, 400,
        Weights.Range(100..900), variable("outfit.ttf"),
    ),
    BuiltInFont("builtin:oxanium", "Oxanium", Category.CYBERPUNK, 500, Weights.Range(200..800), variable("oxanium.ttf")),
    BuiltInFont(
        "builtin:inter", "Inter", Category.MINIMALIST, 500,
        Weights.Range(100..900), variable("inter.ttf"), ligatures = true,
    ),
)
