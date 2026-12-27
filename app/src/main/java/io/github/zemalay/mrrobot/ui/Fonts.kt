package io.github.zemalay.mrrobot.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.fonts.FontStyle
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.graphics.createBitmap
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.FontFile
import io.github.zemalay.mrrobot.fonts.BuiltInFont
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.builtInFonts
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.rules.drawn
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** [missing]: the wanted font cannot be used and this one stands in for it. */
class LoadedFont(
    val weights: Weights, val usual: Int = 400, val ligatures: Boolean = false, val missing: Boolean = false,
    private val step: Int = 1, // between weights, where making one is slow
    private val make: (weight: Int, style: Int) -> FontFamily,
) {
    private val made = object : LruCache<Pair<Int, Int>, FontFamily>(16) {
        override fun create(key: Pair<Int, Int>) = make(key.first, key.second)
    }

    /**
     * The font at its weight closest to [wanted]. With [thicken], Android draws it bolder when bold text is wanted
     * and the font has none: right for the phone's bold text setting, wrong for a weight the user picked.
     */
    fun family(wanted: Int, thicken: Boolean = false): FontFamily {
        val weight = weights.nearest((wanted + step / 2) / step * step)
        return made.get(weight to if (thicken && wanted >= 600) maxOf(wanted, weight) else weight)
    }
}

enum class SystemFont(val id: String, @StringRes val label: Int, val typeface: Typeface) {
    DEFAULT("system:default", R.string.font_phone, Typeface.DEFAULT),
    SANS("system:sans-serif", R.string.font_sans, Typeface.SANS_SERIF),
    SERIF("system:serif", R.string.font_serif, Typeface.SERIF),
    MONO("system:monospace", R.string.font_mono, Typeface.MONOSPACE);

    fun load(): LoadedFont {
        if (this == DEFAULT) return LoadedFont(Weights.Steps(400, 700)) { _, _ -> FontFamily.Default }
        // Samsung phones give their default font whenever one is asked for by name or weight, as Compose does.
        // Only the constant is the real one, and it has no other weight.
        val real = sample(typeface).sameAs(sample(Typeface.create(typeface, Typeface.NORMAL)))
        if (!real) return LoadedFont(Weights.Steps(400)) { _, _ -> FontFamily(typeface) }
        return LoadedFont(Weights.Steps(400, 700)) { weight, _ ->
            FontFamily(Typeface.create(typeface, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL))
        }
    }

    companion object {
        /** Those that differ from each other. Many phones use one font for several of them. */
        val distinct by lazy {
            val drawn = entries.map { sample(it.typeface) }
            entries.filterIndexed { index, _ -> drawn.indexOfFirst { it.sameAs(drawn[index]) } == index }
        }

        private fun sample(typeface: Typeface): Bitmap {
            val bitmap = createBitmap(480, 48, Bitmap.Config.ALPHA_8)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textSize = 32f
            }
            Canvas(bitmap).drawText("Rag 0O1lI fijk >_ WMwm", 0f, 36f, paint)
            return bitmap
        }
    }
}

/** The phone's fonts, the bundled ones and the imported ones. */
class Fonts(private val context: Context) {

    /** Fonts by id, once they can be drawn. Reading it in a composable waits for them. */
    val ready = mutableStateMapOf<String, LoadedFont>()

    private val folder = File(context.noBackupFilesDir, "fonts")
    private val loading = Mutex() // the page and the start both ask for the first font

    /** Loads what a page in this [style] needs, down to the weight, so that drawing it has nothing left to read. */
    suspend fun load(style: Style, imported: List<FontFile>, mayTidy: Boolean) {
        if (mayTidy) withContext(Dispatchers.IO) { tidy(imported) }
        val drawn = style.drawn
        load(drawn.font, imported, drawn.weight ?: automaticWeight(context.resources.configuration))
    }

    /** Falls back to the phone's font: a font must never keep the page from showing. */
    suspend fun load(id: String, imported: List<FontFile>, weight: Int? = null): Unit = withContext(Dispatchers.IO) {
        loading.withLock { if (id !in ready) ready[id] = read(id, imported, weight) }
    }

    private fun read(id: String, imported: List<FontFile>, weight: Int?): LoadedFont {
        val font = try {
            make(id, imported)?.apply { family(weight ?: usual, thicken = weight != null) }
        } catch (e: IOException) {
            Log.e("MrRobot", "Cannot read $id", e)
            null
        } catch (e: RuntimeException) { // Android's font classes throw several
            Log.e("MrRobot", "Cannot use $id", e)
            null
        }
        return font ?: LoadedFont(Weights.Steps(400, 700), missing = true) { _, _ -> FontFamily.Default }
    }

    private fun make(id: String, imported: List<FontFile>): LoadedFont? {
        SystemFont.entries.find { it.id == id }?.let { return it.load() }
        builtInFonts.find { it.id == id }?.let { return bundled(it) }
        val file = imported.find { "imported:${it.id}" == id }?.let { File(folder, it.id) }?.takeIf(::usable) ?: return null
        val own = FontFamily(Font(file))
        return LoadedFont(Weights.Steps(400, 700)) { _, _ -> own }
    }

    private fun bundled(font: BuiltInFont): LoadedFont {
        val variable = font.weights is Weights.Range
        val make: (Int, Int) -> Typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // One copy in memory, however many weights are made from it
            val data = font.files.mapValues { (_, file) ->
                val bytes = context.assets.open("fonts/$file").use { it.readBytes() }
                ByteBuffer.allocateDirect(bytes.size).apply { put(bytes).rewind() }
            };
            { weight, style -> typeface(data.getValue(if (variable) 0 else weight), weight, style, variable) }
        } else {
            { weight, _ -> // the bold text setting came later than these versions
                Typeface.Builder(context.assets, "fonts/${font.files.getValue(if (variable) 0 else weight)}")
                    .setWeight(weight)
                    .apply { if (variable) setFontVariationSettings("'wght' $weight") }
                    .build()
            }
        }
        val step = if (variable && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) 50 else 1 // each reads the file again
        return LoadedFont(font.weights, font.usual, font.ligatures, step = step) { weight, style -> FontFamily(make(weight, style)) }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun typeface(data: ByteBuffer, weight: Int, style: Int, variable: Boolean): Typeface {
        val font = android.graphics.fonts.Font.Builder(data)
            .setWeight(weight)
            .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
            .apply { if (variable) setFontVariationSettings("'wght' $weight") }
            .build()
        return Typeface.CustomFallbackBuilder(android.graphics.fonts.FontFamily.Builder(font).build())
            .setStyle(FontStyle(style, FontStyle.FONT_SLANT_UPRIGHT))
            .setSystemFallback("sans-serif")
            .build()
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

    /** Once per start, when no import can be under way: files no longer listed are no longer needed. */
    private fun tidy(imported: List<FontFile>) {
        folder.listFiles()?.filter { file -> imported.none { it.id == file.name } }?.forEach(File::delete)
    }

    private companion object {
        const val MAX_BYTES = 10L * 1024 * 1024
    }
}

/** What the phone's bold text setting adds to a weight. */
val Configuration.boldText: Int
    get() = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0
    else fontWeightAdjustment.takeIf { it != Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED } ?: 0

/** The weight of a name when none is chosen. */
fun automaticWeight(phone: Configuration) = (400 + phone.boldText).coerceIn(1, 1000)
