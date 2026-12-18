package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.FindzoChampagneGold
import com.example.ui.theme.FindzoMidnight
import com.example.ui.theme.FindzoRose
import com.example.ui.theme.FindzoSapphireGlow
import kotlinx.coroutines.delay

/**
 * Luxury Findzo emblem badge displaying the custom brushed-gold & sapphire logo
 * inside a refined squircle frame with a subtle animated specular sheen.
 */
@Composable
fun FindzoBrandLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    cornerRadius: Dp = 14.dp,
    showSpecularSheen: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                FindzoChampagneGold.copy(alpha = 0.85f),
                FindzoSapphireGlow.copy(alpha = 0.65f),
                FindzoChampagneGold.copy(alpha = 0.45f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = shape, ambientColor = FindzoMidnight, spotColor = FindzoMidnight)
            .clip(shape)
            .background(FindzoMidnight)
            .border(width = 1.25.dp, brush = borderBrush, shape = shape)
            .then(if (showSpecularSheen) Modifier.premiumShimmerSweep(alpha = 0.16f, durationMillis = 3600) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_findzo_luxury_logo_1797517721442),
            contentDescription = "Findzo logo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

/**
 * Tactile spring press-scale modifier for premium cards and interactive surfaces.
 */
fun Modifier.premiumClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.975f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "premium_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Subtle continuous diagonal light sheen for hero cards and luxury badges.
 */
fun Modifier.premiumShimmerSweep(
    alpha: Float = 0.14f,
    durationMillis: Int = 3400
): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "luxury_shimmer")
    val progress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )
    drawWithContent {
        drawContent()
        val width = size.width
        val height = size.height
        val startX = width * progress
        val band = width * 0.42f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = alpha),
                    Color.Transparent
                ),
                start = Offset(startX - band, 0f),
                end = Offset(startX + band, height)
            )
        )
    }
}

/**
 * Smooth staggered entrance animation (< 280ms) for section cards and hero blocks.
 */
@Composable
fun AnimatedSectionEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(delayMillis == 0) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        ) + slideInVertically(
            initialOffsetY = { it / 8 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    ) {
        content()
    }
}

/**
 * Spring-pop animated wishlist heart button preserving full 48dp touch target.
 */
@Composable
fun AnimatedWishlistHeartButton(
    isWishlisted: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var bounceTrigger by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (bounceTrigger) 1.28f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        finishedListener = { bounceTrigger = false },
        label = "wishlist_heart_scale"
    )
    val tint by animateColorAsState(
        targetValue = if (isWishlisted) FindzoRose else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "wishlist_heart_tint"
    )

    IconButton(
        onClick = {
            bounceTrigger = true
            onClick()
        },
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}
