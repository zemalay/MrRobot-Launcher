package io.github.zemalay.mrrobot.ui

import android.graphics.Rect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.ui.settings.Section

/** What lies over the page. */
sealed interface Layer {
    data object None : Layer
    data class NameActions(val entry: Entry, val bounds: Rect) : Layer

    /** [section] null is the first screen; [open] is the title of the setting whose color picker is open. */
    data class Settings(val section: Section? = null, val open: Int? = null) : Layer
}

/** Outlives rotation, which recreates the activity. */
class Layers : ViewModel() {
    var top by mutableStateOf<Layer>(Layer.None)
    var search by mutableStateOf("")

    fun back() {
        val now = top
        when {
            now is Layer.Settings && now.open != null -> top = now.copy(open = null)
            now is Layer.Settings && now.section != null -> top = Layer.Settings()
            now is Layer.Settings && search.isNotEmpty() -> search = ""
            else -> close()
        }
    }

    fun close() {
        top = Layer.None
        search = ""
    }
}
