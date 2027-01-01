package io.github.zemalay.mrrobot.ui

import android.app.ActivityManager
import android.app.ApplicationExitInfo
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
import android.system.OsConstants
import android.util.Log
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.graphics.createBitmap
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.ImportedFile
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.fonts.BuiltInFont
import io.github.zemalay.mrrobot.fonts.Cut
import io.github.zemalay.mrrobot.fonts.FontFacts
import io.github.zemalay.mrrobot.fonts.FontGuard
import io.github.zemalay.mrrobot.fonts.FontReading
import io.github.zemalay.mrrobot.fonts.IMPORTED
import io.github.zemalay.mrrobot.fonts.Weights
import io.github.zemalay.mrrobot.fonts.builtInFonts
import io.github.zemalay.mrrobot.fonts.italic
import io.github.zemalay.mrrobot.fonts.readFont
import io.github.zemalay.mrrobot.fonts.stored
import io.github.zemalay.mrrobot.fonts.styleId
import io.github.zemalay.mrrobot.fonts.sums
import io.github.zemalay.mrrobot.fonts.upright
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.rules.drawn
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * [problem]: why the wanted font cannot be used, in which case this one stands in for it. [italic]: its own slanted
 * letters; without them Android slants the upright ones.
 */
class LoadedFont(
    val weights: Weights, val usual: Int = 400, val ligatures: Boolean = false, @StringRes val problem: Int? = null,
    val italic: LoadedFont? = null, marked: Boolean = true,
    private val step: Int = 1, // between weights, where making one is slow
    private val make: (weight: Int, style: Int) -> FontFamily,
) {
    /** False for an imported font until the guard knows that the page is about to use it. */
    var marked by mutableStateOf(marked)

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
    }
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

/** A font file that was read but not added yet. [font] draws it. */
class Candidate(
    val facts: FontFacts, val name: String, val file: ImportedFile, val font: LoadedFont, val replaces: String?,
    private val stored: File,
) {
    fun discard() = stored.delete()
}

/** [of] fills the gap in the text, if it has one. */
class Refusal(@StringRes val why: Int, val of: String = "") : Exception()

/** Where the bytes of a font come from. */
private interface Source {
    fun data(): ByteBuffer
    fun builder(): Typeface.Builder
}

/** The phone's fonts, the bundled ones and the imported ones. */
class Fonts(private val context: Context) {

    /** Fonts of the page by id, once they can be drawn. Reading it in a composable waits for them. */
    val ready = mutableStateMapOf<String, LoadedFont>()

    /** The same for fonts that are only shown in a list. Kept apart, so that nothing here is taken from the page. */
    val listed = mutableStateMapOf<String, LoadedFont>()

    // Only the main thread uses these
    private val held = HashMap<String, Int>() // how many rows show it
    private val spare = LinkedHashSet<String>() // no longer shown, the oldest first

    private val folder = File(context.noBackupFilesDir, "fonts")
    private val loading = Mutex() // the page and the start both ask for the first font
    private val guard by lazy { FontGuard(File(context.noBackupFilesDir, "font-guard"), ::crashedSince) } // reads files
    private val onTrial = mutableSetOf<String>() // used only while loading is locked

    /** Loads what a page with these [styles] needs, down to the weight, so that drawing it has nothing left to read. */
    suspend fun load(styles: List<Style>, imported: List<ImportedFont>, mayTidy: Boolean) {
        newlySkipped() // how the last run ended can only be told now
        if (mayTidy) withContext(Dispatchers.IO) { tidy(imported) }
        val automatic = automaticWeight(context.resources.configuration)
        styles.map { it.drawn.run { font to (weight ?: automatic) } }.distinct()
            .forEach { (font, weight) -> load(font, imported, onPage = true, weight) }
    }

    /**
     * Falls back to the phone's font: a font must never keep the page from showing. An imported font [onPage] stays
     * under suspicion until [passed] says that the page was drawn with it.
     */
    suspend fun load(id: String, imported: List<ImportedFont>, onPage: Boolean = false, weight: Int? = null): Unit =
        withContext(Dispatchers.IO) {
            loading.withLock {
                val old = ready[id]
                val font = old ?: (listed[id]?.takeIf { it.marked && it.problem == null } ?: read(id, imported, onPage, weight)).also { ready[id] = it }
                if (old != null && weight != null) prepare(id, old, weight)
                if (!onPage || font.marked) return@withLock
                id.removePrefix(IMPORTED).let {
                    guard.begin(it)
                    onTrial += it
                }
                font.marked = true
            }
        }

    /** For a list, which has to [hold] it. */
    suspend fun list(id: String, imported: List<ImportedFont>) = try {
        withContext(Dispatchers.IO) {
            loading.withLock { if (id !in ready && id !in listed) listed[id] = read(id, imported, onPage = false, weight = null) }
        }
    } finally {
        if (id !in held && id !in spare) listed -= id // scrolled far away while it was read
    }

    fun hold(id: String) {
        held[id] = (held[id] ?: 0) + 1
        spare -= id
    }

    /** A font keeps its whole file in memory, so only the last few stay for scrolling back. */
    fun release(id: String) {
        val left = (held.remove(id) ?: return) - 1
        if (left > 0) {
            held[id] = left
            return
        }
        spare += id
        if (spare.size > SPARE) spare.first().let {
            spare -= it
            listed -= it
        }
    }

    private fun read(id: String, imported: List<ImportedFont>, onPage: Boolean, weight: Int?): LoadedFont {
        val own = imported.find { it.styleId == id }
        if (own != null && guard.isSkipped(own.id)) return standIn(R.string.font_skipped)
        val font = try {
            val font = if (own != null) tried(own, onPage, weight) else make(id)
            font?.apply { family(weight ?: usual, thicken = weight != null) }
        } catch (e: IOException) {
            Log.e("MrRobot", "Cannot read $id", e)
            null
        } catch (e: RuntimeException) { // Android's font classes throw several
            Log.e("MrRobot", "Cannot use $id", e)
            null
        }
        return font ?: standIn(R.string.font_missing)
    }

    /** Another weight of a font that is in use. Its file may be damaged although the first one is not. */
    private fun prepare(id: String, font: LoadedFont, weight: Int) {
        val error = try {
            font.family(weight)
            return
        } catch (e: IOException) {
            e
        } catch (e: RuntimeException) {
            e
        }
        Log.e("MrRobot", "Cannot use $id at $weight", error)
        ready[id] = standIn(R.string.font_missing)
    }

    private fun standIn(@StringRes problem: Int) =
        LoadedFont(Weights.Steps(400, 700), problem = problem) { _, _ -> FontFamily.Default }

    private fun make(id: String) =
        SystemFont.entries.find { it.id == id }?.load() ?: builtInFonts.find { it.id == id }?.let(::bundled)

    /** The page needs one weight at once; the others wait. */
    private fun tried(font: ImportedFont, onPage: Boolean, weight: Int?): LoadedFont? {
        guard.begin(font.id)
        return try {
            imported(font, if (onPage) weight ?: 400 else null)
        } finally {
            guard.passed(font.id)
        }
    }

    /** The page was drawn with this font. Without an [id]: with whatever it needed so far. */
    suspend fun passed(id: String? = null) = withContext(Dispatchers.IO) {
        loading.withLock { // a font that is just being loaded may be waiting for this, too
            onTrial.filter { id == null || IMPORTED + it == id }.forEach {
                guard.passed(it)
                onTrial -= it
            }
        }
    }

    /** The ids of imported fonts that crashed the last run of the app. */
    suspend fun newlySkipped() = withContext(Dispatchers.IO) { guard.newlySkipped }

    /** Without a clear answer, assume that it crashed: a wrongly skipped font can be tried again. */
    private fun crashedSince(time: Long): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return true
        val last = context.getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(null, 0, 1).firstOrNull()
        if (last == null || last.timestamp < time) return true // the last end is not listed yet
        return when (last.reason) {
            ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_ANR -> true
            ApplicationExitInfo.REASON_SIGNALED -> last.status != OsConstants.SIGKILL
            else -> false
        }
    }

    /**
     * Null when the files are gone or Android does not accept them. Draws a sample in the weight closest to
     * [needed], or in all, so that a crash happens here and now.
     */
    private fun imported(font: ImportedFont, needed: Int? = null, from: File = folder): LoadedFont? {
        val upright = font.upright
        if (upright == null) { // imported before version 0.4.0: drawn as it was then
            val file = File(from, font.id)
            sample(Typeface.Builder(file).build() ?: return null)
            val own = FontFamily(Font(file))
            return LoadedFont(Weights.Steps(400, 700), marked = false) { _, _ -> own }
        }
        if (font.stored.any { !File(from, it).exists() }) return null
        fun load(cut: Cut, italic: LoadedFont?): LoadedFont {
            val all = cut.weights
            val files = if (all is Weights.Steps) all.all.associateWith(cut::fileFor) else mapOf(0 to cut.fileFor(0))
            val samples = when {
                needed != null -> listOf(all.nearest(needed))
                all is Weights.Steps -> all.all
                else -> listOf(all.nearest(400))
            }
            return loaded(all, all.nearest(400), font.files.any { it.ligatures }, italic, files.mapValues { source(File(from, it.value.id)) }, samples)
        }
        return load(upright, font.italic?.let { load(it, null) })
    }

    private fun source(file: File) = object : Source {
        override fun data(): ByteBuffer = FileInputStream(file).use { it.channel.map(FileChannel.MapMode.READ_ONLY, 0, file.length()) }
        override fun builder() = Typeface.Builder(file)
    }

    private fun bundled(font: BuiltInFont) =
        loaded(font.weights, font.usual, font.ligatures, null, font.files.mapValues { (_, file) ->
            object : Source {
                override fun data(): ByteBuffer {
                    val bytes = context.assets.open("fonts/$file").use { it.readBytes() }
                    return ByteBuffer.allocateDirect(bytes.size).apply { put(bytes).rewind() }
                }
                override fun builder() = Typeface.Builder(context.assets, "fonts/$file")
            }
        })

    /** [files] by weight; a variable font has one. */
    private fun loaded(
        weights: Weights, usual: Int, ligatures: Boolean, italic: LoadedFont?, files: Map<Int, Source>,
        samples: List<Int>? = null, // for imported fonts: the weights to try at once
    ): LoadedFont {
        val variable = weights is Weights.Range
        val make: (Int, Int) -> Typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // One copy in memory, however many weights are made from it
            val data = files.mapValues { lazy { it.value.data() } };
            { weight, style -> typeface(data.getValue(if (variable) 0 else weight).value, weight, style, variable) }
        } else {
            { weight, _ -> // the bold text setting came later than these versions
                files.getValue(if (variable) 0 else weight).builder()
                    .setWeight(weight)
                    .apply { if (variable) setFontVariationSettings("'wght' $weight") }
                    .build() ?: throw IOException("not accepted by Android")
            }
        }
        samples?.forEach { sample(make(it, it)) }
        val step = if (variable && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) 50 else 1 // each reads the file again
        return LoadedFont(weights, usual, ligatures, italic = italic, marked = samples == null, step = step) { weight, style -> FontFamily(make(weight, style)) }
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

    /** Copies the file into our storage and reads it. It belongs to nothing until it is added. Throws [Refusal]. */
    suspend fun import(uri: Uri, imported: List<ImportedFont>, replaces: String?): Candidate = withContext(Dispatchers.IO) {
        folder.mkdirs()
        val now = System.currentTimeMillis()
        val copy = File(folder, generateSequence(now) { it + 1 }.first { !File(folder, "$it").exists() }.toString())
        var copied = false
        try {
            val checksum = copy(uri, copy)
            copied = true
            val facts = factsOf(copy)
            imported.find { font ->
                // A file that is gone can be brought back this way
                if (font.files.isNotEmpty()) font.files.any { it.checksum == checksum && File(folder, it.id).exists() }
                else font.id != replaces && checksumOf(File(folder, font.id)) == checksum // or its weights stay unknown
            }?.let { throw Refusal(R.string.font_known, it.name) }
            val file = facts.asFile(copy.name, checksum, now)
            val name = facts.family.ifEmpty { nameOf(uri) }.take(Limits.NAME)
            val font = drawn(copy, file) ?: throw Refusal(R.string.font_unusable)
            ensureActive()
            Candidate(facts, name, file, font, replaces, copy)
        } catch (e: Exception) { // files come from any app, which may fail in any way
            copy.delete()
            Log.w("MrRobot", "Font not imported", e)
            throw when (e) {
                is CancellationException, is Refusal -> e
                else -> Refusal(if (copied) R.string.font_unusable else R.string.font_unreadable)
            }
        }
    }

    private fun factsOf(file: File) =
        when (val reading = FileInputStream(file).use { readFont(it.channel.map(FileChannel.MapMode.READ_ONLY, 0, file.length())) }) {
            is FontReading.Good -> reading.facts
            FontReading.NotAFont -> throw Refusal(R.string.font_not_a_font)
            FontReading.Broken -> throw Refusal(R.string.font_broken)
            FontReading.NoLetters -> throw Refusal(R.string.font_no_letters)
        }

    private fun FontFacts.asFile(id: String, checksum: String, added: Long) =
        ImportedFile(id, checksum, weights.first, weights.last, italic, ligatures, license?.take(300), added)

    /** The font of this one file, wherever it lies. Tries all its weights. Null when Android does not accept it. */
    private fun drawn(file: File, facts: ImportedFile) = imported(ImportedFont(facts.id, "", files = listOf(facts)), from = file.parentFile!!)

    /** Whether [import] would accept this file, wherever it lies. */
    suspend fun accepts(file: File) = withContext(Dispatchers.IO) {
        try {
            drawn(file, factsOf(file).asFile(file.name, "", 0)) != null
        } catch (e: Exception) { // Android's font classes throw several
            Log.w("MrRobot", "Font not usable", e)
            false
        }
    }

    /**
     * Copies a font file into our storage and returns its name there: [id], or a free one if that belongs to another
     * file or is in [avoid].
     */
    suspend fun take(file: File, id: String, avoid: Set<String> = emptySet()): String = withContext(Dispatchers.IO) {
        folder.mkdirs()
        val same = File(folder, id)
        if (id !in avoid && checksumOf(same) == checksumOf(file)) return@withContext id
        val name = if (id !in avoid && !same.exists()) id
        else generateSequence(System.currentTimeMillis()) { it + 1 }.map(Long::toString).first { it !in avoid && !File(folder, it).exists() }
        file.copyTo(File(folder, name)).name
    }

    /** Null when the file is gone. */
    fun stored(id: String): InputStream? = File(folder, id).takeIf { it.exists() }?.inputStream()

    /** The checksums of its files. Reads them all. */
    fun sums(font: ImportedFont) = font.sums { checksumOf(File(folder, it)) }

    private fun CoroutineScope.copy(from: Uri, to: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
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
                    if (total > MAX_BYTES) throw Refusal(R.string.font_too_large)
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                }
                if (total == 0L) throw Refusal(R.string.font_not_a_font)
            }
        }
        return digest.digest().toHexString()
    }

    private fun checksumOf(file: File) =
        if (file.exists()) MessageDigest.getInstance("SHA-256").digest(file.readBytes()).toHexString() else null

    /** Reads font [id] anew after its files changed. */
    suspend fun renew(id: String) {
        forgive(listOf(id))
        forget(listOf(id))
    }

    /** Fonts that crashed the app get another try. */
    suspend fun forgive(ids: Collection<String>) = withContext(Dispatchers.IO) { ids.forEach(guard::forgive) }

    /**
     * They are read anew when next needed. If the settings change too, that has to happen at the same moment, on the
     * main thread: a page that already waits for a font would not ask for it a second time.
     */
    fun forget(ids: Collection<String>) = ids.forEach {
        ready.remove(IMPORTED + it)
        listed.remove(IMPORTED + it)
    }

    /** Deletes the files that are in no font any more. Only once that is stored: the next start may need them. */
    suspend fun delete(before: List<ImportedFont>, after: List<ImportedFont>) = withContext(Dispatchers.IO) {
        (before.flatMap { it.stored } - after.flatMap { it.stored }.toSet()).forEach { File(folder, it).delete() }
    }

    private fun nameOf(uri: Uri): String {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
        return name?.trim()?.ifEmpty { null } ?: "font"
    }

    /** Once per start, when no import can be under way: files no longer listed are no longer needed. */
    private fun tidy(imported: List<ImportedFont>) {
        val listed = imported.flatMap { it.stored }
        folder.listFiles()?.filter { it.name !in listed }?.forEach(File::delete)
    }

    private companion object {
        const val MAX_BYTES = 10L * 1024 * 1024
        const val SPARE = 8
    }
}


/** What the phone's bold text setting adds to a weight. */
val Configuration.boldText: Int
    get() = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0
    else fontWeightAdjustment.takeIf { it != Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED } ?: 0

/** The weight of a name when none is chosen. */
fun automaticWeight(phone: Configuration) = (400 + phone.boldText).coerceIn(1, 1000)
