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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import io.github.zemalay.mrrobot.data.FontChoice
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.launched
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
            intent.getStringExtra("settings")?.let(app.settingsFormat::read)?.let { wanted -> app.settings.edit { wanted } }
        }
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            BackHandler { layers.back() } // with nothing open, home is the end of the road
            val entries by apps.entries.collectAsStateWithLifecycle()
            val settings by app.settings.state.collectAsStateWithLifecycle()
            val font by app.font.collectAsStateWithLifecycle()
            val look = settings?.look ?: return@setContent
            val shownFont = font ?: return@setContent // drawing first and changing the font later would move names
            LaunchedEffect(look.colors.background, look.bars) { applyToWindow(look) }
            HomeScreen(
                entries = entries,
                look = look,
                font = shownFont,
                scroll = scroll,
                showSetHome = !isHome,
                covered = layers.top != Layer.None,
                onOpen = { entry, bounds -> if (layers.top == Layer.None) open(entry, bounds) else layers.close() },
                onLongPress = { entry, bounds -> layers.top = Layer.NameActions(entry, bounds) },
                onSetHome = { if (layers.top == Layer.None) requestHome() else layers.close() },
                onEmpty = { layers.top = Layer.Settings() },
                onEmptyTap = { layers.close() },
            )
            when (val layer = layers.top) {
                Layer.None -> Unit
                is Layer.NameActions -> NameActionsPanel(
                    name = layer.entry.name,
                    onInfo = {
                        layers.close()
                        report(layer.entry, apps.openAppInfo(layer.entry, layer.bounds))
                    },
                    onSettings = { layers.top = Layer.Settings() },
                )
                is Layer.Settings -> SettingsPanel(
                    layer = layer,
                    search = layers.search,
                    now = Situation(look, shownFont, app.fonts),
                    onSearch = { layers.search = it },
                    onGo = { layers.top = it },
                    onChange = ::change,
                    onTask = ::start,
                )
            }
        }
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

    private fun change(edit: (Look) -> Look) = app.settings.edit { it.copy(look = edit(it.look)) }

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
                change { it.copy(text = it.text.copy(font = FontChoice.FILE, fontFile = file)) }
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
