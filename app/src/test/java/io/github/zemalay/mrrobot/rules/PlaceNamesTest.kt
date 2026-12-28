package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.model.Align
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceNamesTest {
    private fun name(width: Int, height: Int = 48, baseline: Int = 30) = NameBox(width, height, baseline)
    private fun flowing(names: List<NameBox>, align: Align = Align.START, width: Int = 100, gap: Int = 10) =
        placeNames(names, width, columns = 0, align, gap)

    private fun Placed.at(i: Int) = x[i] to y[i]

    @Test
    fun `names fill a line and then break`() {
        val placed = flowing(listOf(name(40), name(50), name(1)))
        assertEquals("exactly full", listOf(0 to 0, 50 to 0, 0 to 48), List(3) { placed.at(it) })
        assertEquals(96, placed.height)
    }

    @Test
    fun `a name as wide as the page has a line of its own`() {
        val placed = flowing(listOf(name(10), name(100), name(10)))
        assertEquals(listOf(0 to 0, 0 to 48, 0 to 96), List(3) { placed.at(it) })
    }

    @Test
    fun `lines are aligned one by one`() {
        val names = listOf(name(40), name(40), name(30))
        assertEquals(listOf(10, 60, 70), flowing(names, Align.END).x.toList())
        assertEquals(listOf(5, 55, 35), flowing(names, Align.CENTER).x.toList())
    }

    @Test
    fun `spread shares the spare room and leaves the last line alone`() {
        val names = listOf(name(20), name(20), name(30), name(60), name(20))
        val placed = flowing(names, Align.SPREAD)
        assertEquals(listOf(0, 35, 70, 0, 70), placed.x.toList())
        assertEquals("the last name ends at the edge, also when the room cannot be shared evenly", 100, flowing(listOf(name(20), name(20), name(29), name(99)), Align.SPREAD).x[2] + 29)
        assertEquals("a line of one name stays at the start", 0, flowing(listOf(name(95), name(20)), Align.SPREAD).x[0])
        assertEquals("only one line", listOf(0, 30), flowing(listOf(name(20), name(20)), Align.SPREAD).x.toList())
    }

    @Test
    fun `columns are equally wide and filled across`() {
        val placed = placeNames(listOf(name(20), name(45), name(10)), 100, columns = 2, Align.START, gap = 10)
        assertEquals(listOf(0 to 0, 55 to 0, 0 to 48), List(3) { placed.at(it) })
        assertEquals(45, columnWidth(100, 2, 10))
    }

    @Test
    fun `names are aligned within their column`() {
        val names = listOf(name(25), name(15))
        assertEquals(listOf(20, 85), placeNames(names, 100, 2, Align.END, 10).x.toList())
        assertEquals(listOf(10, 70), placeNames(names, 100, 2, Align.CENTER, 10).x.toList())
        assertEquals("spread is for flowing names", listOf(0, 55), placeNames(names, 100, 2, Align.SPREAD, 10).x.toList())
    }

    @Test
    fun `one column has one name per line`() {
        val placed = placeNames(listOf(name(20), name(30)), 100, columns = 1, Align.END, gap = 10)
        assertEquals(listOf(80 to 0, 70 to 48), List(2) { placed.at(it) })
        assertEquals(100, columnWidth(100, 1, 10))
    }

    @Test
    fun `names of different sizes stand on one line and make their row taller`() {
        val names = listOf(name(20, 48, 30), name(20, 60, 45), name(20, 80, 40), name(60, 48, 30))
        val placed = flowing(names)
        assertEquals(listOf(15, 0, 5, 85), placed.y.toList())
        assertEquals(85 + 48, placed.height)
        assertEquals("the same in columns", listOf(15, 0, 5, 85), placeNames(names, 100, 3, Align.START, 5).y.toList())
    }

    @Test
    fun `no names take no room`() {
        assertEquals(0, flowing(emptyList<NameBox>()).height)
        assertEquals(0, placeNames(emptyList<NameBox>(), 100, 3, Align.CENTER, 10).height)
    }

    @Test
    fun `gaps leave at least half of the page to the columns`() {
        assertEquals(16, columnWidth(100, 4, 64))
        assertEquals("the last column stays on the page", 84, placeNames(List(4) { name(16) }, 100, 4, Align.START, 64).x[3])
        assertTrue(columnWidth(1, 4, 64) >= 1)
    }

    @Test
    fun `the names after the pinned ones start a new row`() {
        val names = List(5) { name(20) }
        fun rows(columns: Int, pinned: Int) = placeNames(names, 100, columns, Align.START, 10, pinned).y.map { it / 48 }
        assertEquals(listOf(0, 0, 1, 1, 1), rows(columns = 0, pinned = 2))
        assertEquals(listOf(0, 1, 2, 3, 4), rows(columns = 1, pinned = 2))
        assertEquals(listOf(0, 0, 1, 2, 2), rows(columns = 2, pinned = 3))
        assertEquals(listOf(0, 0, 0, 1, 1), rows(columns = 3, pinned = 3))
        assertEquals(listOf(0, 1, 1, 1, 1), rows(columns = 4, pinned = 1))
        for (columns in 0..4) {
            assertEquals("none or all pinned", rows(columns, 0), rows(columns, 5))
            assertEquals(placeNames(names, 100, columns, Align.START, 10).y.toList(), placeNames(names, 100, columns, Align.START, 10, 0).y.toList())
        }
    }

    @Test
    fun `pinned rows are aligned like the others and their last line is not spread`() {
        val names = List(4) { name(20) }
        fun x(align: Align, columns: Int = 0) = placeNames(names, 100, columns, align, 10, pinned = 2).x.toList()
        assertEquals(listOf(50, 80, 50, 80), x(Align.END))
        assertEquals(listOf(25, 55, 25, 55), x(Align.CENTER))
        assertEquals(listOf(0, 30, 0, 30), x(Align.SPREAD))
        assertEquals(listOf(25, 80, 25, 80), x(Align.END, columns = 2))
    }
}
