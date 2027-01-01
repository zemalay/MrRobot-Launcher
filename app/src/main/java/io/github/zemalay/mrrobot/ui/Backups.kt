package io.github.zemalay.mrrobot.ui

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.zemalay.mrrobot.BuildConfig
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.AppRepository
import io.github.zemalay.mrrobot.data.Backup
import io.github.zemalay.mrrobot.data.BackupLimits
import io.github.zemalay.mrrobot.data.BadBackup
import io.github.zemalay.mrrobot.data.Contents
import io.github.zemalay.mrrobot.data.Flaw
import io.github.zemalay.mrrobot.data.JsonFile
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.UndoCopy
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.contents
import io.github.zemalay.mrrobot.data.matched
import io.github.zemalay.mrrobot.data.openBackup
import io.github.zemalay.mrrobot.data.restored
import io.github.zemalay.mrrobot.data.saveWhole
import io.github.zemalay.mrrobot.data.withLookOf
import io.github.zemalay.mrrobot.data.writeBackup
import io.github.zemalay.mrrobot.fonts.adopt
import io.github.zemalay.mrrobot.fonts.stored
import io.github.zemalay.mrrobot.fonts.styleId
import io.github.zemalay.mrrobot.fonts.withStored
import io.github.zemalay.mrrobot.fonts.withoutFont
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A backup that was checked and waits for an answer. [settings] and [usage] have the keys of this phone and lack
 * [badFonts], which are names. [leftOut] counts apps of profiles that this phone does not have.
 */
class Offer(
    val backup: Backup, val settings: Settings, val usage: UsageLog, val contents: Contents, val leftOut: Int,
    val badFonts: List<String>, private val folder: File,
) {
    fun discard() {
        folder.deleteRecursively()
    }
}

/**
 * Saves everything to a file the user picks, and brings it back. Before that, the state is kept as a backup of our
 * own for a week, to undo it. Lives as long as the process, so that nothing here stops half way with the activity.
 */
class Backups(
    private val context: Context, private val settings: JsonFile<Settings>, private val usage: JsonFile<UsageLog>,
    private val fonts: Fonts, private val apps: () -> AppRepository, private val scope: CoroutineScope,
) {
    /** Something is being saved or brought back. */
    var busy by mutableStateOf(false)
        private set

    /** The time that "undo" leads back to. Null when there is nothing to undo. */
    var undoTo by mutableStateOf<Long?>(null)
        private set

    private val copy = UndoCopy(context.noBackupFilesDir)
    private val opened = File(context.cacheDir, "restore")

    /** The settings are open. */
    fun refresh() {
        if (busy) return
        scope.launch {
            val time = withContext(Dispatchers.IO) {
                copy.tidy(System.currentTimeMillis())
                copy.time
            }
            if (!busy) undoTo = time
        }
    }

    fun save(to: Uri) = work {
        val now = System.currentTimeMillis()
        val missing = withContext(Dispatchers.IO) {
            try {
                saveWhole(
                    File(context.cacheDir, "save.zip"), { write(it, now) },
                    { context.contentResolver.openOutputStream(to, "wt") }, // "t" cuts off what is left of a longer file
                    { isEmpty(to) }, { drop(to) },
                )
            } catch (e: Exception) { // other apps provide the document and may fail in any way
                Log.e(TAG, "Backup not saved", e)
                null
            }
        }
        if (missing == null) return@work say(R.string.backup_not_saved)
        settings.edit { it.copy(backedUp = now) }
        if (missing.isEmpty()) say(R.string.backup_saved) else say(R.string.backup_saved_without, missing.joinToString())
    }

    private fun isEmpty(document: Uri) = try {
        context.contentResolver.openInputStream(document)?.use { it.read() } == -1
    } catch (_: Exception) {
        false
    }

    private fun drop(document: Uri) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, document)
        } catch (e: Exception) {
            Log.w(TAG, "Unfinished backup not deleted", e)
        }
    }

    /** Returns the names of fonts that lack a file. */
    private suspend fun write(to: File, now: Long): List<String> {
        // Android may have stopped the app while the file was chosen, and just started it again
        val (all, uses) = settings.state.filterNotNull().first() to usage.state.filterNotNull().first()
        return FileOutputStream(to).use { output ->
            writeBackup(output, all, uses, BuildConfig.VERSION_CODE to BuildConfig.VERSION_NAME, now, apps().profiles(), fonts::stored)
                .also { output.fd.sync() }
        }
    }

    /** Copies and checks it; nothing changes yet. Throws [Refusal]. */
    suspend fun open(from: Uri): Offer = withContext(Dispatchers.IO) {
        opened.deleteRecursively()
        val folder = File(opened, "${System.currentTimeMillis()}")
        try {
            val file = File(folder.apply { mkdirs() }, "backup.zip")
            copy(from, file)
            val backup = openBackup(file, folder, BuildConfig.VERSION_CODE)
            ensureActive()
            val bad = backup.settings.fonts.filterNot { font -> font.stored.all { id -> backup.fonts[id]?.let { fonts.accepts(it) } == true } }
            val matched = backup.matched(apps().profiles())
            val usable = bad.fold(matched.settings) { now, font -> now.withoutFont(font.id) }
            val installed = apps().entries.filterNotNull().first().mapTo(HashSet()) { it.key.encode() }
            ensureActive()
            Offer(backup, usable, matched.usage, usable.contents(installed), matched.leftOut, bad.map { it.name }, folder)
        } catch (e: Exception) { // the file comes from any app, which may fail in any way
            folder.deleteRecursively()
            Log.w(TAG, "Backup not opened", e)
            throw when (e) {
                is CancellationException, is Refusal -> e
                is BadBackup -> Refusal(reasons.getValue(e.flaw))
                else -> Refusal(R.string.font_unreadable)
            }
        }
    }

    private fun CoroutineScope.copy(from: Uri, to: File) {
        val input = context.contentResolver.openInputStream(from) ?: throw IOException("no content")
        input.use {
            to.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > BackupLimits().all) throw BadBackup(Flaw.TOO_LARGE)
                    output.write(buffer, 0, count)
                }
            }
        }
    }

    /** [onDone] runs only when it worked, before the page shows it. */
    fun restore(offer: Offer, onlyLook: Boolean, onDone: () -> Unit) = work {
        val kept = withContext(Dispatchers.IO) {
            try {
                copy.keep { write(it, System.currentTimeMillis()) }
                true
            } catch (e: Exception) {
                Log.e(TAG, "Nothing to undo with", e)
                false
            }
        }
        val result = if (!kept) null else put(offer.settings, offer.usage.takeIf { !onlyLook }, offer.backup.fonts, onDone) { now, from ->
            if (!onlyLook) return@put now.restored(from, offer.backup.manifest.made)
            val font = from.fonts.find { it.styleId == from.look.base.font } ?: return@put now.withLookOf(from, null)
            val (all, id) = now.fonts.adopt(font, fonts::sums)
            now.copy(fonts = all).withLookOf(from, id)
        }
        undoTo = withContext(Dispatchers.IO) {
            offer.discard()
            if (result == Result.DONE || result == Result.UNCHANGED) copy.settle(result == Result.DONE)
            copy.time
        }
        say(
            when (result) {
                null -> R.string.restore_no_room
                Result.DONE -> R.string.restored
                Result.UNCHANGED -> R.string.restore_failed
                Result.UNSURE -> R.string.restore_unsure
            },
        )
    }

    fun undo(onDone: () -> Unit) = work {
        val folder = File(opened, "undo")
        val (message, over) = try {
            val backup = withContext(Dispatchers.IO) { openBackup(copy.file, folder.apply { mkdirs() }, BuildConfig.VERSION_CODE) }
            // Fonts that were missing before stay missing: this is how it was
            when (put(backup.settings, backup.usage, backup.fonts, onDone) { now, from -> now.restored(from, from.backedUp) }) {
                Result.DONE -> R.string.restore_undone to true
                Result.UNCHANGED -> R.string.restore_failed to false
                Result.UNSURE -> R.string.restore_unsure to false
            }
        } catch (e: BadBackup) {
            Log.e(TAG, "Cannot undo", e)
            R.string.backup_damaged to true
        } catch (e: IOException) { // the phone may be full; it can be tried again
            Log.e(TAG, "Cannot undo now", e)
            R.string.restore_failed to false
        }
        undoTo = withContext(Dispatchers.IO) {
            folder.deleteRecursively()
            if (over) copy.file.delete()
            copy.time
        }
        say(message)
    }

    /** [UNSURE]: the old settings are back on the page, but could not be written again. */
    private enum class Result { DONE, UNCHANGED, UNSURE }

    /**
     * Puts [from] and [uses] in place of what is there. [change] makes the new settings from those of now and [from],
     * whose fonts are then in our storage. [files] are theirs. Without [uses], only the font of the page is needed and
     * none that is there may lose its name.
     */
    private suspend fun put(
        from: Settings, uses: UsageLog?, files: Map<String, File>, onDone: () -> Unit, change: (now: Settings, from: Settings) -> Settings,
    ): Result {
        val before = settings.state.value ?: return Result.UNCHANGED
        val usesBefore = usage.state.value ?: return Result.UNCHANGED
        val needed = if (uses != null) from.fonts else from.fonts.filter { it.styleId == from.look.base.font }
        val taken = HashMap<String, String>()
        fun copies() = from.copy(fonts = needed).withStored(taken).fonts
        val after = try {
            val avoid = if (uses != null) emptySet() else before.fonts.mapTo(HashSet()) { it.id }
            needed.flatMap { it.stored }.forEach { id -> files[id]?.let { taken[id] = fonts.take(it, id, avoid) } }
            withContext(Dispatchers.IO) { change(before, from.withStored(taken)) }
        } catch (e: IOException) {
            Log.e(TAG, "Fonts not restored", e)
            fonts.delete(copies(), before.fonts)
            return Result.UNCHANGED
        }
        val touched = (before.fonts + after.fonts).mapTo(HashSet()) { it.id }
        fun show(all: Settings, counted: UsageLog) {
            settings.edit { all }
            if (uses != null) usage.edit { counted }
            fonts.forget(touched)
        }
        suspend fun stored() = settings.save() and (uses == null || usage.save())

        fonts.forgive(touched)
        show(after, uses ?: usesBefore)
        if (!stored()) {
            show(before, usesBefore)
            if (!stored()) return Result.UNSURE // the files may hold either, so every font stays
            fonts.delete(copies(), before.fonts)
            return Result.UNCHANGED
        }
        onDone()
        apps().rename()
        apps().rank()
        fonts.delete(before.fonts + copies(), after.fonts)
        return Result.DONE
    }

    private fun work(job: suspend CoroutineScope.() -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                job()
            } finally {
                busy = false
            }
        }
    }

    private fun say(@StringRes text: Int, of: String = "") = Toast.makeText(context, context.getString(text, of), Toast.LENGTH_LONG).show()

    private companion object {
        const val TAG = "MrRobot"
        val reasons = mapOf(
            Flaw.FOREIGN to R.string.backup_foreign, Flaw.DAMAGED to R.string.backup_damaged,
            Flaw.NEWER to R.string.backup_newer, Flaw.TOO_LARGE to R.string.backup_too_large,
        )
    }
}
