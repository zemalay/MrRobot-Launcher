package io.github.zemalay.mrrobot.ui.settings

import androidx.annotation.StringRes
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.anyOpened
import io.github.zemalay.mrrobot.data.opened
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.builtInFonts
import io.github.zemalay.mrrobot.model.Align
import io.github.zemalay.mrrobot.model.Growth
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.PageLayout
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.SortBy
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import io.github.zemalay.mrrobot.rules.Drawn
import io.github.zemalay.mrrobot.rules.byUsage
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.rules.sized
import io.github.zemalay.mrrobot.ui.Fonts
import io.github.zemalay.mrrobot.ui.LoadedFont
import io.github.zemalay.mrrobot.ui.argb
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

/** With [drafted], changes are tried out first and then applied. */
enum class Section(@StringRes val title: Int, val drafted: Boolean = false) {
    LOOKS(R.string.section_looks), TEXT(R.string.section_text, drafted = true), COLORS(R.string.section_colors),
    LAYOUT(R.string.section_layout, drafted = true), APPS(R.string.section_apps), BARS(R.string.section_bars)
}

/** A value of a [Style] that an app can have of its own. Several settings can belong to one part. */
class Part(val own: (Style) -> Any?, val clear: (Style) -> Style)

/** One value inside a [Look]: how to read it and how to change it. */
class Prop<T>(val part: Part? = null, val get: (Look) -> T, val set: (Look, T) -> Look) {
    /** For a single app: whether it has its own value. */
    fun changed(now: Situation) = if (now.app != null) part?.own(now.app.style) != null else get(now.look) != get(now.fresh)

    fun reset(look: Look, now: Situation) =
        if (now.app == null) set(look, get(now.fresh)) else look.copy(base = part?.clear(look.base) ?: look.base)
}

/** The app whose settings are open, with what it does not take from the page. */
class OwnStyle(val key: String, val name: String, val style: Style)

/** What a setting may need to know to decide whether and how to show itself. */
class Situation(
    val look: Look, val saved: Settings, val fresh: Look, // with the draft, without it, as on a new install
    val app: OwnStyle?, // then [look] is that of its name
    val automatic: Int, // the weight when none is set
    val font: LoadedFont, val fonts: Fonts, val density: Density, val samples: List<String>,
    val used: List<String>, // keys, most used first, without hidden ones
    val installed: List<Entry>, val use: UsageLog, // A to Z, hidden ones too
    val sp: Float, // the size of the app's name, or of the names that do not grow
    val twoLines: Int, // names on the page that need them
    val blur: Int?, // of the wallpaper, in percent; null if it is not a picture chosen here
    val undoTo: Long?, // the time from before the last restore
    val busy: Boolean, val opening: Boolean, // with a backup; [opening] only reads it
) {
    val imported get() = saved.fonts
    val presets get() = saved.textPresets
    val drawn = look.base.drawn
}

/** Without a [label] the value itself is shown. */
class Option<T>(val value: T, @StringRes val label: Int?)

enum class Task { PICK_PICTURE, FRAME_PICTURE, PICK_LIVE, FORGET_USE, ORIGINAL_NAMES, SAVE_BACKUP, OPEN_BACKUP, UNDO_RESTORE }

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
    /** Without [opacity], the color is always solid. */
    class ColorValue(val prop: Prop<Int>, val opacity: Boolean = true) : Control
    class FontId(val prop: Prop<String>) : Control
    /** With [sure], a second tap is needed. */
    class Action(val task: Task, @StringRes val sure: Int? = null, val enabled: (Situation) -> Boolean = { true }) : Control
    data object Preset : Control
    data object Pinned : Control
    data object Hidden : Control
    data object Blur : Control
}

/** Null for what has no value of its own to reset. */
val Control.prop: Prop<*>?
    get() = when (this) {
        is Control.Toggle -> prop
        is Control.Choice<*> -> prop
        is Control.Slider -> prop
        is Control.ColorValue -> prop
        is Control.FontId -> prop
        is Control.Action, Control.Preset, Control.Pinned, Control.Hidden, Control.Blur -> null
    }

class Setting(
    val section: Section,
    @StringRes val title: Int, // also identifies the setting
    val control: Control,
    @StringRes val about: Int? = null,
    val more: Boolean = false, // folded away until asked for
    val note: (Situation) -> Int? = { null }, // said only when it applies
    val count: Pair<Int, (Situation) -> Int>? = null, // a plural and its number, said when that is not 0
    val time: (Situation) -> Pair<Int, String>? = { null }, // a text with a gap, and the time for it
    private val forApp: Boolean? = null, // null: for the page and for single apps
    private val shown: (Situation) -> Boolean = { true },
) {
    fun isShown(now: Situation) = (forApp == null || forApp == (now.app != null)) && shown(now)
}

private val FONT = Part({ it.font }) { it.copy(font = null) }
private val WEIGHT = Part({ it.weight }) { it.copy(weight = null) }
private val SIZE = Part({ it.size }) { it.copy(size = null) }
private val COLOR = Part({ it.color }) { it.copy(color = null) }
private val SPACING = Part({ it.letterSpacing }) { it.copy(letterSpacing = null) }
private val CASE = Part({ it.letterCase }) { it.copy(letterCase = null) }
private val LINE = Part({ it.lineHeight }) { it.copy(lineHeight = null) }
private val SLANTED = Part({ it.slanted }) { it.copy(slanted = null) }
private val UNDERLINE = Part({ it.underline }) { it.copy(underline = null) }
private val STRIKE = Part({ it.strike }) { it.copy(strike = null) }
private val LIGATURES = Part({ it.ligatures }) { it.copy(ligatures = null) }
private val SHADOW = Part({ it.shadow }) { it.copy(shadow = null) }

private val textSizes = 10f..72f

private val Situation.idle get() = !busy && !opening

fun date(time: Long): String = DateFormat.getDateInstance().format(Date(time))

private fun dateAndTime(time: Long) = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(time))

const val DIM = 60 // percent, when the wallpaper is switched on

/** The background color covers the wallpaper; how solid it is decides whether and how much of it shows. */
val Look.showsWallpaper get() = colors.background ushr 24 < 255

fun Look.withWallpaper(on: Boolean) = if (on == showsWallpaper) this else covered(if (on) DIM else 100)

private fun Look.covered(percent: Int) =
    copy(colors = colors.run { copy(background = ((percent * 2.55f).roundToInt() shl 24) or (background and 0xFFFFFF)) })

/** While the wallpaper is off, nothing is to be dimmed: resetting all colors must not switch it on again. */
private val dim = Prop(
    null, { if (it.showsWallpaper) ((it.colors.background ushr 24) / 2.55f).roundToInt().coerceAtMost(99).toFloat() else DIM.toFloat() },
    { look, value -> if (look.showsWallpaper) look.covered(value.roundToInt()) else look },
)

private fun pictureShows(now: Situation) = now.look.showsWallpaper && now.blur != null

/** Every setting, once. The panel, search and reset all work from this list. */
val allSettings: List<Setting> = listOf(
    Setting(Section.LOOKS, R.string.set_preset, Control.Preset, R.string.set_preset_about, forApp = false),
    Setting(
        Section.LOOKS, R.string.backup_save, Control.Action(Task.SAVE_BACKUP) { it.idle }, R.string.backup_save_about, forApp = false,
        note = { R.string.backup_never.takeIf { _ -> it.saved.backedUp == 0L } },
        time = { now -> now.saved.backedUp.takeIf { it > 0 }?.let { R.string.backup_last to date(it) } },
    ),
    Setting(
        Section.LOOKS, R.string.backup_open, Control.Action(Task.OPEN_BACKUP) { it.idle }, R.string.backup_open_about, forApp = false,
        note = { R.string.backup_reading.takeIf { _ -> it.opening } },
    ),
    Setting(
        Section.LOOKS, R.string.restore_undo, Control.Action(Task.UNDO_RESTORE, R.string.restore_undo_sure) { it.idle }, forApp = false,
        time = { now -> now.undoTo?.let { R.string.restore_undo_to to dateAndTime(it) } },
        shown = { it.undoTo != null },
    ),
    Setting(
        Section.TEXT, R.string.set_font, Control.FontId(base(FONT, { font }) { copy(font = it) }),
        note = { it.font.problem },
    ),
    Setting(
        Section.TEXT, R.string.set_weight_auto,
        Control.Toggle(base(WEIGHT, { weight == null }) { on -> copy(weight = if (on) null else usualWeight(font)) }),
        R.string.set_weight_auto_about, forApp = false,
    ),
    Setting(
        Section.TEXT, R.string.set_weight,
        Control.Slider(
            // 0 is automatic: what reset returns to when the phone's text is bold
            base(WEIGHT, { (weight ?: 0).toFloat() }) { copy(weight = it.toInt().takeIf { it > 0 }) }, 1f, R.string.unit_none,
            current = { it.font.weights.nearest(it.drawn.weight ?: it.automatic).toFloat() },
        ) { now -> (now.font.weights as? Weights.Range)?.all?.let { it.first.toFloat()..it.last.toFloat() } ?: 100f..900f },
        shown = { (it.drawn.weight != null || it.app != null) && it.font.weights is Weights.Range },
    ),
    Setting(
        Section.TEXT, R.string.set_weight_steps,
        Control.Choice(
            base<Int?>(WEIGHT, { weight }) { copy(weight = it) },
            current = { now -> now.font.weights.nearest(now.drawn.weight ?: now.automatic) },
        ) { now -> (now.font.weights as? Weights.Steps)?.all.orEmpty().map { Option(it, weightNames[it]) } },
        shown = { now -> (now.drawn.weight != null || now.app != null) && (now.font.weights as? Weights.Steps)?.all.orEmpty().size > 1 },
    ),
    Setting(
        Section.TEXT, R.string.set_size,
        Control.Slider(
            base(SIZE, { byUsage?.fixed ?: sp }) { copy(size = Size.Fixed(it)) }, 1f, R.string.unit_sp, current = { it.sp },
        ) { textSizes },
        shown = { it.app != null || it.drawn.byUsage == null },
    ),
    Setting(
        Section.TEXT, R.string.set_dynamic, Control.Toggle(base(SIZE, { byUsage != null }) { byUsage(it) }),
        R.string.set_dynamic_about, forApp = false,
        note = { R.string.set_dynamic_empty.takeIf { _ -> it.drawn.byUsage != null && it.used.isEmpty() } },
    ),
    Setting(
        Section.TEXT, R.string.set_smallest, Control.Slider(usage({ min }) { smallest(it) }, 1f, R.string.unit_sp) { textSizes },
        forApp = false, shown = ::growing,
    ),
    Setting(
        Section.TEXT, R.string.set_largest, Control.Slider(usage({ max }) { largest(it) }, 1f, R.string.unit_sp) { textSizes },
        forApp = false, shown = ::growing,
    ),
    Setting(
        Section.TEXT, R.string.set_percent,
        Control.Slider(usage({ percent.toFloat() }) { copy(percent = it.roundToInt()) }, 5f, R.string.unit_percent) { 5f..100f },
        R.string.set_percent_about, forApp = false, shown = ::growing,
    ),
    Setting(
        Section.TEXT, R.string.set_growth,
        Control.Choice(usage({ growth }) { copy(growth = it) }) {
            listOf(Option(Growth.CALM, R.string.growth_calm), Option(Growth.NORMAL, R.string.growth_normal), Option(Growth.STRONG, R.string.growth_strong))
        },
        forApp = false, shown = ::growing,
    ),
    Setting(
        Section.TEXT, R.string.set_forget, Control.Action(Task.FORGET_USE, R.string.set_forget_sure),
        forApp = false, shown = { it.use.anyOpened() }, // counted also while sizes do not follow it
    ),
    Setting(
        Section.TEXT, R.string.set_no_usage,
        Control.Toggle(base(SIZE, { byUsage?.counts == false }) { copy(size = if (it) Size.NoUsage else null) }),
        R.string.set_no_usage_about, forApp = true, shown = ::growing,
    ),
    Setting(
        Section.TEXT, R.string.set_forget_app, Control.Action(Task.FORGET_USE, R.string.set_forget_app_sure),
        forApp = true, shown = { now -> now.app?.let { now.use.opened(it.key) } == true },
    ),
    Setting(
        Section.TEXT, R.string.set_own_color,
        Control.Choice(base(COLOR, { color }) { copy(color = it) }) { now ->
            val own = now.drawn.color as? Tint.Custom ?: Tint.Custom(now.drawn.color.argb(now.look.colors))
            listOf(Option(Tint.Text, R.string.set_text_color), Option(Tint.Accent, R.string.set_accent), Option(own, R.string.color_own))
        },
        forApp = true,
    ),
    Setting(
        Section.TEXT, R.string.set_own_color_value,
        Control.ColorValue(base(COLOR, { (color as? Tint.Custom)?.argb ?: 0 }) { copy(color = Tint.Custom(it)) }),
        forApp = true, shown = { it.drawn.color is Tint.Custom },
    ),
    Setting(
        Section.TEXT, R.string.set_spacing,
        Control.Slider(base(SPACING, { letterSpacing }) { copy(letterSpacing = it) }, 0.01f, R.string.unit_em) { Limits.letterSpacing },
    ),
    Setting(
        Section.TEXT, R.string.set_case,
        Control.Choice(base(CASE, { letterCase }) { copy(letterCase = it) }) {
            caseNames.map { (case, name) -> Option(case, name) }
        },
    ),
    Setting(
        Section.TEXT, R.string.set_line_auto,
        Control.Toggle(base(LINE, { lineHeight == 0f }) { on -> copy(lineHeight = if (on) 0f else 1.35f) }), more = true,
    ),
    Setting(
        Section.TEXT, R.string.set_line,
        Control.Slider(base(LINE, { lineHeight }) { copy(lineHeight = it) }, 0.05f, R.string.unit_times) { Limits.lineHeight },
        more = true,
        // Rows are at least this high so that they can be tapped
        note = { now -> R.string.set_line_note.takeIf { with(now.density) { ((if (now.app == null) now.drawn.byUsage?.max else null) ?: now.sp).times(now.drawn.lineHeight).sp.toDp() <= now.look.layout.rowHeight.dp } } },
        shown = { it.drawn.lineHeight != 0f },
    ),
    Setting(Section.TEXT, R.string.set_slanted, Control.Toggle(base(SLANTED, { slanted }) { copy(slanted = it) }), more = true),
    Setting(Section.TEXT, R.string.set_underline, Control.Toggle(base(UNDERLINE, { underline }) { copy(underline = it) }), more = true),
    Setting(Section.TEXT, R.string.set_strike, Control.Toggle(base(STRIKE, { strike }) { copy(strike = it) }), more = true),
    Setting(
        Section.TEXT, R.string.set_ligatures, Control.Toggle(base(LIGATURES, { ligatures }) { copy(ligatures = it) }),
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
        Control.ColorValue(Prop(null, { it.colors.text }, { look, value -> look.copy(colors = look.colors.copy(text = value)) })),
    ),
    Setting(
        Section.COLORS, R.string.set_accent,
        Control.ColorValue(Prop(null, { it.colors.accent }, { look, value -> look.copy(colors = look.colors.copy(accent = value)) })),
        R.string.set_accent_about,
    ),
    Setting(
        Section.COLORS, R.string.set_background,
        Control.ColorValue(
            Prop(
                null, { it.colors.background or (255 shl 24) },
                { look, value -> look.copy(colors = look.colors.run { copy(background = (background and (255 shl 24)) or (value and 0xFFFFFF)) }) },
            ),
            opacity = false, // that is what dims the wallpaper
        ),
    ),
    Setting(
        Section.COLORS, R.string.set_wallpaper, Control.Toggle(Prop(null, { it.showsWallpaper }, { look, on -> look.withWallpaper(on) })),
        R.string.set_wallpaper_about,
    ),
    Setting(
        Section.COLORS, R.string.set_dim, Control.Slider(dim, 1f, R.string.unit_percent) { 0f..99f }, R.string.set_dim_about,
        shown = { it.look.showsWallpaper },
    ),
    Setting(Section.COLORS, R.string.set_picture, Control.Action(Task.PICK_PICTURE), R.string.set_picture_about),
    Setting(Section.COLORS, R.string.set_framing, Control.Action(Task.FRAME_PICTURE), shown = ::pictureShows),
    Setting(Section.COLORS, R.string.set_blur, Control.Blur, shown = ::pictureShows),
    Setting(Section.COLORS, R.string.set_live_wallpaper, Control.Action(Task.PICK_LIVE)),
    Setting(
        Section.LAYOUT, R.string.set_columns,
        Control.Choice(place({ columns }) { copy(columns = it) }) { Limits.columns.map { Option(it, R.string.columns_flowing.takeIf { _ -> it == 0 }) } },
        note = { R.string.set_columns_dynamic.takeIf { _ -> it.look.layout.columns > 1 && it.drawn.byUsage != null } },
        count = R.plurals.names_on_two_lines to { it.twoLines },
    ),
    Setting(
        Section.LAYOUT, R.string.set_align,
        Control.Choice(
            place({ align }) { copy(align = it) },
            current = { now -> now.look.layout.run { if (columns > 0 && align == Align.SPREAD) Align.START else align } },
        ) { now -> alignNames.filterKeys { it != Align.SPREAD || now.look.layout.columns == 0 }.map { (align, name) -> Option(align, name) } },
    ),
    Setting(
        Section.LAYOUT, R.string.set_gap, Control.Slider(place({ gap }) { copy(gap = it) }, 1f, R.string.unit_dp) { 8f..64f },
        shown = { it.look.layout.columns != 1 },
    ),
    Setting(
        Section.LAYOUT, R.string.set_row_height,
        Control.Slider(place({ rowHeight }) { copy(rowHeight = it) }, 1f, R.string.unit_dp) { 32f..96f },
        R.string.set_row_height_about, note = { R.string.set_row_height_low.takeIf { _ -> it.look.layout.rowHeight < 48f } },
    ),
    Setting(
        Section.LAYOUT, R.string.set_sort,
        Control.Choice(place({ sort }) { copy(sort = it) }) { sortNames.map { (sort, name) -> Option(sort, name) } },
        note = {
            when {
                it.look.layout.sort != SortBy.USE && it.look.layout.sort != SortBy.LAST_OPENED -> null
                if (it.look.layout.sort == SortBy.USE) it.used.isEmpty() else !it.use.anyOpened() -> R.string.set_sort_empty
                else -> R.string.set_sort_moves
            }
        },
    ),
    Setting(
        Section.LAYOUT, R.string.set_reversed, Control.Toggle(place({ reversed }) { copy(reversed = it) }),
        note = { R.string.set_reversed_rest.takeIf { _ -> it.look.layout.run { reversed && (sort == SortBy.USE || sort == SortBy.LAST_OPENED) } } },
    ),
    Setting(Section.LAYOUT, R.string.set_left, Control.Slider(place({ left }) { copy(left = it) }, 1f, R.string.unit_dp) { 0f..120f }, more = true),
    Setting(Section.LAYOUT, R.string.set_right, Control.Slider(place({ right }) { copy(right = it) }, 1f, R.string.unit_dp) { 0f..120f }, more = true),
    Setting(
        Section.LAYOUT, R.string.set_top, Control.Slider(place({ top }) { copy(top = it) }, 4f, R.string.unit_dp) { 0f..400f },
        R.string.set_top_about, more = true,
    ),
    Setting(Section.LAYOUT, R.string.set_bottom, Control.Slider(place({ bottom }) { copy(bottom = it) }, 4f, R.string.unit_dp) { 0f..200f }, more = true),
    Setting(Section.APPS, R.string.set_pinned, Control.Pinned, forApp = false),
    Setting(Section.APPS, R.string.set_hidden, Control.Hidden, forApp = false),
    Setting(
        Section.APPS, R.string.set_names, Control.Action(Task.ORIGINAL_NAMES, R.string.set_names_sure) { it.saved.names.isNotEmpty() },
        R.string.set_names_about, count = R.plurals.names_own to { now -> now.installed.count { it.renamed } }, forApp = false,
    ),
    Setting(
        Section.BARS, R.string.set_hide_status,
        Control.Toggle(Prop(null, { it.bars.hideStatus }, { look, value -> look.copy(bars = look.bars.copy(hideStatus = value)) })),
    ),
    Setting(
        Section.BARS, R.string.set_hide_navigation,
        Control.Toggle(
            Prop(null, { it.bars.hideNavigation }, { look, value -> look.copy(bars = look.bars.copy(hideNavigation = value)) }),
        ),
        R.string.set_hide_navigation_about,
    ),
)

private fun <T> base(part: Part, get: Drawn.() -> T, set: Style.(T) -> Style) =
    Prop(part, { it.base.drawn.get() }, { look, value: T -> look.copy(base = look.base.set(value)) })

private fun <T> shadow(get: Shadow.() -> T, set: Shadow.(T) -> Shadow) =
    base(SHADOW, { shadow.get() }) { value: T -> copy(shadow = (shadow ?: Shadow()).set(value)) }

private fun <T> usage(get: Size.ByUsage.() -> T, set: Size.ByUsage.(T) -> Size) =
    base(SIZE, { (byUsage ?: Size.ByUsage()).get() }) { value: T -> sized { set(value) } }

private fun <T> place(get: PageLayout.() -> T, set: PageLayout.(T) -> PageLayout) =
    Prop(null, { it.layout.get() }, { look, value: T -> look.copy(layout = look.layout.set(value)) })

private fun growing(now: Situation) = now.drawn.byUsage != null

private fun shadowOn(now: Situation) = now.drawn.shadow.on

private fun usualWeight(font: String?) = builtInFonts.find { it.id == font }?.usual ?: 400

val caseNames = mapOf(
    LetterCase.ORIGINAL to R.string.case_original, LetterCase.LOWER to R.string.case_lower,
    LetterCase.UPPER to R.string.case_upper, LetterCase.TITLE to R.string.case_title,
    LetterCase.SENTENCE to R.string.case_sentence,
)

val alignNames = mapOf(
    Align.START to R.string.align_left, Align.CENTER to R.string.align_center,
    Align.END to R.string.align_right, Align.SPREAD to R.string.align_spread,
)

val sortNames = mapOf(
    SortBy.NAME to R.string.sort_name, SortBy.USE to R.string.sort_use,
    SortBy.LAST_OPENED to R.string.sort_opened, SortBy.INSTALLED to R.string.sort_installed,
)

private val weightNames = mapOf(
    100 to R.string.weight_100, 200 to R.string.weight_200, 300 to R.string.weight_300,
    400 to R.string.weight_400, 500 to R.string.weight_500, 600 to R.string.weight_600,
    700 to R.string.weight_700, 800 to R.string.weight_800, 900 to R.string.weight_900,
)
