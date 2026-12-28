package io.github.zemalay.mrrobot.apps

import android.util.AtomicFile
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

/**
 * The last known page. Reading every app's label takes seconds on a cold start, so these names are
 * drawn first and corrected once the real ones are in. Losing the file only costs one slow start.
 */
class SavedNames(file: File) {

    data class Row(val component: String, val user: Long, val name: String, val installedAt: Long)

    private val file = AtomicFile(file)
    private var last: Pair<String, List<Row>>? = null // language and rows

    /** Null when there is nothing usable, such as after a language change. */
    fun read(): List<Row>? = try {
        DataInputStream(file.openRead().buffered()).use { input ->
            if (input.readInt() != VERSION || input.readUTF() != language()) {
                null
            } else {
                List(input.readInt().coerceIn(0, MAX_ROWS)) {
                    Row(input.readUTF(), input.readLong(), input.readUTF(), input.readLong())
                }.also { last = language() to it }
            }
        }
    } catch (_: IOException) {
        null
    }

    fun write(rows: List<Row>) {
        val content = language() to rows
        if (content == last) return
        var stream: FileOutputStream? = null
        try {
            stream = file.startWrite()
            val output = DataOutputStream(stream.buffered())
            output.writeInt(VERSION)
            output.writeUTF(content.first)
            output.writeInt(rows.size)
            rows.forEach {
                output.writeUTF(it.component)
                output.writeLong(it.user)
                output.writeUTF(it.name)
                output.writeLong(it.installedAt)
            }
            output.flush()
            file.finishWrite(stream)
            last = content
        } catch (_: IOException) {
            file.failWrite(stream)
        }
    }

    private fun language() = Locale.getDefault().toLanguageTag()

    private companion object {
        const val VERSION = 1
        const val MAX_ROWS = 10_000 // a damaged count must not exhaust memory
    }
}
