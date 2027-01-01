package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.PageLayout
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.SortBy
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.rules.Usage
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private lateinit var folder: File
    private val fontBytes = Random(1).nextBytes(2_000)
    private val settings = Settings(
        look = Look(Colors(text = 0xFF00FF00.toInt()), Bars(hideStatus = true), Style(Size.Fixed(30f), font = "imported:7"), PageLayout(columns = 2)),
        fonts = listOf(ImportedFont("7", "Plex", "Plex", listOf(ImportedFile("7", sum(fontBytes), 400, 400)))),
        textPresets = listOf(TextPreset("5", "night", Style(weight = 300))),
        apps = mapOf("app|0|a/b" to AppSettings(Style(weight = 700))),
        hidden = setOf("app|0|c/d"),
        pinned = listOf("app|0|z/z", "app|0|a/b"),
        names = mapOf("app|0|a/b" to "Mine"),
        picture = Picture(wallpaperId = 4),
    )
    private val usage = UsageLog(1_000, mapOf("app|0|a/b" to Usage(2.5, 2_000, 3), "app|0|c/d" to Usage(1.0, 3_000, 1)))

    @Before
    fun makeFolder() {
        folder = temporary.newFolder("fonts")
    }

    private fun sum(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun save(
        settings: Settings = this.settings, usage: UsageLog = this.usage, font: (String) -> InputStream? = { fontBytes.inputStream() },
    ): File = temporary.newFile().also { file ->
        file.outputStream().use { writeBackup(it, settings, usage, 20 to "0.16.0", 5_000, Profiles(0, setOf(95)), font) }
    }

    private fun open(file: File, versionCode: Int = 20, limits: BackupLimits = BackupLimits()) = openBackup(file, folder, versionCode, limits)

    private fun flawOf(file: File, versionCode: Int = 20, limits: BackupLimits = BackupLimits()) =
        assertThrows(BadBackup::class.java) { open(file, versionCode, limits) }.flaw

    private fun parts(file: File) = ZipFile(file).use { zip ->
        zip.entries().asSequence().associateTo(LinkedHashMap()) { it.name to zip.getInputStream(it).readBytes() }
    }

    private fun zip(parts: Map<String, ByteArray>): File = temporary.newFile().also { file ->
        ZipOutputStream(file.outputStream()).use { zip ->
            parts.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
            }
        }
    }

    private fun changed(change: (LinkedHashMap<String, ByteArray>) -> Unit) = zip(parts(save()).also(change))

    private fun MutableMap<String, ByteArray>.edit(name: String, change: (String) -> String) =
        set(name, change(getValue(name).decodeToString()).encodeToByteArray())

    @Test
    fun `everything comes back except the wallpaper picture`() {
        val read = open(save())
        assertEquals(settings.copy(picture = null), read.settings)
        assertEquals(usage, read.usage)
        assertArrayEquals(fontBytes, read.fonts.getValue("7").readBytes())
        assertEquals(listOf(5_000L, 0L, listOf(95L), "0.16.0"), read.manifest.run { listOf(made, mainProfile, otherProfiles, versionName) })
    }

    @Test
    fun `a new install can be saved and read`() {
        val read = open(save(Settings(), UsageLog()))
        assertEquals(Settings(), read.settings)
        assertEquals(UsageLog(), read.usage)
        assertTrue(read.fonts.isEmpty())
    }

    @Test
    fun `files that are not a backup are foreign`() {
        val half = temporary.newFile().apply { writeBytes(save().readBytes().run { copyOf(size / 2) }) }
        val files = listOf(
            temporary.newFile(), temporary.newFile().apply { writeText("not a zip") }, half,
            zip(mapOf("a.txt" to "a".toByteArray())),
            changed { it["backup.json"] = "{}".toByteArray() },
            changed { it["backup.json"] = """{"app":"x","format":1}""".toByteArray() },
            changed { it["backup.json"] = "[".toByteArray() },
        )
        assertEquals(files.map { Flaw.FOREIGN }, files.map(::flawOf))
    }

    @Test
    fun `a changed byte in settings or usage is damage`() {
        val files = listOf(
            changed { it.edit("settings.json") { text -> text.replace("\"columns\": 2", "\"columns\": 3") } },
            changed { it.edit("usage.json") { text -> text.replace("2.5", "2.6") } },
            changed { it.remove("settings.json") },
            changed { it.remove("usage.json") },
        )
        assertEquals(files.map { Flaw.DAMAGED }, files.map(::flawOf))
    }

    @Test
    fun `settings that cannot be read are damage`() {
        val file = changed {
            it["settings.json"] = "[]".toByteArray()
            it.edit("backup.json") { text -> text.replace(Regex("\"settings\": \"[0-9a-f]+\""), "\"settings\": \"${sum("[]".toByteArray())}\"") }
        }
        assertEquals(Flaw.DAMAGED, flawOf(file))
    }

    @Test
    fun `font ids that would lead out of their folder are damage`() {
        val evil = "../settings.json"
        val fonts = listOf(
            ImportedFont(evil, "Old"), settings.fonts.single().copy(id = evil),
            settings.fonts.single().run { copy(files = files.map { it.copy(id = evil) }) }, ImportedFont("", "Empty"),
        )
        assertEquals(fonts.map { Flaw.DAMAGED }, fonts.map { flawOf(save(settings.copy(fonts = listOf(it)))) })
    }

    @Test
    fun `a newer app or format is refused`() {
        assertEquals(Flaw.NEWER, flawOf(save(), versionCode = 19))
        assertEquals(Flaw.NEWER, flawOf(changed { it.edit("backup.json") { text -> text.replace("\"format\": 1", "\"format\": 2") } }))
    }

    @Test
    fun `too much is refused while unpacking`() {
        assertEquals(Flaw.TOO_LARGE, flawOf(save(), limits = BackupLimits(json = 100)))
        assertEquals(Flaw.TOO_LARGE, flawOf(save(), limits = BackupLimits(all = 1_000)))
    }

    @Test
    fun `a bad font is left out and the rest is read`() {
        val changedFont = fontBytes.copyOf().also { it[9]++ }
        val read = listOf(
            open(changed { it["fonts/7"] = changedFont }), open(changed { it.remove("fonts/7") }),
            open(save(), limits = BackupLimits(font = 1_999)),
        )
        read.forEach {
            assertTrue(it.fonts.isEmpty())
            assertEquals(settings.copy(picture = null), it.settings)
        }
    }

    @Test
    fun `a font with one bad file is bad as a whole`() {
        val two = settings.copy(fonts = settings.fonts.map { it.copy(files = it.files + ImportedFile("8", sum(byteArrayOf(8)), 700, 700)) })
        assertTrue(open(save(two)).fonts.isEmpty()) // the bytes of 8 are those of 7
        assertEquals(setOf("7", "8"), open(save(two) { (if (it == "8") byteArrayOf(8) else fontBytes).inputStream() }).fonts.keys)
    }

    @Test
    fun `a font from before version 0_4_0 is checked, too`() {
        val old = settings.copy(fonts = listOf(ImportedFont("7", "Plex")))
        assertArrayEquals(fontBytes, open(save(old)).fonts.getValue("7").readBytes())
        val file = zip(parts(save(old)).also { it["fonts/7"] = byteArrayOf(1) })
        assertTrue(open(file).fonts.isEmpty())
    }

    @Test
    fun `an old font that was gone when saving is not whole`() {
        val old = settings.copy(fonts = listOf(ImportedFont("7", "Plex")))
        assertTrue(open(save(old) { null }).fonts.isEmpty())
    }

    @Test
    fun `a missing font file is named when saving`() {
        val missing = temporary.newFile().outputStream().use {
            writeBackup(it, settings, usage, 20 to "0.16.0", 5_000, Profiles(0, emptySet())) { null }
        }
        assertEquals(listOf("Plex"), missing)
    }

    @Test
    fun `order and extra files do not matter`() {
        val file = zip(
            parts(save()).entries.reversed().associate { it.key to it.value } + ("__MACOSX/x" to byteArrayOf(1)) + ("../evil" to byteArrayOf(2)),
        )
        assertEquals(settings.copy(picture = null), open(file).settings)
        assertEquals(1, folder.listFiles()!!.size)
        assertTrue(!File(folder.parentFile, "evil").exists())
    }

    @Test
    fun `a backup that was unpacked and zipped as a folder is read`() {
        val inside = parts(save()).mapKeys { "mrrobot-backup/${it.key}" }
        val read = open(zip(inside + ("__MACOSX/mrrobot-backup/._backup.json" to byteArrayOf(1))))
        assertEquals(settings.copy(picture = null), read.settings)
        assertArrayEquals(fontBytes, read.fonts.getValue("7").readBytes())
        val two = inside + parts(save()).mapKeys { "other/${it.key}" }
        assertEquals("which one is meant is not clear", Flaw.FOREIGN, flawOf(zip(two)))
    }

    /** Saves "new" over [document] and tells whether that worked. */
    private fun saveOver(document: File, open: () -> OutputStream? = { document.outputStream() }, make: (File) -> Unit = { it.writeText("new") }) = try {
        saveWhole(File(folder, "whole"), make, open, isEmpty = { document.length() == 0L }, delete = { document.delete() })
        true
    } catch (_: IOException) {
        false
    }

    @Test
    fun `an older backup survives when it cannot be replaced`() {
        val old = temporary.newFile().apply { writeText("older and longer") }
        assertFalse(saveOver(old, open = { throw IOException("read only") }))
        assertFalse(saveOver(old, open = { null }))
        assertFalse(saveOver(old, make = { throw IOException("full") }))
        assertEquals("older and longer", old.readText())
        assertTrue(saveOver(old))
        assertEquals("new", old.readText())
    }

    @Test
    fun `an unfinished backup is deleted`() {
        val half = temporary.newFile().apply { writeText("old") }
        val full = object : OutputStream() {
            override fun write(byte: Int) = throw IOException("full")
        }
        assertFalse(saveOver(half, open = { full }))
        assertFalse(half.exists())
        val created = temporary.newFile()
        assertFalse(saveOver(created, open = { throw IOException("offline") }))
        assertFalse(created.exists())
    }

    @Test
    fun `settings of an older version are upgraded`() {
        val old = """{"version":1,"look":{"text":{"font":"VT323","letterCase":"UPPER"}}}""".toByteArray()
        val read = open(
            changed {
                it["settings.json"] = old
                it.edit("backup.json") { text -> text.replace(Regex("\"settings\": \"[0-9a-f]+\""), "\"settings\": \"${sum(old)}\"") }
            },
        )
        assertEquals("builtin:vt323", read.settings.look.base.font)
        assertEquals(LetterCase.UPPER, read.settings.look.base.letterCase)
        assertEquals(SortBy.NAME, read.settings.look.layout.sort)
    }

    private val clone = "app|95|a/b"

    /** [clone] has settings of every kind, and so has an app of a profile that is long gone. */
    private fun backup(others: List<Long>, main: Long = 0): Backup {
        val keys = listOf(clone, "app|$main|a/b", "app|77|x/y")
        return Backup(
            Manifest(mainProfile = main, otherProfiles = others),
            Settings(
                apps = keys.associateWith { AppSettings(Style(weight = 700)) }, hidden = keys.toSet(), pinned = keys, names = keys.associateWith { it },
            ),
            UsageLog(1, keys.associateWith { Usage(1.0, 2, 3) }), emptyMap(),
        )
    }

    private fun Matched.keys() = listOf(
        settings.apps.keys.toList(), settings.hidden.toList(), settings.pinned, settings.names.keys.toList(), usage.apps.keys.toList(),
    )

    private fun assertKeys(matched: Matched, vararg keys: String) = matched.keys().forEach { assertEquals(keys.toList(), it) }

    @Test
    fun `the same phone keeps every key`() {
        val matched = backup(listOf(95)).matched(Profiles(0, setOf(95, 10)))
        assertKeys(matched, clone, "app|0|a/b", "app|77|x/y")
        assertEquals(0, matched.leftOut)
    }

    @Test
    fun `the only other profile is matched`() {
        val matched = backup(listOf(95)).matched(Profiles(0, setOf(10)))
        assertKeys(matched, "app|10|a/b", "app|0|a/b")
        assertEquals("what belongs to a key stays with it", clone, matched.settings.names["app|10|a/b"])
        assertEquals(0, matched.leftOut)
    }

    @Test
    fun `without a clear match keys are left out`() {
        val matched = backup(listOf(95)).matched(Profiles(0, emptySet()))
        assertKeys(matched, "app|0|a/b")
        assertEquals("each app once, and none of a profile that was gone before", 1, matched.leftOut)
    }

    @Test
    fun `two against one is no clear match`() {
        val matched = backup(listOf(95, 96)).matched(Profiles(0, setOf(10)))
        assertKeys(matched, "app|0|a/b")
        assertEquals(1, matched.leftOut)
    }

    @Test
    fun `the main profile is matched by its role`() {
        assertKeys(backup(listOf(95)).matched(Profiles(11, setOf(95))), clone, "app|11|a/b", "app|77|x/y")
    }

    @Test
    fun `waiting counts each app once`() {
        val some = Settings(
            hidden = setOf("app|0|c/d"), pinned = listOf("app|0|c/d", "app|0|a/b"), names = mapOf("app|0|a/b" to "x"),
            apps = mapOf("app|0|a/b" to AppSettings(), "app|0|e/f" to AppSettings(Style(weight = 700))),
        )
        assertEquals(
            Contents(ownLook = 1, pinned = 2, hidden = 1, renamed = 1, presets = 0, fonts = 0, waiting = 2), some.contents(setOf("app|0|a/b")),
        )
    }

    @Test
    fun `restoring keeps the note about the wallpaper`() {
        val here = Settings(picture = Picture(blur = 5, wallpaperId = 9), pinned = listOf("app|0|q/q"), backedUp = 1)
        assertEquals(settings.copy(picture = here.picture, backedUp = 5_000), here.restored(settings, 5_000))
    }

    @Test
    fun `only the look leaves the rest and the sorting`() {
        val here = settings.copy(look = Look(layout = PageLayout(sort = SortBy.USE, reversed = true)), fonts = emptyList(), backedUp = 1)
        val from = Settings(look = settings.look, hidden = setOf("app|0|q/q"), backedUp = 9)
        val look = from.look.copy(base = from.look.base.copy(font = "imported:8"), layout = PageLayout(columns = 2, sort = SortBy.USE, reversed = true))
        assertEquals(here.copy(look = look), here.withLookOf(from, "imported:8"))
        assertEquals("imported:7", here.withLookOf(from, null).look.base.font)
    }
}
