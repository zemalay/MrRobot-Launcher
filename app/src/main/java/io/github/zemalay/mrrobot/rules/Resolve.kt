package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint

/** A style with nothing left open. Without a [weight] the phone decides, including its bold text setting. */
data class Drawn(val sp: Float, val color: Tint, val weight: Int?, val shadow: Shadow)

/** Highest priority first. Each property is decided on its own, by the first layer that sets it. */
fun resolve(layers: List<Style>): Drawn {
    fun <T> first(property: (Style) -> T?) = layers.firstNotNullOfOrNull(property)
    return Drawn(
        sp = when (val size = first(Style::size)) {
            is Size.Fixed -> size.sp
            null -> 22f
        },
        color = first(Style::color) ?: Tint.Text,
        weight = first(Style::weight),
        shadow = first(Style::shadow) ?: Shadow(),
    )
}
