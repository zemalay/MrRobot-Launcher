package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.fonts.Category
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.builtInFonts
import io.github.zemalay.mrrobot.ui.SystemFont
import io.github.zemalay.mrrobot.ui.exactWeights
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Item(val id: String, val name: String, val category: Category)

@Composable
fun fontName(now: Situation): String {
    val id = now.drawn.font
    return builtInFonts.find { it.id == id }?.name
        ?: now.imported.find { "imported:${it.id}" == id }?.name
        ?: stringResource((SystemFont.entries.find { it.id == id } ?: SystemFont.DEFAULT).label)
}

/** Every font, drawn in itself. */
@Composable
fun FontList(now: Situation, onChoose: (String) -> Unit, onImport: () -> Unit) {
    val system by produceState<List<SystemFont>?>(null) { value = withContext(Dispatchers.IO) { SystemFont.distinct } }
    val items = system.orEmpty().map { Item(it.id, stringResource(it.label), Category.SYSTEM) } +
        builtInFonts.map { Item(it.id, it.name, it.category) } +
        now.imported.map { Item("imported:${it.id}", it.name, Category.CUSTOM) }
    LaunchedEffect(items.size) { items.forEach { now.fonts.load(it.id, now.imported) } }
    if (system == null) return // or everything would move down when they arrive
    CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
        Category.entries.forEach { category ->
            val own = items.filter { it.category == category }
            if (own.isNotEmpty()) {
                BasicText(stringResource(titles.getValue(category)), Modifier.padding(top = 12.dp).semantics { heading() }, style = Ink.small)
            }
            own.forEach { key(it.id) { FontItem(it, now, onChoose) } }
        }
    }
    ActionText(stringResource(R.string.set_font_file), Modifier.fillMaxWidth(), onClick = onImport)
    BasicText(stringResource(R.string.set_font_file_about), style = Ink.small)
}

@Composable
private fun FontItem(item: Item, now: Situation, onChoose: (String) -> Unit) {
    val chosen = now.drawn.font == item.id
    val font = now.fonts.ready[item.id]
    val weights = when (val all = font?.weights) {
        is Weights.Range -> stringResource(R.string.weights_range, all.all.first, all.all.last)
        is Weights.Steps -> all.all.joinToString(", ")
        null -> ""
    }
    val origin = stringResource(
        when (item.category) {
            Category.SYSTEM -> R.string.origin_phone
            Category.CUSTOM -> R.string.origin_imported
            else -> R.string.origin_built_in
        },
    )
    val details = if (font?.missing == true) stringResource(R.string.font_missing) else "$origin, $weights"
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { if (chosen) view.bringIntoView() }
    Row(
        Modifier
            .bringIntoViewRequester(view)
            .fillMaxWidth()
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
}

private val titles = mapOf(
    Category.SYSTEM to R.string.fonts_system, Category.DEVELOPER to R.string.fonts_developer,
    Category.TERMINAL to R.string.fonts_terminal, Category.MODERN to R.string.fonts_modern,
    Category.CYBERPUNK to R.string.fonts_cyberpunk, Category.MINIMALIST to R.string.fonts_minimalist,
    Category.CUSTOM to R.string.fonts_custom,
)
