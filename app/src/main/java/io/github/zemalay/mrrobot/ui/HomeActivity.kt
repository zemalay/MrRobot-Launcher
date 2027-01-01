package io.github.zemalay.mrrobot.ui

import android.app.ActivityOptions
import android.app.SearchManager
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.activity.viewModels
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import io.github.zemalay.mrrobot.BuildConfig
import io.github.zemalay.mrrobot.MrRobotApp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.LaunchResult
import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.Crop
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.forgotten
import io.github.zemalay.mrrobot.data.launched
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.data.usageFormat
import io.github.zemalay.mrrobot.data.Settings as Stored
import io.github.zemalay.mrrobot.fonts.IMPORTED
import io.github.zemalay.mrrobot.fonts.with
import io.github.zemalay.mrrobot.fonts.withoutFont
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.SortBy
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.newLook
import io.github.zemalay.mrrobot.prompt.AppIndex
import io.github.zemalay.mrrobot.prompt.Result
import io.github.zemalay.mrrobot.prompt.results
import io.github.zemalay.mrrobot.rules.Arranged
import io.github.zemalay.mrrobot.rules.arrange
import io.github.zemalay.mrrobot.rules.byUsage
import io.github.zemalay.mrrobot.rules.changed
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.rules.hide
import io.github.zemalay.mrrobot.rules.needsRanks
import io.github.zemalay.mrrobot.rules.over
import io.github.zemalay.mrrobot.rules.pin
import io.github.zemalay.mrrobot.rules.rename
import io.github.zemalay.mrrobot.rules.sizes
import io.github.zemalay.mrrobot.rules.styled
import io.github.zemalay.mrrobot.rules.swapPins
import io.github.zemalay.mrrobot.ui.settings.AppActions
import io.github.zemalay.mrrobot.ui.settings.FontActions
import io.github.zemalay.mrrobot.ui.settings.Ink
import io.github.zemalay.mrrobot.ui.settings.NameActionsPanel
import io.github.zemalay.mrrobot.ui.settings.OwnStyle
import io.github.zemalay.mrrobot.ui.settings.RenamePanel
import io.github.zemalay.mrrobot.ui.settings.Section
import io.github.zemalay.mrrobot.ui.settings.SettingsPanel
import io.github.zemalay.mrrobot.ui.settings.Situation
import io.github.zemalay.mrrobot.ui.settings.Task
import io.github.zemalay.mrrobot.ui.settings.withWallpaper
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeActivity : ComponentActivity() {

    private val app by lazy { application as MrRobotApp }
    private val apps by lazy { app.apps }
    private val layers by viewModels<Layers>()
    private val scroll = ScrollState(0)
    private val names = NamesState()
    private var isHome by mutableStateOf(true)
    private var follow by mutableStateOf<Layer.NameActions?>(null) // the app whose name has just moved
    private val askForHome = registerForActivityResult(StartActivityForResult()) { isHome = checkIsHome() }

    private val pickPicture = registerForActivityResult(PickVisualMedia()) { it?.let(::readPicture) }

    private val pickFont = registerForActivityResult(OpenDocument()) { it?.let(::readFont) }

    private val saveBackup = registerForActivityResult(CreateDocument("application/zip")) { it?.let(app.backups::save) }

    private val openBackup = registerForActivityResult(OpenDocument()) { it?.let(::readBackup) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.PAD_ENTRIES > 0) { // measured builds only; removed from the release build
            intent.getStringExtra("settings")?.let(settingsFormat::read)?.let { wanted -> app.settings.edit { wanted } }
            intent.getStringExtra("usage")?.let(usageFormat::read)?.let { wanted -> app.usage.edit { wanted } }
        }
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            BackHandler { layers.back() } // with nothing open, home is the end of the road
            val entries by apps.entries.collectAsStateWithLifecycle()
            val settings by app.settings.state.collectAsStateWithLifecycle()
            val saved = settings ?: return@setContent
            val wanted = layers.shown(saved)
            val ranks = apps.ranks
            val used = ranks?.counted
            val waits = wanted.look.run { base.size is Size.ByUsage || layout.sort.needsRanks(layout.reversed) }
            val page = page(wanted, hasNames = entries != null && (ranks != null || !waits)) ?: return@setContent
            val look = page.look
            val (sort, reversed) = look.layout.run { sort to reversed }
            val last = remember { arrayOfNulls<Arranged>(1) }
            val arranged = remember(entries, saved.hidden, saved.pinned, sort, reversed, ranks) {
                val new = entries?.let { arrange(it, saved.hidden, saved.pinned, sort, reversed, ranks) }
                if (new != last[0]) last[0] = new // otherwise the names have nothing to redraw, as after most returns
                last[0]
            }
            val current = rememberUpdatedState(arranged)
            // Null until the use is known: names that grow later would move the others
            val sizes = remember(page, used) { if (page.look.base.size is Size.ByUsage) used?.let { sizes(page.look.base, page.apps, it) } else emptyMap() }
            LaunchedEffect(Unit) { tellSkipped(saved.fonts) }
            val framing = layers.top is Layer.Framing
            LaunchedEffect(look.colors.background, look.bars, framing) { applyToWindow(look) }
            LaunchedEffect(inSettings) {
                if (inSettings) app.backups.refresh()
                if (inSettings) app.wallpaper.refresh() else app.wallpaper.finish()
            }
            HomeScreen(
                entries = arranged?.names.takeIf { sizes != null },
                pinned = arranged?.pinned ?: 0,
                look = look,
                behind = { app.wallpaper.preview },
                apps = page.apps,
                fonts = page.fonts,
                sizes = sizes.orEmpty(),
                names = names,
                scroll = scroll,
                showSetHome = !isHome,
                covered = layers.top != Layer.None,
                samples = if (layers.characters) characters else null,
                samplesOf = layers.target,
                onOpen = { entry, bounds ->
                    if (layers.top == Layer.None) open(entry, bounds) else layers.close()
                },
                onLongPress = { entry, bounds -> layers.open(Layer.NameActions(entry, bounds, scroll.value, topOf(entry, current.value))) },
                onSetHome = { if (layers.top == Layer.None) requestHome() else layers.close() },
                onEmpty = { layers.open(Layer.Settings()) },
                onEmptyTap = { layers.close() },
                onSwipeRight = { if (layers.top == Layer.None) layers.open(Layer.Prompt) },
            )
            var index by remember { mutableStateOf<AppIndex?>(null) }
            if (arranged != null) LaunchedEffect(entries) { // the search should not have to wait for these
                delay(500)
                app.fonts.load(PANEL_FONT, emptyList())
                index = withContext(Dispatchers.Default) { AppIndex(entries.orEmpty()) }
            }
            follow?.let { name ->
                LaunchedEffect(name) {
                    repeat(2) { withFrameNanos {} } // the page has to place its names first
                    bringUp(name, current.value)
                    follow = null
                }
            }
            if (layers.top == Layer.None) return@setContent
            Ink.font = panelFont() ?: return@setContent
            when (val layer = layers.top) {
                Layer.None -> Unit
                Layer.Prompt -> {
                    val names = index
                    val ready = remember(entries, names) { names?.takeIf { it.apps === entries } ?: AppIndex(entries.orEmpty()) }
                    val used = remember(ranks) { ranks?.of(SortBy.USE, reversed = false).orEmpty() }
                    PromptPanel(
                        layers.typed,
                        find = remember(ready, used, saved.hidden) { { ready.results(it, used, saved.hidden) } },
                        onChoose = ::choose,
                        onBack = layers::back,
                        onMenu = { result, bounds -> layers.open(Layer.NameActions(result.entry, bounds, scroll.value, top = null)) },
                    )
                    CloseBeforeKeyboard()
                }
                is Layer.NameActions -> NameActionsPanel(
                    entry = layer.entry,
                    pinned = layer.entry.key.encode() in saved.pinned,
                    hidden = layer.entry.key.encode() in saved.hidden,
                    onInfo = {
                        layers.close()
                        report(layer.entry, apps.openAppInfo(layer.entry, layer.bounds))
                    },
                    onRename = { layers.top = Layer.Rename(layer) },
                    onAppearance = {
                        layers.open(Layer.Settings(Section.TEXT, app = layer))
                        bringUp(layer, arranged)
                    },
                    onPin = { appActions.pin(layer.entry.key.encode(), it) },
                    onHide = { appActions.hide(layer.entry.key.encode(), it) },
                    onSettings = { layers.open(Layer.Settings()) },
                    onUninstall = remember(layer.entry.key) { apps.uninstall(layer.entry) }?.let { { uninstall(it) } },
                )
                is Layer.Rename -> {
                    RenamePanel(layer.menu.entry, onSave = { rename(layer.menu, it) }, onBack = layers::back)
                    CloseBeforeKeyboard()
                }
                is Layer.Framing -> FramingScreen(
                    layer.picture, remember { app.wallpaper.screen }, layers.crop, onCrop = { layers.crop = it(layers.crop) },
                    onUse = {
                        app.wallpaper.use(layer.picture, layers.crop, layer.isNew)
                        layers.back()
                    },
                    onCancel = layers::back,
                )
                is Layer.Settings -> {
                    val phone = LocalConfiguration.current
                    val density = LocalDensity.current
                    val target = layers.target
                    val use by app.usage.state.collectAsStateWithLifecycle()
                    val own = layer.app?.entry?.let { OwnStyle(it.key.encode(), it.name, wanted.apps[it.key.encode()]?.style.asShown(wanted.look)) }
                    val seen = if (own == null) wanted.look else wanted.look.copy(base = own.style.over(wanted.look.base))
                    SettingsPanel(
                        layer = layer,
                        layers = layers,
                        now = Situation(
                            seen, saved, newLook(phone), own, automaticWeight(phone),
                            app.fonts.ready[seen.base.drawn.font] ?: page.fonts.getValue(look.base.drawn.font), app.fonts, density,
                            used = used.orEmpty(), installed = entries.orEmpty(), use = use ?: UsageLog(), sp = own?.let { sizes?.get(it.key) } ?: seen.base.drawn.sp,
                            twoLines = if (layers.characters) 0 else names.broken, // not of the letters shown instead
                            blur = app.wallpaper.current?.blur,
                            undoTo = app.backups.undoTo, busy = app.backups.busy, opening = layers.opening != null,
                            samples = remember(arranged) { arranged?.names.orEmpty().map { it.name }.distinct().take(3) },
                        ),
                        onChange = { change(target, it) }, // a field that is left as the panel closes still means this one
                        onApply = {
                            layers.draft?.let { draft ->
                                if (draft.style.size is Size.ByUsage) app.settings.edit { it.copy(sizeOffered = true) }
                                app.settings.edit { it.with(target, draft) }
                            }
                            layers.draft = null
                        },
                        onResetAll = {
                            layers.dropDrafts()
                            app.settings.edit { it.copy(look = newLook(phone), apps = emptyMap(), pinned = emptyList()) }
                        },
                        onOffer = { accepted ->
                            app.settings.edit { it.copy(sizeOffered = true) }
                            if (accepted) {
                                layers.open(Layer.Settings(Section.TEXT))
                                change(null) { it.copy(base = it.base.byUsage(true)) }
                            }
                        },
                        onTask = { start(it, target) },
                        onSearchApps = { layers.open(Layer.Prompt) },
                        onFont = fontActions,
                        onApp = appActions,
                        onBlur = app.wallpaper::blur,
                        onPresets = { edit -> app.settings.edit { it.copy(textPresets = edit(it.textPresets)) } },
                        onRestore = ::restore,
                    )
                }
            }
        }
    }

    private data class Page(val look: Look, val apps: Map<String, AppSettings>, val fonts: Map<String, LoadedFont>)

    /** The page as wanted, or as it was until the wanted fonts are ready: changing a font later would move names. */
    @Composable
    private fun page(wanted: Stored, hasNames: Boolean): Page? {
        val last = remember { arrayOfNulls<Page>(1) }
        val ids = remember(wanted.look.base, wanted.apps) {
            setOf(wanted.look.base.drawn.font) + wanted.apps.values.mapNotNull { it.style.font }
        }
        val fonts = buildMap { ids.forEach { id -> app.fonts.ready[id]?.takeIf { it.marked }?.let { put(id, it) } } }
        val missing = ids - fonts.keys
        if (missing.isNotEmpty()) {
            LaunchedEffect(missing) { missing.forEach { app.fonts.load(it, wanted.fonts, onPage = true) } }
        } else {
            val now = Page(wanted.look, wanted.apps, fonts)
            if (now != last[0]) last[0] = now // otherwise the names have nothing to redraw
            if (hasNames) ids.filter { it.startsWith(IMPORTED) }.forEach { id -> key(id) { LaunchedEffect(fonts[id]) { watch(id) } } }
        }
        return last[0]
    }

    /** Scrolls a name that the panel would cover into the part of the page that stays visible. */
    private fun bringUp(name: Layer.NameActions, page: Arranged?) {
        if (page?.names?.any { it.key == name.entry.key } != true) return // hidden meanwhile
        val height = window.decorView.height
        if (name.top == null) {
            val top = topOf(name.entry, page)
            if (top - scroll.value !in 0..(height * 0.35f).toInt()) lifecycleScope.launch { scroll.scrollTo((top - height * 0.25f).toInt()) }
            return
        }
        val lower = topOf(name.entry, page) - name.top // by a draft of the layout that is no longer shown
        val moved = scroll.value - name.scrolled - lower
        if (name.bounds.top - moved > 0 && name.bounds.bottom - moved < height * 0.4f) return
        lifecycleScope.launch { scroll.scrollTo((name.scrolled + lower + name.bounds.top - height * 0.25f).toInt()) }
    }

    private fun topOf(entry: Entry, page: Arranged?) = names.top(page?.names.orEmpty().indexOfFirst { it.key == entry.key }) ?: 0

    private suspend fun tellSkipped(imported: List<ImportedFont>) {
        if (toldSkipped) return
        toldSkipped = true
        val skipped = app.fonts.newlySkipped()
        val names = imported.filter { it.id in skipped }.joinToString { it.name }
        if (names.isNotEmpty()) Toast.makeText(this, getString(R.string.font_skipped_now, names), Toast.LENGTH_LONG).show()
    }

    /** Notes that the page could be drawn with this font. */
    private suspend fun watch(id: String) {
        repeat(2) { withFrameNanos {} }
        delay(500) // the drawing itself happens a little later, on another thread
        app.fonts.passed(id)
    }

    /** Inter, in medium or as bold as the phone's bold text setting asks. */
    @Composable
    private fun panelFont(): FontFamily? {
        val weight = maxOf(PANEL_WEIGHT, automaticWeight(LocalConfiguration.current))
        val font = app.fonts.ready[PANEL_FONT]
        if (font == null) LaunchedEffect(Unit) { app.fonts.load(PANEL_FONT, emptyList()) }
        return font?.family(weight)
    }

    /** Android would use the first back only for the keyboard. Where it still sends back as a key, the field sees to it. */
    @Composable
    private fun CloseBeforeKeyboard() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        DisposableEffect(Unit) {
            val close = OnBackInvokedCallback { layers.back() }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, close)
            onDispose { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(close) }
        }
    }

    override fun onStart() {
        super.onStart()
        isHome = checkIsHome()
        apps.setHomeVisible(true)
    }

    override fun onResume() {
        super.onResume()
        if (inSettings) app.wallpaper.refresh() // it may have been changed elsewhere
        val before = layers.wallpaperBefore ?: return
        layers.wallpaperBefore = null
        if (app.wallpaper.number != before) app.settings.edit { it.copy(look = it.look.withWallpaper(true)) }
    }

    private val inSettings get() = layers.top is Layer.Settings || layers.top is Layer.Framing

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Other apps and dialogs can bring the bars back
        if (hasFocus) app.settings.state.value?.let { applyToWindow(it.look) }
    }

    private fun applyToWindow(look: Look) {
        val background = look.colors.background
        // Also when the page hides it: this is how Android knows a home page. Otherwise it may slide
        // pages and apps sideways, as between two apps, whatever animation was asked for.
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable((if (Color.alpha(background) < 255) Color.TRANSPARENT else Color.BLACK).toDrawable())
        WindowCompat.getInsetsController(window, window.decorView).run {
            // A mostly clear background says nothing about the wallpaper behind it; white is the safer guess
            val light = Color.alpha(background) >= 128 && Color.luminance(background) > 0.5f
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            fun set(hidden: Boolean, bars: Int) = if (hidden) hide(bars) else show(bars)
            val all = layers.top is Layer.Framing
            set(all || look.bars.hideStatus, WindowInsetsCompat.Type.statusBars())
            set(all || look.bars.hideNavigation, WindowInsetsCompat.Type.navigationBars())
        }
    }

    override fun onStop() {
        app.wallpaper.setNow()
        val order = order()
        apps.setHomeVisible(false, recreated = isChangingConfigurations)
        if (order() != order) scroll.dispatchRawDelta(-scroll.value.toFloat()) // other names stand here now
        app.settings.flush()
        app.usage.flush()
        lifecycleScope.launch { app.fonts.passed() } // an end while out of sight is not the font's fault
        super.onStop()
    }

    /** The order of the names if it follows use, which can change with every opening. */
    private fun order() = app.settings.state.value?.look?.layout?.run {
        if (sort == SortBy.USE || sort == SortBy.LAST_OPENED) apps.ranks?.of(sort, reversed) else null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            layers.close()
            lifecycleScope.launch { scroll.scrollTo(0) }
        }
    }

    /** Text and layout wait in the draft until they are applied; everything else is kept at once. */
    private fun change(target: String?, edit: (Look) -> Look) {
        if (layers.comparing) return // a number field that follows what is shown, not a choice
        val stored = app.settings.state.value ?: return
        val saved = stored.look
        target?.let { key ->
            val old = stored.apps[key]?.style ?: Style()
            val style = (layers.draftOf(key)?.style ?: old).changed(saved.base) { edit(saved.copy(base = it)).base }
            layers.setDraft(key, Draft(style).takeIf { style != old })
            return
        }
        val draft = layers.draftOf(null) ?: Draft(saved.base, saved.layout)
        val new = edit(saved.copy(base = draft.style, layout = draft.layout ?: saved.layout)).let { Draft(it.base, it.layout) }
        if (new != draft) layers.setDraft(null, new.takeIf { !it.sameAs(saved) })
        app.settings.edit { it.copy(look = edit(it.look).copy(base = it.look.base, layout = it.look.layout)) }
    }

    private fun rename(menu: Layer.NameActions, typed: String) {
        app.settings.edit { it.rename(menu.entry, typed) }
        apps.rename()
        val entry = apps.entries.value?.find { it.key == menu.entry.key } ?: menu.entry
        layers.top = menu.copy(entry = entry)
        if (entry.name != menu.entry.name) follow = menu.copy(entry = entry, top = null)
    }

    /** Android asks before it removes anything. */
    private fun uninstall(request: Intent) {
        layers.close()
        try {
            startActivity(request)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_for_this, Toast.LENGTH_SHORT).show()
        }
    }

    /** [target] is the app whose settings are open. */
    private fun start(task: Task, target: String?) = try {
        when (task) {
            Task.PICK_PICTURE ->
                if (app.wallpaper.allowed) pickPicture.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                else Toast.makeText(this, R.string.wallpaper_locked, Toast.LENGTH_LONG).show()
            Task.FRAME_PICTURE -> frameAgain()
            Task.PICK_LIVE -> {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                layers.wallpaperBefore = app.wallpaper.number
            }
            Task.FORGET_USE -> {
                val now = System.currentTimeMillis()
                app.usage.edit { if (target != null) it.forgotten(target, now) else UsageLog(trackingSince = now) }
                apps.rank()
            }
            Task.ORIGINAL_NAMES -> {
                app.settings.edit { it.copy(names = emptyMap()) }
                apps.rename()
            }
            Task.SAVE_BACKUP -> saveBackup.launch("mrrobot-backup-${LocalDate.now()}.zip")
            Task.OPEN_BACKUP -> openBackup.launch(arrayOf("*/*")) // file apps disagree about the type of ZIP files
            Task.UNDO_RESTORE -> app.backups.undo(layers::dropDrafts)
        }
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_for_this, Toast.LENGTH_SHORT).show()
    }

    private val appActions = object : AppActions {
        override fun hide(key: String, on: Boolean) = app.settings.edit { it.hide(key, on) }
        override fun pin(key: String, on: Boolean) = app.settings.edit { it.pin(key, on) }
        override fun swapPins(one: String, other: String) = app.settings.edit { it.swapPins(one, other) }
        override fun showAll() = app.settings.edit { it.copy(hidden = emptySet()) }
        override fun open(entry: Entry) {
            window.decorView.run { open(entry, Rect(0, height / 2, width, height)) }
        }
    }

    private val fontActions = object : FontActions {
        override fun pick(replaces: String?) {
            layers.replacing = replaces
            layers.pickedFor = (layers.top as? Layer.Settings)?.app
            try {
                pickFont.launch(arrayOf("*/*")) // few apps know the types of font files
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this@HomeActivity, R.string.no_app_for_this, Toast.LENGTH_SHORT).show()
            }
        }

        override fun add(font: Candidate) {
            fun List<ImportedFont>.added() = with(font.facts.family, font.name, font.file, font.replaces)
            val id = fonts.added().second
            layers.accept()
            edit(id) { it.copy(fonts = it.fonts.added().first) }
            // The page shows it as a draft. One that takes the place of another is chosen where that was.
            if (font.replaces == null) change(layers.target) { it.copy(base = it.base.copy(font = IMPORTED + id)) }
        }

        override fun rename(id: String, name: String) = app.settings.edit { now ->
            now.copy(fonts = now.fonts.map { if (it.id == id) it.copy(name = name) else it })
        }

        override fun delete(id: String) {
            (layers.top as? Layer.Settings)?.let { layers.top = it.copy(font = null) }
            edit(id) { it.withoutFont(id) }
            app.settings.state.value?.let { layers.dropFont(IMPORTED + id, it) }
        }

        override fun tryAgain(id: String) = edit(id) { it }

        override fun like(styleId: String, on: Boolean) =
            app.settings.edit { it.copy(favorites = if (on) it.favorites + styleId else it.favorites - styleId) }

        private val fonts get() = app.settings.state.value?.fonts.orEmpty()

        private fun edit(id: String, change: (Stored) -> Stored) {
            val before = fonts
            app.settings.edit(change)
            val after = fonts
            val app = app
            layers.viewModelScope.launch {
                app.fonts.renew(id)
                if (app.settings.save()) app.fonts.delete(before, after) // or the next start does it
            }
        }
    }

    /** Goes on when the activity is recreated. */
    private fun readFont(uri: Uri) {
        val (app, layers) = app to layers
        layers.reading = layers.viewModelScope.launch {
            try {
                layers.offer(app.fonts.import(uri, app.settings.state.value?.fonts.orEmpty(), layers.replacing))
            } catch (e: Refusal) {
                Toast.makeText(app, app.getString(e.why, e.of), Toast.LENGTH_LONG).show()
                layers.reading = null
            }
        }
    }

    /** Goes on when the activity is recreated, as with fonts. */
    private fun readBackup(uri: Uri) {
        val (app, layers) = app to layers
        layers.opening = layers.viewModelScope.launch {
            try {
                layers.offer(app.backups.open(uri))
            } catch (e: Refusal) {
                Toast.makeText(app, app.getString(e.why, e.of), Toast.LENGTH_LONG).show()
                layers.opening = null
            }
        }
    }

    private fun restore(onlyLook: Boolean) {
        layers.handOver()?.let { app.backups.restore(it, onlyLook, layers::dropDrafts) }
    }

    /** Goes on when the activity is recreated, as with fonts. */
    private fun readPicture(uri: Uri) {
        val (app, layers) = app to layers
        layers.picking = layers.viewModelScope.launch {
            try {
                layers.frame(app.wallpaper.read(uri), Crop(), isNew = true)
            } catch (e: Refusal) {
                Toast.makeText(app, e.why, Toast.LENGTH_LONG).show()
                layers.picking = null
            }
        }
    }

    private fun frameAgain() {
        val (app, layers) = app to layers
        if (layers.picking != null) return
        layers.picking = layers.viewModelScope.launch {
            val picture = app.wallpaper.stored()
            val crop = app.wallpaper.current?.crop // of that picture, once it is set
            if (crop != null && picture != null) return@launch layers.frame(picture, crop, isNew = false)
            Toast.makeText(app, R.string.picture_unreadable, Toast.LENGTH_LONG).show()
            layers.picking = null
        }
    }

    private fun choose(result: Result, bounds: Rect) {
        when (result) {
            is Result.App -> if (open(result.entry, bounds)) layers.close()
            is Result.Setting -> {
                layers.open(Layer.Settings())
                layers.search = result.words
            }
            is Result.Sum -> {
                getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, result.value))
                // Later versions say it themselves
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(this, R.string.prompt_copied, Toast.LENGTH_SHORT).show()
                layers.close()
            }
            is Result.Web -> try {
                val search = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, result.words)
                startActivity(search.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                layers.close()
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.no_app_for_this, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Whether it opened. */
    private fun open(entry: Entry, bounds: Rect): Boolean {
        val animation = ActivityOptions.makeClipRevealAnimation(
            window.decorView, bounds.left, bounds.top, bounds.width(), bounds.height(),
        )
        val result = apps.launch(entry, bounds, animation.toBundle())
        if (result == LaunchResult.OPENED) {
            val now = System.currentTimeMillis()
            app.usage.edit { it.launched(entry.key.encode(), now) }
        }
        report(entry, result)
        return result == LaunchResult.OPENED
    }

    private fun report(entry: Entry, result: LaunchResult) {
        val message = when (result) {
            LaunchResult.OPENED -> return
            LaunchResult.PROFILE_REQUESTED -> getString(R.string.profile_starting)
            LaunchResult.PROFILE_UNAVAILABLE -> getString(R.string.profile_off)
            LaunchResult.FAILED -> getString(R.string.cannot_open, entry.name)
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun checkIsHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
        }
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val current = packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
        return current?.activityInfo?.packageName == packageName
    }

    private fun requestHome() {
        val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
        try {
            askForHome.launch(request)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_home_settings, Toast.LENGTH_SHORT).show()
        }
    }
}

/** Ignoring use means nothing on a page with one size: there the app just follows the page. */
private fun Style?.asShown(page: Look) =
    this?.let { if (it.size == Size.NoUsage && page.base.size !is Size.ByUsage) it.copy(size = null) else it } ?: Style()

private var toldSkipped = false // once per start of the app

private const val PANEL_FONT = "builtin:inter"
private const val PANEL_WEIGHT = 500

private val characters = listOf(
    "ABCDEFGHIJKLM", "NOPQRSTUVWXYZ", "abcdefghijklm", "nopqrstuvwxyz", "0123456789", "!@#$%^&*()_+-=", "[]{}<>?/",
    "ÁÉÍÓÚ ÀÃÕ Ç Ñ", "áéíóú ç", "0O 1lI", "-> => != >=", ">_", "./", "~/", "$ sudo",
)
