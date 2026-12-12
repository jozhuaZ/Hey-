package com.example.floatingreminder.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class BubblePositionTest {
    @Test
    fun dragged_position_is_clamped_to_screen_bounds() {
        assertEquals(
            BubblePosition(0, 0),
            BubblePosition.clamp(-30, -10, screenWidth = 1080, screenHeight = 2400, bubbleSize = 112)
        )
        assertEquals(
            BubblePosition(968, 2288),
            BubblePosition.clamp(1200, 3000, screenWidth = 1080, screenHeight = 2400, bubbleSize = 112)
        )
    }

    @Test
    fun bubble_snaps_to_nearest_edge_and_keeps_vertical_position() {
        assertEquals(
            BubblePosition(0, 600),
            BubblePosition.snapToEdge(200, 600, screenWidth = 1080, screenHeight = 2400, bubbleSize = 112)
        )
        assertEquals(
            BubblePosition(968, 600),
            BubblePosition.snapToEdge(800, 600, screenWidth = 1080, screenHeight = 2400, bubbleSize = 112)
        )
    }

    @Test
    fun bubble_larger_than_screen_is_clamped_to_origin() {
        assertEquals(
            BubblePosition(0, 0),
            BubblePosition.clamp(50, 50, screenWidth = 80, screenHeight = 90, bubbleSize = 100)
        )
    }
}
