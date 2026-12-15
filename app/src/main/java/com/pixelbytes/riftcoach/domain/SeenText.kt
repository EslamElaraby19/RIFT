package com.pixelbytes.riftcoach.domain

/**
 * A line of text read from the screen and where it sits in the image.
 * [left], [top], [right] and [bottom] are 0–1 fractions of the image width and height.
 */
data class SeenText(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val width: Float get() = right - left
}
