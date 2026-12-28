package io.github.zemalay.mrrobot.rules

/**
 * Three box blurs come close to a soft, round one. Running sums make the time independent of the [radius].
 * [pixels] are solid colors, row by row, and are changed in place.
 */
fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int) {
    val line = IntArray(maxOf(width, height))
    repeat(3) {
        for (y in 0 until height) blurLine(pixels, y * width, 1, width, radius, line)
        for (x in 0 until width) blurLine(pixels, x, width, height, radius, line)
    }
}

/** One row or column of [count] pixels. Its ends repeat beyond the edge. */
private fun blurLine(pixels: IntArray, start: Int, step: Int, count: Int, radius: Int, line: IntArray) {
    for (i in 0 until count) line[i] = pixels[start + i * step]
    val last = count - 1
    val window = 2 * radius + 1
    var red = window / 2 // rounds instead of cutting off, or every pass would darken
    var green = red
    var blue = red
    for (i in -radius..radius) {
        val color = line[i.coerceIn(0, last)]
        red += color shr 16 and 255
        green += color shr 8 and 255
        blue += color and 255
    }
    for (i in 0 until count) {
        pixels[start + i * step] = (255 shl 24) or (red / window shl 16) or (green / window shl 8) or (blue / window)
        val comes = line[minOf(i + radius + 1, last)]
        val goes = line[maxOf(i - radius, 0)]
        red += (comes shr 16 and 255) - (goes shr 16 and 255)
        green += (comes shr 8 and 255) - (goes shr 8 and 255)
        blue += (comes and 255) - (goes and 255)
    }
}
