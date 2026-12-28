package io.github.zemalay.mrrobot.apps

/** Identity of a name on the page. [user] is the UserManager serial number. */
sealed interface EntryKey {
    val user: Long

    data class App(val component: String, override val user: Long) : EntryKey

    // Not produced yet; here so stored keys never have to change shape
    data class Shortcut(val pkg: String, val id: String, override val user: Long) : EntryKey

    /** How this name is found in stored files. */
    fun encode(): String = when (this) {
        is App -> "app|$user|$component"
        is Shortcut -> "shortcut|$user|$pkg|$id"
    }
}

data class Entry(
    val key: EntryKey,
    val name: String, // the user's own, if there is one
    val mainProfile: Boolean,
    val paused: Boolean,
    val installedAt: Long,
    val original: String = name,
) {
    val renamed get() = name != original
}

enum class LaunchResult { OPENED, PROFILE_REQUESTED, PROFILE_UNAVAILABLE, FAILED }
