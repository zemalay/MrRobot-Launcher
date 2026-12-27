package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.ui.exactWeights
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop

/** The panel's own look. Never follows the settings, so no choice can make them unreadable. */
object Ink {
    val background = Color.Black
    val line = Color(0xFF3A3A3A)
    val bright = Color.White
    val normal = Color(0xFFC9C6C6)
    val quiet = Color(0xFF9A9696)
    val red = Color(0xFFFF4040)
    val text = TextStyle(color = normal, fontSize = 16.sp, fontFamily = FontFamily.Default)
    val small = text.copy(color = quiet, fontSize = 13.sp)
}

@Composable
fun ActionText(
    text: String, modifier: Modifier = Modifier, color: Color = Ink.normal, spoken: String? = null, onClick: () -> Unit,
) = Box(
    modifier
        .clickable(role = Role.Button, onClick = onClick)
        .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
        .heightIn(min = 48.dp),
    contentAlignment = Alignment.CenterStart,
) { BasicText(text, style = Ink.text.copy(color = color)) }

/** The drawn mark, such as [x], is left out for screen readers: they announce the state themselves. */
@Composable
private fun RowScope.Marked(mark: String, label: String, on: Boolean, family: FontFamily? = null) {
    val color = if (on) Ink.bright else Ink.normal
    BasicText(mark, Modifier.clearAndSetSemantics {}.padding(end = 8.dp), style = Ink.text.copy(color = color, fontFamily = FontFamily.Monospace))
    if (family == null) {
        BasicText(label, style = Ink.text.copy(color = color))
    } else {
        // A bundled font keeps the weight it is first loaded with, and the page uses the same font
        CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
            BasicText(label, style = Ink.text.copy(color = color, fontFamily = family))
        }
    }
}

@Composable
fun ToggleRow(label: String, on: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) = Row(
    modifier.toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
) { Marked(if (on) "[x]" else "[ ]", label, on) }

@Composable
fun ChoiceItem(label: String, chosen: Boolean, family: FontFamily?, onChoose: () -> Unit) = Row(
    Modifier.selectable(chosen, role = Role.RadioButton, onClick = onChoose).heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
) { Marked(if (chosen) "(x)" else "( )", label, chosen, family) }

/** [fill] replaces the plain line, for the hue bar. */
@Composable
fun SliderTrack(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float,
    modifier: Modifier = Modifier, fill: Brush? = null, onChange: (Float) -> Unit,
) {
    val change by rememberUpdatedState(onChange)
    val width = range.endInclusive - range.start
    fun snap(raw: Float): Float {
        val exact = range.start + ((raw - range.start) / step).roundToInt() * step
        return ((exact * 100).roundToInt() / 100f).coerceIn(range) // or zero would be -0.0000000037
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .systemGestureExclusion() // dragging from the edge must not go back
            .semantics {
                contentDescription = label
                setProgress { change(snap(it)); true }
            }
            .progressSemantics(value.coerceIn(range), range, (width / step).roundToInt() - 1)
            .pointerInput(range, step) {
                detectTapGestures { change(snap(range.start + it.x / size.width * width)) }
            }
            .pointerInput(range, step) {
                detectHorizontalDragGestures { event, _ ->
                    event.consume()
                    change(snap(range.start + event.position.x / size.width * width))
                }
            },
    ) {
        val middle = size.height / 2
        val x = ((value - range.start) / width).coerceIn(0f, 1f) * size.width
        val line = (if (fill != null) 14.dp else 2.dp).toPx()
        drawLine(fill ?: SolidColor(Ink.quiet), Offset(0f, middle), Offset(size.width, middle), line)
        if (fill == null) drawLine(Ink.red, Offset(0f, middle), Offset(x, middle), line)
        drawCircle(Color.Black, 11.dp.toPx(), Offset(x, middle))
        drawCircle(Color.White, 9.dp.toPx(), Offset(x, middle))
    }
}

/**
 * A one-line field that shows [shown], selects it on focus, and reports every text typed. [onDone] runs when
 * the field is left. [means] tells whether a typed text stands for the current value; if not, something else
 * changed the value meanwhile, and the typed text gives way.
 */
@Composable
fun ValueField(
    label: String, shown: String, keyboard: KeyboardType, means: (String) -> Boolean,
    modifier: Modifier = Modifier, bad: Boolean = false,
    onDone: (String) -> Unit = {}, onType: (String) -> Unit,
) {
    val field = rememberTextFieldState(shown)
    var focused by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(shown)
    val typed by rememberUpdatedState(onType)
    val focus = LocalFocusManager.current
    LaunchedEffect(shown) {
        if (!focused || !means(field.text.toString())) field.setTextAndPlaceCursorAtEnd(shown)
    }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1).collect { if (focused) typed(it) }
    }
    LaunchedEffect(focused) {
        if (focused) {
            withFrameNanos {} // the tap that focuses also places the cursor
            field.edit { selectAll() }
        }
    }
    BasicTextField(
        state = field,
        modifier = modifier
            .semantics { contentDescription = label }
            .onFocusChanged {
                if (focused && !it.isFocused) {
                    onDone(field.text.toString())
                    field.setTextAndPlaceCursorAtEnd(current)
                }
                focused = it.isFocused
            }
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .drawBehind {
                val y = size.height - 10.dp.toPx()
                drawLine(if (bad) Ink.red else Ink.quiet, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            },
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = Ink.text.copy(color = if (bad) Ink.red else Ink.bright),
        cursorBrush = SolidColor(Ink.red),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = keyboard, imeAction = ImeAction.Done),
        onKeyboardAction = { focus.clearFocus() },
        decorator = { inner -> Box(contentAlignment = Alignment.CenterStart) { inner() } },
    )
}

/** A slider with a number that can also be typed. */
@Composable
fun SliderRow(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, unit: String,
    onChange: (Float) -> Unit,
) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    fun read(text: String) = text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }
    SliderTrack(label, value, range, step, Modifier.weight(1f), onChange = onChange)
    ValueField(
        label = "$label, $unit",
        shown = if (step >= 1f && value % 1f == 0f) value.toInt().toString() else "%.2f".format(Locale.ROOT, value),
        // Number keyboards often lack the minus sign
        keyboard = if (range.start < 0) KeyboardType.Ascii else KeyboardType.Decimal,
        means = { read(it) == value },
        modifier = Modifier.widthIn(max = 72.dp),
        onDone = { text -> read(text)?.let { onChange(it.coerceIn(range)) } },
        onType = { text -> read(text)?.takeIf { it in range }?.let(onChange) },
    )
    BasicText(unit, Modifier.clearAndSetSemantics {}, style = Ink.small)
}
