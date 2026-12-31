package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.model.HexColor
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.PageLayout
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import io.github.zemalay.mrrobot.rules.ownName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class Settings(
    val look: Look = Look(), val fonts: List<ImportedFont> = emptyList(),
    val textPresets: List<TextPreset> = emptyList(), // the user's own; built-in ones are in the code
    val apps: Map<String, AppSettings> = emptyMap(), // by EntryKey.encode(); stays when an app is removed
    val sizeOffered: Boolean = false, // dynamic size is proposed only once
    val favorites: Set<String> = emptySet(), // fonts, by the id a style uses
    val hidden: Set<String> = emptySet(), // apps, by EntryKey.encode(); these two also stay when an app is removed
    val pinned: List<String> = emptyList(), // in their order on the page
    val names: Map<String, String> = emptyMap(), // the user's own for apps, by EntryKey.encode(); also stay
    val picture: Picture? = null, // not part of the look, as it changes something outside the app
    val backedUp: Long = 0, // when the last backup was made, in milliseconds since 1970
)

/** The picture that was set as wallpaper from here. [wallpaperId] is Android's number for it. */
@Serializable
data class Picture(val blur: Int = 0, val wallpaperId: Int = -1, val crop: Crop = Crop())

/** The center of the visible part, as shares of the picture, and the zoom. 1 just fills the screen. */
@Serializable
data class Crop(val x: Float = 0.5f, val y: Float = 0.5f, val zoom: Float = 1f)

/** What one app has of its own. A gap in its [style] follows the page. */
@Serializable
data class AppSettings(val style: Style = Style())

@Serializable
data class TextPreset(val id: String, val name: String, val style: Style)

/** Everything that decides how the page looks, apart from changes to single apps. */
@Serializable
data class Look(
    val colors: Colors = Colors(),
    val bars: Bars = Bars(),
    val base: Style = Style(
        Size.Fixed(22f), Tint.Text, weight = 500, Shadow(), font = "builtin:jetbrains-mono",
        letterSpacing = 0.03f, letterCase = LetterCase.ORIGINAL, lineHeight = 1.35f,
        slanted = false, underline = false, strike = false, ligatures = false,
    ),
    val layout: PageLayout = PageLayout(), // its defaults are what every version before 0.8.0 showed
) {
    companion object {
        /** What versions before 0.3.0 showed until something was changed. */
        val beforeTypography = Look(base = Style())
    }
}

/**
 * One or more files of the same [family], such as regular and bold, under a [name] the user can change.
 * [files] is empty for fonts imported before version 0.4.0, whose single file is named like the [id].
 */
@Serializable
data class ImportedFont(
    val id: String, val name: String, val family: String = "", val files: List<ImportedFile> = emptyList(),
)

/** [id] is the file's name in our storage. [checksum] is its SHA-256. [added] is in milliseconds since 1970. */
@Serializable
data class ImportedFile(
    val id: String, val checksum: String, val lightest: Int, val boldest: Int, val italic: Boolean = false,
    val ligatures: Boolean = false, val license: String? = null, val added: Long = 0,
)

@Serializable
data class Colors(
    @Serializable(HexColor::class) val text: Int = 0xFF8F8C8C.toInt(),
    @Serializable(HexColor::class) val accent: Int = 0xFFFF0000.toInt(),
    // Its opacity decides how much of the wallpaper shows through
    @Serializable(HexColor::class) val background: Int = 0xFF000000.toInt(),
)

@Serializable
data class Bars(val hideStatus: Boolean = false, val hideNavigation: Boolean = false)

object Limits {
    val sp = 8f..96f // what is accepted; the slider offers less
    val letterSpacing = -0.1f..0.3f
    val lineHeight = 1f..2.5f
    val blur = 0f..24f
    val offset = -12f..12f
    val columns = 0..4
    val gap = 0f..96f
    val rowHeight = 24f..160f
    val sides = 0f..200f
    val ends = 0f..600f
    val percent = 0..100
    val zoom = 1f..4f
    const val NAME = 60 // letters, for apps, fonts and presets
}

val settingsFormat = JsonFormat(Settings.serializer(), listOf(::textIntoBase), Settings::valid)

/**
 * Version 2: what was in look.text joins look.base, where single apps can override it. A missing value stays
 * missing and is drawn as before, so the new defaults never reach an existing page.
 */
private fun textIntoBase(old: JsonObject): JsonObject {
    val nothing = JsonObject(emptyMap())
    val look = old["look"]?.jsonObject ?: nothing
    val text = look["text"]?.jsonObject ?: nothing
    val file = text["fontFile"] as? JsonObject
    val font = when (text["font"]?.jsonPrimitive?.content) {
        "JETBRAINS_MONO" -> "builtin:jetbrains-mono"
        "VT323" -> "builtin:vt323"
        "FILE" -> file?.get("id")?.jsonPrimitive?.content?.let { "imported:$it" }
        else -> null
    } ?: "system:default"
    val base = (look["base"]?.jsonObject ?: nothing) + ("font" to JsonPrimitive(font)) +
        text.filterKeys { it == "letterSpacing" || it == "letterCase" }
    return JsonObject(
        old + ("look" to JsonObject(look - "text" + ("base" to JsonObject(base)))) +
            ("fonts" to JsonArray(listOfNotNull(file))),
    )
}

fun Settings.valid() = copy(
    pinned = pinned.distinct(),
    names = names.mapNotNull { (key, name) -> ownName(name)?.let { key to it } }.toMap(),
    favorites = favorites.filterTo(LinkedHashSet()) { it.isThere(fonts) },
    look = look.copy(base = look.base.valid(fonts), layout = look.layout.valid()),
    picture = picture?.run { copy(blur = blur.coerceIn(Limits.percent), crop = crop.valid()) },
    textPresets = textPresets.distinctBy { it.id }.map { it.copy(style = it.style.valid(fonts)) },
    apps = apps.mapValues { (_, app) -> app.copy(style = app.style.run { valid(fonts, instead = null).copy(size = size.valid(forApp = true)) }) },
)

private fun Crop.valid() = Crop(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f), zoom.coerceIn(Limits.zoom))

private fun PageLayout.valid() = copy(
    columns = columns.coerceIn(Limits.columns), gap = gap.coerceIn(Limits.gap), rowHeight = rowHeight.coerceIn(Limits.rowHeight),
    left = left.coerceIn(Limits.sides), right = right.coerceIn(Limits.sides),
    top = top.coerceIn(Limits.ends), bottom = bottom.coerceIn(Limits.ends),
)

/** False only for an imported font that is gone. */
private fun String.isThere(fonts: List<ImportedFont>) = !startsWith("imported:") || fonts.any { "imported:${it.id}" == this }

/** [instead] takes the place of an imported font that is gone. */
private fun Style.valid(fonts: List<ImportedFont>, instead: String? = "system:default") = copy(
    size = size.valid(forApp = false),
    weight = weight?.coerceIn(100, 900),
    shadow = shadow?.run {
        copy(blur = blur.coerceIn(Limits.blur), dx = dx.coerceIn(Limits.offset), dy = dy.coerceIn(Limits.offset))
    },
    font = if (font?.isThere(fonts) == false) instead else font,
    letterSpacing = letterSpacing?.coerceIn(Limits.letterSpacing),
    lineHeight = lineHeight?.let { if (it == 0f) it else it.coerceIn(Limits.lineHeight) },
)

/** Only a page follows usage, and only an app can opt out of it. */
private fun Size?.valid(forApp: Boolean) = when (this) {
    is Size.Fixed -> Size.Fixed(sp.coerceIn(Limits.sp))
    is Size.ByUsage -> takeIf { !forApp }?.run {
        val least = min.coerceIn(Limits.sp)
        copy(min = least, max = max.coerceIn(least, Limits.sp.endInclusive), percent = percent.coerceIn(1, 100), fixed = fixed.coerceIn(Limits.sp))
    }
    Size.NoUsage -> takeIf { forApp }
    null -> null
}
