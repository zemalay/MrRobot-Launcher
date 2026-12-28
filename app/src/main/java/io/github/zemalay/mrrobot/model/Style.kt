package io.github.zemalay.mrrobot.model

import java.util.Locale
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Transient
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** How a name looks. Null means "not set here": the next layer down decides. */
@Serializable
data class Style(
    val size: Size? = null,
    val color: Tint? = null,
    val weight: Int? = null,
    val shadow: Shadow? = null,
    val font: String? = null, // "system:default", "builtin:inter", "imported:" and its file
    val letterSpacing: Float? = null, // em
    val letterCase: LetterCase? = null,
    val lineHeight: Float? = null, // times the size; 0 leaves it to the font
    val slanted: Boolean? = null,
    val underline: Boolean? = null,
    val strike: Boolean? = null,
    val ligatures: Boolean? = null,
)

enum class LetterCase {
    ORIGINAL, LOWER, UPPER, TITLE, SENTENCE;

    fun apply(text: String, locale: Locale): String = when (this) {
        ORIGINAL -> text
        LOWER -> text.lowercase(locale)
        UPPER -> text.uppercase(locale)
        TITLE -> wordStart.replace(text) { it.value.uppercase(locale) } // the rest stays, so GitHub keeps its H
        SENTENCE -> text.lowercase(locale).let { low ->
            val first = low.indexOfFirst(Char::isLetterOrDigit)
            if (first < 0) low else low.replaceRange(first, first + 1, low[first].toString().uppercase(locale))
        }
    }

    private companion object {
        /** The first letter of a word, after signs such as a bracket but not after a digit. */
        val wordStart = Regex("(?<![\\p{L}\\p{N}\\p{M}'’])\\p{Ll}")
    }
}

// Sealed although small: colors that follow usage join later without changing the file's shape
@Serializable
sealed interface Size {
    @Serializable
    @SerialName("fixed")
    data class Fixed(val sp: Float) : Size

    /** The [percent] most used apps grow, up to [max]. All others have the size [min]. */
    @Serializable
    @SerialName("usage")
    data class ByUsage(
        val min: Float = 14f, val max: Float = 36f, val percent: Int = 30, val growth: Growth = Growth.NORMAL,
        val fixed: Float = 22f, // from before, to return to
        @Transient val counts: Boolean = true, // false for an app with [NoUsage]
    ) : Size {
        fun smallest(sp: Float) = copy(min = sp, max = maxOf(max, sp))
        fun largest(sp: Float) = copy(max = sp, min = minOf(min, sp))
    }

    /** Only for single apps: the page's size, as if the app were never opened. */
    @Serializable
    @SerialName("noUsage")
    data object NoUsage : Size
}

/** How sizes fall from the most used app to the last one that grows. */
enum class Growth { CALM, NORMAL, STRONG }

@Serializable
sealed interface Tint {
    @Serializable
    @SerialName("text")
    data object Text : Tint

    @Serializable
    @SerialName("accent")
    data object Accent : Tint

    @Serializable
    @SerialName("custom")
    data class Custom(@Serializable(HexColor::class) val argb: Int) : Tint
}

@Serializable
data class Shadow(
    val on: Boolean = false,
    @Serializable(HexColor::class) val color: Int = 0xFFFF0000.toInt(),
    val blur: Float = 8f,
    val dx: Float = 0f,
    val dy: Float = 0f,
)

/** Colors are stored as people write them: "#AARRGGBB". */
object HexColor : KSerializer<Int> {
    override val descriptor = PrimitiveSerialDescriptor("HexColor", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Int) = encoder.encodeString("#%08X".format(null, value))
    override fun deserialize(decoder: Decoder): Int {
        val text = decoder.decodeString()
        return parseHex(text) ?: throw SerializationException("Not a color: $text")
    }
}

/** Reads #RGB, #RRGGBB and #AARRGGBB; the # is optional. Null if it is none of these. */
fun parseHex(text: String): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) return null
    val full = when (digits.length) {
        3 -> "FF" + digits.map { "$it$it" }.joinToString("")
        6 -> "FF$digits"
        8 -> digits
        else -> return null
    }
    return full.toLong(16).toInt()
}
