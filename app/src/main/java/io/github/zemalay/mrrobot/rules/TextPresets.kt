package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.TextPreset
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style

/** Each sets every text value, so that it looks the same whatever came before. */
val builtInPresets = listOf(
    preset("red-shell", "Red Shell", "jetbrains-mono", 500, 22f, 0.03f, LetterCase.LOWER),
    preset("classic-terminal", "Classic Terminal", "ibm-plex-mono", 400, 20f, 0.02f, LetterCase.LOWER),
    preset("developer", "Developer", "fira-code", 500, 21f, 0f, ligatures = true),
    preset("retro-terminal", "Retro Terminal", "space-mono", 400, 20f, 0.05f),
    preset("cyberpunk", "Cyberpunk", "oxanium", 600, 22f, 0.06f, LetterCase.UPPER),
    preset("modern-tech", "Modern Tech", "space-grotesk", 500, 24f, 0f),
    preset("minimalist", "Minimalist", "inter", 500, 20f, 0f),
    preset("elegant", "Elegant", "outfit", 400, 22f, 0.02f),
)

private fun preset(
    id: String, name: String, font: String, weight: Int, sp: Float, spacing: Float,
    case: LetterCase = LetterCase.ORIGINAL, ligatures: Boolean = false,
) = TextPreset(
    "builtin:$id", name,
    Look().base.asPreset().copy(
        font = "builtin:$font", weight = weight, size = Size.Fixed(sp),
        letterSpacing = spacing, letterCase = case, ligatures = ligatures,
    ),
)

/** Colors have their own settings, so presets leave them alone. */
fun Style.asPreset() = copy(color = null)

/** Takes everything but the color from the preset. What the preset leaves open becomes open here too. */
fun Style.with(preset: TextPreset) = preset.style.copy(color = color).keeping(drawn.run { byUsage?.fixed ?: sp })

fun Style.looksLike(preset: TextPreset) = asPreset().keeping(0f).drawn == preset.style.asPreset().keeping(0f).drawn

/** The size to return to belongs to the page, not to the look. */
private fun Style.keeping(fixed: Float) = sized { copy(fixed = fixed) }

/** [wanted], or with a number when a preset is already called that. */
fun List<TextPreset>.freeName(wanted: String): String {
    val taken = (this + builtInPresets).mapTo(HashSet()) { it.name.lowercase() }
    return (sequenceOf(wanted) + generateSequence(2) { it + 1 }.map { wanted.take(Limits.NAME - " $it".length) + " $it" }).first { it.lowercase() !in taken }
}
