package io.github.zemalay.mrrobot.fonts

import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import java.nio.charset.Charset

/** What a font file says about itself. [weights] has one value unless the font is variable. */
class FontFacts(
    val family: String, val weights: IntRange, val italic: Boolean, val license: String?,
    /** It joins signs or letters, which can be turned off. */
    val ligatures: Boolean,
)

sealed interface FontReading {
    class Good(val facts: FontFacts) : FontReading
    data object NotAFont : FontReading
    data object Broken : FontReading
    data object NoLetters : FontReading
}

/**
 * Reads a .ttf or .otf file, or the first font of a collection. Android accepts a font that was cut off and
 * leaves out letters, so this checks that every part is there. Nothing in the file is trusted.
 */
fun readFont(data: ByteBuffer): FontReading = try {
    FontReader(data.duplicate()).read()
} catch (_: IndexOutOfBoundsException) {
    FontReading.Broken
} catch (_: IllegalArgumentException) { // a position outside the file
    FontReading.Broken
} catch (_: BufferUnderflowException) {
    FontReading.Broken
}

/** Table layouts: https://learn.microsoft.com/typography/opentype/spec */
private class FontReader(private val data: ByteBuffer) {
    private class Table(val at: Int, val size: Int)

    private val tables = mutableMapOf<String, Table>()

    private fun u16(at: Int) = data.getShort(at).toInt() and 0xFFFF
    private fun u32(at: Int) = data.getInt(at).toLong() and 0xFFFFFFFF
    private fun tag(at: Int) = text(at, 4, Charsets.ISO_8859_1)
    private fun text(at: Int, size: Int, charset: Charset): String {
        val bytes = ByteArray(size)
        data.position(at)
        data.get(bytes)
        return String(bytes, charset)
    }

    /** A place given by the file itself. */
    private fun place(at: Long) = if (at in 0 until data.limit()) at.toInt() else throw IndexOutOfBoundsException()

    fun read(): FontReading {
        if (data.limit() < 12) return FontReading.NotAFont
        val start = if (tag(0) == "ttcf") place(u32(12)) else 0
        if (u32(start) != 0x00010000L && tag(start) != "OTTO" && tag(start) != "true") return FontReading.NotAFont
        repeat(u16(start + 4)) {
            val entry = start + 12 + it * 16
            val at = u32(entry + 8)
            val size = u32(entry + 12)
            if (at + size > data.limit()) return FontReading.Broken
            tables[tag(entry)] = Table(at.toInt(), size.toInt())
        }
        val drawable = "CFF " in tables || "CFF2" in tables || ("glyf" in tables && "loca" in tables)
        if (!drawable || !tables.keys.containsAll(needed)) return FontReading.Broken
        if (!hasLetters()) return FontReading.NoLetters
        return FontReading.Good(
            FontFacts(
                family = name(16) ?: name(1) ?: "",
                weights = variableWeights() ?: fixedWeight().let { it..it },
                italic = italic(),
                license = name(13) ?: name(14),
                ligatures = joins(),
            ),
        )
    }

    private fun fixedWeight(): Int {
        val stored = tables["OS/2"]?.let { u16(it.at + 4) } ?: 0
        return when (stored) {
            0 -> 400
            in 1..9 -> stored * 100 // some old fonts count like this
            else -> stored.coerceIn(100, 900)
        }
    }

    private fun variableWeights(): IntRange? {
        val at = tables["fvar"]?.at ?: return null
        val axes = at + u16(at + 4)
        val size = u16(at + 10)
        val axis = (0 until u16(at + 8)).map { axes + it * size }.find { tag(it) == "wght" } ?: return null
        val lightest = data.getInt(axis + 4) / 65536 // stored with 16 bits behind the point
        val boldest = data.getInt(axis + 12) / 65536
        if (lightest >= boldest) return null
        return (lightest.coerceIn(100, 900)..boldest.coerceIn(100, 900)).takeIf { it.first < it.last }
    }

    private fun italic() = tables["OS/2"]?.let { u16(it.at + 62) and 0x201 != 0 } // italic or oblique
        ?: (u16(tables.getValue("head").at + 44) and 2 != 0)

    /** Prefers English as Windows stores it, which nearly every font has. */
    private fun name(id: Int): String? {
        val at = tables["name"]?.at ?: return null
        val texts = at + u16(at + 4)
        var best: String? = null
        var bestRank = 0
        for (index in 0 until minOf(u16(at + 2), MOST_NAMES)) {
            val entry = at + 6 + index * 12
            if (u16(entry + 6) != id) continue
            val platform = u16(entry)
            val rank = when {
                platform == 3 && u16(entry + 4) == 0x409 -> 4
                platform == 3 -> 3
                platform == 0 -> 2
                platform == 1 && u16(entry + 2) == 0 -> 1
                else -> 0
            }
            if (rank <= bestRank) continue
            val charset = if (platform == 1) Charsets.ISO_8859_1 else Charsets.UTF_16BE
            val text = text(texts + u16(entry + 10), u16(entry + 8), charset).filterNot(Char::isISOControl).trim()
            if (text.isNotEmpty()) {
                best = text
                bestRank = rank
            }
        }
        return best
    }

    /** Whether A to Z and a to z can be drawn, in one of the two formats Android reads. */
    private fun hasLetters(): Boolean {
        val at = tables.getValue("cmap").at
        val maps = (0 until u16(at + 2)).map { at + 4 + it * 8 }.filter { u16(it) == 0 || u16(it) == 3 }
            .map { place(at + u32(it + 4)) }.distinct().take(MOST_MAPS)
        return maps.any { map ->
            when (u16(map)) {
                4 -> letters.all { inSegments(map, it.code) }
                12 -> inGroups(map)
                else -> false
            }
        }
    }

    private fun inSegments(map: Int, letter: Int): Boolean {
        val double = u16(map + 6) // twice the number of segments
        val ends = map + 14
        val starts = ends + double + 2
        val segment = (0 until double step 2).firstOrNull { letter <= u16(ends + it) } ?: return false
        val first = u16(starts + segment)
        if (letter < first) return false
        val delta = u16(starts + double + segment)
        val offsetAt = starts + 2 * double + segment
        val offset = u16(offsetAt)
        val glyph = if (offset == 0) letter else u16(offsetAt + offset + 2 * (letter - first))
        return glyph != 0 && (glyph + delta) and 0xFFFF != 0
    }

    private fun inGroups(map: Int): Boolean {
        val found = HashSet<Char>()
        for (index in 0 until minOf(u32(map + 12), MOST_GROUPS)) {
            val group = place(map + 16 + index * 12)
            val range = u32(group)..u32(group + 4)
            if (range.first > 'z'.code) break
            letters.filterTo(found) { it.code in range && u32(group + 8) + it.code - range.first != 0L }
        }
        return found.size == letters.size
    }

    private fun joins(): Boolean {
        val at = tables["GSUB"]?.at ?: return false
        val features = at + u16(at + 6)
        return (0 until u16(features)).any { tag(features + 2 + it * 6) in joining }
    }

    private companion object {
        // More than any real font has, so that no file can keep this busy
        const val MOST_NAMES = 2_000
        const val MOST_MAPS = 16
        const val MOST_GROUPS = 200L // up to the letter z; they are in order

        val needed = listOf("cmap", "head", "hhea", "hmtx", "maxp")
        val letters = ('A'..'Z') + ('a'..'z')
        val joining = setOf("calt", "liga", "clig")
    }
}
