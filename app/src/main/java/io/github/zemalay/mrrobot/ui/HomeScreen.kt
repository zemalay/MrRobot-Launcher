package io.github.zemalay.mrrobot.ui

import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.Bars
import io.github.zemalay.mrrobot.data.Colors
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.model.Align
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.PageLayout
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import io.github.zemalay.mrrobot.rules.KeptPlace
import io.github.zemalay.mrrobot.rules.NameBox
import io.github.zemalay.mrrobot.rules.Placed
import io.github.zemalay.mrrobot.rules.columnWidth
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.rules.edges
import io.github.zemalay.mrrobot.rules.over
import io.github.zemalay.mrrobot.rules.placeNames
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    entries: List<Entry>?,
    pinned: Int, // the first ones, on rows of their own
    look: Look,
    behind: () -> Bitmap?, // the next wallpaper, until Android shows it
    apps: Map<String, AppSettings>,
    fonts: Map<String, LoadedFont>, // every one that the look and the apps use
    sizes: Map<String, Float>, // of the apps that grow with use, in sp
    names: NamesState,
    scroll: ScrollState,
    showSetHome: Boolean,
    covered: Boolean,
    samples: List<String>?,
    samplesOf: String?, // the app whose style they show
    onOpen: (Entry, Rect) -> Unit,
    onLongPress: (Entry, Rect) -> Unit,
    onSetHome: () -> Unit,
    onEmpty: () -> Unit,
    onEmptyTap: () -> Unit,
    onSwipeRight: () -> Unit,
) {
    ReportDrawnWhen { entries != null }
    val page = NameLook(nameStyle(look, fonts.getValue(look.base.drawn.font)), look.base.drawn.letterCase)
    val own = ownLooks(look, apps, fonts, sizes)
    val haptics = LocalHapticFeedback.current
    val swiped by rememberUpdatedState(onSwipeRight)
    CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
        Column(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val picture = behind()
                    picture?.let(::fill)
                    val color = Color(look.colors.background)
                    if (picture != null) drawRect(color)
                    // Replaces what was drawn before. Android does not clear it, as the window was solid when it opened.
                    // For the same reason, a fully clear color would come out as black
                    else drawRect(color.copy(alpha = color.alpha.coerceAtLeast(1 / 255f)), blendMode = BlendMode.Src)
                }
                // A panel in front owns the screen reader, but the page can still be scrolled by hand
                .then(if (covered) Modifier.clearAndSetSemantics {} else Modifier)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onEmpty()
                        },
                        onTap = { onEmptyTap() },
                    )
                }
                .pointerInput(Unit) { detectSwipeRight { swiped() } }
                .layout { content, room ->
                    val placed = content.measure(room)
                    names.settle(scroll)
                    layout(placed.width, placed.height) { placed.place(0, 0) }
                }
                .verticalScroll(scroll)
                // Inside the scroll: names pass under the system bars but start and end clear of them
                .windowInsetsPadding(pageInsets(look.bars))
                .padding(top = look.layout.top.dp, bottom = look.layout.bottom.dp)
                .sideEdges(look.layout.left, look.layout.right),
        ) {
            val layout = look.layout
            val cell = Cell(layout.rowHeight, layout.align, inColumn = layout.columns > 0)
            if (showSetHome) {
                Name(
                    stringResource(R.string.set_home), page.style.copy(color = Color(look.colors.accent)), cell,
                    Modifier.align(layout.align.horizontal), onClick = { onSetHome() },
                )
            }
            val locale = LocalConfiguration.current.locales[0]
            Names(layout, oneLine = own.isNotEmpty() || layout.columns > 0, names, scroll, pinned = if (samples == null) pinned else 0, order = samples ?: entries) {
                val shown = own[samplesOf] ?: page
                if (samples != null) samples.forEach { Name(shown.letterCase.apply(it, locale), shown.style, cell, onClick = { onEmptyTap() }) }
                else entries?.forEach { entry ->
                    key(entry.key) {
                        val name = if (own.isEmpty()) page else own[remember { entry.key.encode() }] ?: page
                        EntryName(entry, name.letterCase, name.style, cell, onOpen, onLongPress)
                    }
                }
            }
        }
    }
}

/**
 * Looks at the finger before names and scrolling do, but takes it from them only when it has to: just before the
 * scrolling would begin, or once it has gone further than a tap drifts. Then it must clearly go to the right.
 */
private suspend fun PointerInputScope.detectSwipeRight(onSwipe: () -> Unit) = awaitEachGesture {
    val start = awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial)
    val slop = viewConfiguration.touchSlop
    var way: Offset
    do {
        val finger = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: return@awaitEachGesture
        val held = finger.uptimeMillis - start.uptimeMillis > viewConfiguration.longPressTimeoutMillis
        if (!finger.pressed || held) return@awaitEachGesture
        way = finger.position - start.position
    } while (abs(way.y) <= slop && way.x <= slop * 3)
    if (way.x <= 2 * abs(way.y)) return@awaitEachGesture

    var decided = false
    while (true) {
        currentEvent.changes.forEach { it.consume() }
        val finger = currentEvent.changes.firstOrNull { it.id == start.id }
        if (finger?.pressed != true) return@awaitEachGesture
        val now = finger.position - start.position
        if (!decided && now.x > 64.dp.toPx()) {
            decided = true
            if (now.x > abs(now.y)) onSwipe()
        }
        awaitPointerEvent(PointerEventPass.Initial)
    }
}

/** What the page knows about its names once they are placed. */
class NamesState {
    var broken by mutableIntStateOf(0) // names that take two lines
        private set
    private var layout: PageLayout? = null
    private var order: Any? = null
    private var tops = IntArray(0) // below the room for camera and bars
    private var height = 0
    private val kept = KeptPlace()
    private var goal: Int? = null // out of reach until the page has its new length

    /** Where the name at [index] starts on the page. */
    fun top(index: Int) = tops.getOrNull(index)

    /** Another [order] is another list of names. */
    internal fun place(layout: PageLayout, order: Any?, placed: Placed, top: Int, bottom: Int, broken: Int, scroll: ScrollState) {
        val before = tops
        val length = height
        tops = IntArray(placed.y.size) { placed.y[it] + top }
        height = top + placed.height + bottom
        this.broken = broken
        // While measuring, reading the position must not mean measuring again on every scroll
        if (this.order !== order) kept.scrolledTo(-1) // it knew a name by its number
        this.order = order
        val old = this.layout
        if (old != null && (old.sort != layout.sort || old.reversed != layout.reversed)) Snapshot.withoutReadObservation {
            scroll.dispatchRawDelta(-scroll.value.toFloat()) // no name is where it was, so the page starts over
        } else if (old != null && old != layout) Snapshot.withoutReadObservation {
            val to = kept.after(before, tops, scroll.value)
            if (to != null) scroll.dispatchRawDelta((to - scroll.value).toFloat())
            kept.scrolledTo(scroll.value)
            goal = to.takeIf { height != length }
        }
        this.layout = layout
    }

    /** Runs once the page knows its new length, before it is drawn. */
    internal fun settle(scroll: ScrollState) = Snapshot.withoutReadObservation {
        goal?.let {
            scroll.dispatchRawDelta((it - scroll.value).toFloat())
            kept.scrolledTo(scroll.value)
        }
        goal = null
    }
}

/** With [oneLine], names of a row stand on one line whatever their sizes. */
@Composable
private fun Names(
    layout: PageLayout, oneLine: Boolean, state: NamesState, scroll: ScrollState, pinned: Int, order: Any?, content: @Composable () -> Unit,
) =
    Layout(content) { measurables, room ->
        val gap = layout.gap.dp.roundToPx()
        val each = Constraints(maxWidth = columnWidth(room.maxWidth, layout.columns, gap))
        val names = measurables.map { it.measure(each) }
        val placed = placeNames(
            names.map { NameBox(it.width, it.height, if (oneLine) it[FirstBaseline] else 0) }, room.maxWidth, layout.columns, layout.align, gap, pinned,
        )
        val broken = names.count { it[FirstBaseline] != it[LastBaseline] }
        state.place(layout, order, placed, layout.top.dp.roundToPx(), layout.bottom.dp.roundToPx(), broken, scroll)
        layout(room.maxWidth, placed.height) { names.forEachIndexed { i, name -> name.placeRelative(placed.x[i], placed.y[i]) } }
    }

private fun Modifier.sideEdges(left: Float, right: Float) = layout { content, room ->
    val (start, end) = edges(room.maxWidth, left.dp.roundToPx(), right.dp.roundToPx())
    val placed = content.measure(room.offset(-start - end))
    layout(placed.width + start + end, placed.height) { placed.placeRelative(start, 0) }
}

/** What one name needs to know of the layout. A change of the rest does not touch it. */
private data class Cell(val height: Float, val align: Align, val inColumn: Boolean)

private val Align.horizontal
    get() = when (this) {
        Align.START, Align.SPREAD -> Alignment.Start
        Align.CENTER -> Alignment.CenterHorizontally
        Align.END -> Alignment.End
    }

/**
 * Room for the bars the user kept, whether or not they are on screen right now: following their actual
 * state would move every name each time they slide in or out. Leaves the keyboard out for the same reason.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun pageInsets(bars: Bars): WindowInsets {
    var insets = WindowInsets.displayCutout.union(WindowInsets.captionBar)
    if (!bars.hideStatus) insets = insets.union(WindowInsets.statusBarsIgnoringVisibility)
    if (!bars.hideNavigation) insets = insets.union(WindowInsets.navigationBarsIgnoringVisibility)
    return insets
}

@Composable
fun nameStyle(look: Look, font: LoadedFont): TextStyle {
    val density = LocalDensity.current
    val automatic = automaticWeight(LocalConfiguration.current)
    return remember(look, font, density, automatic) { nameStyle(look, font, density, automatic) }
}

private class NameLook(val style: TextStyle, val letterCase: LetterCase)

/** How apps with a style or size of their own look. Those with the same one share it. */
@Composable
private fun ownLooks(
    look: Look, apps: Map<String, AppSettings>, fonts: Map<String, LoadedFont>, sizes: Map<String, Float>,
): Map<String, NameLook> {
    val density = LocalDensity.current
    val automatic = automaticWeight(LocalConfiguration.current)
    return remember(look, apps, fonts, sizes, density, automatic) {
        val made = HashMap<Style, NameLook>()
        (apps.keys + sizes.keys).associateWith { key ->
            val style = apps[key]?.style ?: Style()
            val sized = sizes[key]?.let { style.copy(size = Size.Fixed(it)) } ?: style
            made.getOrPut(sized) {
                val own = look.copy(base = sized.over(look.base))
                val drawn = own.base.drawn
                NameLook(nameStyle(own, fonts.getValue(drawn.font), density, automatic), drawn.letterCase)
            }
        }
    }
}

private fun nameStyle(look: Look, font: LoadedFont, density: Density, automatic: Int): TextStyle {
    val drawn = look.base.drawn
    val weight = drawn.weight?.let(font.weights::nearest) ?: automatic
    // Its own italic, unless that lacks the weight: then the upright one is slanted
    val italic = font.italic?.takeIf { drawn.slanted && it.weights.nearest(weight) == font.weights.nearest(weight) }
    return TextStyle(
        color = Color(drawn.color.argb(look.colors)),
        fontFamily = (italic ?: font).family(weight, thicken = drawn.weight == null),
        fontWeight = FontWeight(weight),
        fontSize = drawn.sp.sp,
        letterSpacing = if (drawn.letterSpacing == 0f) TextUnit.Unspecified else drawn.letterSpacing.em,
        lineHeight = if (drawn.lineHeight == 0f) TextUnit.Unspecified else drawn.lineHeight.em,
        lineHeightStyle = if (drawn.lineHeight == 0f) null else evenly,
        textGeometricTransform = if (drawn.slanted && italic == null) TextGeometricTransform(skewX = -0.2f) else null,
        textDecoration = when {
            drawn.underline && drawn.strike -> TextDecoration.Underline + TextDecoration.LineThrough
            drawn.underline -> TextDecoration.Underline
            drawn.strike -> TextDecoration.LineThrough
            else -> null
        },
        fontFeatureSettings = if (font.ligatures && !drawn.ligatures) "'liga' 0, 'clig' 0, 'calt' 0" else null,
        shadow = drawn.shadow.takeIf { it.on }?.run {
            with(density) { Shadow(Color(color), Offset(dx.dp.toPx(), dy.dp.toPx()), blur.dp.toPx()) }
        },
    )
}

/** Extra line height goes above and below in equal parts, also on the first and last line. */
private val evenly = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** Compose adds the bold text setting to every weight. This one does not, so a weight the user picked is exact. */
@Composable
fun exactWeights(): FontFamily.Resolver {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) {
        val plain = Configuration(configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) plain.fontWeightAdjustment = 0
        val adjusted = context.createConfigurationContext(plain)
        createFontFamilyResolver(object : ContextWrapper(adjusted) {
            override fun getApplicationContext() = this // variable fonts ask this one for the setting
        })
    }
}

fun Tint.argb(colors: Colors) = when (this) {
    Tint.Text -> colors.text
    Tint.Accent -> colors.accent
    is Tint.Custom -> argb
}

@Composable
private fun EntryName(
    entry: Entry,
    letterCase: LetterCase,
    style: TextStyle,
    cell: Cell,
    onOpen: (Entry, Rect) -> Unit,
    onLongPress: (Entry, Rect) -> Unit,
) {
    val spoken = when {
        entry.mainProfile -> entry.name.takeIf { letterCase == LetterCase.UPPER } // capitals can be read out one by one
        entry.paused -> stringResource(R.string.second_copy_paused, entry.name)
        else -> stringResource(R.string.second_copy, entry.name)
    }
    val locale = LocalConfiguration.current.locales[0]
    val name = remember(entry.name, letterCase, locale) { letterCase.apply(entry.name, locale) }
    Name(
        text = if (entry.mainProfile || entry.renamed) name else "$name²",
        style = style,
        cell = cell,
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
    cell: Cell,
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
            // In columns there is room to make a very short name easier to hit
            .sizeIn(minWidth = if (cell.inColumn) 48.dp else 0.dp, minHeight = cell.height.dp),
        contentAlignment = when (cell.align) {
            Align.START, Align.SPREAD -> Alignment.CenterStart
            Align.CENTER -> Alignment.Center
            Align.END -> Alignment.CenterEnd
        },
    ) {
        val lines = when (cell.align) { // of a name that needs two
            Align.START, Align.SPREAD -> style
            Align.CENTER -> style.copy(textAlign = TextAlign.Center)
            Align.END -> style.copy(textAlign = TextAlign.End)
        }
        BasicText(text, style = lines, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Plain holder, not state: the position is only read on tap and must not cause redraws. */
internal class Place {
    var coordinates: LayoutCoordinates? = null

    fun bounds(): Rect {
        val b = coordinates?.takeIf { it.isAttached }?.boundsInWindow() ?: return Rect()
        return Rect(b.left.roundToInt(), b.top.roundToInt(), b.right.roundToInt(), b.bottom.roundToInt())
    }
}

/** Covers the screen, as Android does with a wallpaper of another shape. */
private fun DrawScope.fill(picture: Bitmap) {
    val by = maxOf(size.width / picture.width, size.height / picture.height)
    val (x, y) = (size.width - picture.width * by) / 2 to (size.height - picture.height * by) / 2
    val place = RectF(x, y, x + picture.width * by, y + picture.height * by)
    drawIntoCanvas { it.nativeCanvas.drawBitmap(picture, null, place, filtered) }
}

private val filtered = Paint(Paint.FILTER_BITMAP_FLAG)
