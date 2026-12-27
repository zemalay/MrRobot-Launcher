package io.github.zemalay.mrrobot

import android.app.Application
import io.github.zemalay.mrrobot.apps.AppRepository
import io.github.zemalay.mrrobot.data.JsonFile
import io.github.zemalay.mrrobot.data.JsonFormat
import io.github.zemalay.mrrobot.data.LetterCase
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.valid
import io.github.zemalay.mrrobot.ui.Fonts
import io.github.zemalay.mrrobot.ui.LoadedFont
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus

/** Wires the app together by hand; everything here lives as long as the process. */
class MrRobotApp : Application() {

    lateinit var apps: AppRepository
        private set

    val settingsFormat = JsonFormat(Settings.serializer(), emptyList(), Settings::valid)

    lateinit var settings: JsonFile<Settings>
        private set

    lateinit var usage: JsonFile<UsageLog>
        private set

    lateinit var fonts: Fonts
        private set

    /** The chosen font; null until it is ready. */
    lateinit var font: StateFlow<LoadedFont?>
        private set

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        val scope = MainScope()
        settings = JsonFile(File(noBackupFilesDir, "settings.json"), settingsFormat, Settings(), scope)
        usage = JsonFile(
            File(noBackupFilesDir, "usage.json"),
            JsonFormat(UsageLog.serializer(), emptyList(), UsageLog::valid), UsageLog(), scope,
        )
        fonts = Fonts(this)
        font = settings.state.filterNotNull()
            .map { it.look.text.copy(letterSpacing = 0f, letterCase = LetterCase.ORIGINAL) } // only the font matters
            .distinctUntilChanged()
            .mapLatest(fonts::load)
            .stateIn(scope + Dispatchers.Default, SharingStarted.Eagerly, null)
        apps = AppRepository(this, scope, BuildConfig.PAD_ENTRIES)
    }
}
