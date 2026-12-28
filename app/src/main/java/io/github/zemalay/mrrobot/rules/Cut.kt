package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.data.Crop
import io.github.zemalay.mrrobot.data.Limits

/** A size in pixels. */
data class Extent(val width: Int, val height: Int)

/** The part of a picture that shows, in its own pixels. */
class Visible(val left: Float, val top: Float, val width: Float, val height: Float)

/** Always inside the picture, and always of the [frame]'s shape. */
fun Crop.visible(picture: Extent, frame: Extent): Visible {
    val scale = scale(picture, frame)
    val width = (frame.width * scale).coerceAtMost(picture.width.toFloat()) // or rounding leaves an edge
    val height = (frame.height * scale).coerceAtMost(picture.height.toFloat())
    return Visible(
        (x * picture.width - width / 2).coerceIn(0f, picture.width - width),
        (y * picture.height - height / 2).coerceIn(0f, picture.height - height), width, height,
    )
}

/** After two fingers around ([x], [y]) in the [frame] have moved by ([dx], [dy]) and apart by [zoomBy]. */
fun Crop.moved(dx: Float, dy: Float, zoomBy: Float, x: Float, y: Float, picture: Extent, frame: Extent): Crop {
    val before = visible(picture, frame)
    val zoomed = copy(zoom = (zoom * zoomBy).coerceIn(Limits.zoom))
    val scale = zoomed.scale(picture, frame)
    // What was under the fingers stays there
    val left = before.left + x * scale(picture, frame) - (x + dx) * scale
    val top = before.top + y * scale(picture, frame) - (y + dy) * scale
    fun at(left: Float, top: Float) =
        zoomed.copy(x = (left + frame.width * scale / 2) / picture.width, y = (top + frame.height * scale / 2) / picture.height)
    // Without what lies past the edge, or the way back would start with nothing happening
    return at(left, top).visible(picture, frame).let { at(it.left, it.top) }
}

/** Pixels of the picture for each one of the frame. */
private fun Crop.scale(picture: Extent, frame: Extent) =
    minOf(picture.width / frame.width.toFloat(), picture.height / frame.height.toFloat()) / zoom
