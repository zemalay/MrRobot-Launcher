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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.Bars
import io.github.zemalay.mrrobot.data.Colors
import io.github.zemalay.mrrobot.data.LetterCase
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.model.Tint
import io.github.zemalay.mrrobot.rules.resolve
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    entries: List<Entry>?,
    look: Look,
    font: LoadedFont,
    scroll: ScrollState,
    showSetHome: Boolean,
    covered: Boolean,
    onOpen: (Entry, Rect) -> Unit,
    onLongPress: (Entry, Rect) -> Unit,
    onSetHome: () -> Unit,
    onEmpty: () -> Unit,
    onEmptyTap: () -> Unit,
) {
    ReportDrawnWhen { entries != null }
    val style = nameStyle(look, font)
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
                Name(stringResource(R.string.set_home), style.copy(color = Color(look.colors.accent)), onClick = { onSetHome() })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                entries?.forEach { entry ->
                    key(entry.key) {
                        EntryName(entry, look.text.letterCase, style, onOpen, onLongPress)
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
private fun nameStyle(look: Look, font: LoadedFont): TextStyle {
    val density = LocalDensity.current
    val phoneBold = LocalConfiguration.current.boldText
    return remember(look, font, density, phoneBold) {
        val drawn = resolve(listOf(look.base))
        TextStyle(
            color = drawn.color.of(look.colors),
            fontFamily = font.family,
            fontWeight = FontWeight(drawn.weight?.let(font::nearest) ?: (400 + phoneBold).coerceIn(1, 1000)),
            fontSize = drawn.sp.sp,
            letterSpacing = look.text.letterSpacing.let { if (it == 0f) TextUnit.Unspecified else it.em },
            shadow = drawn.shadow.takeIf { it.on }?.run {
                with(density) { Shadow(Color(color), Offset(dx.dp.toPx(), dy.dp.toPx()), blur.dp.toPx()) }
            },
        )
    }
}

/** What the phone's bold text setting adds to a weight. */
private val Configuration.boldText: Int
    get() = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0
    else fontWeightAdjustment.takeIf { it != Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED } ?: 0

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

private fun Tint.of(colors: Colors) = when (this) {
    Tint.Text -> Color(colors.text)
    Tint.Accent -> Color(colors.accent)
    is Tint.Custom -> Color(argb)
}

@Composable
private fun EntryName(
    entry: Entry,
    letterCase: LetterCase,
    style: TextStyle,
    onOpen: (Entry, Rect) -> Unit,
    onLongPress: (Entry, Rect) -> Unit,
) {
    val spoken = when {
        entry.mainProfile -> entry.name.takeIf { letterCase == LetterCase.UPPER } // capitals can be read out one by one
        entry.paused -> stringResource(R.string.second_copy_paused, entry.name)
        else -> stringResource(R.string.second_copy, entry.name)
    }
    val locale = LocalConfiguration.current.locales[0]
    val name = remember(entry.name, letterCase, locale) {
        when (letterCase) {
            LetterCase.ORIGINAL -> entry.name
            LetterCase.LOWER -> entry.name.lowercase(locale)
            LetterCase.UPPER -> entry.name.uppercase(locale)
        }
    }
    Name(
        text = if (entry.mainProfile) name else "$name²",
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
