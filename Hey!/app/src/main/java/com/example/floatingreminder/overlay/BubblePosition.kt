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

        fun expandedCard(
            bubbleX: Int,
            bubbleY: Int,
            bubbleSize: Int,
            cardWidth: Int,
            cardHeight: Int,
            screenWidth: Int,
            screenHeight: Int,
            margin: Int,
            placeOnRight: Boolean
        ): BubblePosition {
            val cardX = if (placeOnRight) {
                bubbleX + bubbleSize + margin
            } else {
                bubbleX - cardWidth - margin
            }
            val maxX = (screenWidth - cardWidth - margin).coerceAtLeast(margin)
            val maxY = (screenHeight - cardHeight - margin).coerceAtLeast(margin)
            return BubblePosition(
                x = cardX.coerceIn(margin, maxX),
                y = (bubbleY + (bubbleSize - cardHeight) / 2).coerceIn(margin, maxY)
            )
        }

        fun isInsideDeleteTarget(
            bubbleX: Int,
            bubbleY: Int,
            bubbleSize: Int,
            targetLeft: Int,
            targetTop: Int,
            targetWidth: Int,
            targetHeight: Int
        ): Boolean {
            val centerX = bubbleX + bubbleSize / 2
            val centerY = bubbleY + bubbleSize / 2
            return centerX >= targetLeft &&
                centerX < targetLeft + targetWidth &&
                centerY >= targetTop &&
                centerY < targetTop + targetHeight
        }
    }
}
