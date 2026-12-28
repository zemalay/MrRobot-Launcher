package io.github.zemalay.mrrobot.ui.settings

import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.fonts.BuiltInFont
import io.github.zemalay.mrrobot.fonts.Category
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.styleId
import io.github.zemalay.mrrobot.rules.plain

/** A font in the list. [mono] is null when nobody knows. [details] is the id of an imported font, which has some. */
class FontEntry(
    val id: String, val name: String, val category: Category, val mono: Boolean?, val variable: Boolean, val details: String? = null,
) {
    constructor(font: BuiltInFont) : this(font.id, font.name, font.category, font.mono, font.weights is Weights.Range)
    constructor(font: ImportedFont) :
        this(font.styleId, font.name, Category.CUSTOM, mono = null, font.files.any { it.lightest < it.boldest }, font.id)
}

/** Which fonts the list shows. Of [categories] any is enough; none chosen means all. */
data class FontFilter(
    val search: String = "", val favorites: Boolean = false,
    val categories: Set<Category> = emptySet(), val mono: Boolean? = null, val variable: Boolean = false,
) {
    /** Whether something is chosen that the fold may hide. */
    val narrowed get() = categories.isNotEmpty() || mono != null || variable

    fun widened() = copy(categories = emptySet(), mono = null, variable = false)

    fun of(fonts: List<FontEntry>, liked: Set<String>): List<FontEntry> {
        val wanted = plain(search)
        return fonts.filter {
            wanted in plain(it.name) && (!favorites || it.id in liked) && (categories.isEmpty() || it.category in categories) &&
                (mono == null || it.mono == mono) && (!variable || it.variable)
        }
    }
}
