package com.hightechif.swipecleaner.ui.component

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.hightechif.swipecleaner.ui.theme.SwipeCleanerTheme
import kotlin.math.abs

/**
 * Reports a swipe as soon as the finger lifts, with the offset where it lifted, and snaps back
 * for the next photo. The caller animates the swiped photo out.
 *
 * Keep one instance for the whole deck. A gesture belongs to the instance it started on, so
 * replacing the instance per photo loses a swipe that starts before the next photo is drawn.
 */
@Composable
fun SwipeableCardComp(
    imageUri: String,
    onSwiped: (offsetX: Float) -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swipeThreshold = swipeThresholdPx()
    val currentOnSwiped by rememberUpdatedState(onSwiped)
    val currentOnCardClick by rememberUpdatedState(onCardClick)
    var offsetX by remember { mutableFloatStateOf(0f) }
    var isHeld by remember { mutableStateOf(false) }

    LaunchedEffect(isHeld) {
        if (!isHeld) animate(initialValue = offsetX, targetValue = 0f) { value, _ -> offsetX = value }
    }

    SwipeCardFaceComp(
        imageUri = imageUri,
        offsetX = offsetX,
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(onTap = { currentOnCardClick() })
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { isHeld = true },
                    onDragEnd = {
                        val releasedOffsetX = offsetX
                        isHeld = false
                        if (abs(releasedOffsetX) > swipeThreshold) {
                            offsetX = 0f
                            currentOnSwiped(releasedOffsetX)
                        }
                    },
                    onDragCancel = { isHeld = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount
                    }
                )
            }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0F14)
@Composable
private fun SwipeableCardCompPreview() {
    SwipeCleanerTheme {
        SwipeableCardComp(imageUri = "", onSwiped = {}, onCardClick = {})
    }
}
