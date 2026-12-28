package io.github.zemalay.mrrobot.fonts

import java.io.File
import java.nio.ByteBuffer
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FontReaderTest {
    private fun bytes(name: String) = File("src/main/assets/fonts/" + if ('.' in name) name else "$name.ttf").readBytes()
    private fun read(bytes: ByteArray) = readFont(ByteBuffer.wrap(bytes))
    private fun facts(bytes: ByteArray) = (read(bytes) as FontReading.Good).facts

    /** Where the entry of a table starts: tag, checksum, offset, length. */
    private fun entry(font: ByteArray, tag: String): Int =
        (12 until 12 + 16 * ByteBuffer.wrap(font).getShort(4) step 16).first { String(font, it, 4, Charsets.ISO_8859_1) == tag }

    private fun table(font: ByteArray, tag: String) = ByteBuffer.wrap(font).getInt(entry(font, tag) + 8)

    @Test
    fun `a font with one weight`() {
        val facts = facts(bytes("ibm_plex_mono_700"))
        assertEquals("IBM Plex Mono", facts.family)
        assertEquals(700..700, facts.weights)
        assertFalse(facts.italic)
        assertTrue(facts.license!!, "Open Font License" in facts.license)
    }

    @Test
    fun `files of one family share its name`() =
        listOf(400, 500, 700).forEach { assertEquals("IBM Plex Mono", facts(bytes("ibm_plex_mono_$it")).family) }

    @Test
    fun `every built-in font has the weights the catalog says`() = builtInFonts.forEach { font ->
        font.files.forEach { (weight, file) ->
            val wanted = (font.weights as? Weights.Range)?.all ?: weight..weight
            assertEquals(file, wanted, facts(bytes(file)).weights)
        }
    }

    @Test
    fun `ligatures are found`() {
        assertTrue(facts(bytes("fira_code")).ligatures)
        assertFalse(facts(bytes("oxanium")).ligatures)
    }

    @Test
    fun `italic is read from the font`() {
        val font = bytes("vt323")
        val at = table(font, "OS/2") + 63
        font[at] = (font[at].toInt() or 1).toByte()
        assertTrue(facts(font).italic)
    }

    @Test
    fun `weights outside 100 to 900 are corrected`() {
        fun weight(stored: Int): IntRange {
            val font = bytes("vt323")
            ByteBuffer.wrap(font).putShort(table(font, "OS/2") + 4, stored.toShort())
            return facts(font).weights
        }
        assertEquals(900..900, weight(950))
        assertEquals(400..400, weight(4)) // some old fonts count from 1 to 9
        assertEquals(400..400, weight(0))
    }

    @Test
    fun `other files are not fonts`() = listOf(
        ByteArray(0), byteArrayOf(0, 1), "wOF2 and more text".toByteArray(), "PK\u0003\u0004 a zip file".toByteArray(), ByteArray(5000),
    ).forEach { assertEquals(FontReading.NotAFont, read(it)) }

    @Test
    fun `a cut font is broken wherever it was cut`() {
        val font = bytes("vt323")
        listOf(20, 200, 5_000, font.size / 2, font.size - 200).forEach { assertEquals("$it", FontReading.Broken, read(font.copyOf(it))) }
    }

    @Test
    fun `a font without letters is refused`() {
        val font = bytes("vt323")
        font[entry(font, "cmap")] = 'x'.code.toByte()
        assertEquals("without the table", FontReading.Broken, read(font))
        val none = bytes("vt323")
        val cmap = table(none, "cmap")
        ByteBuffer.wrap(none).putShort(cmap + 2, 0)
        assertEquals("with an empty table", FontReading.NoLetters, read(none))
    }

    /** Appends a table and lets the entry of [tag] point to it. */
    private fun withTable(font: ByteArray, tag: String, table: ByteArray): ByteArray {
        val result = font + table
        ByteBuffer.wrap(result).putInt(entry(font, tag) + 8, font.size).putInt(entry(font, tag) + 12, table.size)
        return result
    }

    @Test(timeout = 5_000)
    fun `a file made to keep the reader busy is dealt with quickly`() {
        val records = 65_535
        val start = 4 + records * 8
        fun cmap(size: Int, fill: ByteBuffer.() -> Unit) = ByteBuffer.allocate(start + size).apply {
            putShort(0).putShort(records.toShort())
            repeat(records) { putShort(3).putShort(1).putInt(start) }
            fill()
        }.array()
        val segments = cmap(4 * 65_536) { putShort(4).putShort(0).putShort(0).putShort(-2) }
        assertEquals(FontReading.NoLetters, read(withTable(bytes("vt323"), "cmap", segments)))
        val groups = cmap(16 + 12 * 500_000) { putShort(12).putShort(0).putInt(0).putInt(0).putInt(500_000) }
        assertEquals(FontReading.NoLetters, read(withTable(bytes("vt323"), "cmap", groups)))
        val names = ByteBuffer.allocate(6 + records * 12 + 65_534).apply {
            putShort(0).putShort(records.toShort()).putShort(6)
            repeat(records) { putShort(3).putShort(1).putShort(0x409).putShort(1).putShort(-2).putShort(0) }
        }.array().also { it.fill(0, 6 + records * 12) }
        read(withTable(bytes("vt323"), "name", names))
    }

    @Test
    fun `damaged bytes never throw`() {
        val random = Random(7)
        listOf("vt323", "oxanium").forEach { name ->
            val font = bytes(name)
            val tables = listOf("cmap", "name", "OS/2", "head", "GSUB", "fvar").mapNotNull { runCatching { table(font, it) }.getOrNull() }
            repeat(3_000) {
                val copy = font.copyOf()
                repeat(4) {
                    val start = if (random.nextBoolean()) 0 else tables.random(random)
                    copy[start + random.nextInt(250)] = random.nextInt().toByte()
                }
                read(copy)
            }
        }
    }
}
