package com.hightechif.swipecleaner.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.hightechif.swipecleaner.R
import kotlin.math.abs
import kotlin.math.min

private const val SWIPE_THRESHOLD_FRACTION = 0.35f

@Composable
fun screenWidthPx(): Float =
    with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }

@Composable
fun swipeThresholdPx(): Float = screenWidthPx() * SWIPE_THRESHOLD_FRACTION

/** Draws a photo card moved by [offsetX]. It takes no touches, so a card below it stays usable. */
@Composable
fun SwipeCardFaceComp(
    imageUri: String,
    offsetX: Float,
    modifier: Modifier = Modifier
) {
    val screenWidthPx = screenWidthPx()
    val swipeThreshold = swipeThresholdPx()

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(offsetX.toInt(), 0) }
            .graphicsLayer {
                rotationZ = (offsetX / screenWidthPx) * 15f
                val scale = min(1f, 1f - (abs(offsetX) / screenWidthPx) * 0.05f)
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp))
            .background(Color(0xFF252538))
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = imageUri),
            contentDescription = stringResource(R.string.swipe_cd_photo),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
        )

        val dragPercentage = min(1f, abs(offsetX) / swipeThreshold)
        val overlayAlpha = dragPercentage * 0.4f

        if (offsetX > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF4CAF50).copy(alpha = overlayAlpha))
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(50))
                        .padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = stringResource(R.string.swipe_cd_keep),
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.graphicsLayer {
                            val iconScale = 1f + dragPercentage * 0.5f
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                    )
                }
            }
        } else if (offsetX < 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE91E63).copy(alpha = overlayAlpha))
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(50))
                        .padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.swipe_cd_delete),
                        tint = Color(0xFFE91E63),
                        modifier = Modifier.graphicsLayer {
                            val iconScale = 1f + dragPercentage * 0.5f
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                    )
                }
            }
        }
    }
}
