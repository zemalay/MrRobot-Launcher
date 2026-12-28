package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.ImportedFile
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.sameCut
import io.github.zemalay.mrrobot.fonts.sameFamily
import io.github.zemalay.mrrobot.fonts.styleId
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.ui.Candidate
import io.github.zemalay.mrrobot.ui.LoadedFont
import io.github.zemalay.mrrobot.ui.exactWeights
import java.text.DateFormat
import java.util.Date

interface FontActions {
    /** Asks for a file, for a new font or to take the place of [replaces]. */
    fun pick(replaces: String?)
    fun add(font: Candidate)
    fun rename(id: String, name: String)
    fun delete(id: String)
    fun tryAgain(id: String)

    /** Any font, by the id a style uses. */
    fun like(styleId: String, on: Boolean)
}

/** A font file that was read, before it is added. */
@Composable
fun NewFont(font: Candidate, now: Situation, onAdd: () -> Unit, onCancel: () -> Unit) {
    BasicText(font.name, style = Ink.text)
    Sample(font.font, now)
    BasicText(describe(font.file), style = Ink.small)
    font.file.license?.let { BasicText(it, Modifier.padding(top = 8.dp), style = Ink.small) }
    val replaced = now.imported.find { it.id == font.replaces }
    val joined = now.imported.sameFamily(font.facts.family)
    val what = when {
        replaced != null -> stringResource(R.string.font_replaces, replaced.name)
        joined == null -> null
        joined.files.any { it.sameCut(font.file) } -> stringResource(R.string.font_replaces_weight, joined.name)
        else -> stringResource(R.string.font_joins, joined.name)
    }
    what?.let { BasicText(it, Modifier.padding(top = 8.dp), style = Ink.text) }
    BasicText(stringResource(R.string.font_rights), Modifier.padding(top = 8.dp), style = Ink.small)
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        ActionText(stringResource(if (replaced != null) R.string.font_replace_now else R.string.font_add), color = Ink.red, onClick = onAdd)
        ActionText(stringResource(R.string.cancel), onClick = onCancel)
    }
}

/** An imported font: what it is and what can be done with it. */
@Composable
fun FontDetails(font: ImportedFont, now: Situation, reading: Boolean, onChange: ((Look) -> Look) -> Unit, onFont: FontActions) {
    val loaded = loadedFont(font.styleId, now)
    val problem = loaded?.problem
    if (problem == null) {
        loaded?.let { Sample(it, now) }
    } else {
        BasicText(stringResource(problem), style = Ink.small.copy(color = Ink.red))
        if (problem == R.string.font_skipped) {
            ActionText(stringResource(R.string.font_try_again), Modifier.fillMaxWidth()) { onFont.tryAgain(font.id) }
        }
    }
    val used = (if (now.app != null) now.app.style.font else now.drawn.font) == font.styleId
    val app = now.app?.name
    if (used) BasicText(if (app == null) stringResource(R.string.font_used) else stringResource(R.string.font_used_app, app), Modifier.padding(vertical = 8.dp), style = Ink.text)
    else ActionText(if (app == null) stringResource(R.string.font_use) else stringResource(R.string.font_use_app, app), Modifier.fillMaxWidth()) {
        onChange { it.copy(base = it.base.copy(font = font.styleId)) }
    }
    val apps = now.saved.apps.values.count { it.style.font == font.styleId }
    if (apps > 0) BasicText(pluralStringResource(R.plurals.font_used_apps, apps, apps), Modifier.padding(vertical = 8.dp), style = Ink.small)
    NameField(font.name) { onFont.rename(font.id, it) }
    if (font.files.isEmpty()) BasicText(stringResource(R.string.font_unknown), style = Ink.small)
    if (font.family.isNotEmpty() && font.family != font.name) BasicText(stringResource(R.string.font_family, font.family), style = Ink.small)
    font.files.sortedWith(compareBy({ it.italic }, { it.lightest })).forEach {
        val date = DateFormat.getDateInstance().format(Date(it.added))
        BasicText(stringResource(R.string.font_file, describe(it), date), style = Ink.small)
    }
    font.files.mapNotNull { it.license }.distinct().forEach { BasicText(it, Modifier.padding(top = 8.dp), style = Ink.small) }
    ActionText(stringResource(if (reading) R.string.font_reading else R.string.font_replace), Modifier.fillMaxWidth(), enabled = !reading) { onFont.pick(font.id) }
    var asked by remember { mutableStateOf(false) }
    val question = when {
        (used && app == null) || now.saved.look.base.font == font.styleId -> R.string.font_delete_used
        used || apps > 0 -> R.string.font_delete_apps
        now.presets.any { it.style.font == font.styleId } -> R.string.font_delete_preset
        else -> R.string.font_delete_sure
    }
    ActionText(
        stringResource(if (asked) question else R.string.font_delete), Modifier.fillMaxWidth(), color = if (asked) Ink.red else Ink.bright,
    ) { if (asked) onFont.delete(font.id) else asked = true }
}

/** Names a font or preset. An empty name changes nothing. */
@Composable
fun NameField(name: String, onRename: (String) -> Unit) {
    BasicText(stringResource(R.string.font_name), style = Ink.small)
    var typed by remember { mutableStateOf(name) }
    fun store() = typed.trim().take(Limits.NAME).ifEmpty { null }?.let(onRename)
    DisposableEffect(Unit) { onDispose { store() } } // left with the cursor still in the field
    ValueField(
        stringResource(R.string.font_name), name, KeyboardType.Text, { it.trim() == name }, Modifier.fillMaxWidth(),
        onDone = { store() },
    ) { typed = it }
}

@Composable
private fun describe(file: ImportedFile): String {
    val weights = if (file.lightest == file.boldest) "${file.lightest}" else weightsOf(Weights.Range(file.lightest..file.boldest))
    return if (file.italic) stringResource(R.string.font_italic, weights) else weights
}

/** Your names, and the signs that tell fonts apart. */
@Composable
private fun Sample(font: LoadedFont, now: Situation) = CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
    val style = Ink.text.copy(fontFamily = font.family(font.usual), fontWeight = FontWeight(font.usual), fontSize = 20.sp)
    BasicText(
        (now.samples + listOf("ABCDEFGHIJKLMNOPQRSTUVWXYZ", "abcdefghijklmnopqrstuvwxyz", "0123456789 0O 1lI >_ ~/")).joinToString("\n"),
        Modifier.padding(vertical = 8.dp).clearAndSetSemantics {}, style = style,
    )
}
