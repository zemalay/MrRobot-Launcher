package io.github.zemalay.mrrobot.fonts

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FontCatalogTest {
    @Test
    fun `every font has its files, a license and its own id`() {
        assertEquals(builtInFonts.size, builtInFonts.map { it.id }.toSet().size)
        builtInFonts.forEach { font ->
            font.files.values.forEach { assertTrue(it, File("src/main/assets/fonts/$it").isFile) }
            assertTrue(font.name, File("src/main/assets/licenses/${font.name.replace(" ", "")}-OFL.txt").isFile)
            assertTrue(font.name, font.usual == font.weights.nearest(font.usual))
        }
        assertEquals(
            builtInFonts.flatMap { it.files.values }.toSet(), File("src/main/assets/fonts").list()!!.toSet(),
        )
    }

    @Test
    fun `a weight the font lacks becomes the nearest one it has`() {
        assertEquals(800, Weights.Range(100..800).nearest(900))
        assertEquals(437, Weights.Range(100..800).nearest(437))
        assertEquals(400, Weights.Steps(400, 700).nearest(500))
        assertEquals(700, Weights.Steps(400, 700).nearest(900))
        assertEquals(500, Weights.Steps(400, 500, 700).nearest(530))
    }
}
