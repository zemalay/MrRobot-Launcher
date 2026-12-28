package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Style

/** An app's own style with the gaps filled from the [page]. Like [resolve], but gaps in both stay gaps. */
fun Style.over(page: Style) = Style(
    size = size.over(page.size),
    color = color ?: page.color,
    weight = weight ?: page.weight,
    shadow = shadow ?: page.shadow,
    font = font ?: page.font,
    letterSpacing = letterSpacing ?: page.letterSpacing,
    letterCase = letterCase ?: page.letterCase,
    lineHeight = lineHeight ?: page.lineHeight,
    slanted = slanted ?: page.slanted,
    underline = underline ?: page.underline,
    strike = strike ?: page.strike,
    ligatures = ligatures ?: page.ligatures,
)

/** Changes an app's own style. A shadow is one value with several parts, so the parts not changed come from the [page]. */
fun Style.changed(page: Style, edit: (Style) -> Style): Style {
    val inherited = if (shadow == null) page.shadow ?: Shadow() else null
    val edited = edit(copy(shadow = shadow ?: inherited))
    return if (inherited != null && edited.shadow == inherited) edited.copy(shadow = null) else edited
}

/** Stores the [style] of the app with this [key], or nothing if it follows the page in everything. */
fun Settings.styled(key: String, style: Style) =
    copy(apps = if (style == Style()) apps - key else apps + (key to AppSettings(style)))
