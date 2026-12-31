package io.github.zemalay.mrrobot.apps

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import io.github.zemalay.mrrobot.data.Profiles
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.rules.Ranks
import io.github.zemalay.mrrobot.rules.aToZ
import io.github.zemalay.mrrobot.rules.named
import io.github.zemalay.mrrobot.rules.ranks
import io.github.zemalay.mrrobot.rules.renamed
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The installed apps of every profile, A to Z, kept current for the life of the process. */
class AppRepository(
    context: Context, scope: CoroutineScope, private val padTo: Int,
    private val usage: StateFlow<UsageLog?>, private val settings: StateFlow<Settings?>,
) {


    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    private val ownPackage = context.packageName
    private val saved = SavedNames(File(context.noBackupFilesDir, "names"))

    private val _entries = MutableStateFlow<List<Entry>?>(null)

    /** Null until the first load. */
    val entries: StateFlow<List<Entry>?> = _entries.asStateFlow()

    /** The orders of the apps. Null until known. Sizes and places follow them, so they change only out of sight. */
    var ranks by mutableStateOf<Ranks?>(null)
        private set

    private val reloads = Channel<Unit>(Channel.CONFLATED)
    private val lock = Any()
    private var homesVisible = 0 // two home activities can overlap briefly
    private var loadedOnce = false
    private var pending: List<Entry>? = null

    init {
        launcherApps.registerCallback(object : LauncherApps.Callback() {
            override fun onPackageAdded(pkg: String, user: UserHandle) = reload()
            override fun onPackageRemoved(pkg: String, user: UserHandle) = reload()
            override fun onPackageChanged(pkg: String, user: UserHandle) = reload()
            override fun onPackagesAvailable(pkgs: Array<String>, user: UserHandle, replacing: Boolean) = reload()
            override fun onPackagesUnavailable(pkgs: Array<String>, user: UserHandle, replacing: Boolean) = reload()
            override fun onPackagesSuspended(pkgs: Array<String>, user: UserHandle) = reload()
            override fun onPackagesUnsuspended(pkgs: Array<String>, user: UserHandle) = reload()
        })
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = reload()
            },
            IntentFilter().apply { SYSTEM_CHANGES.forEach(::addAction) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        reload()
        scope.launch {
            usage.first { it != null }
            settings.first { it != null }
            synchronized(lock) { if (ranks == null) rank() }
        }
        scope.launch(Dispatchers.Default) {
            settings.first { it != null } // or the first page would show original names for a moment
            attempt(::restore)?.let { publish(it, real = false) }
            for (request in reloads) {
                val fresh = attempt(::load)
                if (fresh == null) {
                    delay(RETRY_MS)
                    reload()
                    continue
                }
                publish(fresh, real = true)
                save(fresh)
                delay(RELOAD_GAP_MS) // requests arriving meanwhile merge into one
            }
        }
    }

    /** A home app that crashes here would crash again on every restart, so nothing may escape. */
    private fun <T> attempt(work: () -> T?): T? = try {
        work()
    } catch (e: RuntimeException) {
        Log.e("MrRobot", "Loading apps failed", e)
        null
    }

    private fun reload() {
        reloads.trySend(Unit)
    }

    /**
     * While home is visible only removals show; the rest waits, so names never move under a finger.
     * [recreated] means that it is back in a moment, as after a switch to the dark theme.
     */
    fun setHomeVisible(visible: Boolean, recreated: Boolean = false) = synchronized(lock) {
        homesVisible = (homesVisible + if (visible) 1 else -1).coerceAtLeast(0)
        if (homesVisible == 0 && !recreated) {
            pending?.let {
                _entries.value = it
                pending = null
            }
            rank()
        }
    }

    /** Puts the apps in their orders, also in sight of the user, who asked for it. */
    fun rank(): Unit = synchronized(lock) {
        val installed = _entries.value
        val log = usage.value
        val hidden = settings.value?.hidden
        if (installed.isNullOrEmpty() || log == null || hidden == null) return
        ranks = log.ranks(installed, hidden, System.currentTimeMillis())
    }

    /** Gives the apps their names from the settings at once, in sight of the user, who asked for it. */
    fun rename(): Unit = synchronized(lock) {
        val names = settings.value?.names ?: return
        _entries.value = _entries.value?.renamed(names)
        pending = pending?.renamed(names)
    }

    private fun publish(entries: List<Entry>, real: Boolean) = synchronized(lock) {
        val names = settings.value?.names.orEmpty()
        val fresh = pad(if (names.isEmpty()) entries else entries.named(names).aToZ())
        val shown = _entries.value
        if (shown.isNullOrEmpty() || homesVisible == 0) {
            _entries.value = fresh
            pending = null
        } else {
            val installed = fresh.mapTo(HashSet()) { it.key }
            val kept = shown.filter { it.key in installed }
            // Saved names can miss apps installed since; add those at the end, where they move nothing
            val known = shown.mapTo(HashSet()) { it.key }
            val missed = if (loadedOnce) emptyList() else fresh.filter { it.key !in known }
            _entries.value = kept + missed
            pending = fresh
        }
        if (ranks == null || homesVisible == 0) rank()
        if (real) loadedOnce = true
    }

    private fun restore(): List<Entry>? {
        val main = users.getSerialNumberForUser(Process.myUserHandle())
        val paused = HashMap<Long, Boolean?>() // null: the profile is gone
        return saved.read()?.mapNotNull { row ->
            val isPaused = paused.getOrPut(row.user) {
                try {
                    users.getUserForSerialNumber(row.user)?.let(users::isQuietModeEnabled)
                } catch (_: SecurityException) {
                    null
                }
            } ?: return@mapNotNull null
            Entry(EntryKey.App(row.component, row.user), row.name, row.user == main, isPaused, row.installedAt)
        }?.ifEmpty { null }
    }

    private fun save(entries: List<Entry>) = saved.write(
        entries.map { SavedNames.Row((it.key as EntryKey.App).component, it.key.user, it.name, it.installedAt) },
    )

    /** All that exist, paused ones too. */
    fun profiles(): Profiles {
        val main = Process.myUserHandle()
        val others = launcherApps.profiles.filter { it != main }.mapNotNullTo(LinkedHashSet()) { profile ->
            attempt { users.getSerialNumberForUser(profile) }
        }
        return Profiles(users.getSerialNumberForUser(main), others)
    }

    /** Null when the main profile cannot be read: better to keep the current page than to empty it. */
    private fun load(): List<Entry>? {
        val main = Process.myUserHandle()
        val found = launcherApps.profiles.flatMap { profile ->
            // A locked or restricted profile must not take the others down with it
            try {
                val serial = users.getSerialNumberForUser(profile)
                val paused = users.isQuietModeEnabled(profile)
                launcherApps.getActivityList(null, profile)
                    .filter { it.componentName.packageName != ownPackage }
                    .map {
                        Entry(
                            key = EntryKey.App(it.componentName.flattenToString(), serial),
                            name = it.label.toString().trim().ifEmpty { it.componentName.packageName },
                            mainProfile = profile == main,
                            paused = paused,
                            installedAt = it.firstInstallTime,
                        )
                    }
            } catch (_: SecurityException) {
                if (profile == main) return null else emptyList()
            } catch (_: IllegalStateException) {
                if (profile == main) return null else emptyList()
            }
        }
        return found.aToZ()
    }

    private fun pad(real: List<Entry>): List<Entry> {
        if (real.isEmpty() || real.size >= padTo) return real
        return real + (0 until padTo - real.size).map { i ->
            val source = real[i % real.size]
            val key = source.key as EntryKey.App
            source.copy(key = key.copy(component = "${key.component}#$i"))
        }
    }

    fun launch(entry: Entry, bounds: Rect?, options: Bundle?): LaunchResult {
        val (component, user) = resolve(entry) ?: return failed()
        return try {
            // Asked live: the entry on screen may be older than the profile's state
            if (users.isQuietModeEnabled(user)) return wakeProfile(user)
            launcherApps.startMainActivity(component, user, bounds, options)
            LaunchResult.OPENED
        } catch (_: ActivityNotFoundException) {
            failed()
        } catch (_: SecurityException) {
            failed()
        } catch (_: IllegalStateException) {
            failed()
        }
    }

    /** Lets Android ask whether to remove the app. Null for apps that are part of the system. */
    fun uninstall(entry: Entry): Intent? {
        val (component, user) = resolve(entry) ?: return null
        val app = attempt { launcherApps.getActivityList(component.packageName, user).firstOrNull()?.applicationInfo } ?: return null
        if (app.flags and ApplicationInfo.FLAG_SYSTEM != 0) return null
        // Without the user, Android would take a second copy for the app itself
        return Intent(Intent.ACTION_DELETE, Uri.fromParts("package", component.packageName, null)).putExtra(Intent.EXTRA_USER, user)
    }

    fun openAppInfo(entry: Entry, bounds: Rect?): LaunchResult {
        val (component, user) = resolve(entry) ?: return failed()
        return try {
            launcherApps.startAppDetailsActivity(component, user, bounds, null)
            LaunchResult.OPENED
        } catch (_: ActivityNotFoundException) {
            failed()
        } catch (_: SecurityException) {
            failed()
        } catch (_: IllegalStateException) {
            failed()
        }
    }

    private fun resolve(entry: Entry): Pair<ComponentName, UserHandle>? {
        val key = entry.key as? EntryKey.App ?: return null
        val component = ComponentName.unflattenFromString(key.component) ?: return null
        val user = users.getUserForSerialNumber(key.user) ?: return null
        return component to user
    }

    private fun wakeProfile(user: UserHandle): LaunchResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return LaunchResult.PROFILE_UNAVAILABLE
        return try {
            users.requestQuietModeEnabled(false, user)
            LaunchResult.PROFILE_REQUESTED
        } catch (_: SecurityException) { // only the default home app may ask
            LaunchResult.PROFILE_UNAVAILABLE
        }
    }

    private fun failed(): LaunchResult {
        reload()
        return LaunchResult.FAILED
    }

    private companion object {
        const val RELOAD_GAP_MS = 300L
        const val RETRY_MS = 2_000L

        // Literals: several of these constants are newer than minSdk, and unknown actions never fire
        val SYSTEM_CHANGES = listOf(
            "android.intent.action.MANAGED_PROFILE_ADDED",
            "android.intent.action.MANAGED_PROFILE_REMOVED",
            "android.intent.action.MANAGED_PROFILE_AVAILABLE",
            "android.intent.action.MANAGED_PROFILE_UNAVAILABLE",
            "android.intent.action.MANAGED_PROFILE_UNLOCKED",
            "android.intent.action.PROFILE_ADDED",
            "android.intent.action.PROFILE_REMOVED",
            "android.intent.action.PROFILE_ACCESSIBLE",
            "android.intent.action.PROFILE_INACCESSIBLE",
            Intent.ACTION_LOCALE_CHANGED,
        )
    }
}
