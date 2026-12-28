package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.fonts.Category
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.builtInFonts
import io.github.zemalay.mrrobot.fonts.styleId
import io.github.zemalay.mrrobot.ui.LoadedFont
import io.github.zemalay.mrrobot.ui.SystemFont
import io.github.zemalay.mrrobot.ui.exactWeights
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [details] is the id of an imported font, which has some. */
private class Item(val id: String, val name: String, val category: Category, val details: String? = null)

@Composable
fun fontName(id: String, imported: List<ImportedFont>) = builtInFonts.find { it.id == id }?.name
    ?: imported.find { it.styleId == id }?.name
    ?: stringResource((SystemFont.entries.find { it.id == id } ?: SystemFont.DEFAULT).label)

/** Every font, drawn in itself. */
@Composable
fun FontList(
    now: Situation, reading: Boolean, onChoose: (String) -> Unit, onDetails: (String) -> Unit, onImport: () -> Unit,
) {
    val system by produceState<List<SystemFont>?>(null) { value = withContext(Dispatchers.IO) { SystemFont.distinct } }
    val all = system.orEmpty().map { Item(it.id, stringResource(it.label), Category.SYSTEM) } +
        builtInFonts.map { Item(it.id, it.name, it.category) } +
        now.imported.map { Item(it.styleId, it.name, Category.CUSTOM, it.id) }
    if (system == null) return // or everything would move down when they arrive
    var search by rememberSaveable { mutableStateOf("") }
    if (all.size >= 12) {
        BasicText(stringResource(R.string.search), style = Ink.small)
        ValueField(stringResource(R.string.search_fonts), search, KeyboardType.Text, { it == search }, Modifier.fillMaxWidth()) { search = it }
    }
    val wanted = plain(search)
    val items = all.filter { wanted in plain(it.name) }
    if (items.isEmpty()) BasicText(stringResource(R.string.search_nothing), Modifier.padding(vertical = 12.dp), style = Ink.text)
    CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
        Category.entries.forEach { category ->
            val own = items.filter { it.category == category }
            if (own.isNotEmpty()) {
                BasicText(stringResource(titles.getValue(category)), Modifier.padding(top = 12.dp).semantics { heading() }, style = Ink.small)
            }
            own.forEach { key(it.id) { FontItem(it, now, onChoose, onDetails) } }
        }
    }
    ActionText(
        stringResource(if (reading) R.string.font_reading else R.string.set_font_file), Modifier.fillMaxWidth(),
        enabled = !reading, onClick = onImport,
    )
    BasicText(stringResource(R.string.set_font_file_about), style = Ink.small)
}

@Composable
private fun FontItem(item: Item, now: Situation, onChoose: (String) -> Unit, onDetails: (String) -> Unit) {
    val chosen = now.drawn.font == item.id
    val font = loadedFont(item.id, now)
    val origin = stringResource(
        when (item.category) {
            Category.SYSTEM -> R.string.origin_phone
            Category.CUSTOM -> R.string.origin_imported
            else -> R.string.origin_built_in
        },
    )
    val details = font?.problem?.let { stringResource(it) } ?: listOf(origin, weightsOf(font?.weights)).filter { it.isNotEmpty() }.joinToString()
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { if (chosen) view.bringIntoView() }
    Row(Modifier.bringIntoViewRequester(view), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .selectable(chosen, role = Role.RadioButton) { onChoose(item.id) }
                .semantics { contentDescription = "${item.name}, $details" }
                .heightIn(min = 56.dp)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Mark(if (chosen) "(x)" else "( )", chosen)
            Column(Modifier.clearAndSetSemantics {}) {
                val usual = font?.usual ?: 400
                val own = Ink.text.copy(fontFamily = font?.family(usual) ?: Ink.font, fontWeight = FontWeight(usual))
                BasicText(item.name, style = own)
                BasicText(now.samples.joinToString("  "), maxLines = 1, overflow = TextOverflow.Ellipsis, style = own.copy(color = Ink.quiet))
                BasicText(details, style = Ink.small)
            }
        }
        if (item.details != null) {
            ActionText("  >  ", Modifier.widthIn(min = 48.dp), spoken = stringResource(R.string.font_details, item.name), color = Ink.quiet) { onDetails(item.details) }
        }
    }
}

/** Null until it can be drawn. */
@Composable
fun loadedFont(id: String, now: Situation): LoadedFont? {
    val font = now.fonts.ready[id]
    if (font == null) LaunchedEffect(id) { now.fonts.load(id, now.imported) }
    return font
}

@Composable
fun weightsOf(weights: Weights?) = when (weights) {
    is Weights.Range -> stringResource(R.string.weights_range, weights.all.first, weights.all.last)
    is Weights.Steps -> weights.all.joinToString(", ")
    null -> ""
}

private val titles = mapOf(
    Category.SYSTEM to R.string.fonts_system, Category.DEVELOPER to R.string.fonts_developer,
    Category.TERMINAL to R.string.fonts_terminal, Category.MODERN to R.string.fonts_modern,
    Category.CYBERPUNK to R.string.fonts_cyberpunk, Category.MINIMALIST to R.string.fonts_minimalist,
    Category.CUSTOM to R.string.fonts_custom,
)
