package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.fonts.stored
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What a backup says about itself. [app] marks it as ours: any other JSON would be read as settings with every value
 * at its default. [settings] and [usage] are the SHA-256 of those files, [fonts] that of fonts from before 0.4.0,
 * by their id; the settings know the others.
 */
@Serializable
data class Manifest(
    val app: String = "", val format: Int = 0, val versionCode: Int = 0, val versionName: String = "",
    val made: Long = 0, val mainProfile: Long = 0, val otherProfiles: List<Long> = emptyList(),
    val settings: String = "", val usage: String = "", val fonts: Map<String, String> = emptyMap(),
)

/** Android's numbers of the profiles on a phone. */
data class Profiles(val main: Long, val others: Set<Long>)

enum class Flaw { FOREIGN, DAMAGED, NEWER, TOO_LARGE }

class BadBackup(val flaw: Flaw) : Exception()

/** In bytes, counted while unpacking: what a ZIP claims about itself is not trusted. */
class BackupLimits(val json: Long = 5L shl 20, val font: Long = 10L shl 20, val all: Long = 1L shl 30)

/** [fonts] are the unpacked files of whole fonts, by their id in [settings]. */
class Backup(val manifest: Manifest, val settings: Settings, val usage: UsageLog, val fonts: Map<String, File>)

private const val APP = "io.github.zemalay.mrrobot" // not the applicationId, so that debug builds can read it
private const val FORMAT = 1
private const val MANIFEST = "backup.json"
private const val SETTINGS = "settings.json"
private const val USAGE = "usage.json"
private const val FONTS = "fonts/"

@OptIn(ExperimentalSerializationApi::class)
private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
    prettyPrintIndent = "  "
}

/** [font] opens a stored font file, or gives null when it is gone. Returns the names of fonts that lack a file. */
fun writeBackup(
    to: OutputStream, settings: Settings, usage: UsageLog, version: Pair<Int, String>,
    now: Long, profiles: Profiles, font: (id: String) -> InputStream?,
): List<String> {
    val (missing, whole) = settings.fonts.partition { own -> own.stored.any { font(it)?.close() == null } }
    val settingsText = settingsFormat.write(settings.copy(picture = null)).encodeToByteArray()
    val usageText = usageFormat.write(usage).encodeToByteArray()
    val manifest = Manifest(
        APP, FORMAT, version.first, version.second, now, profiles.main, profiles.others.sorted(),
        settingsText.inputStream().copy(null), usageText.inputStream().copy(null),
        whole.filter { it.files.isEmpty() }.associate { old -> old.id to font(old.id).orGone().use { it.copy(null) } },
    )
    ZipOutputStream(to).apply {
        fun part(name: String, content: InputStream) {
            putNextEntry(ZipEntry(name))
            content.use { it.copyTo(this) }
            closeEntry()
        }
        part(MANIFEST, json.encodeToString(Manifest.serializer(), manifest).byteInputStream())
        part(SETTINGS, settingsText.inputStream())
        part(USAGE, usageText.inputStream())
        whole.flatMap { it.stored }.distinct().forEach { part(FONTS + it, font(it).orGone()) }
        finish()
    }
    return missing.map { it.name }
}

private fun InputStream?.orGone() = this ?: throw IOException("A font file has just gone")

/**
 * Reads and checks everything, and unpacks the fonts into [folder]. A font that is not whole is left out.
 * Throws [BadBackup], or an [IOException] when the fonts cannot be written.
 */
fun openBackup(file: File, folder: File, versionCode: Int, limits: BackupLimits = BackupLimits()): Backup =
    orFlaw(Flaw.FOREIGN) { ZipFile(file) }.use { zip ->
        val parts = Parts(zip, limits)
        val manifest = orFlaw(Flaw.FOREIGN) { json.decodeFromString(Manifest.serializer(), parts.text(MANIFEST).first) }
        if (manifest.app != APP || manifest.format < 1) throw BadBackup(Flaw.FOREIGN)
        if (manifest.format > FORMAT || manifest.versionCode > versionCode) throw BadBackup(Flaw.NEWER)

        fun <T> read(name: String, sum: String, format: JsonFormat<T>): T {
            val (text, actual) = orFlaw(Flaw.DAMAGED) { parts.text(name) }
            return format.read(text).takeIf { actual == sum } ?: throw BadBackup(Flaw.DAMAGED)
        }
        val settings = read(SETTINGS, manifest.settings, settingsFormat)
        val usage = read(USAGE, manifest.usage, usageFormat)
        // They become names of files. The app itself only gives numbers
        val ids = settings.fonts.flatMap { it.stored + it.id }
        if (ids.any { id -> id.isEmpty() || id.any { it !in '0'..'9' } }) throw BadBackup(Flaw.DAMAGED)

        val sums = manifest.fonts + settings.fonts.flatMap { it.files }.associate { it.id to it.checksum }
        val fonts = HashMap<String, File>()
        var unpacked = 0
        settings.fonts.forEach { font ->
            val files = font.stored.map { id ->
                val copy = File(folder, "${unpacked++}") // never named after what the file says
                val sum = parts.font(id, copy)
                id to copy.takeIf { sum != null && sum == sums[id] }
            }
            files.forEach { (id, copy) -> if (copy != null) fonts[id] = copy }
            if (files.any { it.second == null }) font.stored.forEach { fonts.remove(it)?.delete() }
        }
        Backup(manifest, settings, usage, fonts)
    }

/** Everything that Java's ZIP and the JSON library throw at a file that is not what it should be. */
private fun <T> orFlaw(flaw: Flaw, read: () -> T): T = try {
    read()
} catch (_: TooLong) {
    throw BadBackup(Flaw.TOO_LARGE)
} catch (_: IOException) {
    throw BadBackup(flaw)
} catch (_: IllegalArgumentException) {
    throw BadBackup(flaw)
}

private class TooLong : IOException()

private class Parts(private val zip: ZipFile, private val limits: BackupLimits) {
    private var left = limits.all

    /** The folder of our files, if a backup was unpacked and then zipped as a folder. */
    private val root by lazy {
        if (zip.getEntry(MANIFEST) != null) ""
        else zip.entries().asSequence().map { it.name }.filter { it.endsWith("/$MANIFEST") }.singleOrNull()?.removeSuffix(MANIFEST).orEmpty()
    }

    /** The text and its SHA-256. */
    fun text(name: String): Pair<String, String> {
        val entry = zip.getEntry(root + name) ?: throw IOException("No $name")
        val bytes = ByteArrayOutputStream()
        val sum = zip.getInputStream(entry).use { it.copy(bytes, limits.json) }
        return bytes.toByteArray().decodeToString() to sum
    }

    /** Its SHA-256, or null when it cannot be used. */
    fun font(id: String, to: File): String? {
        val entry = zip.getEntry(root + FONTS + id) ?: return null
        return try {
            to.outputStream().use { output -> zip.getInputStream(entry).use { it.copy(output, limits.font) } }
        } catch (e: IOException) {
            to.delete()
            if (e is TooLong || e is ZipException || e is EOFException) null else throw e // the phone may be full
        }
    }

    private fun InputStream.copy(to: OutputStream, most: Long): String {
        val sum = copy(to, minOf(most, left)) { left -= it }
        return sum ?: throw if (left <= 0) BadBackup(Flaw.TOO_LARGE) else TooLong()
    }
}

/** Returns the SHA-256. */
private fun InputStream.copy(to: OutputStream?): String = copy(to, Long.MAX_VALUE) {}!!

/** Returns the SHA-256, or null after [most] bytes. */
private fun InputStream.copy(to: OutputStream?, most: Long, onCopied: (Int) -> Unit): String? {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val count = read(buffer)
        if (count < 0) return digest.digest().toHexString()
        total += count
        onCopied(count)
        if (total > most) return null
        digest.update(buffer, 0, count)
        to?.write(buffer, 0, count)
    }
}

/** With the keys of this phone. [leftOut] counts the apps of profiles that could not be matched. */
class Matched(val settings: Settings, val usage: UsageLog, val leftOut: Int)

/**
 * Profiles have other numbers on another phone. They are only matched when it is clear which one is meant:
 * all of them exist [here], which makes it the same phone, or there is just one besides the main profile on each side.
 */
fun Backup.matched(here: Profiles): Matched {
    val others = manifest.otherProfiles.toSet()
    val same = here.others.containsAll(others)
    fun profile(old: Long): Long? = when {
        old == manifest.mainProfile -> here.main
        same -> old.takeIf { it != here.main }
        others.size == 1 && here.others.size == 1 && old in others -> here.others.single()
        else -> null
    }

    val keys = settings.run { apps.keys + hidden + pinned + names.keys } + usage.apps.keys
    val new = keys.associateWith { key ->
        // "app|0|package/activity", as EntryKey.encode() writes it
        val (kind, number, rest) = key.split('|', limit = 3).takeIf { it.size == 3 } ?: return@associateWith key
        val old = number.toLongOrNull() ?: return@associateWith key
        profile(old)?.let { "$kind|$it|$rest" }
    }
    fun <V> Map<String, V>.matched() = mapNotNull { (key, value) -> new[key]?.let { it to value } }.toMap()
    return Matched(
        settings.copy(
            apps = settings.apps.matched(), hidden = settings.hidden.mapNotNullTo(LinkedHashSet(), new::get),
            pinned = settings.pinned.mapNotNull(new::get), names = settings.names.matched(),
        ),
        usage.copy(apps = usage.apps.matched()),
        leftOut = new.count { (key, now) -> now == null && key.split('|')[1].toLong() in others },
    )
}

/** What a backup holds, in numbers. [waiting] are apps with settings that are not installed. */
data class Contents(
    val ownLook: Int, val pinned: Int, val hidden: Int, val renamed: Int, val presets: Int, val fonts: Int, val waiting: Int,
)

fun Settings.contents(installed: Set<String>): Contents {
    val own = apps.filterValues { it != AppSettings() }.keys
    return Contents(
        own.size, pinned.size, hidden.size, names.size, textPresets.size, fonts.size,
        waiting = (own + pinned + hidden + names.keys - installed).size,
    )
}

/** All of [from]. The note about the wallpaper picture stays, as it is about this phone. */
fun Settings.restored(from: Settings, backedUp: Long) = from.copy(picture = picture, backedUp = backedUp)

/** Only the look of [from], without its sorting. [font] is what its font is called here, if that differs. */
fun Settings.withLookOf(from: Settings, font: String?) = copy(
    look = from.look.copy(
        base = from.look.base.run { copy(font = font ?: this.font) },
        layout = from.look.layout.copy(sort = look.layout.sort, reversed = look.layout.reversed),
    ),
)

/**
 * Has [make] write to [whole] first, and then puts it in place of a document. What is left of an unfinished one is
 * deleted, as it would look like a backup, but never an older one that was not touched yet.
 */
inline fun <T> saveWhole(
    whole: File, make: (File) -> T, open: () -> OutputStream?, isEmpty: () -> Boolean, delete: () -> Unit,
): T {
    var started = false
    try {
        val made = make(whole)
        val output = open() ?: throw IOException("No document")
        started = true
        output.use { to -> whole.inputStream().use { it.copyTo(to) } }
        return made
    } catch (e: Exception) {
        if (started || isEmpty()) delete()
        throw e
    } finally {
        whole.delete()
    }
}
