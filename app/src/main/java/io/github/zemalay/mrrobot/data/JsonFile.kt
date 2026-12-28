package io.github.zemalay.mrrobot.data

import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * One value kept in memory and in a file. Changes show at once and are written a moment later.
 * Nothing in the file, and no storage error, may stop the home app from starting.
 */
class JsonFile<T : Any>(
    private val file: File,
    private val format: JsonFormat<T>,
    private val default: T,
    private val scope: CoroutineScope,
    private val first: T = default, // while there is no file yet
) {
    private val atomic = AtomicFile(file)
    private val _state = MutableStateFlow<T?>(null)

    /** Null until the file has been read. */
    val state: StateFlow<T?> = _state.asStateFlow()

    private val lock = Any()
    private val early = mutableListOf<(T) -> T>() // edits made before the file was read
    private var waiting: Job? = null
    private val writing = Mutex()

    @Volatile
    private var written: T? = null

    @Volatile
    private var unread = false

    private val bad = File("${file.path}.bad")

    /** False once a file was damaged or could not be read: what it refers to must then be kept. */
    val intact get() = !unread && !bad.exists()

    init {
        scope.launch(Dispatchers.IO) {
            val isNew = !file.exists() && !File("${file.path}.bak").exists()
            val read = if (isNew) first else read()
            synchronized(lock) {
                _state.value = early.fold(read) { value, change -> change(value) }
                early.clear()
            }
            if (isNew) write() // so a later version can tell what this one showed
        }
    }

    fun edit(change: (T) -> T) = synchronized(lock) {
        val now = _state.value
        if (now == null) early += change else _state.value = change(now)
        waiting?.cancel()
        waiting = scope.launch(Dispatchers.IO) {
            delay(WRITE_DELAY_MS)
            write()
        }
    }

    /** Writes now instead of a moment later. */
    fun flush() {
        synchronized(lock) { waiting?.cancel() }
        scope.launch(Dispatchers.IO) { write() }
    }

    /** Writes now and tells whether the file holds the current value. */
    suspend fun save(): Boolean = withContext(Dispatchers.IO) {
        write()
        written == _state.value
    }

    private fun read(): T {
        val text = try {
            atomic.readFully().decodeToString()
        } catch (e: Exception) {
            Log.e(TAG, "Cannot read ${file.name}", e)
            unread = true
            null
        }
        if (text == null) return default.also { written = it } // leave the file alone until something changes
        format.read(text)?.let {
            written = it
            return it
        }
        Log.e(TAG, "${file.name} is damaged, starting with defaults")
        try {
            file.copyTo(bad, overwrite = true)
        } catch (e: Exception) {
            Log.e(TAG, "Cannot keep a copy of ${file.name}", e)
        }
        return default
    }

    private suspend fun write() = writing.withLock {
        val value = _state.value
        if (value == null || value == written) return@withLock
        var stream: FileOutputStream? = null
        try {
            if (unread && file.renameTo(bad)) unread = false // its content may still be good
            stream = atomic.startWrite()
            stream.write(format.write(value).encodeToByteArray())
            atomic.finishWrite(stream)
            written = value
        } catch (e: Exception) {
            Log.e(TAG, "Cannot write ${file.name}", e)
            atomic.failWrite(stream)
        }
    }

    private companion object {
        const val TAG = "MrRobot"
        const val WRITE_DELAY_MS = 500L
    }
}
