package io.github.zemalay.mrrobot.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeptPlaceTest {
    private val flowing = intArrayOf(0, 0, 0, 50, 50, 50, 100, 100, 100)
    private val column = IntArray(9) { it * 50 }
    private val place = KeptPlace()

    /** Changes the layout and scrolls as far as a page with this [end] can. */
    private fun change(before: IntArray, now: IntArray, scroll: Int, end: Int = 9999): Int {
        val new = place.after(before, now, scroll)?.coerceIn(0, end) ?: scroll
        place.scrolledTo(new)
        return new
    }

    @Test
    fun `the first name in view stays where it was`() = assertEquals("the 4th name, 10 below the top", 140, change(flowing, column, scroll = 40))

    @Test
    fun `at the start it stays at the start`() = assertNull(place.after(flowing, column, scroll = 0))

    @Test
    fun `back to the first layout leads back to the first place`() {
        assertEquals(40, change(column, flowing, change(flowing, column, 40)))
    }

    @Test
    fun `many small steps do not add up`() {
        var scroll = 60
        val steps = List(8) { step -> IntArray(9) { it / (3 - step % 3) * 50 } }
        (steps + steps.reversed()).zipWithNext { before, now -> scroll = change(before, now, scroll) }
        assertEquals(60, scroll)
    }

    @Test
    fun `also when the page between was too short to scroll that far`() {
        val short = change(column, flowing, scroll = 300, end = 20)
        assertEquals(20, short)
        assertEquals(300, change(flowing, column, short))
        assertEquals("or could not scroll at all", 300, change(flowing, column, change(column, flowing, 300, end = 0)))
    }

    @Test
    fun `after scrolling by hand the name now in view counts`() {
        change(flowing, column, 40)
        assertEquals(50, change(column, flowing, scroll = 200))
    }

    @Test
    fun `other names, or none in view, change nothing`() {
        assertNull(place.after(flowing, IntArray(8), 40))
        assertNull(place.after(flowing, column, 500))
    }

    @Test
    fun `edges leave at least half of the width to the names`() {
        assertEquals(16 to 30, edges(400, 16, 30))
        assertEquals(100 to 100, edges(400, 500, 500))
        assertEquals("in proportion", 50 to 150, edges(400, 100, 300))
    }
}
