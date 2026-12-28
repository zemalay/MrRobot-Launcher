package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.opened
import io.github.zemalay.mrrobot.data.unopenedSince
import io.github.zemalay.mrrobot.ui.settings.AppFilter.Show
import java.text.DateFormat
import java.util.Date

/** What can be done with apps, by the keys of their names. It works at once, without a draft. */
interface AppActions {
    fun hide(key: String, on: Boolean)
    fun pin(key: String, on: Boolean)
    fun swapPins(one: String, other: String)
    fun showAll()
    fun open(entry: Entry)
}

/** A second copy with a name of its own needs no other mark. */
val Entry.shown get() = if (mainProfile || renamed) name else "$name²"

@Composable
fun spoken(entry: Entry) = when {
    entry.mainProfile -> entry.name
    entry.paused -> stringResource(R.string.second_copy_paused, entry.name)
    else -> stringResource(R.string.second_copy, entry.name)
}

/** Those that are installed, in their order. */
fun Situation.pinned(): List<Entry> {
    if (saved.pinned.isEmpty()) return emptyList()
    val byKey = installed.associateBy { it.key.encode() }
    return saved.pinned.mapNotNull(byKey::get)
}

fun Situation.hiddenCount() = if (saved.hidden.isEmpty()) 0 else installed.count { it.key.encode() in saved.hidden }

@Composable
fun PinnedApps(now: Situation, actions: AppActions) = Column {
    val pinned = now.pinned()
    if (pinned.isEmpty()) BasicText(stringResource(R.string.set_pinned_none), style = Ink.small)
    pinned.forEachIndexed { i, entry ->
        val own = entry.key.encode()
        key(own) {
            // With large text the buttons go below the name
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                val name = spoken(entry)
                val state = if (own in now.saved.hidden) stringResource(R.string.app_hidden) else null
                Row(
                    Modifier.heightIn(min = 48.dp).semantics(mergeDescendants = true) { contentDescription = listOfNotNull(name, state).joinToString() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(entry.shown, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = Ink.text)
                    if (state != null) BasicText(state, Modifier.padding(start = 8.dp), style = Ink.small)
                }
                Row {
                    val room = Modifier.widthIn(min = 48.dp)
                    ActionText(" [^] ", room, Ink.quiet, stringResource(R.string.pin_up, name), enabled = i > 0) {
                        actions.swapPins(own, pinned[i - 1].key.encode())
                    }
                    ActionText(" [v] ", room, Ink.quiet, stringResource(R.string.pin_down, name), enabled = i < pinned.lastIndex) {
                        actions.swapPins(own, pinned[i + 1].key.encode())
                    }
                    ActionText("  " + stringResource(R.string.pin_remove), room, Ink.quiet, stringResource(R.string.pin_remove_what, name)) {
                        actions.pin(own, false)
                    }
                }
            }
        }
    }
}

/** Every app, with a mark at those that are not on the page. */
@Composable
fun AppList(now: Situation, filter: AppFilter, onFilter: (AppFilter) -> Unit, actions: AppActions, modifier: Modifier = Modifier) {
    // Not made anew when a mark changes: an app shown by mistake would be gone from the list before it could be hidden again
    val apps = remember(filter, now.installed) { filter.of(now.installed, now.saved.hidden, now.use) }
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp)) {
        item("filter") {
            Column {
                BasicText(stringResource(R.string.set_hidden_about), style = Ink.small)
                BasicText(stringResource(R.string.search), Modifier.padding(top = 8.dp), style = Ink.small)
                ValueField(stringResource(R.string.search_apps), filter.search, KeyboardType.Text, { it == filter.search }, Modifier.fillMaxWidth()) {
                    onFilter(filter.copy(search = it))
                }
                FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(20.dp)) {
                    names.forEach { (show, name) -> ChoiceItem(stringResource(name), filter.show == show) { onFilter(filter.copy(show = show)) } }
                }
                if (filter.show == Show.UNOPENED) BasicText(stringResource(R.string.apps_unopened_about), style = Ink.small)
            }
        }
        if (apps.isEmpty()) item("nothing") {
            BasicText(stringResource(R.string.search_nothing), Modifier.padding(vertical = 12.dp), style = Ink.text)
        }
        items(apps, { it.key.encode() }, { "app" }) { AppItem(it, it.key.encode() in now.saved.hidden, now.use, actions) }
        // Always there: the panel would shrink with the last mark, and the names move under the finger
        item("all") { ShowAll(now.saved.hidden.isNotEmpty(), actions::showAll) }
    }
}

@Composable
private fun AppItem(entry: Entry, hidden: Boolean, use: UsageLog, actions: AppActions) = Row(verticalAlignment = Alignment.CenterVertically) {
    val key = entry.key.encode()
    val since = use.unopenedSince(key, entry.installedAt)
    val about = when {
        since != null -> stringResource(R.string.app_unopened_since, date(since))
        use.opened(key) -> stringResource(R.string.app_last_opened, date(use.apps.getValue(key).lastLaunch))
        else -> stringResource(R.string.app_unopened)
    }
    val name = spoken(entry)
    Row(
        Modifier
            .weight(1f)
            .toggleable(hidden, role = Role.Checkbox) { actions.hide(key, it) }
            .semantics { contentDescription = "$name, $about" }
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Mark(if (hidden) "[x]" else "[ ]", hidden)
        Column {
            BasicText(entry.shown, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Ink.text.copy(color = if (hidden) Ink.quiet else Ink.bright))
            BasicText(about, style = Ink.small)
        }
    }
    // For those whose name one has forgotten; the search finds the others
    if (hidden) ActionText("   " + stringResource(R.string.app_open), Modifier.widthIn(min = 48.dp), spoken = stringResource(R.string.app_open_what, name)) { actions.open(entry) }
}

private fun date(time: Long) = DateFormat.getDateInstance().format(Date(time))

@Composable
private fun ShowAll(enabled: Boolean, onShow: () -> Unit) {
    var asked by remember(enabled) { mutableStateOf(false) }
    ActionText(
        stringResource(if (asked) R.string.apps_show_all_sure else R.string.apps_show_all), Modifier.fillMaxWidth(),
        color = if (asked) Ink.red else Ink.bright, enabled = enabled,
    ) {
        if (asked) onShow()
        asked = !asked
    }
}

private val names = listOf(Show.ALL to R.string.apps_all, Show.HIDDEN to R.string.apps_hidden, Show.UNOPENED to R.string.apps_unopened)
