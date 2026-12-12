package com.example.floatingreminder.overlay

data class BubblePosition(val x: Int, val y: Int) {
    companion object {
        fun clamp(
            x: Int,
            y: Int,
            screenWidth: Int,
            screenHeight: Int,
            bubbleSize: Int
        ): BubblePosition {
            val maxX = (screenWidth - bubbleSize).coerceAtLeast(0)
            val maxY = (screenHeight - bubbleSize).coerceAtLeast(0)
            return BubblePosition(
                x = x.coerceIn(0, maxX),
                y = y.coerceIn(0, maxY)
            )
        }

        fun snapToEdge(
            x: Int,
            y: Int,
            screenWidth: Int,
            screenHeight: Int,
            bubbleSize: Int
        ): BubblePosition {
            val clamped = clamp(x, y, screenWidth, screenHeight, bubbleSize)
            val maxX = (screenWidth - bubbleSize).coerceAtLeast(0)
            val snappedX = if (clamped.x + bubbleSize / 2 < screenWidth / 2) 0 else maxX
            return BubblePosition(snappedX, clamped.y)
        }
    }
}
