package io.github.zemalay.mrrobot.ui

import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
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
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.activity.viewModels
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.launched
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.data.Settings as Stored
import io.github.zemalay.mrrobot.fonts.IMPORTED
import io.github.zemalay.mrrobot.fonts.with
import io.github.zemalay.mrrobot.fonts.withoutFont
import io.github.zemalay.mrrobot.newLook
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.ui.settings.FontActions
import io.github.zemalay.mrrobot.ui.settings.Ink
import io.github.zemalay.mrrobot.ui.settings.NameActionsPanel
import io.github.zemalay.mrrobot.ui.settings.Section
import io.github.zemalay.mrrobot.ui.settings.SettingsPanel
import io.github.zemalay.mrrobot.ui.settings.Situation
import io.github.zemalay.mrrobot.ui.settings.Task
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class HomeActivity : ComponentActivity() {

    private val app by lazy { application as MrRobotApp }
    private val apps by lazy { app.apps }
    private val layers by viewModels<Layers>()
    private val scroll = ScrollState(0)
    private var isHome by mutableStateOf(true)
    private val askForHome = registerForActivityResult(StartActivityForResult()) { isHome = checkIsHome() }

    private val pickFont = registerForActivityResult(OpenDocument()) { it?.let(::readFont) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.PAD_ENTRIES > 0) { // measured builds only; removed from the release build
            intent.getStringExtra("settings")?.let(settingsFormat::read)?.let { wanted -> app.settings.edit { wanted } }
        }
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            BackHandler { layers.back() } // with nothing open, home is the end of the road
            val entries by apps.entries.collectAsStateWithLifecycle()
            val settings by app.settings.state.collectAsStateWithLifecycle()
            val saved = settings ?: return@setContent
            val wanted = layers.shown(saved.look)
            val (look, font) = page(wanted, saved.fonts, hasNames = entries != null) ?: return@setContent
            LaunchedEffect(Unit) { tellSkipped(saved.fonts) }
            LaunchedEffect(look.colors.background, look.bars) { applyToWindow(look) }
            HomeScreen(
                entries = entries,
                look = look,
                font = font,
                scroll = scroll,
                showSetHome = !isHome,
                covered = layers.top != Layer.None,
                samples = if (layers.characters) characters else null,
                onOpen = { entry, bounds -> if (layers.top == Layer.None) open(entry, bounds) else layers.close() },
                onLongPress = { entry, bounds -> layers.open(Layer.NameActions(entry, bounds)) },
                onSetHome = { if (layers.top == Layer.None) requestHome() else layers.close() },
                onEmpty = { layers.open(Layer.Settings()) },
                onEmptyTap = { layers.close() },
            )
            if (layers.top == Layer.None) return@setContent
            Ink.font = panelFont() ?: return@setContent
            when (val layer = layers.top) {
                Layer.None -> Unit
                is Layer.NameActions -> NameActionsPanel(
                    name = layer.entry.name,
                    onInfo = {
                        layers.close()
                        report(layer.entry, apps.openAppInfo(layer.entry, layer.bounds))
                    },
                    onSettings = { layers.open(Layer.Settings()) },
                )
                is Layer.Settings -> {
                    val phone = LocalConfiguration.current
                    val density = LocalDensity.current
                    SettingsPanel(
                        layer = layer,
                        layers = layers,
                        now = Situation(
                            wanted, saved.look, newLook(phone), font, app.fonts, saved.fonts, saved.textPresets, density,
                            samples = remember(entries) { entries.orEmpty().map { it.name }.distinct().take(3) },
                        ),
                        onChange = ::change,
                        onApply = {
                            layers.draft?.let { style -> app.settings.edit { it.copy(look = it.look.copy(base = style)) } }
                            layers.draft = null
                        },
                        onResetAll = {
                            layers.draft = null
                            app.settings.edit { it.copy(look = newLook(phone)) }
                        },
                        onTask = ::start,
                        onFont = fontActions,
                        onPresets = { edit -> app.settings.edit { it.copy(textPresets = edit(it.textPresets)) } },
                    )
                }
            }
        }
    }

    private class Page(val look: Look, val font: LoadedFont) {
        operator fun component1() = look
        operator fun component2() = font
    }

    /** The page as wanted, or as it was until the wanted font is ready: changing the font later would move names. */
    @Composable
    private fun page(look: Look, imported: List<ImportedFont>, hasNames: Boolean): Page? {
        val last = remember { arrayOfNulls<Page>(1) }
        val id = look.base.drawn.font
        val font = app.fonts.ready[id]?.takeIf { it.marked }
        if (font == null) {
            LaunchedEffect(id) { app.fonts.load(id, imported, onPage = true) }
        } else {
            last[0] = Page(look, font)
            if (id.startsWith(IMPORTED) && hasNames) LaunchedEffect(font) { watch(id) }
        }
        return last[0]
    }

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

    /** Inter, in regular or as bold as the phone's bold text setting asks. */
    @Composable
    private fun panelFont(): FontFamily? {
        val weight = automaticWeight(LocalConfiguration.current)
        val font = app.fonts.ready[PANEL_FONT]
        if (font == null) LaunchedEffect(Unit) { app.fonts.load(PANEL_FONT, emptyList()) }
        return font?.family(weight)
    }

    override fun onStart() {
        super.onStart()
        isHome = checkIsHome()
        apps.setHomeVisible(true)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Other apps and dialogs can bring the bars back
        if (hasFocus) app.settings.state.value?.let { applyToWindow(it.look) }
    }

    private fun applyToWindow(look: Look) {
        val background = look.colors.background
        if (Color.alpha(background) < 255) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(Color.BLACK.toDrawable())
        }
        WindowCompat.getInsetsController(window, window.decorView).run {
            // A mostly clear background says nothing about the wallpaper behind it; white is the safer guess
            val light = Color.alpha(background) >= 128 && Color.luminance(background) > 0.5f
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            fun set(hidden: Boolean, bars: Int) = if (hidden) hide(bars) else show(bars)
            set(look.bars.hideStatus, WindowInsetsCompat.Type.statusBars())
            set(look.bars.hideNavigation, WindowInsetsCompat.Type.navigationBars())
        }
    }

    override fun onStop() {
        apps.setHomeVisible(false)
        app.settings.flush()
        app.usage.flush()
        lifecycleScope.launch { app.fonts.passed() } // an end while out of sight is not the font's fault
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            layers.close()
            lifecycleScope.launch { scroll.scrollTo(0) }
        }
    }

    /** Text settings wait in the draft until they are applied; everything else is kept at once. */
    private fun change(edit: (Look) -> Look) {
        if (layers.comparing) return // a number field that follows what is shown, not a choice
        val saved = app.settings.state.value?.look ?: return
        val now = saved.copy(base = layers.draft ?: saved.base)
        val style = edit(now).base
        if (style != now.base) layers.draft = style.takeIf { it.drawn != saved.base.drawn }
        app.settings.edit { it.copy(look = edit(it.look).copy(base = it.look.base)) }
    }

    private fun start(task: Task) = try {
        when (task) {
            Task.PICK_WALLPAPER ->
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), getString(R.string.set_wallpaper)))
        }
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_for_this, Toast.LENGTH_SHORT).show()
    }

    private val fontActions = object : FontActions {
        override fun pick(replaces: String?) {
            layers.replacing = replaces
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
            if (font.replaces == null) change { it.copy(base = it.base.copy(font = IMPORTED + id)) }
        }

        override fun rename(id: String, name: String) = app.settings.edit { now ->
            now.copy(fonts = now.fonts.map { if (it.id == id) it.copy(name = name) else it })
        }

        override fun delete(id: String) {
            layers.top = Layer.Settings(Section.TEXT, R.string.set_font)
            edit(id) { it.withoutFont(id) }
            val base = app.settings.state.value?.look?.base ?: return
            layers.draft?.takeIf { it.font == IMPORTED + id }?.copy(font = "system:default")?.let { style ->
                layers.draft = style.takeIf { it.drawn != base.drawn }
            }
        }

        override fun tryAgain(id: String) = edit(id) { it }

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

    private fun open(entry: Entry, bounds: Rect) {
        val animation = ActivityOptions.makeClipRevealAnimation(
            window.decorView, bounds.left, bounds.top, bounds.width(), bounds.height(),
        )
        val result = apps.launch(entry, bounds, animation.toBundle())
        if (result == LaunchResult.OPENED) {
            val now = System.currentTimeMillis()
            app.usage.edit { it.launched(entry.key.encode(), now) }
        }
        report(entry, result)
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

private var toldSkipped = false // once per start of the app

private const val PANEL_FONT = "builtin:inter"

private val characters = listOf(
    "ABCDEFGHIJKLM", "NOPQRSTUVWXYZ", "abcdefghijklm", "nopqrstuvwxyz", "0123456789", "!@#$%^&*()_+-=", "[]{}<>?/",
    "ÁÉÍÓÚ ÀÃÕ Ç Ñ", "áéíóú ç", "0O 1lI", "-> => != >=", ">_", "./", "~/", "$ sudo",
)
