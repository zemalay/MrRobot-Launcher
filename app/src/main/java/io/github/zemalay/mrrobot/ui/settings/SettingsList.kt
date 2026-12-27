package io.github.zemalay.mrrobot.ui.settings

import androidx.annotation.StringRes
import androidx.compose.ui.text.font.FontFamily
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.FontChoice
import io.github.zemalay.mrrobot.data.LetterCase
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.ui.Fonts
import io.github.zemalay.mrrobot.ui.LoadedFont

enum class Section(@StringRes val title: Int) {
    TEXT(R.string.section_text), COLORS(R.string.section_colors), BARS(R.string.section_bars)
}

/** One value inside a [Look]: how to read it and how to change it. */
class Prop<T>(val get: (Look) -> T, val set: (Look, T) -> Look) {
    fun changed(look: Look) = get(look) != get(untouched)
    fun reset(look: Look) = set(look, get(untouched))

    private companion object {
        val untouched = Look()
    }
}

/** What a setting may need to know to decide whether and how to show itself. */
class Situation(val look: Look, val font: LoadedFont, val fonts: Fonts)

class Option<T>(val value: T, @StringRes val label: Int = 0, val text: String? = null, val family: FontFamily? = null)

enum class Task { PICK_FONT, PICK_WALLPAPER }

sealed interface Control {
    class Toggle(val prop: Prop<Boolean>) : Control
    class Choice<T>(
        val prop: Prop<T>,
        val current: (Situation) -> T = { prop.get(it.look) }, // may differ when the font lacks the stored weight
        val options: (Situation) -> List<Option<T>>,
    ) : Control
    class Slider(
        val prop: Prop<Float>, val range: ClosedFloatingPointRange<Float>, val step: Float, @StringRes val unit: Int,
    ) : Control
    class ColorValue(val prop: Prop<Int>) : Control
    class Action(val task: Task) : Control
}

/** Null for actions, which have nothing to reset. */
val Control.prop: Prop<*>?
    get() = when (this) {
        is Control.Toggle -> prop
        is Control.Choice<*> -> prop
        is Control.Slider -> prop
        is Control.ColorValue -> prop
        is Control.Action -> null
    }

class Setting(
    val section: Section,
    @StringRes val title: Int, // also identifies the setting
    val control: Control,
    @StringRes val about: Int? = null,
    val shown: (Situation) -> Boolean = { true },
)

/** Every setting, once. The panel, search and reset all work from this list. */
val allSettings: List<Setting> = listOf(
    Setting(
        Section.TEXT, R.string.set_font,
        Control.Choice(Prop({ it.text.font }, { look, value -> look.copy(text = look.text.copy(font = value)) })) {
            listOfNotNull(
                Option(FontChoice.PHONE, R.string.font_phone),
                Option(FontChoice.JETBRAINS_MONO, text = "JetBrains Mono", family = it.fonts.jetBrainsMono.family),
                Option(FontChoice.VT323, text = "VT323", family = it.fonts.vt323.family),
                it.look.text.fontFile?.let { file -> Option(FontChoice.FILE, text = file.name) },
            )
        },
    ),
    Setting(Section.TEXT, R.string.set_font_file, Control.Action(Task.PICK_FONT), R.string.set_font_file_about),
    Setting(
        Section.TEXT, R.string.set_size,
        Control.Slider(
            Prop({ (it.base.size as? Size.Fixed)?.sp ?: 22f }, { look, value -> look.base { copy(size = Size.Fixed(value)) } }),
            Limits.sp, 1f, R.string.unit_sp,
        ),
    ),
    Setting(
        Section.TEXT, R.string.set_weight,
        Control.Choice(
            Prop({ it.base.weight }, { look, value -> look.base { copy(weight = value) } }),
            current = { now -> now.look.base.weight?.let(now.font::nearest) },
        ) { now ->
            listOf(Option<Int?>(null, R.string.weight_auto)) + now.font.weights.map { Option(it, weightNames.getValue(it)) }
        },
        R.string.set_weight_about,
        shown = { it.font.weights.size > 1 },
    ),
    Setting(
        Section.TEXT, R.string.set_spacing,
        Control.Slider(
            Prop({ it.text.letterSpacing }, { look, value -> look.copy(text = look.text.copy(letterSpacing = value)) }),
            Limits.letterSpacing, 0.01f, R.string.unit_em,
        ),
    ),
    Setting(
        Section.TEXT, R.string.set_case,
        Control.Choice(
            Prop({ it.text.letterCase }, { look, value -> look.copy(text = look.text.copy(letterCase = value)) }),
        ) {
            listOf(
                Option(LetterCase.ORIGINAL, R.string.case_original),
                Option(LetterCase.LOWER, R.string.case_lower),
                Option(LetterCase.UPPER, R.string.case_upper),
            )
        },
    ),
    Setting(Section.TEXT, R.string.set_shadow, Control.Toggle(shadow({ on }) { copy(on = it) })),
    Setting(
        Section.TEXT, R.string.set_shadow_color, Control.ColorValue(shadow({ color }) { copy(color = it) }),
        shown = ::shadowOn,
    ),
    Setting(
        Section.TEXT, R.string.set_shadow_blur,
        Control.Slider(shadow({ blur }) { copy(blur = it) }, Limits.blur, 1f, R.string.unit_dp), shown = ::shadowOn,
    ),
    Setting(
        Section.TEXT, R.string.set_shadow_x,
        Control.Slider(shadow({ dx }) { copy(dx = it) }, Limits.offset, 1f, R.string.unit_dp), shown = ::shadowOn,
    ),
    Setting(
        Section.TEXT, R.string.set_shadow_y,
        Control.Slider(shadow({ dy }) { copy(dy = it) }, Limits.offset, 1f, R.string.unit_dp), shown = ::shadowOn,
    ),
    Setting(
        Section.COLORS, R.string.set_text_color,
        Control.ColorValue(Prop({ it.colors.text }, { look, value -> look.copy(colors = look.colors.copy(text = value)) })),
    ),
    Setting(
        Section.COLORS, R.string.set_accent,
        Control.ColorValue(Prop({ it.colors.accent }, { look, value -> look.copy(colors = look.colors.copy(accent = value)) })),
        R.string.set_accent_about,
    ),
    Setting(
        Section.COLORS, R.string.set_background,
        Control.ColorValue(
            Prop({ it.colors.background }, { look, value -> look.copy(colors = look.colors.copy(background = value)) }),
        ),
        R.string.set_background_about,
    ),
    Setting(
        Section.COLORS, R.string.set_wallpaper, Control.Action(Task.PICK_WALLPAPER),
        shown = { it.look.colors.background ushr 24 < 255 },
    ),
    Setting(
        Section.BARS, R.string.set_hide_status,
        Control.Toggle(Prop({ it.bars.hideStatus }, { look, value -> look.copy(bars = look.bars.copy(hideStatus = value)) })),
    ),
    Setting(
        Section.BARS, R.string.set_hide_navigation,
        Control.Toggle(
            Prop({ it.bars.hideNavigation }, { look, value -> look.copy(bars = look.bars.copy(hideNavigation = value)) }),
        ),
        R.string.set_hide_navigation_about,
    ),
)

private fun Look.base(change: Style.() -> Style) =
    copy(base = base.change())

private fun <T> shadow(get: Shadow.() -> T, set: Shadow.(T) -> Shadow) = Prop(
    { (it.base.shadow ?: Shadow()).get() },
    { look, value -> look.base { copy(shadow = (shadow ?: Shadow()).set(value)) } },
)

private fun shadowOn(now: Situation) = now.look.base.shadow?.on == true

private val weightNames = mapOf(
    100 to R.string.weight_100, 200 to R.string.weight_200, 300 to R.string.weight_300, 400 to R.string.weight_400,
    500 to R.string.weight_500, 600 to R.string.weight_600, 700 to R.string.weight_700, 800 to R.string.weight_800,
)
