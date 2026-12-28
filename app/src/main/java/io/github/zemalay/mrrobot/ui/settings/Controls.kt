package io.github.zemalay.mrrobot.ui.settings

import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreInterceptKeyBeforeSoftKeyboard
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop

/** The panel's own look. Never follows the settings, so no choice can make them unreadable. */
object Ink {
    val background = Color(0xFF141414)
    val line = Color(0xFF262626)
    val bright = Color.White
    val quiet = Color(0xFFA1A1AA)
    val off = Color(0xFF5C5C63) // cannot be used right now
    val red = Color(0xFFFF0033)
    var font by mutableStateOf<FontFamily>(FontFamily.Default) // set before the panel is drawn
    // Without this, Inter draws -> as an arrow
    private const val PLAIN = "'calt' 0"
    val text get() = TextStyle(color = bright, fontSize = 16.sp, fontFamily = font, fontFeatureSettings = PLAIN)
    val small get() = TextStyle(color = quiet, fontSize = 13.sp, fontFamily = font, fontFeatureSettings = PLAIN)
}

@Composable
fun ActionText(
    text: String, modifier: Modifier = Modifier, color: Color = Ink.bright, spoken: String? = null,
    enabled: Boolean = true, onClick: () -> Unit,
) = Box(
    modifier
        .clickable(enabled, role = Role.Button, onClick = onClick)
        .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
        .heightIn(min = 48.dp),
    contentAlignment = Alignment.CenterStart,
) { BasicText(text, style = Ink.text.copy(color = if (enabled) color else Ink.off)) }

/** Where a screen reader goes on when a panel is returned to. It would start at the title, but follows the keyboard's focus. */
@Composable
fun Modifier.readFirst(): Modifier {
    val context = LocalContext.current
    if (!remember { context.getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled }) return this
    val requester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    LaunchedEffect(Unit) {
        delay(500) // it reads the title first
        requester.requestFocus()
        delay(500)
        focus.clearFocus() // or it would come back here later
    }
    return focusRequester(requester).focusProperties { canFocus = true } // also without a keyboard
}

/** The drawn mark, such as [x], is left out for screen readers: they announce the state themselves. */
@Composable
fun Mark(mark: String, on: Boolean) = BasicText(
    mark, Modifier.clearAndSetSemantics {}.widthIn(min = 32.dp).padding(end = 8.dp), style = Ink.text.copy(color = if (on) Ink.red else Ink.quiet),
)

@Composable
fun ToggleRow(label: String, on: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) = Row(
    modifier.toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Mark(if (on) "[x]" else "[ ]", on)
    BasicText(label, style = Ink.text)
}

@Composable
fun ChoiceItem(label: String, chosen: Boolean, onChoose: () -> Unit) = Row(
    Modifier.selectable(chosen, role = Role.RadioButton, onClick = onChoose).heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Mark(if (chosen) "(x)" else "( )", chosen)
    BasicText(label, style = Ink.text.copy(color = if (chosen) Ink.bright else Ink.quiet))
}

/** The closest value a slider with this [step] can have. */
private fun ClosedFloatingPointRange<Float>.snap(raw: Float, step: Float): Float {
    val exact = start + ((raw - start) / step).roundToInt() * step
    return ((exact * 100).roundToInt() / 100f).coerceIn(this) // or zero would be -0.0000000037
}

/** [fill] replaces the plain line, for the hue bar. */
@Composable
fun SliderTrack(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float,
    modifier: Modifier = Modifier, fill: Brush? = null, onChange: (Float) -> Unit,
) {
    val change by rememberUpdatedState(onChange)
    val width = range.endInclusive - range.start
    fun snap(raw: Float) = range.snap(raw, step)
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
    val placed = remember { arrayOf<String?>(null) } // put there by us, so nobody typed it
    fun place(text: String) {
        placed[0] = text
        field.setTextAndPlaceCursorAtEnd(text)
    }
    LaunchedEffect(shown) {
        if (!focused || !means(field.text.toString())) place(shown)
    }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1).collect {
            val ours = it == placed[0]
            placed[0] = null
            if (focused && !ours) typed(it)
        }
    }
    LaunchedEffect(focused) {
        if (focused) {
            withFrameNanos {} // the tap that focuses also places the cursor
            field.edit { selectAll() }
        }
    }
    if (focused) LeaveWithScreenReader()
    BasicTextField(
        state = field,
        modifier = modifier
            .semantics { contentDescription = label }
            .onFocusChanged {
                if (focused && !it.isFocused) {
                    onDone(field.text.toString())
                    place(current)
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

/**
 * A screen reader that moves on leaves the keyboard's focus behind. Once the panel scrolls, it would return to that
 * and go through the same rows again.
 */
@Composable
private fun LeaveWithScreenReader() {
    val view = LocalView.current
    val focus = LocalFocusManager.current
    DisposableEffect(view) {
        val parent = view.parent as? View
        parent?.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onRequestSendAccessibilityEvent(host: ViewGroup, child: View, event: AccessibilityEvent): Boolean {
                if (event.eventType == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED) view.post {
                    val at = view.accessibilityNodeProvider?.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)
                    if (at?.isFocused == false) focus.clearFocus() // not on the field itself
                }
                return super.onRequestSendAccessibilityEvent(host, child, event)
            }
        }
        onDispose { parent?.accessibilityDelegate = null }
    }
}

/** A field that a panel is there for: it has the keyboard from the start, and one back closes both. */
@Composable
fun PanelField(
    field: TextFieldState, label: String, action: ImeAction, onAction: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier,
    input: InputTransformation? = null,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        field,
        modifier
            .focusRequester(focus)
            .onPreInterceptKeyBeforeSoftKeyboard { key ->
                if (key.key == Key.Back && key.type == KeyEventType.KeyUp) onBack()
                key.key == Key.Back
            }
            .semantics { contentDescription = label },
        inputTransformation = input,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = Ink.text,
        cursorBrush = SolidColor(Ink.red),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, KeyboardType.Text, action),
        onKeyboardAction = { onAction() },
        decorator = { inner -> Box(contentAlignment = Alignment.CenterStart) { inner() } },
    )
}

/** The number of a slider, which can also be typed. */
@Composable
fun SliderValue(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, unit: String,
    onChange: (Float) -> Unit,
) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    val shown = if (step >= 1f && value % 1f == 0f) value.toInt().toString() else "%.2f".format(Locale.ROOT, value)
    fun read(text: String) = text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }
    ValueField(
        label = "$label $unit".trim(),
        shown = shown,
        // Number keyboards often lack the minus sign
        keyboard = if (range.start < 0) KeyboardType.Ascii else KeyboardType.Decimal,
        means = { read(it) == value },
        modifier = Modifier.widthIn(max = 64.dp),
        onDone = { text -> read(text)?.takeIf { text != shown }?.let { onChange(it.coerceIn(range)) } },
        onType = { text -> read(text)?.takeIf { it in range }?.let(onChange) },
    )
    BasicText(unit, Modifier.clearAndSetSemantics {}, style = Ink.small)
}

@Composable
fun SliderRow(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, onChange: (Float) -> Unit,
) = Row(verticalAlignment = Alignment.CenterVertically) {
    ActionText("[-]  ", spoken = stringResource(R.string.less_of, label), color = Ink.quiet, enabled = value > range.start) {
        onChange(range.snap(value - step, step))
    }
    SliderTrack(label, value, range, step, Modifier.weight(1f), onChange = onChange)
    ActionText("  [+]", spoken = stringResource(R.string.more_of, label), color = Ink.quiet, enabled = value < range.endInclusive) {
        onChange(range.snap(value + step, step))
    }
}
