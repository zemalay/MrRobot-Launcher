package io.github.zemalay.mrrobot.data

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The backup from before the last restore. The one before that stays until the new restore has worked. */
class UndoCopy(folder: File) {
    val file = File(folder, "undo.zip")
    private val new = File(folder, "undo.zip.new")
    private val last = File(folder, "undo.zip.old")

    /** Null when there is nothing to undo. */
    val time get() = file.lastModified().takeIf { it > 0 } // 0 without a file

    /** Before a restore. Throws when there is no room for it, which leaves the last copy in place. */
    suspend fun keep(write: suspend (File) -> Unit) = try {
        write(new)
        file.renameTo(last)
        if (!new.renameTo(file)) {
            last.renameTo(file)
            throw IOException("Cannot rename the copy")
        }
        Unit
    } finally {
        new.delete()
    }

    /** After a restore that either worked or changed nothing. */
    fun settle(worked: Boolean) {
        if (worked) last.delete() else if (!last.renameTo(file)) file.delete()
    }

    /** Clears up after a restore that was cut off, and deletes a copy that is older than a week. */
    fun tidy(now: Long) {
        if (file.exists()) last.delete() else last.renameTo(file)
        new.delete()
        if (now - file.lastModified() > TimeUnit.DAYS.toMillis(DAYS)) file.delete()
    }

    private companion object {
        const val DAYS = 7L
    }
}
