package com.hightechif.swipecleaner.ui.component

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.sign

private const val EXIT_DISTANCE_FRACTION = 1.2f

data class DepartingCard(val imageUri: String, val startOffsetX: Float)

/** Moves a swiped card off the screen, then calls [onGone]. */
@Composable
fun DepartingCardComp(card: DepartingCard, onGone: () -> Unit) {
    val exitOffsetX = sign(card.startOffsetX) * screenWidthPx() * EXIT_DISTANCE_FRACTION
    var offsetX by remember { mutableFloatStateOf(card.startOffsetX) }

    LaunchedEffect(card) {
        animate(initialValue = card.startOffsetX, targetValue = exitOffsetX) { value, _ -> offsetX = value }
        onGone()
    }

    SwipeCardFaceComp(imageUri = card.imageUri, offsetX = offsetX)
}
