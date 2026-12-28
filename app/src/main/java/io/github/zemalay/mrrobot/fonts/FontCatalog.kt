package io.github.zemalay.mrrobot.fonts

import kotlin.math.abs

enum class Category { SYSTEM, DEVELOPER, TERMINAL, CYBERPUNK, RETRO, MODERN, CUSTOM }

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
 * [mono]: every letter is equally wide. [ligatures]: it draws signs such as "->" as one. Fonts that only join "fi" are left as they are.
 */
class BuiltInFont(
    val id: String, val name: String, val category: Category, val usual: Int,
    val weights: Weights, val files: Map<Int, String>, val ligatures: Boolean = false,
    val mono: Boolean = category == Category.DEVELOPER || category == Category.TERMINAL,
)

private fun variable(file: String) = mapOf(0 to file)

/** One file per weight, called like [name] and the weight. */
private fun perWeight(name: String, vararg weights: Int) = weights.associateWith { "${name}_$it.ttf" }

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
        "builtin:google-sans-code", "Google Sans Code", Category.DEVELOPER, 500,
        Weights.Range(300..800), variable("google_sans_code.ttf"),
    ),
    BuiltInFont(
        "builtin:cascadia-code", "Cascadia Code", Category.DEVELOPER, 500,
        Weights.Range(200..700), variable("cascadia_code.ttf"), ligatures = true,
    ),
    BuiltInFont("builtin:geist-mono", "Geist Mono", Category.DEVELOPER, 500, Weights.Range(100..900), variable("geist_mono.ttf")),
    BuiltInFont(
        "builtin:cascadia-mono", "Cascadia Mono", Category.DEVELOPER, 500,
        Weights.Range(200..700), variable("cascadia_mono.ttf"),
    ),
    BuiltInFont(
        "builtin:victor-mono", "Victor Mono", Category.DEVELOPER, 500,
        Weights.Range(100..700), variable("victor_mono.ttf"), ligatures = true,
    ),
    BuiltInFont(
        "builtin:azeret-mono", "Azeret Mono", Category.DEVELOPER, 500,
        Weights.Range(100..900), variable("azeret_mono.ttf"),
    ),
    BuiltInFont(
        "builtin:fragment-mono", "Fragment Mono", Category.DEVELOPER, 400,
        Weights.Steps(400), mapOf(400 to "fragment_mono.ttf"), ligatures = true,
    ),
    BuiltInFont(
        "builtin:dm-mono", "DM Mono", Category.DEVELOPER, 500,
        Weights.Steps(400, 500), perWeight("dm_mono", 400, 500),
    ),
    BuiltInFont(
        "builtin:red-hat-mono", "Red Hat Mono", Category.DEVELOPER, 500,
        Weights.Range(300..700), variable("red_hat_mono.ttf"),
    ),
    BuiltInFont(
        "builtin:ibm-plex-mono", "IBM Plex Mono", Category.TERMINAL, 500,
        Weights.Steps(400, 500, 700), perWeight("ibm_plex_mono", 400, 500, 700),
    ),
    BuiltInFont(
        "builtin:space-mono", "Space Mono", Category.TERMINAL, 400,
        Weights.Steps(400, 700), perWeight("space_mono", 400, 700),
    ),
    BuiltInFont(
        "builtin:share-tech-mono", "Share Tech Mono", Category.TERMINAL, 400,
        Weights.Steps(400), mapOf(400 to "share_tech_mono.ttf"),
    ),
    BuiltInFont(
        "builtin:martian-mono", "Martian Mono", Category.TERMINAL, 400,
        Weights.Range(100..800), variable("martian_mono.ttf"),
    ),
    BuiltInFont("builtin:oxanium", "Oxanium", Category.CYBERPUNK, 500, Weights.Range(200..800), variable("oxanium.ttf")),
    BuiltInFont(
        "builtin:chakra-petch", "Chakra Petch", Category.CYBERPUNK, 500,
        Weights.Steps(400, 500, 700), perWeight("chakra_petch", 400, 500, 700),
    ),
    BuiltInFont(
        "builtin:rajdhani", "Rajdhani", Category.CYBERPUNK, 500,
        Weights.Steps(400, 500, 700), perWeight("rajdhani", 400, 500, 700),
    ),
    BuiltInFont(
        "builtin:orbitron", "Orbitron", Category.CYBERPUNK, 500,
        Weights.Range(400..900), variable("orbitron.ttf"),
    ),
    BuiltInFont(
        "builtin:tomorrow", "Tomorrow", Category.CYBERPUNK, 500,
        Weights.Steps(400, 500, 700), perWeight("tomorrow", 400, 500, 700),
    ),
    BuiltInFont(
        "builtin:exo-2", "Exo 2", Category.CYBERPUNK, 500,
        Weights.Range(100..900), variable("exo_2.ttf"),
    ),
    BuiltInFont("builtin:electrolize", "Electrolize", Category.CYBERPUNK, 400, Weights.Steps(400), mapOf(400 to "electrolize.ttf")),
    BuiltInFont("builtin:michroma", "Michroma", Category.CYBERPUNK, 400, Weights.Steps(400), mapOf(400 to "michroma.ttf")),
    BuiltInFont("builtin:audiowide", "Audiowide", Category.CYBERPUNK, 400, Weights.Steps(400), mapOf(400 to "audiowide.ttf")),
    BuiltInFont(
        "builtin:departure-mono", "Departure Mono", Category.RETRO, 400,
        Weights.Steps(400), mapOf(400 to "departure_mono.otf"), mono = true,
    ),
    BuiltInFont("builtin:vt323", "VT323", Category.RETRO, 400, Weights.Steps(400), mapOf(400 to "vt323.ttf"), mono = true),
    BuiltInFont(
        "builtin:doto", "Doto", Category.RETRO, 700, // thin dots are hard to read
        Weights.Range(100..900), variable("doto.ttf"), mono = true,
    ),
    BuiltInFont(
        "builtin:pixelify-sans", "Pixelify Sans", Category.RETRO, 500,
        Weights.Range(400..700), variable("pixelify_sans.ttf"),
    ),
    BuiltInFont(
        "builtin:silkscreen", "Silkscreen", Category.RETRO, 400,
        Weights.Steps(400, 700), perWeight("silkscreen", 400, 700),
    ),
    BuiltInFont(
        "builtin:handjet", "Handjet", Category.RETRO, 500,
        Weights.Range(100..900), variable("handjet.ttf"),
    ),
    BuiltInFont(
        "builtin:space-grotesk", "Space Grotesk", Category.MODERN, 500,
        Weights.Range(300..700), variable("space_grotesk.ttf"),
    ),
    BuiltInFont(
        "builtin:inter", "Inter", Category.MODERN, 500,
        Weights.Range(100..900), variable("inter.ttf"), ligatures = true,
    ),
    BuiltInFont(
        "builtin:outfit", "Outfit", Category.MODERN, 400,
        Weights.Range(100..900), variable("outfit.ttf"),
    ),
    BuiltInFont(
        "builtin:geist", "Geist", Category.MODERN, 500,
        Weights.Range(100..900), variable("geist.ttf"), ligatures = true,
    ),
    BuiltInFont(
        "builtin:manrope", "Manrope", Category.MODERN, 500,
        Weights.Range(200..800), variable("manrope.ttf"), ligatures = true,
    ),
    BuiltInFont(
        "builtin:plus-jakarta-sans", "Plus Jakarta Sans", Category.MODERN, 500,
        Weights.Range(200..800), variable("plus_jakarta_sans.ttf"),
    ),
    BuiltInFont(
        "builtin:urbanist", "Urbanist", Category.MODERN, 500,
        Weights.Range(100..900), variable("urbanist.ttf"),
    ),
    BuiltInFont(
        "builtin:atkinson-hyperlegible-next", "Atkinson Hyperlegible Next", Category.MODERN, 500,
        Weights.Range(200..800), variable("atkinson_hyperlegible_next.ttf"),
    ),
)
