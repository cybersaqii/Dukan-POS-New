package com.example.ui.theme

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale

private fun formatRupee(amount: Double): String {
    val safeAmount = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return try {
        "Rs. " + String.format(Locale.US, "%,.0f", safeAmount)
    } catch (e: Throwable) {
        "Rs. ${safeAmount.toLong()}"
    }
}

private enum class ButtonPressState { Idle, Pressed }

/**
 * Reusable modifier for snappy, tactile bounce feedback on click.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    var buttonState by remember { mutableStateOf(ButtonPressState.Idle) }
    val scale by animateFloatAsState(
        targetValue = if (buttonState == ButtonPressState.Pressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bounce_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onPress = {
                    buttonState = ButtonPressState.Pressed
                    tryAwaitRelease()
                    buttonState = ButtonPressState.Idle
                },
                onTap = {
                    onClick()
                }
            )
        }
}

/**
 * Animated count-up text component for revenues, sales counts, prices, etc.
 */
@Composable
fun AnimatedCountText(
    targetValue: Int,
    prefix: String = "",
    suffix: String = "",
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    durationMillis: Int = 700
) {
    val animatedValue by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = "count_up"
    )
    Text(
        text = "$prefix$animatedValue$suffix",
        style = textStyle,
        modifier = modifier
    )
}

/**
 * Animated count-up text component for currency values (Double / Float).
 */
@Composable
fun AnimatedCurrencyText(
    targetAmount: Double,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    val animatedAmount by animateFloatAsState(
        targetValue = targetAmount.toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "currency_count"
    )
    Text(
        text = formatRupee(animatedAmount.toDouble()),
        style = textStyle,
        color = color,
        modifier = modifier
    )
}

/**
 * Floating/Breathing empty state icon.
 */
@Composable
fun FloatingEmptyStateIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 56.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "floating")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offsetY"
    )

    Box(
        modifier = modifier.graphicsLayer { translationY = offsetY },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Branded pulsing logo loader for loading states.
 */
@Composable
fun PulsingLogoLoader(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    color: Color = Color(0xFF7C3AED)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Storefront,
            contentDescription = "Loading...",
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

/**
 * Staggered entrance wrapper for card items in lists/grids.
 */
@Composable
fun StaggeredAnimatedItem(
    index: Int,
    visible: Boolean = true,
    delayPerItem: Int = 60,
    content: @Composable () -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            kotlinx.coroutines.delay((index * delayPerItem).toLong())
            isVisible = true
        } else {
            isVisible = false
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(300)) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(300, easing = FastOutSlowInEasing)
        ),
        exit = fadeOut(animationSpec = tween(150))
    ) {
        content()
    }
}

/**
 * Subtle 3D tilt/depth effect for hero cards on scroll.
 */
fun Modifier.hero3dTilt(
    scrollState: ScrollState
): Modifier = composed {
    val density = LocalDensity.current
    this.graphicsLayer {
        val scrollOffset = scrollState.value
        val rotationXVal = (scrollOffset * 0.02f).coerceIn(-5f, 5f)
        rotationX = rotationXVal
        cameraDistance = 12 * density.density
    }
}
