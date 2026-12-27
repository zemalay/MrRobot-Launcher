package io.github.zemalay.mrrobot.fonts

import java.io.File

/**
 * A font can crash Android's own drawing code, and the home app would crash again at every start. So a file named
 * like the font lies in [folder] while the font is first used. If it is still there at the next start and the app
 * had crashed, that font is skipped. [crashedSince] tells whether it had, from a time in milliseconds on.
 */
class FontGuard(private val folder: File, crashedSince: (Long) -> Boolean) {

    /** Fonts that crashed the app before this start and were not known to do so. */
    val newlySkipped: Set<String>

    init {
        val marks = folder.listFiles().orEmpty().filterNot { it.name.endsWith(SKIP) }
        val crashed = marks.filter { crashedSince(it.lastModified()) }
        crashed.forEach { it.renameTo(skip(it.name)) }
        (marks - crashed.toSet()).forEach(File::delete)
        newlySkipped = crashed.map { it.name }.toSet()
    }

    fun begin(id: String) {
        folder.mkdirs()
        File(folder, id).writeText("") // also renews the time
    }

    fun passed(id: String) {
        File(folder, id).delete()
    }

    fun isSkipped(id: String) = skip(id).exists()

    fun forgive(id: String) {
        skip(id).delete()
    }

    private fun skip(id: String) = File(folder, id + SKIP)

    private companion object {
        const val SKIP = ".skip"
    }
}
