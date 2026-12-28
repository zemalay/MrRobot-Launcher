package io.github.zemalay.mrrobot.ui

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.Crop
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.rules.Extent
import io.github.zemalay.mrrobot.rules.moved
import io.github.zemalay.mrrobot.rules.visible
import io.github.zemalay.mrrobot.ui.settings.ActionText
import io.github.zemalay.mrrobot.ui.settings.Ink
import java.util.Locale
import kotlin.math.roundToInt

/** The [picture] behind a window of the screen's shape, to be moved and zoomed with the fingers. */
@Composable
fun FramingScreen(picture: Bitmap, frame: Extent, crop: Crop, onCrop: ((Crop) -> Crop) -> Unit, onUse: () -> Unit, onCancel: () -> Unit) {
    val title = stringResource(R.string.set_framing)
    val whole = remember(picture) { Extent(picture.width, picture.height) }
    val change by rememberUpdatedState(onCrop)
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures {} }.semantics { paneTitle = title }) {
        val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
        val fit = remember { Matrix() }
        val spoken = stringResource(R.string.framing_picture)
        val place = stringResource(R.string.framing_place, (crop.x * 100).roundToInt(), (crop.y * 100).roundToInt())
        // Dragging, for screen readers: a tenth of the screen at a time
        val moves = listOf(
            R.string.framing_left to Offset(-0.1f, 0f), R.string.framing_right to Offset(0.1f, 0f),
            R.string.framing_up to Offset(0f, -0.1f), R.string.framing_down to Offset(0f, 0.1f),
        ).map { (name, by) ->
            CustomAccessibilityAction(stringResource(name)) {
                change { it.moved(by.x * frame.width, by.y * frame.height, 1f, 0f, 0f, whole, frame) }
                true
            }
        }
        Canvas(
            Modifier
                .align(Alignment.Center)
                .aspectRatio(frame.width / frame.height.toFloat()) // all of an upright screen
                .semantics {
                    contentDescription = spoken
                    stateDescription = place
                    customActions = moves
                }
                .pointerInput(whole, frame) {
                    detectTransformGestures { middle, pan, zoom, _ ->
                        val by = frame.width / size.width.toFloat()
                        change { it.moved(pan.x * by, pan.y * by, zoom, middle.x * by, middle.y * by, whole, frame) }
                    }
                },
        ) {
            val part = crop.visible(whole, frame)
            fit.setRectToRect(
                RectF(part.left, part.top, part.left + part.width, part.top + part.height),
                RectF(0f, 0f, size.width, size.height), Matrix.ScaleToFit.FILL,
            )
            drawIntoCanvas {
                it.save()
                it.clipRect(0f, 0f, size.width, size.height)
                it.nativeCanvas.drawBitmap(picture, fit, paint)
                it.restore()
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Ink.background.copy(alpha = 0.8f))
                .pointerInput(Unit) { detectTapGestures {} }
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars))
                .padding(horizontal = 20.dp),
        ) {
            val zoom = stringResource(R.string.framing_zoom)
            fun step(by: Int) = change {
                val next = ((it.zoom * 10).roundToInt() + by) / 10f
                it.moved(0f, 0f, next / it.zoom, frame.width / 2f, frame.height / 2f, whole, frame)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ActionText("[-]  ", spoken = stringResource(R.string.less_of, zoom), color = Ink.quiet, enabled = crop.zoom > Limits.zoom.start) { step(-1) }
                BasicText("$zoom ${"%.1f".format(Locale.ROOT, crop.zoom)}${stringResource(R.string.unit_times)}", style = Ink.text)
                ActionText("  [+]", spoken = stringResource(R.string.more_of, zoom), color = Ink.quiet, enabled = crop.zoom < Limits.zoom.endInclusive) { step(1) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ActionText(stringResource(R.string.cancel), onClick = onCancel)
                ActionText(stringResource(R.string.use_picture), color = Ink.red, onClick = onUse)
            }
        }
    }
}
