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

/**
 * [names] are the old and new names of files in our storage. A font from before version 0.4.0 is called like its
 * file, so its id changes too, wherever it is used.
 */
fun Settings.withStored(names: Map<String, String>): Settings {
    val ids = fonts.filter { it.files.isEmpty() && it.id in names }.associate { it.styleId to IMPORTED + names.getValue(it.id) }
    fun Style.renamed() = copy(font = ids[font] ?: font)
    return copy(
        look = look.copy(base = look.base.renamed()),
        fonts = fonts.map { font ->
            if (font.files.isEmpty()) font.copy(id = names[font.id] ?: font.id)
            else font.copy(files = font.files.map { it.copy(id = names[it.id] ?: it.id) })
        },
        favorites = favorites.mapTo(LinkedHashSet()) { ids[it] ?: it },
        textPresets = textPresets.map { it.copy(style = it.style.renamed()) },
        apps = apps.mapValues { (_, app) -> app.copy(style = app.style.renamed()) },
    )
}

/**
 * Adds [font], under a free id if its own is taken, unless one with the same files is there. [sums] gives the
 * checksums of a font's files. Also returns what a style calls the font.
 */
fun List<ImportedFont>.adopt(font: ImportedFont, sums: (ImportedFont) -> Set<String>): Pair<List<ImportedFont>, String> {
    val wanted = sums(font)
    find { wanted.isNotEmpty() && sums(it) == wanted }?.let { return this to it.styleId }
    val taken = mapTo(HashSet()) { it.id }
    val id = if (font.id !in taken) font.id else generateSequence(1L) { it + 1 }.map(Long::toString).first { it !in taken }
    return font.copy(id = id).let { this + it to it.styleId }
}

/** The checksums of its files, or nothing when one is gone. [checksum] reads a file by its name in our storage. */
fun ImportedFont.sums(checksum: (String) -> String?): Set<String> =
    stored.mapTo(HashSet()) { checksum(it) ?: return emptySet() }
