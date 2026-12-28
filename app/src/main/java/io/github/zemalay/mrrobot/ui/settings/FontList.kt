package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable
fun fontName(id: String, imported: List<ImportedFont>) = builtInFonts.find { it.id == id }?.name
    ?: imported.find { it.styleId == id }?.name
    ?: stringResource((SystemFont.entries.find { it.id == id } ?: SystemFont.DEFAULT).label)

/** Every font, drawn in itself. Only those in view are loaded. */
@Composable
fun FontList(
    now: Situation, reading: Boolean, filter: FontFilter, onFilter: (FontFilter) -> Unit, onChoose: (String) -> Unit,
    onDetails: (String) -> Unit, onLike: (String, Boolean) -> Unit, onImport: () -> Unit, modifier: Modifier = Modifier,
) {
    val system by produceState<List<SystemFont>?>(null) { value = withContext(Dispatchers.IO) { SystemFont.distinct } }
    val phone = system ?: return // or everything would move down when they arrive
    val all = phone.map { FontEntry(it.id, stringResource(it.label), Category.SYSTEM, mono = it == SystemFont.MONO, variable = false) } +
        builtInFonts.map(::FontEntry) + now.imported.map(::FontEntry)
    val fonts = filter.of(all, now.saved.favorites).groupBy { it.category }.toSortedMap()
    var open by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState(remember {
        // One line above the chosen font, unless it is in view from the top
        val chosen = fonts.values.flatMap { listOf(null) + it }.indexOfFirst { it?.id == now.drawn.font }
        if (chosen > 4) chosen else 0
    })
    CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
        LazyColumn(modifier, list, contentPadding = PaddingValues(bottom = 16.dp)) {
            item("filter") { Filter(filter, all.map { it.category }.toSortedSet(), open, { open = it }, onFilter) }
            if (fonts.isEmpty()) item("nothing") {
                val none = filter.favorites && now.saved.favorites.isEmpty()
                BasicText(stringResource(if (none) R.string.fonts_no_favorites else R.string.search_nothing), Modifier.padding(vertical = 12.dp), style = Ink.text)
            }
            fonts.forEach { (category, own) ->
                item(category.name) {
                    BasicText(stringResource(titles.getValue(category)), Modifier.padding(top = 12.dp).semantics { heading() }, style = Ink.small)
                }
                items(own, { it.id }, { "font" }) { FontItem(it, now, onChoose, onDetails, onLike) }
            }
            item("import") {
                ActionText(
                    stringResource(if (reading) R.string.font_reading else R.string.set_font_file), Modifier.fillMaxWidth(),
                    enabled = !reading, onClick = onImport,
                )
                BasicText(stringResource(R.string.set_font_file_about), style = Ink.small)
            }
        }
    }
}

@Composable
private fun Filter(
    filter: FontFilter, categories: Set<Category>, open: Boolean, onOpen: (Boolean) -> Unit, onFilter: (FontFilter) -> Unit,
) = Column {
    BasicText(stringResource(R.string.search), style = Ink.small)
    ValueField(stringResource(R.string.search_fonts), filter.search, KeyboardType.Text, { it == filter.search }, Modifier.fillMaxWidth()) {
        onFilter(filter.copy(search = it))
    }
    val gap = Arrangement.spacedBy(20.dp)
    FlowRow(Modifier.fillMaxWidth(), gap) {
        ChoiceItem(stringResource(R.string.fonts_all), !filter.favorites) { onFilter(filter.copy(favorites = false)) }
        ChoiceItem(stringResource(R.string.fonts_favorites), filter.favorites) { onFilter(filter.copy(favorites = true)) }
        val name = stringResource(R.string.filter)
        ActionText(if (open) "- $name" else "+ $name", Modifier.semantics { if (open) collapse { onOpen(false); true } else expand { onOpen(true); true } }, spoken = name) { onOpen(!open) }
    }
    val kinds = listOf(
        Triple(R.string.filter_mono, filter.mono == true, filter.copy(mono = if (filter.mono == true) null else true)),
        Triple(R.string.filter_proportional, filter.mono == false, filter.copy(mono = if (filter.mono == false) null else false)),
        Triple(R.string.filter_variable, filter.variable, filter.copy(variable = !filter.variable)),
    )
    if (open) {
        FlowRow(Modifier.fillMaxWidth(), gap) {
            categories.forEach {
                ToggleRow(stringResource(titles.getValue(it)), it in filter.categories) { on ->
                    onFilter(filter.copy(categories = if (on) filter.categories + it else filter.categories - it))
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth(), gap) { kinds.forEach { (name, on, next) -> ToggleRow(stringResource(name), on) { onFilter(next) } } }
    }
    if (filter.narrowed) Row(verticalAlignment = Alignment.CenterVertically) {
        val chosen = filter.categories.sorted().map { titles.getValue(it) } + kinds.filter { it.second }.map { it.first }
        BasicText(chosen.map { stringResource(it) }.joinToString(), Modifier.weight(1f), style = Ink.small)
        ActionText(stringResource(R.string.filter_clear), color = Ink.quiet) { onFilter(filter.widened()) }
    }
}

@Composable
private fun FontItem(
    item: FontEntry, now: Situation, onChoose: (String) -> Unit, onDetails: (String) -> Unit, onLike: (String, Boolean) -> Unit,
) {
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
    Row(verticalAlignment = Alignment.CenterVertically) {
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
                // The same height for every font, or the list would move while they load
                val own = Ink.text.copy(fontFamily = font?.family(usual) ?: Ink.font, fontWeight = FontWeight(usual), lineHeight = 24.sp)
                BasicText(item.name, style = own.copy(color = if (font == null) Color.Transparent else Ink.bright))
                BasicText(
                    now.samples.joinToString("  "), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = own.copy(color = if (font == null) Color.Transparent else Ink.quiet),
                )
                BasicText(details, style = Ink.small)
            }
        }
        val liked = item.id in now.saved.favorites
        val spoken = stringResource(R.string.font_favorite, item.name)
        Box(
            Modifier
                .toggleable(liked, role = Role.Checkbox) { onLike(item.id, it) }
                .semantics { contentDescription = spoken }
                .widthIn(min = 48.dp)
                .heightIn(min = 48.dp),
            Alignment.Center,
        ) { BasicText(if (liked) "[*]" else "[ ]", Modifier.clearAndSetSemantics {}, style = Ink.text.copy(color = if (liked) Ink.red else Ink.quiet)) }
        if (item.details != null) {
            ActionText("  >  ", Modifier.widthIn(min = 48.dp), spoken = stringResource(R.string.font_details, item.name), color = Ink.quiet) { onDetails(item.details) }
        }
    }
}

/** Null until it can be drawn. It stays loaded while this is shown. */
@Composable
fun loadedFont(id: String, now: Situation): LoadedFont? {
    DisposableEffect(id) {
        now.fonts.hold(id)
        onDispose { now.fonts.release(id) }
    }
    val font = now.fonts.ready[id] ?: now.fonts.listed[id]
    if (font == null) LaunchedEffect(id) { now.fonts.list(id, now.imported) }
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
    Category.CYBERPUNK to R.string.fonts_cyberpunk, Category.RETRO to R.string.fonts_retro,
    Category.CUSTOM to R.string.fonts_custom,
)
