package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint

/** A style with nothing left open. With [byUsage], [sp] is the size of the names that do not grow. Without a [weight] the phone decides, including its bold text setting. */
data class Drawn(
    val sp: Float, val color: Tint, val weight: Int?, val shadow: Shadow, val font: String,
    val letterSpacing: Float, val letterCase: LetterCase, val lineHeight: Float,
    val slanted: Boolean, val underline: Boolean, val strike: Boolean, val ligatures: Boolean,
    val byUsage: Size.ByUsage? = null,
)

/**
 * Highest priority first. Each property is decided on its own, by the first layer that sets it.
 * The values used when none does are those of version 0.1.0 and must stay: pages from then rely on them.
 */
fun resolve(layers: List<Style>): Drawn {
    fun <T> first(property: (Style) -> T?) = layers.firstNotNullOfOrNull(property)
    val size = layers.map(Style::size).foldRight(null, Size?::over)
    return Drawn(
        sp = when (size) {
            is Size.Fixed -> size.sp
            is Size.ByUsage -> size.min
            Size.NoUsage, null -> 22f
        },
        color = first(Style::color) ?: Tint.Text,
        weight = first(Style::weight),
        shadow = first(Style::shadow) ?: Shadow(),
        font = first(Style::font) ?: "system:default",
        letterSpacing = first(Style::letterSpacing) ?: 0f,
        letterCase = first(Style::letterCase) ?: LetterCase.ORIGINAL,
        lineHeight = first(Style::lineHeight) ?: 0f,
        slanted = first(Style::slanted) ?: false,
        underline = first(Style::underline) ?: false,
        strike = first(Style::strike) ?: false,
        ligatures = first(Style::ligatures) ?: true,
        byUsage = size as? Size.ByUsage,
    )
}

/** The size of an app whose page has the size [below]. */
fun Size?.over(below: Size?) = when (this) {
    null -> below
    Size.NoUsage -> if (below is Size.ByUsage) below.copy(counts = false) else below
    else -> this
}

/** This style alone, as it would be drawn. */
val Style.drawn get() = resolve(listOf(this))
