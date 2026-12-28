package io.github.zemalay.mrrobot.ui.settings

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.model.parseHex
import kotlin.math.roundToInt

private val swatches = listOf(
    0xFFFFFF, 0x8F8C8C, 0x000000, 0xFF0000, 0xFF0033, 0xFF9F0A, 0xFFD60A, 0x30D158, 0x64D2FF, 0x0A84FF, 0xBF5AF2, 0xFF7AB8,
)
private val hues = Brush.horizontalGradient((0..360 step 60).map { Color.hsv(it.toFloat() % 360, 1f, 1f) })

fun hexOf(argb: Int) = if (argb ushr 24 == 255) "#%06X".format(null, argb and 0xFFFFFF) else "#%08X".format(null, argb)

/** A color as the markers show it. The code alone is not enough: grey and black have no hue. */
private class Shade(val rgb: Int, val hue: Float, val saturation: Float, val value: Float)

private fun shadeOf(rgb: Int, before: Shade?): Shade {
    val hsv = FloatArray(3).also { AndroidColor.colorToHSV(rgb, it) }
    val saturation = if (hsv[2] == 0f) before?.saturation ?: 0f else hsv[1]
    return Shade(rgb, if (hsv[1] == 0f || hsv[2] == 0f) before?.hue ?: 0f else hsv[0], saturation, hsv[2])
}

/** Without [opacity], what comes back may still not be solid if the code says so. */
@Composable
fun ColorPicker(argb: Int, opacity: Boolean = true, onChange: (Int) -> Unit) = Column {
    val alpha = argb ushr 24
    val rgb = argb and 0xFFFFFF
    var last by remember { mutableStateOf(shadeOf(rgb, before = null)) }
    val shade = if (last.rgb == rgb) last else shadeOf(rgb, last)
    SideEffect { last = shade }
    fun pick(hue: Float = shade.hue, saturation: Float = shade.saturation, value: Float = shade.value) {
        val color = AndroidColor.HSVToColor(alpha, floatArrayOf(hue, saturation, value))
        last = Shade(color and 0xFFFFFF, hue, saturation, value) // black stays black, but the marker moves
        onChange(color)
    }

    FlowRow {
        swatches.forEach { swatch ->
            val color = (alpha shl 24) or swatch
            Box(
                Modifier
                    .selectable(color == argb, role = Role.RadioButton) { onChange(color) }
                    .semantics { contentDescription = hexOf(swatch or (255 shl 24)) }
                    .size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .background(Color(swatch or (255 shl 24)))
                        .border(if (color == argb) 3.dp else 1.dp, if (color == argb) Ink.bright else Ink.off),
                )
            }
        }
    }
    var bad by remember { mutableStateOf(false) }
    LaunchedEffect(argb) { bad = false }
    BasicText(stringResource(if (bad) R.string.color_bad_code else R.string.color_code), style = if (bad) Ink.small.copy(color = Ink.red) else Ink.small)
    ValueField(
        label = stringResource(R.string.color_code), shown = hexOf(argb), keyboard = KeyboardType.Ascii,
        means = { parseHex(it) == argb },
        modifier = Modifier.widthIn(max = 140.dp), bad = bad,
        onDone = { bad = false },
        onType = { text -> parseHex(text).let { bad = it == null; if (it != null) onChange(it) } },
    )
    // Below the code: a finger that means to scroll would change the color here
    ShadeSquare(shade, ::pick)
    SliderTrack(stringResource(R.string.color_hue), shade.hue, 0f..359f, 1f, fill = hues) { pick(hue = it) }
    if (!opacity) return@Column
    val title = stringResource(R.string.color_opacity)
    val percent = (alpha / 2.55f).roundToInt().toFloat()
    fun fade(to: Float) = onChange(((to * 2.55f).roundToInt() shl 24) or rgb)
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicText(title, Modifier.weight(1f), style = Ink.small)
        SliderValue(title, percent, 0f..100f, 1f, "%", ::fade)
    }
    SliderRow(title, percent, 0f..100f, 1f, ::fade)
}

/** Left to right: more color. Bottom to top: lighter. */
@Composable
private fun ShadeSquare(shade: Shade, onPick: (hue: Float, saturation: Float, value: Float) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    val hue by rememberUpdatedState(shade.hue)
    val label = stringResource(R.string.color_shade)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(110.dp)
            .systemGestureExclusion()
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                awaitEachGesture {
                    fun at(place: Offset) = pick(
                        hue, (place.x / size.width).coerceIn(0f, 1f), 1 - (place.y / size.height).coerceIn(0f, 1f),
                    )
                    val down = awaitFirstDown()
                    down.consume()
                    at(down.position)
                    drag(down.id) {
                        it.consume() // the panel must not scroll meanwhile
                        at(it.position)
                    }
                }
            },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(shade.hue.coerceIn(0f, 360f), 1f, 1f))))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val marker = Offset(shade.saturation * size.width, (1 - shade.value) * size.height)
        drawCircle(Color.Black, 10.dp.toPx(), marker, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, 10.dp.toPx(), marker, style = Stroke(2.dp.toPx()))
    }
}
