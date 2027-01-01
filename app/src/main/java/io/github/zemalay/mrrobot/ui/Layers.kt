package io.github.zemalay.mrrobot.ui

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.zemalay.mrrobot.R
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.Crop
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.model.PageLayout
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.rules.drawn
import io.github.zemalay.mrrobot.rules.styled
import io.github.zemalay.mrrobot.ui.settings.AppFilter
import io.github.zemalay.mrrobot.ui.settings.FontFilter
import io.github.zemalay.mrrobot.ui.settings.Section
import io.github.zemalay.mrrobot.ui.settings.Task
import kotlinx.coroutines.Job

/** What lies over the page. */
sealed interface Layer {
    data object None : Layer
    data object Prompt : Layer

    /**
     * [bounds] of the name on screen, while the page was scrolled by [scrolled] and the name was [top] below its start.
     * [top] is null when the name was not touched on the page but in the search.
     */
    data class NameActions(val entry: Entry, val bounds: Rect, val scrolled: Int, val top: Int?) : Layer

    /** The field for the name of the app whose menu was open. */
    data class Rename(val menu: NameActions) : Layer

    /**
     * [section] null is the first screen; [open] is the title of the setting that is open, such as a color.
     * [font] and [preset] are the ids of the imported font and the preset whose details are shown in their list.
     * With [app], the settings are those of that app alone. [from] is set when it is returned to.
     */
    data class Settings(
        val section: Section? = null, val open: Int? = null, val font: String? = null, val preset: String? = null,
        val app: NameActions? = null, val from: Return? = null,
    ) : Layer

    /** To the row of [task], with the panel [scrolled] as it was. */
    data class Return(val task: Task, val scrolled: Int)

    /** Which part of the [picture] becomes the wallpaper. [isNew]: it was just chosen. */
    class Framing(val picture: Bitmap, val isNew: Boolean) : Layer
}

/** Text settings, and for the page also its [layout], as they would be after applying. */
data class Draft(val style: Style, val layout: PageLayout? = null)

/** Outlives rotation, which recreates the activity. */
class Layers : ViewModel() {
    var top by mutableStateOf<Layer>(Layer.None)
    val typed = TextFieldState() // in the prompt
    var search by mutableStateOf("") // in the settings
    var fontFilter by mutableStateOf(FontFilter()) // stays while a font's details are open

    var appFilter by mutableStateOf(AppFilter())

    /** The key of the app whose text settings are open. Null when they are those of the page. */
    val target get() = (top as? Layer.Settings)?.app?.entry?.key?.encode()

    /** Settings tried out but not applied. Shown only under the settings, never stored. Each [target] has its own. */
    var draft: Draft?
        get() = draftOf(target)
        set(value) = setDraft(target, value)

    fun draftOf(target: String?) = drafts[target ?: PAGE]

    fun setDraft(target: String?, value: Draft?) {
        if (value != null) {
            drafts[target ?: PAGE] = value
            return
        }
        drafts.remove(target ?: PAGE)
        comparing = false
        if ((top as? Layer.Settings)?.section?.drafted != true) { // the row that switches these off goes away
            folded = false
            characters = false
        }
    }
    private val drafts = mutableStateMapOf<String, Draft>()
    var comparing by mutableStateOf(false) // shows the saved settings for a moment
    var folded by mutableStateOf(false) // only the panel's last row is left
    var characters by mutableStateOf(false) // letters and signs in place of the names

    var reading by mutableStateOf<Job?>(null) // a font file is being read

    // What the file being picked is for. Back may lead elsewhere before it has been read
    var replacing: String? = null // an imported font
    var pickedFor: Layer.NameActions? = null // a single app

    var picking by mutableStateOf<Job?>(null) // a picture is being read
    var crop by mutableStateOf(Crop()) // while it is framed
    var leftAt = 0 // how far the last panel was scrolled when it went away
    var wallpaperBefore: Int? = null // its number while the live wallpapers are open

    /** The font file to add or not. Goes away with the font list. */
    var candidate by mutableStateOf<Candidate?>(null)
        private set

    fun offer(font: Candidate) {
        reading = null
        val filter = fontFilter
        open(Layer.Settings(Section.TEXT, R.string.set_font, app = pickedFor))
        fontFilter = filter // the list is what cancelling returns to
        candidate = font
    }

    var opening by mutableStateOf<Job?>(null) // a backup is being read

    /** The backup to restore or not. */
    var offer by mutableStateOf<Offer?>(null)
        private set

    fun offer(backup: Offer) {
        opening = null
        open(Layer.Settings(Section.LOOKS, from = Layer.Return(Task.OPEN_BACKUP, 0)))
        offer = backup
    }

    /** It is being restored, which needs its files and then deletes them. */
    fun handOver() = offer.also { offer = null }

    fun frame(picture: Bitmap, crop: Crop, isNew: Boolean) {
        picking = null
        this.crop = crop
        open(Layer.Framing(picture, isNew))
    }

    /** The candidate was added, so its file stays. The list shows it, whatever was filtered. */
    fun accept() {
        candidate = null
        fontFilter = FontFilter()
    }

    fun discard() {
        candidate?.discard()
        candidate = null
        offer?.discard()
        offer = null
    }

    override fun onCleared() = discard()

    fun shown(saved: Settings): Settings {
        val draft = draft?.takeIf { top is Layer.Settings && !comparing } ?: return saved
        return saved.with(target, draft)
    }

    fun dropDrafts() {
        draft = null
        drafts.clear()
    }

    /** Drafts must not bring back an imported font that is gone. [saved] no longer has it either. */
    fun dropFont(styleId: String, saved: Settings) = drafts.filterValues { it.style.font == styleId }.forEach { (key, draft) ->
        val new = draft.copy(style = draft.style.copy(font = if (key == PAGE) "system:default" else null))
        val same = if (key == PAGE) new.sameAs(saved.look) else new.style == (saved.apps[key]?.style ?: Style())
        if (same) drafts.remove(key) else drafts[key] = new
    }

    fun back() {
        val now = top
        when {
            folded -> folded = false
            candidate != null || offer != null -> discard()
            now is Layer.Rename -> top = now.menu
            now is Layer.Framing ->
                top = Layer.Settings(Section.COLORS, from = Layer.Return(if (now.isNew) Task.PICK_PICTURE else Task.FRAME_PICTURE, leftAt))
            now is Layer.Settings && (now.font ?: now.preset) != null -> top = now.copy(font = null, preset = null)
            now is Layer.Settings && now.section != null && now.open == null -> {
                characters = false
                top = now.app ?: Layer.Settings()
            }
            now is Layer.Settings && now.open != null -> {
                fontFilter = FontFilter()
                appFilter = AppFilter()
                top = now.copy(open = null)
            }
            now is Layer.Settings && search.isNotEmpty() -> search = ""
            else -> close()
        }
    }

    fun open(layer: Layer) {
        close()
        top = layer
    }

    fun close() {
        reading?.cancel()
        reading = null
        picking?.cancel()
        picking = null
        opening?.cancel()
        opening = null
        discard()
        top = Layer.None
        typed.clearText()
        search = ""
        fontFilter = FontFilter()
        appFilter = AppFilter()
        comparing = false
        folded = false
        characters = false
    }
}

/** [target] is the app the [draft] is for, or null for the page. */
fun Settings.with(target: String?, draft: Draft): Settings =
    if (target != null) styled(target, draft.style)
    else copy(look = look.copy(base = draft.style, layout = draft.layout ?: look.layout))

/** Whether applying it to the page would change nothing to see. */
fun Draft.sameAs(look: Look) = style.drawn == look.base.drawn && (layout ?: look.layout) == look.layout

private const val PAGE = "" // no app has this key
