package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.model.HexColor
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

@Serializable
data class Settings(val look: Look = Look())

/** Everything that decides how the page looks, apart from changes to single apps. */
@Serializable
data class Look(
    val text: TextLook = TextLook(),
    val colors: Colors = Colors(),
    val bars: Bars = Bars(),
    val base: Style = Style(Size.Fixed(22f), Tint.Text, weight = null, Shadow()),
)

@Serializable
data class TextLook(
    val font: FontChoice = FontChoice.PHONE,
    val fontFile: FontFile? = null,
    val letterSpacing: Float = 0f, // em
    val letterCase: LetterCase = LetterCase.ORIGINAL,
)

enum class FontChoice { PHONE, JETBRAINS_MONO, VT323, FILE }

/** An imported font: [id] is its file name in our storage, [name] what the user picked. */
@Serializable
data class FontFile(val id: String, val name: String)

enum class LetterCase { ORIGINAL, LOWER, UPPER }

@Serializable
data class Colors(
    @Serializable(HexColor::class) val text: Int = 0xFF8F8C8C.toInt(),
    @Serializable(HexColor::class) val accent: Int = 0xFFFF0000.toInt(),
    // Its opacity decides how much of the wallpaper shows through
    @Serializable(HexColor::class) val background: Int = 0xFF000000.toInt(),
)

@Serializable
data class Bars(val hideStatus: Boolean = false, val hideNavigation: Boolean = false)

object Limits {
    val sp = 8f..96f
    val letterSpacing = -0.05f..0.3f
    val blur = 0f..24f
    val offset = -12f..12f
}

fun Settings.valid() = copy(
    look = look.copy(
        text = look.text.run {
            copy(
                font = if (font == FontChoice.FILE && fontFile == null) FontChoice.PHONE else font,
                letterSpacing = letterSpacing.coerceIn(Limits.letterSpacing),
            )
        },
        base = look.base.valid(),
    ),
)

private fun Style.valid() = copy(
    size = when (size) {
        is Size.Fixed -> Size.Fixed(size.sp.coerceIn(Limits.sp))
        null -> null
    },
    weight = weight?.let { (it.coerceIn(100, 900) / 100f).roundToInt() * 100 },
    shadow = shadow?.run {
        copy(blur = blur.coerceIn(Limits.blur), dx = dx.coerceIn(Limits.offset), dy = dy.coerceIn(Limits.offset))
    },
)
