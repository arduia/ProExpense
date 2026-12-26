package com.arduia.expense.shared

/** The part of a photo to keep, in photo widths: a photo is 1 wide and as high as its shape makes it. */
data class CropSquare(
    val left: Float,
    val top: Float,
    val side: Float,
)

enum class CropCorner(
    internal val isRight: Boolean,
    internal val isBottom: Boolean,
) {
    TOP_LEFT(isRight = false, isBottom = false),
    TOP_RIGHT(isRight = true, isBottom = false),
    BOTTOM_LEFT(isRight = false, isBottom = true),
    BOTTOM_RIGHT(isRight = true, isBottom = true),
}

/** The square on a photo [height] photo widths high: it always stays square and inside (REQ-MORE-3 R7). */
data class CropFrame(
    val height: Float,
) {
    private val largestSide = minOf(1f, height)
    private val smallestSide = largestSide * SMALLEST_SHARE

    fun largest() = CropSquare((1f - largestSide) / 2, (height - largestSide) / 2, largestSide)

    fun moved(
        from: CropSquare,
        dx: Float,
        dy: Float,
    ) = inside(from.left + dx, from.top + dy, from.side)

    /** Follows the finger along the diagonal; the opposite corner stays where it is. */
    fun resized(
        from: CropSquare,
        corner: CropCorner,
        dx: Float,
        dy: Float,
    ): CropSquare {
        val growth = ((if (corner.isRight) dx else -dx) + (if (corner.isBottom) dy else -dy)) / 2
        val roomAcross = if (corner.isRight) 1f - from.left else from.left + from.side
        val roomDown = if (corner.isBottom) height - from.top else from.top + from.side
        val side = (from.side + growth).coerceAtMost(minOf(roomAcross, roomDown)).coerceAtLeast(smallestSide)
        return inside(
            left = if (corner.isRight) from.left else from.left + from.side - side,
            top = if (corner.isBottom) from.top else from.top + from.side - side,
            side = side,
        )
    }

    /** Grows or shrinks around the middle, for people who do not drag. */
    fun scaled(
        from: CropSquare,
        factor: Float,
    ): CropSquare {
        val side = (from.side * factor).coerceIn(smallestSide, largestSide)
        val shift = (from.side - side) / 2
        return inside(from.left + shift, from.top + shift, side)
    }

    private fun inside(
        left: Float,
        top: Float,
        side: Float,
    ) = CropSquare(
        left = left.coerceIn(0f, (1f - side).coerceAtLeast(0f)),
        top = top.coerceIn(0f, (height - side).coerceAtLeast(0f)),
        side = side,
    )

    private companion object {
        const val SMALLEST_SHARE = 0.25f
    }
}
