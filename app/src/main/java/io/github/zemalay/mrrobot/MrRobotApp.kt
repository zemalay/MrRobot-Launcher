package io.github.zemalay.mrrobot

import android.app.Application
import android.content.res.Configuration
import io.github.zemalay.mrrobot.apps.AppRepository
import io.github.zemalay.mrrobot.data.JsonFile
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.data.usageFormat
import io.github.zemalay.mrrobot.rules.over
import io.github.zemalay.mrrobot.ui.Backups
import io.github.zemalay.mrrobot.ui.Fonts
import io.github.zemalay.mrrobot.ui.Wallpaper
import io.github.zemalay.mrrobot.ui.boldText
import java.io.File
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Wires the app together by hand; everything here lives as long as the process. */
class MrRobotApp : Application() {

    lateinit var apps: AppRepository
        private set

    lateinit var settings: JsonFile<Settings>
        private set

    lateinit var usage: JsonFile<UsageLog>
        private set

    lateinit var fonts: Fonts
        private set

    lateinit var wallpaper: Wallpaper
        private set

    lateinit var backups: Backups
        private set

    override fun onCreate() {
        super.onCreate()
        val scope = MainScope()
        settings = JsonFile(File(noBackupFilesDir, "settings.json"), settingsFormat, Settings(), scope, Settings(firstLook()))
        usage = JsonFile(File(noBackupFilesDir, "usage.json"), usageFormat, UsageLog(), scope)
        fonts = Fonts(this)
        wallpaper = Wallpaper(this, settings, scope)
        backups = Backups(this, settings, usage, fonts, { apps }, scope)
        // Early and in the background: the page waits for its font
        scope.launch {
            val now = settings.state.filterNotNull().first()
            val page = now.look.base
            fonts.load(listOf(page) + now.apps.values.map { it.style.over(page) }, now.fonts, mayTidy = settings.intact)
        }
        apps = AppRepository(this, scope, BuildConfig.PAD_ENTRIES, usage.state, settings.state)
    }

    /** Used while there is no settings file. Before 0.3.0 none was written until something was changed. */
    private fun firstLook() =
        if (File(noBackupFilesDir, "names").exists()) Look.beforeTypography else newLook(resources.configuration)
}

/** What a new install shows and what "reset" returns to. The phone's bold text setting decides over our own weight. */
fun newLook(phone: Configuration) = Look().let { if (phone.boldText > 0) it.copy(base = it.base.copy(weight = null)) else it }
