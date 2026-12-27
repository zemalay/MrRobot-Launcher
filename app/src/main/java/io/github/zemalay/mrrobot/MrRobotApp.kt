package io.github.zemalay.mrrobot

import android.app.Application
import io.github.zemalay.mrrobot.apps.AppRepository
import kotlinx.coroutines.MainScope

/** Wires the app together by hand; everything here lives as long as the process. */
class MrRobotApp : Application() {

    lateinit var apps: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        apps = AppRepository(this, MainScope(), BuildConfig.PAD_ENTRIES)
    }
}
