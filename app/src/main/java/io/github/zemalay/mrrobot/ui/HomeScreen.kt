package io.github.zemalay.mrrobot.ui

import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.Bars
import io.github.zemalay.mrrobot.data.Colors
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.rules.over
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    entries: List<Entry>?,
    look: Look,
    apps: Map<String, AppSettings>,
    fonts: Map<String, LoadedFont>, // every one that the look and the apps use
    sizes: Map<String, Float>, // of the apps that grow with use, in sp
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
) {
    ReportDrawnWhen { entries != null }
    val page = NameLook(nameStyle(look, fonts.getValue(look.base.drawn.font)), look.base.drawn.letterCase)
    val own = ownLooks(look, apps, fonts, sizes)
    val haptics = LocalHapticFeedback.current
    CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color(look.colors.background))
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
                .verticalScroll(scroll)
                // Inside the scroll: names pass under the system bars but start and end clear of them
                .windowInsetsPadding(pageInsets(look.bars))
                .padding(horizontal = 16.dp),
        ) {
            if (showSetHome) {
                Name(stringResource(R.string.set_home), page.style.copy(color = Color(look.colors.accent)), onClick = { onSetHome() })
            }
            val locale = LocalConfiguration.current.locales[0]
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                val shown = own[samplesOf] ?: page
                if (samples != null) samples.forEach { Name(shown.letterCase.apply(it, locale), shown.style, onClick = { onEmptyTap() }) }
                else entries?.forEach { entry ->
                    key(entry.key) {
                        val name = if (own.isEmpty()) page else own[remember { entry.key.encode() }] ?: page
                        // Names of different sizes stand on one line
                        EntryName(entry, name.letterCase, name.style, if (own.isEmpty()) Modifier else Modifier.alignByBaseline(), onOpen, onLongPress)
                    }
                }
            }
        }
    }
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
    modifier: Modifier,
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
        text = if (entry.mainProfile) name else "$name²",
        style = style,
        modifier = if (entry.paused) modifier.alpha(0.4f) else modifier,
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
        BasicText(text, style = style, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
