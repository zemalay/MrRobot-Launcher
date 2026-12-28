package io.github.zemalay.mrrobot.ui

import android.graphics.Rect
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.prompt.Result
import io.github.zemalay.mrrobot.prompt.onEnter
import io.github.zemalay.mrrobot.ui.settings.Ink
import io.github.zemalay.mrrobot.ui.settings.Mark
import io.github.zemalay.mrrobot.ui.settings.Panel
import io.github.zemalay.mrrobot.ui.settings.PanelField
import io.github.zemalay.mrrobot.ui.settings.shown
import io.github.zemalay.mrrobot.ui.settings.spoken

/** The field stays right above the keyboard. Results grow upwards from it, the best one next to it. */
@Composable
fun PromptPanel(
    field: TextFieldState, find: (String) -> List<Result>, onChoose: (Result, Rect) -> Unit, onMenu: (Result.App, Rect) -> Unit, onBack: () -> Unit,
) =
    Panel(stringResource(R.string.search_apps)) {
        val typed = field.text.toString()
        val results = remember(typed, find) { find(typed) }
        // A new state for new results: the old one would stay with the row that was the first before
        Results(results, results.onEnter(typed), remember(results) { LazyListState() }, onChoose, onMenu)
        val place = remember { Place() }
        Row(Modifier.onPlaced { place.coordinates = it }, verticalAlignment = Alignment.CenterVertically) {
            Mark(">_", true)
            PanelField(
                field, stringResource(R.string.search_apps), ImeAction.Go,
                // Read anew: the results on screen can be one letter behind
                onAction = { field.text.toString().let { find(it).onEnter(it) }?.let { onChoose(it, place.bounds()) } },
                onBack,
                // A screen reader starts here and goes on with the best result, upwards
                Modifier.weight(1f).heightIn(min = 56.dp).semantics { traversalIndex = -1f },
            )
        }
    }

@Composable
private fun ColumnScope.Results(
    results: List<Result>, byEnter: Result?, state: LazyListState, onChoose: (Result, Rect) -> Unit, onMenu: (Result.App, Rect) -> Unit,
) = LazyColumn(Modifier.weight(1f, fill = false), state, reverseLayout = true) {
    itemsIndexed(results, { _, result -> if (result is Result.App) result.entry.key.encode() else "other" }) { i, result ->
        val text = when (result) {
            is Result.App -> result.entry.shown
            is Result.Sum -> "= ${result.value}"
            is Result.Web -> stringResource(R.string.prompt_web, result.words)
            is Result.Setting -> stringResource(R.string.prompt_settings, result.words).trimEnd()
        }
        val about = when (result) {
            is Result.App -> if (result.hidden) stringResource(R.string.app_hidden) else null
            is Result.Sum -> stringResource(R.string.prompt_copy)
            else -> null
        }
        val original = (result as? Result.App)?.entry?.takeIf { it.renamed }?.original
        val said = listOfNotNull(if (result is Result.App) spoken(result.entry) else text, original, about).joinToString()
        val place = remember { Place() }
        val enter = stringResource(R.string.prompt_enter)
        Row(
            Modifier
                .fillMaxWidth()
                .onPlaced { place.coordinates = it }
                .combinedClickable(
                    onLongClick = if (result is Result.App) ({ onMenu(result, place.bounds()) }) else null,
                    onClick = { onChoose(result, place.bounds()) },
                )
                .semantics {
                    contentDescription = said
                    traversalIndex = i.toFloat()
                    if (result == byEnter) stateDescription = enter
                }
                .then(if (result is Result.App && result.entry.paused) Modifier.alpha(0.4f) else Modifier)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mark(if (result == byEnter) ">" else "", true)
            Column(Modifier.weight(1f, fill = false)) {
                BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Ink.text)
                if (original != null) BasicText(original, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Ink.small)
            }
            if (about != null) BasicText(about, Modifier.padding(start = 12.dp), style = Ink.small)
        }
    }
}
