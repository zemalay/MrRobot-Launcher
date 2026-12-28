package io.github.zemalay.mrrobot.model

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterCaseTest {
    private fun LetterCase.of(text: String, language: String = "en") = apply(text, Locale.forLanguageTag(language))

    @Test
    fun `title case raises the first letter of each word and leaves the rest`() {
        assertEquals("GitHub", LetterCase.TITLE.of("GitHub"))
        assertEquals("Água E Pão", LetterCase.TITLE.of("água e pão"))
        assertEquals("1password  X", LetterCase.TITLE.of("1password  x"))
        assertEquals("(Beta) App", LetterCase.TITLE.of("(beta) app"))
        assertEquals("", LetterCase.TITLE.of(""))
    }

    @Test
    fun `sentence case lowers everything but the first letter`() {
        assertEquals("Google maps", LetterCase.SENTENCE.of("google MAPS"))
        assertEquals("É tudo", LetterCase.SENTENCE.of("é TUDO"))
        assertEquals("1password", LetterCase.SENTENCE.of("1Password"))
    }

    @Test
    fun `the language decides`() {
        assertEquals("İSTANBUL", LetterCase.UPPER.of("istanbul", "tr"))
        assertEquals("istanbul", LetterCase.LOWER.of("İstanbul", "tr"))
        assertEquals("İş Bankası", LetterCase.TITLE.of("iş bankası", "tr"))
    }

    @Test
    fun `original is untouched`() = assertEquals("iOS eBay", LetterCase.ORIGINAL.of("iOS eBay"))
}
