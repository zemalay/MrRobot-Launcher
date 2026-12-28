package io.github.zemalay.mrrobot.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Point
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.Display
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.data.Crop
import io.github.zemalay.mrrobot.data.JsonFile
import io.github.zemalay.mrrobot.data.Picture
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.rules.Extent
import io.github.zemalay.mrrobot.rules.boxBlur
import io.github.zemalay.mrrobot.rules.visible
import io.github.zemalay.mrrobot.ui.settings.withWallpaper
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Makes a picture the wallpaper of the home screen, as framed and blurred by the user. Android draws it from then on.
 * Everything here is called on the main thread. Nothing asks Android anything before [refresh].
 */
class Wallpaper(private val context: Context, private val settings: JsonFile<Settings>, private val scope: CoroutineScope) {
    private val manager by lazy { WallpaperManager.getInstance(context) }
    private val file = File(context.noBackupFilesDir, "wallpaper") // the whole picture, to frame and blur it again
    private val new = File(context.noBackupFilesDir, "wallpaper.new") // read, but not used yet

    private var ours by mutableStateOf<Picture?>(null)
    private var wanted by mutableStateOf<Picture?>(null) // not set yet

    /** The picture from here that is the wallpaper, or is about to be. Null if the wallpaper is someone else's. */
    val current get() = wanted ?: ours

    /** What the wallpaper is going to look like, until Android shows it. */
    var preview by mutableStateOf<Bitmap?>(null)
        private set

    private var isOpen = false
    private var fresh = false // [wanted] is about the new file
    private var framed: Deferred<Bitmap>? = null // the part that shows, at the size of the screen and not blurred
    private var setting: Job? = null
    private var hurry = CompletableDeferred<Unit>()
    private var drawing: Job? = null
    private var closing: Job? = null
    private val oneByOne = Mutex()

    val allowed get() = manager.isWallpaperSupported && manager.isSetWallpaperAllowed

    /** Android gives every new wallpaper a new number. */
    val number get() = manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)

    /** The screen held upright, whichever way it is held now. */
    val screen: Extent
        get() = Point().let {
            @Suppress("DEPRECATION") // its successor needs a window
            context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealSize(it)
            Extent(minOf(it.x, it.y), maxOf(it.x, it.y))
        }

    /** The settings are open: finds out whether the wallpaper is still ours, and forgets the picture if not. */
    fun refresh() {
        closing?.cancel()
        isOpen = true
        if (wanted != null) return
        val saved = (settings.state.value ?: return).picture
        ours = saved?.takeIf { it.wallpaperId > 0 && it.wallpaperId == number && file.exists() }
        if (ours != null) return
        release()
        file.delete()
        if (saved != null) settings.edit { it.copy(picture = null) }
    }

    /** The settings are closed. */
    fun finish() {
        if (!isOpen) return
        isOpen = false
        setNow()
        closing?.cancel()
        closing = scope.launch {
            setting?.join()
            delay(300) // Android draws the new wallpaper a little later
            release()
            new.delete()
        }
    }

    private fun release() {
        drawing?.cancel()
        framed = null
        preview = null
    }

    /** Copies a picture into our storage, upright and not larger than needed. Throws [Refusal]. */
    suspend fun read(from: Uri): Bitmap {
        setNow()
        setting?.join() // it may still need the last new file
        return withContext(Dispatchers.IO) {
            try {
                decode(from).also { picture ->
                    // Written anew, so without the place and the camera
                    new.outputStream().use { if (!picture.compress(Bitmap.CompressFormat.JPEG, 95, it)) throw IOException("not written") }
                }
            } catch (e: Throwable) { // pictures come from any app, and may need more memory than there is
                new.delete()
                if (e is CancellationException || e is Error && e !is OutOfMemoryError) throw e
                Log.w(TAG, "Picture not read", e)
                throw Refusal(R.string.picture_unreadable)
            }
        }
    }

    /** The whole picture that is set now. */
    suspend fun stored(): Bitmap? {
        setNow()
        setting?.join() // until then the file may be that of the picture before
        return try {
            load()
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Picture not loaded", e)
            null
        }
    }

    private suspend fun load(): Bitmap? = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(file.path) }

    /** Makes [picture] the wallpaper. [isNew]: it comes from [read], not from [stored]. */
    fun use(picture: Bitmap, crop: Crop, isNew: Boolean) {
        val screen = screen
        framed = scope.async(Dispatchers.Default) { frame(picture, crop, screen) }
        fresh = fresh || isNew
        set(Picture(current?.blur ?: 0, crop = crop), wait = 0)
    }

    /** Shows it at once, and sets it when no other value follows. */
    fun blur(percent: Int) {
        val now = current ?: return
        if (percent == now.blur) return
        val screen = screen
        val framed = framed ?: scope.async(Dispatchers.Default) { frame(load() ?: throw IOException("no picture"), now.crop, screen) }.also { framed = it }
        set(now.copy(blur = percent), wait = 500)
        if (drawing?.isActive == true) return // it goes on with the newest value
        drawing = scope.launch {
            try {
                val small = withContext(Dispatchers.Default) { framed.await().run { scale(width / 2, height / 2) } }
                var drawn: Int? = null
                while (true) {
                    val next = wanted?.blur?.takeIf { it != drawn } ?: break
                    preview = withContext(Dispatchers.Default) { blurred(small, next) }
                    drawn = next
                }
            } catch (e: IOException) { // setting it fails too, and says so
                Log.w(TAG, "No preview", e)
            } catch (e: OutOfMemoryError) {
                Log.w(TAG, "No preview", e)
            }
        }
    }

    /** Does not wait for another value any longer. */
    fun setNow() {
        hurry.complete(Unit)
    }

    private fun set(next: Picture, wait: Long) {
        wanted = next
        setting?.cancel() // unless Android has it already
        val hurry = CompletableDeferred<Unit>().also { hurry = it }
        val framed = framed ?: return
        setting = scope.launch {
            withTimeoutOrNull(wait) { hurry.await() }
            val full = try {
                withContext(Dispatchers.Default) { blurred(framed.await(), next.blur) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (e is Error && e !is OutOfMemoryError) throw e
                Log.w(TAG, "Wallpaper not drawn", e)
                return@launch failed(next)
            }
            drawing?.cancel()
            preview = full
            withContext(NonCancellable) { oneByOne.withLock { hand(full, next) } }
        }
    }

    /** Gives it to Android and notes what was given. */
    private suspend fun hand(full: Bitmap, next: Picture) {
        val isNew = fresh
        val id = withContext(Dispatchers.IO) {
            try {
                // Someone else's wallpaper must not be replaced by a late value for ours
                val may = if (isNew) new.exists() else ours?.wallpaperId == number
                val given = if (may) manager.setBitmap(full, null, true, WallpaperManager.FLAG_SYSTEM) else 0
                if (given > 0 && isNew && !new.renameTo(file)) 0 else given
            } catch (e: Exception) {
                Log.w(TAG, "Wallpaper not set", e)
                0
            }
        }
        if (id <= 0) return failed(next)
        if (isNew) fresh = false // or it belongs to a picture chosen meanwhile
        val set = next.copy(wallpaperId = id)
        settings.edit { it.copy(picture = set, look = if (isNew) it.look.withWallpaper(true) else it.look) }
        ours = set
        if (wanted == next) wanted = null
        settings.save()
    }

    private fun failed(next: Picture) {
        if (wanted != next) return // another one is on its way
        wanted = null
        fresh = false
        release()
        Toast.makeText(context, R.string.wallpaper_failed, Toast.LENGTH_LONG).show()
    }

    private fun decode(from: Uri): Bitmap {
        val picture = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, from)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                val (width, height) = info.size.run { width to height }
                val by = shrink(width, height)
                if (by < 1) decoder.setTargetSize((width * by).toInt().coerceAtLeast(1), (height * by).toInt().coerceAtLeast(1))
            }
        } else {
            decodeBefore9(from)
        }
        if (!picture.hasAlpha()) return picture
        return createBitmap(picture.width, picture.height).also {
            Canvas(it).run {
                drawColor(Color.BLACK)
                drawBitmap(picture, 0f, 0f, null)
            }
        }
    }

    private fun decodeBefore9(from: Uri): Bitmap {
        fun open() = context.contentResolver.openInputStream(from) ?: throw IOException("no content")
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, size) }
        if (size.outWidth <= 0) throw IOException("not a picture")
        val by = shrink(size.outWidth, size.outHeight)
        val options = BitmapFactory.Options().apply { inSampleSize = generateSequence(1) { it * 2 }.first { it * by >= 1 } }
        val picture = open().use { BitmapFactory.decodeStream(it, null, options) } ?: throw IOException("not a picture")
        val turn = Matrix().apply {
            when (open().use { ExifInterface(it) }.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(270f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
            }
        }
        return if (turn.isIdentity) picture else Bitmap.createBitmap(picture, 0, 0, picture.width, picture.height, turn, true)
    }

    private companion object {
        const val TAG = "MrRobot"
        const val MOST_PIXELS = 8_000_000f // about three times those of the screen, so there is something to zoom into
        const val LONGEST = 8192f // what a graphics chip can hold in one piece
        const val STRONGEST = 0.06f // of the screen's width
        const val RADIUS = 8f // enough for a smooth result; larger ones are blurred at a smaller size

        fun shrink(width: Int, height: Int) =
            minOf(1f, sqrt(MOST_PIXELS / width / height), LONGEST / maxOf(width, height))

        fun frame(picture: Bitmap, crop: Crop, screen: Extent): Bitmap {
            val part = crop.visible(Extent(picture.width, picture.height), screen)
            val whole = RectF(0f, 0f, screen.width.toFloat(), screen.height.toFloat())
            val fit = Matrix().apply {
                setRectToRect(RectF(part.left, part.top, part.left + part.width, part.top + part.height), whole, Matrix.ScaleToFit.FILL)
            }
            return createBitmap(screen.width, screen.height).also { Canvas(it).drawBitmap(picture, fit, Paint(Paint.FILTER_BITMAP_FLAG)) }
        }

        fun blurred(picture: Bitmap, percent: Int): Bitmap {
            if (percent == 0) return picture
            var small = picture
            var radius = percent / 100f * STRONGEST * picture.width
            while (radius > RADIUS) { // in halves, so that no pixel is skipped
                small = small.scale((small.width / 2).coerceAtLeast(1), (small.height / 2).coerceAtLeast(1))
                radius /= 2
            }
            val (width, height) = small.width to small.height
            val pixels = IntArray(width * height).also { small.getPixels(it, 0, width, 0, 0, width, height) }
            boxBlur(pixels, width, height, radius.roundToInt().coerceAtLeast(1))
            return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).scale(picture.width, picture.height)
        }
    }
}
