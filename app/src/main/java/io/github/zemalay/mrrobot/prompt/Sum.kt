package io.github.zemalay.mrrobot.prompt

import java.math.BigDecimal
import java.math.MathContext

/** The value of something like `2*(1.5+3)`. Null when it is not a sum, or not a complete one. */
fun sum(typed: String): String? {
    val text = typed.trim().removeSuffix("=")
    if (text.length > 100) return null // brackets go as deep as the text is long
    return try {
        val reader = SumReader(text)
        reader.read()?.let {
            // Fewer digits than were counted with, so that 1/3*3 is 1, but all those before the point
            val shown = it.round(MathContext(maxOf(15, it.precision() - it.scale())))
            if (shown.signum() == 0) "0" else shown.stripTrailingZeros().toPlainString()
        }
    } catch (_: ArithmeticException) {
        null // divided by zero
    }
}

private class SumReader(private val text: String) {
    private var at = 0
    private var counted = false // a number alone is not a sum

    fun read() = terms()?.takeIf { counted && next() == null }

    private fun next(): Char? {
        while (at < text.length && text[at].isWhitespace()) at++
        return text.getOrNull(at)
    }

    private fun take(signs: String) = next()?.takeIf { it in signs }?.also { at++ }

    private fun terms() = chain("+-−", ::factors) { sign, a, b -> if (sign == '+') a.add(b, DIGITS) else a.subtract(b, DIGITS) }

    private fun factors() = chain("*/×÷", ::value) { sign, a, b -> if (sign in "*×") a.multiply(b, DIGITS) else a.divide(b, DIGITS) }

    private fun chain(signs: String, part: () -> BigDecimal?, count: (Char, BigDecimal, BigDecimal) -> BigDecimal): BigDecimal? {
        var value = part() ?: return null
        while (true) {
            val sign = take(signs) ?: return value
            value = count(sign, value, part() ?: return null)
            counted = true
        }
    }

    private fun value(): BigDecimal? = when {
        take("-−") != null -> value()?.negate()
        take("(") != null -> terms()?.takeIf { take(")") != null }
        else -> {
            next()
            val start = at
            while (at < text.length && (text[at] in '0'..'9' || text[at] in ".,")) at++
            text.substring(start, at).replace(',', '.').toBigDecimalOrNull()
        }
    }

    private companion object {
        val DIGITS: MathContext = MathContext.DECIMAL128
    }
}
