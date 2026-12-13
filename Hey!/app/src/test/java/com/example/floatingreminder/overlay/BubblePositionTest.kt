package com.example.floatingreminder.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun expanded_card_is_placed_beside_bubble_and_inside_screen() {
        assertEquals(
            BubblePosition(192, 904),
            BubblePosition.expandedCard(
                bubbleX = 0,
                bubbleY = 1000,
                bubbleSize = 168,
                cardWidth = 840,
                cardHeight = 360,
                screenWidth = 1080,
                screenHeight = 2400,
                margin = 24,
                placeOnRight = true
            )
        )
        assertEquals(
            BubblePosition(48, 904),
            BubblePosition.expandedCard(
                bubbleX = 912,
                bubbleY = 1000,
                bubbleSize = 168,
                cardWidth = 840,
                cardHeight = 360,
                screenWidth = 1080,
                screenHeight = 2400,
                margin = 24,
                placeOnRight = false
            )
        )
    }

    @Test
    fun expanded_card_is_clamped_near_screen_edges() {
        assertEquals(
            BubblePosition(24, 2016),
            BubblePosition.expandedCard(
                bubbleX = 0,
                bubbleY = 2300,
                bubbleSize = 168,
                cardWidth = 840,
                cardHeight = 360,
                screenWidth = 1080,
                screenHeight = 2400,
                margin = 24,
                placeOnRight = false
            )
        )
    }

    @Test
    fun bubble_larger_than_screen_is_clamped_to_origin() {
        assertEquals(
            BubblePosition(0, 0),
            BubblePosition.clamp(50, 50, screenWidth = 80, screenHeight = 90, bubbleSize = 100)
        )
    }

    @Test
    fun bubble_center_inside_delete_target_is_marked_for_removal() {
        assertTrue(
            BubblePosition.isInsideDeleteTarget(
                bubbleX = 510,
                bubbleY = 2200,
                bubbleSize = 100,
                targetLeft = 460,
                targetTop = 2180,
                targetWidth = 160,
                targetHeight = 140
            )
        )
    }

    @Test
    fun bubble_center_outside_delete_target_is_not_marked_for_removal() {
        assertFalse(
            BubblePosition.isInsideDeleteTarget(
                bubbleX = 20,
                bubbleY = 2200,
                bubbleSize = 100,
                targetLeft = 460,
                targetTop = 2180,
                targetWidth = 160,
                targetHeight = 140
            )
        )
    }
}
