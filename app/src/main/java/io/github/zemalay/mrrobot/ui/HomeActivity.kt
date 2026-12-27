package io.github.zemalay.mrrobot.ui

import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.zemalay.mrrobot.MrRobotApp
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.LaunchResult
import kotlinx.coroutines.launch

class HomeActivity : ComponentActivity() {

    private val apps by lazy { (application as MrRobotApp).apps }
    private val scroll = ScrollState(0)
    private var isHome by mutableStateOf(true)
    private val askForHome = registerForActivityResult(StartActivityForResult()) { isHome = checkIsHome() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            BackHandler {} // home is the end of the road
            val entries by apps.entries.collectAsStateWithLifecycle()
            HomeScreen(
                entries = entries,
                palette = BlackRed,
                scroll = scroll,
                showSetHome = !isHome,
                onOpen = ::open,
                onLongPress = { entry, bounds -> report(entry, apps.openAppInfo(entry, bounds)) },
                onSetHome = ::requestHome,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        isHome = checkIsHome()
        apps.setHomeVisible(true)
    }

    override fun onStop() {
        apps.setHomeVisible(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) lifecycleScope.launch { scroll.scrollTo(0) }
    }

    private fun open(entry: Entry, bounds: Rect) {
        val animation = ActivityOptions.makeClipRevealAnimation(
            window.decorView, bounds.left, bounds.top, bounds.width(), bounds.height(),
        )
        report(entry, apps.launch(entry, bounds, animation.toBundle()))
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
