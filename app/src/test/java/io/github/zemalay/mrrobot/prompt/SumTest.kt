package io.github.zemalay.mrrobot.prompt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SumTest {
    private fun check(vararg sums: Pair<String, String>) = sums.forEach { (typed, value) -> assertEquals(typed, value, sum(typed)) }

    @Test
    fun `order, brackets and signs`() = check(
        "1+2*3" to "7", "(1+2)*3" to "9", "10-4-3" to "3", "12/4/3" to "1", "2*-3" to "-6", "-(2+3)*2" to "-10", " 1 + 1 = " to "2", "6÷2×5" to "15",
    )

    @Test
    fun `decimals without rounding errors`() = check(
        "0.1+0.2" to "0.3", "12*4.5" to "54", "1,5+1" to "2.5", ".5+5." to "5.5", "1/3*3" to "1", "10/3" to "3.33333333333333", "100*100" to "10000",
    )

    @Test
    fun `whole digits are never rounded away`() = check(
        "123456789*987654321" to "121932631112635269", "9999999999999999+1" to "10000000000000000", "1234567890123456+0.5" to "1234567890123457",
    )

    @Test
    fun `what is not a sum`() {
        listOf("", "7", "7-", "-7", "(7)", "+", "1/0", "1/(2-2)", "(1+2", "1+2)", "1.2.3+1", "2(3)", "1+a", "1 2+3", "=", "(".repeat(5000) + "1+1")
            .forEach { assertNull(it.take(20), sum(it)) }
    }
}
