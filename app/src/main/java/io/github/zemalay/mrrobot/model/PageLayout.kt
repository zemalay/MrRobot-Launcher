package io.github.zemalay.mrrobot.model

import kotlinx.serialization.Serializable

/** Where the names stand. Measures are in dp; edges come on top of the room for the camera and the bars. */
@Serializable
data class PageLayout(
    val columns: Int = 0, // 0: names follow each other and break at the edge
    val align: Align = Align.START,
    val gap: Float = 20f,
    val rowHeight: Float = 48f, // at least
    val left: Float = 16f, val right: Float = 16f, // swapped in languages written from the right
    val top: Float = 0f, val bottom: Float = 0f,
    val sort: SortBy = SortBy.NAME, val reversed: Boolean = false,
)

/** [NAME] is A to Z. The others start with the most used, the last opened and the newest app. */
enum class SortBy { NAME, USE, LAST_OPENED, INSTALLED }

/** [SPREAD] shares the spare room of a line between its names. It needs flowing names; in columns it is [START]. */
enum class Align { START, CENTER, END, SPREAD }
