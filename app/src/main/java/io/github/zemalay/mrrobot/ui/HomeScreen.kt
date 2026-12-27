package io.github.zemalay.mrrobot.ui

import android.graphics.Rect
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    entries: List<Entry>?,
    palette: Palette,
    scroll: ScrollState,
    showSetHome: Boolean,
    onOpen: (Entry, Rect) -> Unit,
    onLongPress: (Entry, Rect) -> Unit,
    onSetHome: () -> Unit,
) {
    ReportDrawnWhen { entries != null }
    val style = remember(palette) {
        TextStyle(color = palette.text, fontFamily = palette.font, fontSize = 22.sp)
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(scroll)
            // Inside the scroll: names pass under the system bars but start and end clear of them
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
    ) {
        if (showSetHome) {
            Name(stringResource(R.string.set_home), style.copy(color = palette.accent), onClick = { onSetHome() })
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            entries?.forEach { entry ->
                key(entry.key) {
                    EntryName(entry, style, onOpen, onLongPress)
                }
            }
        }
    }
}

@Composable
private fun EntryName(
    entry: Entry,
    style: TextStyle,
    onOpen: (Entry, Rect) -> Unit,
    onLongPress: (Entry, Rect) -> Unit,
) {
    val spoken = when {
        entry.mainProfile -> null
        entry.paused -> stringResource(R.string.second_copy_paused, entry.name)
        else -> stringResource(R.string.second_copy, entry.name)
    }
    Name(
        text = if (entry.mainProfile) entry.name else "${entry.name}²",
        style = style,
        modifier = if (entry.paused) Modifier.alpha(0.4f) else Modifier,
        spoken = spoken,
        onClick = { onOpen(entry, it) },
        onLongClick = { onLongPress(entry, it) },
    )
}

@Composable
private fun Name(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    spoken: String? = null,
    onClick: (Rect) -> Unit,
    onLongClick: ((Rect) -> Unit)? = null,
) {
    val place = remember { Place() }
    Box(
        modifier
            .onPlaced { place.coordinates = it }
            .combinedClickable(
                onClick = { onClick(place.bounds()) },
                onLongClick = onLongClick?.let { { it(place.bounds()) } },
            )
            .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Plain holder, not state: the position is only read on tap and must not cause redraws. */
private class Place {
    var coordinates: LayoutCoordinates? = null

    fun bounds(): Rect {
        val b = coordinates?.takeIf { it.isAttached }?.boundsInWindow() ?: return Rect()
        return Rect(b.left.roundToInt(), b.top.roundToInt(), b.right.roundToInt(), b.bottom.roundToInt())
    }
}
