package io.github.zemalay.mrrobot.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.Bars
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.rules.ownName
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.model.Align
import io.github.zemalay.mrrobot.model.SortBy
import io.github.zemalay.mrrobot.rules.builtInPresets
import io.github.zemalay.mrrobot.rules.plain
import io.github.zemalay.mrrobot.ui.Layer
import io.github.zemalay.mrrobot.ui.Layers
import io.github.zemalay.mrrobot.ui.argb
import io.github.zemalay.mrrobot.ui.exactWeights
import io.github.zemalay.mrrobot.ui.nameStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Covers the lower part of the screen and leaves the page visible above it. */
@Composable
fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) = BoxWithConstraints(
    Modifier.fillMaxSize(),
) {
    val full = constraints.maxHeight
    val limit = maxOf(maxHeight * 0.55f, 320.dp)
    val statusBar = WindowInsets.statusBars
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .layout { content, room ->
                    // Above a keyboard, leave some of the page visible to see what a typed value does
                    val most = if (room.maxHeight == full) limit.roundToPx()
                    else maxOf((room.maxHeight * 0.65f).toInt(), 200.dp.roundToPx())
                    val placed = content.measure(room.copy(minHeight = 0, maxHeight = minOf(most, room.maxHeight - statusBar.getTop(this))))
                    layout(placed.width, placed.height) { placed.place(0, 0) }
                }
                .background(Ink.background)
                .drawBehind { drawLine(Ink.quiet, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
                .pointerInput(Unit) { detectTapGestures {} } // a tap beside a control must not reach the page
                .semantics { paneTitle = title }
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
                .padding(horizontal = 20.dp),
            content = content,
        )
    }
}

@Composable
private fun Title(text: String, unsaved: Boolean = false, onReset: (() -> Unit)? = null) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            ">_ $text", Modifier.weight(1f, fill = false).semantics { heading() },
            maxLines = 2, overflow = TextOverflow.Ellipsis, style = Ink.text.copy(color = Ink.red),
        )
        if (unsaved) BasicText(stringResource(R.string.unsaved), Modifier.padding(start = 12.dp), style = Ink.small)
    }
    if (onReset != null) ActionText(stringResource(R.string.reset), spoken = stringResource(R.string.reset_what, text), onClick = onReset)
}

@Composable
fun NameActionsPanel(
    entry: Entry, pinned: Boolean, hidden: Boolean, onInfo: () -> Unit, onRename: () -> Unit, onAppearance: () -> Unit,
    onPin: (Boolean) -> Unit, onHide: (Boolean) -> Unit, onSettings: () -> Unit, onUninstall: (() -> Unit)?,
) = Panel(spoken(entry)) {
    Title(entry.shown)
    Scrolling(null) {
        if (entry.renamed) BasicText(origin(entry), style = Ink.small)
        ActionText(stringResource(R.string.app_info), Modifier.fillMaxWidth(), onClick = onInfo)
        ActionText(stringResource(R.string.app_rename), Modifier.fillMaxWidth(), onClick = onRename)
        ActionText(stringResource(R.string.app_appearance), Modifier.fillMaxWidth(), onClick = onAppearance)
        ToggleRow(stringResource(R.string.app_pin), pinned, Modifier.fillMaxWidth(), onPin)
        // The menu stays open and as it is, so a second tap undoes a slip
        ToggleRow(stringResource(R.string.app_hide), hidden, Modifier.fillMaxWidth(), onHide)
        BasicText(stringResource(R.string.app_hide_about), style = Ink.small)
        ActionText(stringResource(R.string.launcher_settings), Modifier.fillMaxWidth(), onClick = onSettings)
        if (onUninstall != null) ActionText(stringResource(R.string.app_uninstall), Modifier.fillMaxWidth(), onClick = onUninstall)
    }
}

/** [onSave] gets what was typed, or nothing for the original name. */
@Composable
fun RenamePanel(entry: Entry, onSave: (String) -> Unit, onBack: () -> Unit) {
    val title = stringResource(R.string.app_rename_what, entry.shown)
    Panel(title) {
        Title(title)
        Scrolling(null) {
            val shown = remember { ownName(entry.name).orEmpty() }
            val field = rememberTextFieldState(shown, TextRange(0, shown.length))
            fun save() = onSave(field.text.toString())
            PanelField(
                field, stringResource(R.string.font_name), ImeAction.Done, ::save, onBack,
                Modifier.fillMaxWidth().heightIn(min = 48.dp).drawBehind {
                    val y = size.height - 10.dp.toPx()
                    drawLine(Ink.quiet, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                },
                InputTransformation.maxLengthTrim(Limits.NAME),
            )
            BasicText(origin(entry), style = Ink.small)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                ActionText(stringResource(R.string.save), color = Ink.red, onClick = ::save)
                ActionText(stringResource(R.string.app_original_name), enabled = entry.renamed) { onSave("") }
            }
        }
    }
}

@Composable
private fun origin(entry: Entry) =
    stringResource(if (entry.mainProfile) R.string.app_originally else R.string.app_copy_of, entry.original)

@Composable
fun SettingsPanel(
    layer: Layer.Settings,
    layers: Layers,
    now: Situation,
    onChange: ((Look) -> Look) -> Unit,
    onApply: () -> Unit,
    onResetAll: () -> Unit,
    onOffer: (Boolean) -> Unit,
    onTask: (Task) -> Unit,
    onSearchApps: () -> Unit,
    onFont: FontActions,
    onApp: AppActions,
    onBlur: (Int) -> Unit,
    onPresets: EditPresets,
    onRestore: (onlyLook: Boolean) -> Unit,
) {
    val preset = (now.presets + builtInPresets).find { it.id == layer.preset }
    val inspected = now.imported.find { it.id == layer.font }
    val name = when {
        layers.candidate != null -> stringResource(R.string.font_new)
        layers.offer != null -> stringResource(R.string.restore)
        inspected != null -> inspected.name
        preset != null -> preset.name
        layer.open == R.string.set_font || layer.open == R.string.set_preset || layer.open == R.string.set_hidden ->
            listOfNotNull(now.app?.name, stringResource(layer.open)).joinToString()
        now.app != null -> listOf(now.app.name, stringResource(R.string.app_appearance)).joinToString()
        else -> stringResource(layer.section?.title ?: R.string.settings)
    }
    val unsaved = layers.draft != null
    Panel(name) {
        val candidate = layers.candidate
        val offer = layers.offer
        val bar = candidate == null && offer == null && (layer.section?.drafted == true || unsaved)
        if (candidate != null) {
            Title(name)
            Scrolling(candidate) { NewFont(candidate, now, onAdd = { onFont.add(candidate) }, onCancel = layers::discard) }
        } else if (offer != null) {
            Title(name)
            Scrolling(offer) { RestoreScreen(offer, onAll = { onRestore(false) }, onLook = { onRestore(true) }, onCancel = layers::discard) }
        } else if (layers.folded && bar) {
            Unit
        } else if (inspected != null) {
            Title(name, unsaved)
            Scrolling(inspected.id) { FontDetails(inspected, now, layers.reading != null, onChange, onFont) }
        } else if (preset != null) {
            Title(name, unsaved)
            Scrolling(preset.id) { PresetDetails(preset, now, onChange, onDetails = { layers.top = layer.copy(preset = it) }, onPresets) }
        } else {
            Screen(name, layer, layers, now, onChange, onResetAll, onOffer, onTask, onSearchApps, onFont, onApp, onBlur, onPresets)
        }
        if (bar) DraftBar(layers, onApply)
    }
}

@Composable
private fun ColumnScope.Screen(
    name: String,
    layer: Layer.Settings,
    layers: Layers,
    now: Situation,
    onChange: ((Look) -> Look) -> Unit,
    onResetAll: () -> Unit,
    onOffer: (Boolean) -> Unit,
    onTask: (Task) -> Unit,
    onSearchApps: () -> Unit,
    onFont: FontActions,
    onApp: AppActions,
    onBlur: (Int) -> Unit,
    onPresets: EditPresets,
) {
    val unsaved = layers.draft != null
    // An app's own value is marked once, however many settings it has
    val marked = if (now.app == null) emptyList() else allSettings.filter { it.isShown(now) }.distinctBy { it.control.prop?.part }
    val row: @Composable (Setting) -> Unit = { setting ->
        key(setting.title) {
            SettingRow(
                setting, now, marks = now.app == null || setting in marked, isOpen = layer.open == setting.title, returned = layer.from?.task,
                onOpen = { layers.top = layer.copy(open = if (it) setting.title else null) }, onChange, onTask, onApp, onBlur,
            )
        }
    }
    if (layer.open == R.string.set_preset) {
        Title(name, unsaved)
        Scrolling(layer.open) { PresetList(now, onChange, onDetails = { layers.top = layer.copy(preset = it) }, onPresets) }
    } else if (layer.open == R.string.set_font) {
        val font = (allSettings.first { it.title == R.string.set_font }.control as Control.FontId).prop
        Title(name, unsaved, onReset = if (font.changed(now)) ({ onChange { font.reset(it, now) } }) else null)
        FontList(
            now, layers.reading != null, layers.fontFilter, onFilter = { layers.fontFilter = it }, onChoose = { id -> onChange { font.set(it, id) } },
            onDetails = { layers.top = layer.copy(font = it) }, onLike = onFont::like, onImport = { onFont.pick(null) },
            Modifier.weight(1f, fill = false),
        )
    } else if (layer.open == R.string.set_hidden) {
        Title(name, unsaved)
        AppList(now, layers.appFilter, { layers.appFilter = it }, onApp, Modifier.weight(1f, fill = false))
    } else if (layer.section != null) {
        val settings = allSettings.filter { it.section == layer.section }
        val changed = settings.mapNotNull { it.control.prop }.filter { it.changed(now) }
        Title(name, unsaved, onReset = if (changed.isEmpty()) null else ({ onChange { changed.fold(it) { look, prop -> prop.reset(look, now) } } }))
        // On a phone held sideways a keyboard leaves no room for it
        if (now.app != null && with(now.density) { LocalWindowInfo.current.containerSize.height.toDp() } >= 480.dp) NameSample(now, now.app.name)
        Scrolling(layer.section, layer.from?.scrolled ?: 0, onLeave = { layers.leftAt = it }) {
            if (now.app != null) BasicText(stringResource(R.string.app_appearance_about), Modifier.padding(vertical = 8.dp), style = Ink.small)
            val (more, first) = settings.filter { it.isShown(now) }.partition { it.more }
            first.forEach { row(it) }
            if (more.isNotEmpty()) {
                var open by rememberSaveable { mutableStateOf(false) }
                ActionText(stringResource(if (open) R.string.less else R.string.more), Modifier.fillMaxWidth(), color = Ink.quiet) { open = !open }
                if (open) more.forEach { row(it) }
            }
        }
    } else {
        Title(name, unsaved)
        Scrolling(null) {
            if (!now.saved.sizeOffered && !unsaved && now.drawn.byUsage == null && now.used.size >= 10) SizeOffer(onOffer)
            BasicText(stringResource(R.string.search), style = Ink.small)
            val search = layers.search
            ValueField(stringResource(R.string.search), search, KeyboardType.Text, { it == search }, Modifier.fillMaxWidth()) { layers.search = it }
            if (search.isBlank()) {
                Section.entries.forEach { SectionRow(it, now) { layers.top = Layer.Settings(it) } }
                TitleRow(stringResource(R.string.search_apps), stringResource(R.string.search_apps_about), onSearchApps)
                ResetEverything(onResetAll)
            } else {
                val texts = LocalResources.current
                val wanted = plain(search)
                val found = allSettings.filter { setting ->
                    val words = listOfNotNull(setting.section.title, setting.title, setting.about)
                    setting.isShown(now) && words.any { wanted in plain(texts.getString(it)) }
                }
                if (found.isEmpty()) BasicText(stringResource(R.string.search_nothing), Modifier.padding(vertical = 12.dp), style = Ink.text)
                found.forEach { row(it) }
            }
        }
    }
}

/** The [name] as on the page, which may not be able to scroll it clear of the panel. */
@Composable
private fun NameSample(now: Situation, name: String) = CompositionLocalProvider(LocalFontFamilyResolver provides exactWeights()) {
    val drawn = now.drawn
    val style = nameStyle(now.look, now.font)
    BasicText(
        drawn.letterCase.apply(name, LocalConfiguration.current.locales[0]),
        Modifier
            .fillMaxWidth()
            .background(Color(now.look.colors.background or (255 shl 24)))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clearAndSetSemantics {},
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = style.copy(fontSize = now.sp.coerceAtMost(40f).sp),
    )
}

/** Decides what becomes of the draft, and shows more of the page. */
@Composable
private fun DraftBar(layers: Layers, onApply: () -> Unit) = FlowRow(
    Modifier.fillMaxWidth().drawBehind { if (!layers.folded) drawLine(Ink.line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) },
    horizontalArrangement = Arrangement.SpaceBetween,
) {
    val unsaved = layers.draft != null
    val gap = Modifier.padding(end = 10.dp) // keeps large text apart
    ActionText(stringResource(R.string.apply), gap, color = Ink.red, enabled = unsaved, onClick = onApply)
    ActionText(stringResource(R.string.cancel), gap, enabled = unsaved) { layers.draft = null }
    val before = stringResource(R.string.compare_about)
    val scope = rememberCoroutineScope()
    Box(
        gap
            .heightIn(min = 48.dp)
            .then(
                if (!unsaved) Modifier.semantics { disabled() } else Modifier
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            layers.comparing = true
                            try {
                                awaitRelease()
                            } finally {
                                layers.comparing = false
                            }
                        })
                    }
                    .semantics { // a screen reader cannot hold it
                        onClick(before) {
                            scope.launch {
                                layers.comparing = true
                                delay(3_000)
                                layers.comparing = false
                            }
                            true
                        }
                    },
            )
            .semantics { role = Role.Button },
        Alignment.CenterStart,
    ) { BasicText(stringResource(R.string.compare), style = Ink.text.copy(color = if (unsaved) Ink.bright else Ink.off)) }
    ActionText(stringResource(if (layers.folded) R.string.show_panel else R.string.hide_panel), gap, spoken = stringResource(if (layers.folded) R.string.show_panel_about else R.string.hide_panel_about)) { layers.folded = !layers.folded }
    ActionText("Aa", gap.semantics { toggleableState = ToggleableState(layers.characters) }, spoken = stringResource(R.string.show_characters), color = if (layers.characters) Ink.red else Ink.bright) {
        layers.characters = !layers.characters
    }
}

/** Each screen of the panel starts at its own top, unless it is returned to: then at [start]. */
@Composable
private fun ColumnScope.Scrolling(id: Any?, start: Int = 0, onLeave: (Int) -> Unit = {}, content: @Composable ColumnScope.() -> Unit) = key(id) {
    val scroll = rememberScrollState(start)
    DisposableEffect(scroll) { onDispose { onLeave(scroll.value) } }
    Column(Modifier.weight(1f, fill = false).verticalScroll(scroll).padding(bottom = 16.dp), content = content)
}

@Composable
private fun SectionRow(section: Section, now: Situation, onOpen: () -> Unit) {
    val summary = when (section) {
        Section.LOOKS -> listOf(
            presetName(now), if (now.saved.backedUp == 0L) stringResource(R.string.backup_never) else stringResource(R.string.backup_last, date(now.saved.backedUp)),
        ).joinToString()
        Section.TEXT -> "${fontName(now.drawn.font, now.imported)}, ${sizeText(now.drawn)}"
        Section.COLORS -> now.look.colors.run {
            "${hexOf(text)}, ${hexOf(accent)}, ${if (now.look.showsWallpaper) stringResource(R.string.set_wallpaper) else hexOf(background)}"
        }
        Section.LAYOUT -> now.look.layout.run {
            val how = if (columns == 0) stringResource(R.string.columns_flowing) else pluralStringResource(R.plurals.columns, columns, columns)
            val order = if (sort == SortBy.NAME && !reversed) null else stringResource(sortNames.getValue(sort))
            listOfNotNull(how, stringResource(alignNames.getValue(if (columns > 0 && align == Align.SPREAD) Align.START else align)), order).joinToString()
        }
        Section.APPS -> stringResource(R.string.apps_summary, now.pinned().size, now.hiddenCount())
        Section.BARS -> stringResource(
            when (now.look.bars) {
                Bars(hideStatus = false, hideNavigation = false) -> R.string.bars_shown
                Bars(hideStatus = true, hideNavigation = true) -> R.string.bars_hidden
                Bars(hideStatus = true, hideNavigation = false) -> R.string.bars_status_hidden
                else -> R.string.bars_navigation_hidden
            },
        )
    }
    TitleRow(stringResource(section.title), summary, onOpen)
}

@Composable
private fun TitleRow(title: String, summary: String, onOpen: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    ActionText("$title   ", spoken = "$title, $summary", color = Ink.bright, onClick = onOpen)
    // Part of the same target for fingers; the title already speaks it
    Box(Modifier.weight(1f).pointerInput(title) { detectTapGestures { onOpen() } }.clearAndSetSemantics {}.heightIn(min = 48.dp), Alignment.CenterStart) {
        BasicText(summary, maxLines = 1, style = Ink.small)
    }
}

/** Said once, when enough has been counted to show what it does. */
@Composable
private fun SizeOffer(onAnswer: (Boolean) -> Unit) = Column(Modifier.padding(bottom = 8.dp)) {
    BasicText(stringResource(R.string.size_offer), style = Ink.text)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        ActionText(stringResource(R.string.size_offer_try), color = Ink.red) { onAnswer(true) }
        ActionText(stringResource(R.string.size_offer_no), color = Ink.quiet) { onAnswer(false) }
    }
}

@Composable
private fun ResetEverything(onReset: () -> Unit) {
    var asked by remember { mutableStateOf(false) }
    ActionText(
        stringResource(if (asked) R.string.reset_everything_sure else R.string.reset_everything),
        Modifier.fillMaxWidth(), color = if (asked) Ink.red else Ink.bright,
    ) {
        if (asked) onReset()
        asked = !asked
    }
}

@Composable
private fun SettingRow(
    setting: Setting, now: Situation, marks: Boolean, isOpen: Boolean, returned: Task?, onOpen: (Boolean) -> Unit,
    onChange: ((Look) -> Look) -> Unit, onTask: (Task) -> Unit, onApp: AppActions, onBlur: (Int) -> Unit,
) {
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(isOpen) {
        if (isOpen) {
            withFrameNanos {} // the picker needs its size first
            view.bringIntoView()
        }
    }
    Column(Modifier.bringIntoViewRequester(view).padding(bottom = 8.dp)) {
        val title = stringResource(setting.title)
        val prop = setting.control.prop
        val control = setting.control
        Row(verticalAlignment = Alignment.CenterVertically) {
            val rest = Modifier.weight(1f)
            when (control) {
                is Control.Toggle -> ToggleRow(title, control.prop.get(now.look), rest) { on -> onChange { control.prop.set(it, on) } }
                is Control.Action -> {
                    var asked by remember { mutableStateOf(false) }
                    ActionText(if (asked && control.sure != null) stringResource(control.sure) else title, rest.then(if (returned == control.task) Modifier.readFirst() else Modifier), color = if (asked) Ink.red else Ink.bright, enabled = control.enabled(now)) {
                        if (control.sure == null || asked) onTask(control.task)
                        asked = control.sure != null && !asked
                    }
                }
                is Control.ColorValue -> {
                    val argb = control.prop.get(now.look)
                    Box(Modifier.size(24.dp).background(Color(argb or (255 shl 24))).drawBehind { drawRect(Ink.quiet, style = Stroke(1.dp.toPx())) })
                    ActionText("  $title   ${hexOf(argb)}", rest, spoken = "$title, ${hexOf(argb)}") { onOpen(!isOpen) }
                }
                is Control.FontId, Control.Preset, Control.Hidden -> {
                    val value = when (control) {
                        Control.Preset -> presetName(now)
                        Control.Hidden -> "${now.hiddenCount()}"
                        else -> fontName(now.drawn.font, now.imported)
                    }
                    ActionText("$title   $value   >", rest, spoken = "$title, $value") { onOpen(true) }
                }
                is Control.Slider -> {
                    BasicText(title, rest, style = Ink.text)
                    SliderValue(title, control.current(now), control.range(now), control.step, stringResource(control.unit)) { value ->
                        onChange { control.prop.set(it, value) }
                    }
                }
                Control.Blur -> {
                    BasicText(title, rest, style = Ink.text)
                    SliderValue(title, now.percent, percents, 1f, stringResource(R.string.unit_percent)) { onBlur(it.roundToInt()) }
                }
                is Control.Choice<*>, Control.Pinned -> BasicText(title, rest, style = Ink.text)
            }
            if (prop != null && marks && now.app != null && !prop.changed(now)) {
                val inherited = stringResource(R.string.inherited)
                BasicText("   $inherited", Modifier.semantics { contentDescription = "$title, $inherited" }, style = Ink.small)
            }
            if (prop != null && marks && prop.changed(now)) {
                ActionText("   " + stringResource(R.string.reset), color = Ink.quiet, spoken = stringResource(R.string.reset_what, title)) { onChange { prop.reset(it, now) } }
            }
        }
        setting.about?.let { BasicText(stringResource(it), style = Ink.small) }
        setting.note(now)?.let { BasicText(stringResource(it), style = Ink.small) }
        setting.time(now)?.let { (text, time) -> BasicText(stringResource(text, time), style = Ink.small) }
        setting.count?.let { (text, number) -> number(now).takeIf { it > 0 }?.let { BasicText(pluralStringResource(text, it, it), style = Ink.small) } }
        val color = when (setting.title) {
            R.string.set_text_color -> now.look.colors.text
            R.string.set_own_color -> now.drawn.color.argb(now.look.colors)
            else -> null
        }
        if (color != null && hardToRead(color, now.look.colors.background)) {
            BasicText(stringResource(R.string.hard_to_read), style = Ink.small.copy(color = Ink.red))
        }
        when (control) {
            is Control.Choice<*> -> Choices(control, now, onChange)
            is Control.Slider -> SliderRow(title, control.current(now), control.range(now), control.step) { value ->
                onChange { control.prop.set(it, value) }
            }
            Control.Pinned -> PinnedApps(now, onApp)
            Control.Blur -> SliderRow(title, now.percent, percents, 1f) { onBlur(it.roundToInt()) }
            is Control.ColorValue -> if (isOpen) ColorPicker(control.prop.get(now.look), control.opacity) { value -> onChange { control.prop.set(it, value) } }
            else -> Unit
        }
    }
}

@Composable
private fun <T> Choices(control: Control.Choice<T>, now: Situation, onChange: ((Look) -> Look) -> Unit) = FlowRow(
    Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(20.dp),
) {
    val current = control.current(now)
    control.options(now).forEach { option ->
        ChoiceItem(option.label?.let { stringResource(it) } ?: "${option.value}", option.value == current) {
            onChange { control.prop.set(it, option.value) }
        }
    }
}

private val percents = 0f..100f
private val Situation.percent get() = (blur ?: 0).toFloat()

/** Only a warning, and only when the background is solid enough to judge. */
private fun hardToRead(text: Int, background: Int): Boolean {
    if (background ushr 24 < 128) return false
    return ColorUtils.calculateContrast(text, background or (255 shl 24)) < 3
}
