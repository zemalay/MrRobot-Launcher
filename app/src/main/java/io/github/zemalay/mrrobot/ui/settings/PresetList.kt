package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.TextPreset
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.rules.Drawn
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.rules.asPreset
import io.github.zemalay.mrrobot.rules.builtInPresets
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.rules.freeName
import io.github.zemalay.mrrobot.rules.looksLike
import io.github.zemalay.mrrobot.rules.with
import io.github.zemalay.mrrobot.ui.exactWeights
import io.github.zemalay.mrrobot.ui.nameStyle
import java.util.Locale
import java.util.UUID

typealias EditPresets = ((List<TextPreset>) -> List<TextPreset>) -> Unit

/** The preset the page looks like, or that none does. */
@Composable
fun presetName(now: Situation) =
    (now.presets + builtInPresets).find(now.look.base::looksLike)?.name ?: stringResource(R.string.preset_none)

@Composable
fun PresetList(now: Situation, onChange: ((Look) -> Look) -> Unit, onDetails: (String) -> Unit, onEdit: EditPresets) {
    val name = stringResource(R.string.preset_new)
    ActionText(stringResource(R.string.preset_save), Modifier.fillMaxWidth()) {
        onDetails(onEdit.add(name, now.look.base.asPreset()))
    }
    BasicText(stringResource(R.string.preset_save_about), style = Ink.small)
    CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
        listOf(R.string.presets_own to now.presets, R.string.origin_built_in to builtInPresets).forEach { (title, presets) ->
            if (presets.isEmpty()) return@forEach
            BasicText(stringResource(title), Modifier.padding(top = 12.dp).semantics { heading() }, style = Ink.small)
            presets.forEach { key(it.id) { PresetItem(it, now, onChange, onDetails) } }
        }
    }
}

@Composable
private fun PresetItem(preset: TextPreset, now: Situation, onChange: ((Look) -> Look) -> Unit, onDetails: (String) -> Unit) {
    val chosen = now.look.base.looksLike(preset)
    val about = describe(preset, now)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .selectable(chosen, role = Role.RadioButton) { onChange { it.copy(base = it.base.with(preset)) } }
                .semantics { contentDescription = "${preset.name}, $about" }
                .heightIn(min = 56.dp)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Mark(if (chosen) "(x)" else "( )", chosen)
            Column(Modifier.clearAndSetSemantics {}) {
                BasicText(preset.name, style = Ink.text)
                Names(preset, now, now.samples.joinToString("  "), Ink.quiet, most = 1)
                BasicText(about, style = Ink.small)
            }
        }
        ActionText("  >  ", Modifier.widthIn(min = 48.dp), spoken = stringResource(R.string.font_details, preset.name), color = Ink.quiet) { onDetails(preset.id) }
    }
}

/** One preset: what it sets and what can be done with it. Built-in ones can only be used and copied. */
@Composable
fun PresetDetails(
    preset: TextPreset, now: Situation, onChange: ((Look) -> Look) -> Unit,
    onDetails: (String?) -> Unit, onEdit: EditPresets,
) {
    CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
        Names(preset, now, now.samples.joinToString("\n"), Ink.bright, most = 6)
    }
    BasicText(describe(preset, now), Modifier.padding(vertical = 8.dp), style = Ink.small)
    if (now.presets.any { it.id == preset.id }) {
        NameField(preset.name) { name ->
            onEdit { all ->
                val free = all.filter { it.id != preset.id }.freeName(name)
                all.map { if (it.id == preset.id) it.copy(name = free) else it }
            }
        }
    }
    if (now.look.base.looksLike(preset)) BasicText(stringResource(R.string.font_used), Modifier.padding(vertical = 8.dp), style = Ink.text)
    else ActionText(stringResource(R.string.font_use), Modifier.fillMaxWidth()) { onChange { it.copy(base = it.base.with(preset)) } }
    ActionText(stringResource(R.string.preset_copy), Modifier.fillMaxWidth()) { onDetails(onEdit.add(preset.name, preset.style)) }
    if (now.presets.none { it.id == preset.id }) return
    var asked by remember { mutableStateOf(false) }
    ActionText(
        stringResource(if (asked) R.string.preset_delete_sure else R.string.font_delete), Modifier.fillMaxWidth(),
        color = if (asked) Ink.red else Ink.bright,
    ) {
        if (asked) {
            onDetails(null)
            onEdit { all -> all.filter { it.id != preset.id } }
        } else asked = true
    }
}

/** Returns the id of the new preset. */
private fun EditPresets.add(name: String, style: Style): String {
    val id = UUID.randomUUID().toString()
    this { it + TextPreset(id, it.freeName(name), style) }
    return id
}

/** Drawn as on the page, apart from colors and very large text. Needs [exactWeights]. */
@Composable
private fun Names(preset: TextPreset, now: Situation, names: String, color: Color, most: Int) {
    val drawn = preset.style.drawn
    val font = loadedFont(drawn.font, now)
    val style = if (font == null) Ink.text else nameStyle(Look(base = preset.style), font)
        .copy(fontSize = drawn.sp.coerceAtMost(24f).sp, lineHeight = TextUnit.Unspecified)
    BasicText(
        drawn.letterCase.apply(names, LocalConfiguration.current.locales[0]), Modifier.clearAndSetSemantics {},
        maxLines = most, overflow = TextOverflow.Ellipsis, style = style.copy(color = color),
    )
}

@Composable
internal fun sizeText(drawn: Drawn): String {
    fun number(sp: Float) = "%.2f".format(Locale.ROOT, sp).trimEnd('0').trimEnd('.')
    val size = drawn.byUsage?.run { stringResource(R.string.size_range, number(min), number(max)) } ?: number(drawn.sp)
    return size + " " + stringResource(R.string.unit_sp)
}

@Composable
private fun describe(preset: TextPreset, now: Situation): String {
    val drawn = preset.style.drawn
    val font = loadedFont(drawn.font, now)
    return listOfNotNull(
        fontName(drawn.font, now.imported),
        drawn.weight?.toString() ?: stringResource(R.string.set_weight_auto),
        sizeText(drawn),
        if (drawn.letterSpacing == 0f) null else "%.2f ".format(Locale.ROOT, drawn.letterSpacing) + stringResource(R.string.unit_em),
        if (drawn.letterCase == LetterCase.ORIGINAL) null else stringResource(caseNames.getValue(drawn.letterCase)),
        when (drawn.lineHeight) {
            usualLineHeight -> null
            0f -> stringResource(R.string.set_line_auto)
            else -> stringResource(R.string.set_line) + " %.2f".format(Locale.ROOT, drawn.lineHeight) + stringResource(R.string.unit_times)
        },
        if (drawn.ligatures && font?.ligatures == true) stringResource(R.string.set_ligatures) else null,
        if (drawn.slanted) stringResource(R.string.set_slanted) else null,
        if (drawn.underline) stringResource(R.string.set_underline) else null,
        if (drawn.strike) stringResource(R.string.set_strike) else null,
        if (drawn.shadow.on) stringResource(R.string.set_shadow) else null,
        font?.problem?.let { stringResource(it) },
    ).joinToString()
}

private val usualLineHeight = Look().base.lineHeight
