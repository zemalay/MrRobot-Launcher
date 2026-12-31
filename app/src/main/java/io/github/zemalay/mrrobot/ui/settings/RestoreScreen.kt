package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.ui.Offer

/** What a backup holds, before anything is replaced. */
@Composable
fun RestoreScreen(offer: Offer, onAll: () -> Unit, onLook: () -> Unit, onCancel: () -> Unit) {
    val holds = offer.contents
    BasicText(stringResource(R.string.restore_made, date(offer.backup.manifest.made), offer.backup.manifest.versionName), style = Ink.text)
    listOf(
        listOf(
            counted(R.plurals.restore_own_look, holds.ownLook), counted(R.string.restore_pinned, holds.pinned),
            counted(R.string.restore_hidden, holds.hidden), counted(R.string.restore_renamed, holds.renamed),
        ),
        listOf(counted(R.plurals.restore_presets, holds.presets), counted(R.plurals.restore_fonts, holds.fonts)),
    ).map { it.filterNotNull() }.filter { it.isNotEmpty() }.forEach { BasicText(it.joinToString(), style = Ink.text) }
    val limits = listOfNotNull(counted(R.plurals.restore_waiting, holds.waiting), counted(R.plurals.restore_left_out, offer.leftOut))
    (limits + offer.badFonts.map { stringResource(R.string.restore_bad_font, it) }).forEach {
        BasicText(it, Modifier.padding(top = 8.dp), style = Ink.small)
    }
    var asked by remember { mutableStateOf(false) }
    ActionText(
        stringResource(if (asked) R.string.restore_all_sure else R.string.restore_all),
        Modifier.fillMaxWidth().padding(top = 8.dp), color = Ink.red,
    ) { if (asked) onAll() else asked = true }
    BasicText(stringResource(R.string.restore_all_about), style = Ink.small)
    ActionText(stringResource(R.string.restore_look), Modifier.fillMaxWidth(), onClick = onLook)
    BasicText(stringResource(R.string.restore_look_about), style = Ink.small)
    ActionText(stringResource(R.string.cancel), Modifier.fillMaxWidth(), onClick = onCancel)
}

/** Null for 0. [text] is a plural or a string with a number. */
@Composable
private fun counted(text: Int, number: Int): String? = when {
    number == 0 -> null
    text in plurals -> pluralStringResource(text, number, number)
    else -> stringResource(text, number)
}

private val plurals = setOf(
    R.plurals.restore_own_look, R.plurals.restore_presets, R.plurals.restore_fonts, R.plurals.restore_waiting, R.plurals.restore_left_out,
)
