package io.github.zemalay.mrrobot.fonts

import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.ImportedFile
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.model.Style

/** What a style calls an imported font: this and its id. */
const val IMPORTED = "imported:"

val ImportedFont.styleId get() = IMPORTED + id

/** The names of its files in our storage. */
val ImportedFont.stored get() = files.map { it.id }.ifEmpty { listOf(id) }

/** Files that differ in weight only. */
class Cut(files: List<ImportedFile>) {
    private val variable = files.maxBy { it.boldest - it.lightest }.takeIf { it.boldest > it.lightest }
    private val byWeight = files.associateBy { it.lightest }

    val weights: Weights =
        if (variable != null) Weights.Range(variable.lightest..variable.boldest) else Weights.Steps(byWeight.keys.sorted())

    /** [weight] is one of [weights]. */
    fun fileFor(weight: Int) = variable ?: byWeight.getValue(weight)
}

/** Null for fonts imported before version 0.4.0, about which nothing is known. */
val ImportedFont.upright get() = (files.filterNot { it.italic }.ifEmpty { files }).ifEmpty { null }?.let(::Cut)

/** Null when slanted names have to be slanted by Android. */
val ImportedFont.italic
    get() = files.filter { it.italic }.takeIf { it.isNotEmpty() && it.size < files.size }?.let(::Cut)

/** The font a file of this [family] would join. */
fun List<ImportedFont>.sameFamily(family: String) =
    if (family.isBlank()) null else find { it.family.trim().equals(family.trim(), ignoreCase = true) }

/**
 * Adds a file to the font of its [family], or as a new font called [name]. It takes the place of a file with the
 * same weight, or with [replaces] of everything in that font. Also returns the id of the font it is in now.
 */
fun List<ImportedFont>.with(family: String, name: String, file: ImportedFile, replaces: String? = null): Pair<List<ImportedFont>, String> {
    val replaced = find { it.id == replaces }
    val old = replaced ?: sameFamily(family) ?: return (this + ImportedFont(file.id, name, family, listOf(file))) to file.id
    val new = if (replaced != null) old.copy(family = family, files = listOf(file))
    else old.copy(files = old.files.filterNot { it.sameCut(file) } + file)
    return map { if (it === old) new else it } to old.id
}

fun ImportedFile.sameCut(other: ImportedFile) =
    italic == other.italic && lightest == other.lightest && boldest == other.boldest

/** The page and presets that used this font get the phone's, and single apps that of the page. */
fun Settings.withoutFont(id: String): Settings {
    val font = fonts.find { it.id == id } ?: return this
    fun Style.without(instead: String? = "system:default") = if (this.font == font.styleId) copy(font = instead) else this
    return copy(
        look = look.copy(base = look.base.without()),
        fonts = fonts - font,
        favorites = favorites - font.styleId,
        textPresets = textPresets.map { it.copy(style = it.style.without()) },
        apps = apps.mapValues { (_, app) -> app.copy(style = app.style.without(instead = null)) }.filterValues { it != AppSettings() },
    )
}
