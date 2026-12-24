package com.hightechif.swipecleaner.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SwipeContentCompTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val photos = listOf("a", "b", "c", "d")
    private val reviewed = mutableListOf<String>()
    private var index by mutableIntStateOf(0)

    @Test
    fun quickSwipesReviewOnePhotoEach() {
        // Arrange
        setDeck()
        composeRule.mainClock.autoAdvance = false

        // Act: each swipe starts before the previous card has left the screen
        swipeAndWaitTwoFrames(toLeft = true)
        swipeAndWaitTwoFrames(toLeft = false)
        swipeAndWaitTwoFrames(toLeft = true)

        // Assert
        assertThat(reviewed).containsExactly("trash a", "keep b", "trash c").inOrder()
    }

    @Test
    fun swipeStartedBeforeTheNextCardIsDrawnStillCounts() {
        // Arrange
        setDeck()
        composeRule.mainClock.autoAdvance = false

        // Act: the second finger lands before a frame is drawn, and moves after it
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.onRoot().performTouchInput { down(centerRight) }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onRoot().performTouchInput {
            moveTo(center)
            moveTo(centerLeft)
            up()
        }

        // Assert
        assertThat(reviewed).containsExactly("trash a", "trash b").inOrder()
    }

    @Test
    fun shortDragReviewsNothing() {
        // Arrange
        setDeck()

        // Act
        composeRule.onRoot().performTouchInput { swipeLeft(startX = centerX, endX = centerX - width * 0.2f) }
        composeRule.waitForIdle()

        // Assert
        assertThat(reviewed).isEmpty()
    }

    private fun setDeck() {
        composeRule.setContent {
            SwipeContentComp(
                photoPool = photos,
                currentIndex = index,
                onSwipeLeft = { reviewed += "trash ${photos[index]}"; index++ },
                onSwipeRight = { reviewed += "keep ${photos[index]}"; index++ },
                onCardClick = {}
            )
        }
        composeRule.waitForIdle()
    }

    private fun swipeAndWaitTwoFrames(toLeft: Boolean) {
        composeRule.onRoot().performTouchInput { if (toLeft) swipeLeft() else swipeRight() }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
    }
}
