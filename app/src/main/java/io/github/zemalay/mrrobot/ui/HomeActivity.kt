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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.zemalay.mrrobot.BuildConfig
import io.github.zemalay.mrrobot.MrRobotApp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.LaunchResult
import io.github.zemalay.mrrobot.data.FontFile
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.launched
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.newLook
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.ui.settings.Ink
import io.github.zemalay.mrrobot.ui.settings.NameActionsPanel
import io.github.zemalay.mrrobot.ui.settings.SettingsPanel
import io.github.zemalay.mrrobot.ui.settings.Situation
import io.github.zemalay.mrrobot.ui.settings.Task
import kotlinx.coroutines.launch

class HomeActivity : ComponentActivity() {

    private val app by lazy { application as MrRobotApp }
    private val apps by lazy { app.apps }
    private val layers by viewModels<Layers>()
    private val scroll = ScrollState(0)
    private var isHome by mutableStateOf(true)
    private val askForHome = registerForActivityResult(StartActivityForResult()) { isHome = checkIsHome() }

    private val pickFont = registerForActivityResult(OpenDocument()) { it?.let(::useFont) }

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
            val (look, font) = page(wanted, saved.fonts) ?: return@setContent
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
                            wanted, newLook(phone), font, app.fonts, saved.fonts, density,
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
    private fun page(look: Look, imported: List<FontFile>): Page? {
        val last = remember { arrayOfNulls<Page>(1) }
        val id = look.base.drawn.font
        val font = app.fonts.ready[id]
        if (font != null) last[0] = Page(look, font) else LaunchedEffect(id) { app.fonts.load(id, imported) }
        return last[0]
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
            Task.PICK_FONT -> pickFont.launch(arrayOf("*/*")) // few apps know the types of font files
            Task.PICK_WALLPAPER ->
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), getString(R.string.set_wallpaper)))
        }
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_for_this, Toast.LENGTH_SHORT).show()
    }

    private fun useFont(uri: Uri) {
        lifecycleScope.launch {
            val file = app.fonts.import(uri)
            if (file == null) {
                Toast.makeText(this@HomeActivity, R.string.font_unusable, Toast.LENGTH_SHORT).show()
            } else {
                app.settings.edit { it.copy(fonts = it.fonts + file) }
                change { it.copy(base = it.base.copy(font = "imported:${file.id}")) }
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

private const val PANEL_FONT = "builtin:inter"

private val characters = listOf(
    "ABCDEFGHIJKLM", "NOPQRSTUVWXYZ", "abcdefghijklm", "nopqrstuvwxyz", "0123456789", "!@#$%^&*()_+-=", "[]{}<>?/",
    "ÁÉÍÓÚ ÀÃÕ Ç Ñ", "áéíóú ç", "0O 1lI", "-> => != >=", ">_", "./", "~/", "$ sudo",
)
