package io.github.zemalay.mrrobot.ui

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.zemalay.mrrobot.data.FontChoice
import io.github.zemalay.mrrobot.data.FontFile
import io.github.zemalay.mrrobot.data.TextLook
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LoadedFont(val family: FontFamily, val weights: List<Int>) {
    /** The font's own weight closest to [wanted]. */
    fun nearest(wanted: Int) = weights.minBy { abs(it - wanted) }
}

/** The phone's font, the bundled ones, and at most one the user imported. */
class Fonts(private val context: Context) {

    @OptIn(ExperimentalTextApi::class)
    val jetBrainsMono by lazy {
        val weights = (100..800 step 100).toList()
        val fonts = weights.map {
            val axis = FontVariation.Settings(FontVariation.weight(it))
            Font("fonts/jetbrains_mono.ttf", context.assets, FontWeight(it), variationSettings = axis)
        }
        LoadedFont(FontFamily(fonts), weights)
    }

    val vt323 by lazy { LoadedFont(FontFamily(Font("fonts/vt323.ttf", context.assets)), listOf(400)) }

    private val folder = File(context.noBackupFilesDir, "fonts")
    private var tidied = false

    /** Falls back to the phone's font: a font must never keep the page from showing. */
    suspend fun load(text: TextLook): LoadedFont = withContext(Dispatchers.IO) {
        tidy(text.fontFile)
        when (text.font) {
            FontChoice.PHONE -> phone
            FontChoice.JETBRAINS_MONO -> jetBrainsMono
            FontChoice.VT323 -> vt323
            FontChoice.FILE -> text.fontFile?.let { File(folder, it.id) }?.takeIf(::usable)
                ?.let { LoadedFont(FontFamily(Font(it)), listOf(400, 700)) }
                ?: phone
        }
    }

    /** Copies the font into our storage. Null when it is too large or not a font Android can draw. */
    suspend fun import(uri: Uri): FontFile? = withContext(Dispatchers.IO) {
        val copy = File(folder, System.currentTimeMillis().toString())
        try {
            folder.mkdirs()
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val complete = input.use { from ->
                copy.outputStream().use { to ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = from.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_BYTES) break
                        to.write(buffer, 0, count)
                    }
                    total in 1..MAX_BYTES
                }
            }
            if (complete && whole(copy) && usable(copy)) return@withContext FontFile(copy.name, nameOf(uri))
        } catch (e: CancellationException) {
            copy.delete()
            throw e
        } catch (e: Exception) { // files come from any app, which may fail in any way
            Log.w("MrRobot", "Cannot import font", e)
        }
        copy.delete()
        null
    }

    /** Android accepts a font that was cut off and leaves out letters. The file itself lists where its parts end. */
    private fun whole(file: File) = RandomAccessFile(file, "r").use { font ->
        fun number() = font.readInt().toLong() and 0xFFFFFFFF
        val isCollection = font.readInt() == 0x74746366 // "ttcf"
        val start = if (isCollection) font.run { seek(12); number() } else 0
        font.seek(start + 4)
        val parts = font.readUnsignedShort()
        (0 until parts).all {
            font.seek(start + 12 + it * 16L + 8)
            number() + number() <= font.length()
        }
    }

    private fun usable(file: File) = try {
        file.exists() && Typeface.Builder(file).build() != null
    } catch (_: RuntimeException) {
        false
    }

    private fun nameOf(uri: Uri): String {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
        return name?.trim()?.take(60)?.ifEmpty { null } ?: "font"
    }

    /** Once per start, when no import can be under way: earlier imports are no longer needed. */
    private fun tidy(current: FontFile?) {
        if (tidied) return
        tidied = true
        folder.listFiles()?.filter { it.name != current?.id }?.forEach(File::delete)
    }

    private companion object {
        const val MAX_BYTES = 10L * 1024 * 1024

        val phone = LoadedFont(FontFamily.Default, listOf(400, 700))
    }
}
