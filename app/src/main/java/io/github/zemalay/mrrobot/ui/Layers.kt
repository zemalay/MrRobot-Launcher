package io.github.zemalay.mrrobot.ui

import android.graphics.Rect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.ui.settings.Section

/** What lies over the page. */
sealed interface Layer {
    data object None : Layer
    data class NameActions(val entry: Entry, val bounds: Rect) : Layer

    /** [section] null is the first screen; [open] is the title of the setting that is open, such as a color. */
    data class Settings(val section: Section? = null, val open: Int? = null) : Layer
}

/** Outlives rotation, which recreates the activity. */
class Layers : ViewModel() {
    var top by mutableStateOf<Layer>(Layer.None)
    var search by mutableStateOf("")

    /** Text settings tried out but not applied. Shown only under the settings, never stored. */
    var draft: Style?
        get() = tried
        set(value) {
            tried = value
            if (value != null) return
            comparing = false
            if ((top as? Layer.Settings)?.section != Section.TEXT) { // the row that switches these off goes away
                folded = false
                characters = false
            }
        }
    private var tried by mutableStateOf<Style?>(null)
    var comparing by mutableStateOf(false) // shows the saved text settings for a moment
    var folded by mutableStateOf(false) // only the panel's last row is left
    var characters by mutableStateOf(false) // letters and signs in place of the names

    fun shown(saved: Look): Look {
        val style = draft?.takeIf { top is Layer.Settings && !comparing } ?: return saved
        return saved.copy(base = style)
    }

    fun back() {
        val now = top
        when {
            folded -> folded = false
            now is Layer.Settings && now.section != null && now.open == null -> {
                characters = false
                top = Layer.Settings()
            }
            now is Layer.Settings && now.open != null -> top = now.copy(open = null)
            now is Layer.Settings && search.isNotEmpty() -> search = ""
            else -> close()
        }
    }

    fun open(layer: Layer) {
        close()
        top = layer
    }

    fun close() {
        top = Layer.None
        search = ""
        comparing = false
        folded = false
        characters = false
    }
}
