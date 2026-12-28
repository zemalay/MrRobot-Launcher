package io.github.zemalay.mrrobot.ui.settings

import androidx.annotation.StringRes
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.TextPreset
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.builtInFonts
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.rules.Drawn
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.ui.Fonts
import io.github.zemalay.mrrobot.ui.LoadedFont

enum class Section(@StringRes val title: Int) {
    TEXT(R.string.section_text), COLORS(R.string.section_colors), BARS(R.string.section_bars)
}

/** One value inside a [Look]: how to read it and how to change it. */
class Prop<T>(val get: (Look) -> T, val set: (Look, T) -> Look) {
    fun changed(now: Situation) = get(now.look) != get(now.fresh)
    fun reset(look: Look, fresh: Look) = set(look, get(fresh))
}

/** What a setting may need to know to decide whether and how to show itself. */
class Situation(
    val look: Look, val applied: Look, val fresh: Look, // with the draft, without it, as on a new install
    val font: LoadedFont, val fonts: Fonts, val imported: List<ImportedFont>, val presets: List<TextPreset>,
    val density: Density, val samples: List<String>,
) {
    val drawn = look.base.drawn
}

/** Without a [label] the value itself is shown. */
class Option<T>(val value: T, @StringRes val label: Int?)

enum class Task { PICK_WALLPAPER }

sealed interface Control {
    class Toggle(val prop: Prop<Boolean>) : Control
    class Choice<T>(
        val prop: Prop<T>,
        val current: (Situation) -> T = { prop.get(it.look) }, // may differ when the font lacks the stored weight
        val options: (Situation) -> List<Option<T>>,
    ) : Control
    class Slider(
        val prop: Prop<Float>, val step: Float, @StringRes val unit: Int,
        val current: (Situation) -> Float = { prop.get(it.look) },
        val range: (Situation) -> ClosedFloatingPointRange<Float>,
    ) : Control
    class ColorValue(val prop: Prop<Int>) : Control
    class FontId(val prop: Prop<String>) : Control
    class Action(val task: Task) : Control
    data object Preset : Control
}

/** Null for what has no value of its own to reset. */
val Control.prop: Prop<*>?
    get() = when (this) {
        is Control.Toggle -> prop
        is Control.Choice<*> -> prop
        is Control.Slider -> prop
        is Control.ColorValue -> prop
        is Control.FontId -> prop
        is Control.Action, Control.Preset -> null
    }

class Setting(
    val section: Section,
    @StringRes val title: Int, // also identifies the setting
    val control: Control,
    @StringRes val about: Int? = null,
    val more: Boolean = false, // folded away until asked for
    val note: (Situation) -> Int? = { null }, // said only when it applies
    val shown: (Situation) -> Boolean = { true },
)

/** Every setting, once. The panel, search and reset all work from this list. */
val allSettings: List<Setting> = listOf(
    Setting(Section.TEXT, R.string.set_preset, Control.Preset, R.string.set_preset_about),
    Setting(
        Section.TEXT, R.string.set_font, Control.FontId(base({ font }) { copy(font = it) }),
        note = { it.font.problem },
    ),
    Setting(
        Section.TEXT, R.string.set_weight_auto,
        Control.Toggle(base({ weight == null }) { on -> copy(weight = if (on) null else usualWeight(font)) }),
        R.string.set_weight_auto_about,
    ),
    Setting(
        Section.TEXT, R.string.set_weight,
        Control.Slider(
            base({ (weight ?: 0).toFloat() }) { copy(weight = it.toInt()) }, 1f, R.string.unit_none,
            current = { it.font.weights.nearest(it.drawn.weight ?: 400).toFloat() },
        ) { now -> (now.font.weights as? Weights.Range)?.all?.let { it.first.toFloat()..it.last.toFloat() } ?: 100f..900f },
        shown = { it.drawn.weight != null && it.font.weights is Weights.Range },
    ),
    Setting(
        Section.TEXT, R.string.set_weight_steps,
        Control.Choice(
            base({ weight }) { copy(weight = it) },
            current = { now -> now.drawn.weight?.let(now.font.weights::nearest) },
        ) { now -> (now.font.weights as? Weights.Steps)?.all.orEmpty().map { Option(it, weightNames[it]) } },
        shown = { now -> now.drawn.weight != null && (now.font.weights as? Weights.Steps)?.all.orEmpty().size > 1 },
    ),
    Setting(
        Section.TEXT, R.string.set_size,
        Control.Slider(base({ sp }) { copy(size = Size.Fixed(it)) }, 1f, R.string.unit_sp) { 10f..72f },
    ),
    Setting(
        Section.TEXT, R.string.set_spacing,
        Control.Slider(base({ letterSpacing }) { copy(letterSpacing = it) }, 0.01f, R.string.unit_em) { Limits.letterSpacing },
    ),
    Setting(
        Section.TEXT, R.string.set_case,
        Control.Choice(base({ letterCase }) { copy(letterCase = it) }) {
            caseNames.map { (case, name) -> Option(case, name) }
        },
    ),
    Setting(
        Section.TEXT, R.string.set_line_auto,
        Control.Toggle(base({ lineHeight == 0f }) { on -> copy(lineHeight = if (on) 0f else 1.35f) }), more = true,
    ),
    Setting(
        Section.TEXT, R.string.set_line,
        Control.Slider(base({ lineHeight }) { copy(lineHeight = it) }, 0.05f, R.string.unit_times) { Limits.lineHeight },
        more = true,
        // Rows are at least this high so that they can be tapped
        note = { now -> R.string.set_line_note.takeIf { with(now.density) { (now.drawn.sp * now.drawn.lineHeight).sp.toDp() <= 48.dp } } },
        shown = { it.drawn.lineHeight != 0f },
    ),
    Setting(Section.TEXT, R.string.set_slanted, Control.Toggle(base({ slanted }) { copy(slanted = it) }), more = true),
    Setting(Section.TEXT, R.string.set_underline, Control.Toggle(base({ underline }) { copy(underline = it) }), more = true),
    Setting(Section.TEXT, R.string.set_strike, Control.Toggle(base({ strike }) { copy(strike = it) }), more = true),
    Setting(
        Section.TEXT, R.string.set_ligatures, Control.Toggle(base({ ligatures }) { copy(ligatures = it) }),
        R.string.set_ligatures_about, more = true, shown = { it.font.ligatures },
    ),
    Setting(Section.TEXT, R.string.set_shadow, Control.Toggle(shadow({ on }) { copy(on = it) }), more = true),
    Setting(
        Section.TEXT, R.string.set_shadow_color, Control.ColorValue(shadow({ color }) { copy(color = it) }),
        more = true, shown = ::shadowOn,
    ),
    Setting(
        Section.TEXT, R.string.set_shadow_blur,
        Control.Slider(shadow({ blur }) { copy(blur = it) }, 1f, R.string.unit_dp) { Limits.blur },
        more = true, shown = ::shadowOn,
    ),
    Setting(
        Section.TEXT, R.string.set_shadow_x,
        Control.Slider(shadow({ dx }) { copy(dx = it) }, 1f, R.string.unit_dp) { Limits.offset },
        more = true, shown = ::shadowOn,
    ),
    Setting(
        Section.TEXT, R.string.set_shadow_y,
        Control.Slider(shadow({ dy }) { copy(dy = it) }, 1f, R.string.unit_dp) { Limits.offset },
        more = true, shown = ::shadowOn,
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

private fun <T> base(get: Drawn.() -> T, set: Style.(T) -> Style) =
    Prop({ it.base.drawn.get() }, { look, value: T -> look.copy(base = look.base.set(value)) })

private fun <T> shadow(get: Shadow.() -> T, set: Shadow.(T) -> Shadow) =
    base({ shadow.get() }) { value: T -> copy(shadow = (shadow ?: Shadow()).set(value)) }

private fun shadowOn(now: Situation) = now.drawn.shadow.on

private fun usualWeight(font: String?) = builtInFonts.find { it.id == font }?.usual ?: 400

val caseNames = mapOf(
    LetterCase.ORIGINAL to R.string.case_original, LetterCase.LOWER to R.string.case_lower,
    LetterCase.UPPER to R.string.case_upper, LetterCase.TITLE to R.string.case_title,
    LetterCase.SENTENCE to R.string.case_sentence,
)

private val weightNames = mapOf(
    100 to R.string.weight_100, 200 to R.string.weight_200, 300 to R.string.weight_300,
    400 to R.string.weight_400, 500 to R.string.weight_500, 600 to R.string.weight_600,
    700 to R.string.weight_700, 800 to R.string.weight_800, 900 to R.string.weight_900,
)
