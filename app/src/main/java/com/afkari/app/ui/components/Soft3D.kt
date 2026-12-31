package com.afkari.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.afkari.app.ui.theme.AfkariColors

/**
 * Tactile warm 3D card surface with subtle layered drop shadow, vertical cream gradient,
 * and delicate white specular rim matching the reference aesthetic.
 */
fun Modifier.soft3DSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 8.dp,
    topColor: Color = AfkariColors.CardTop,
    bottomColor: Color = AfkariColors.CardBottom,
    borderColor: Color = AfkariColors.HighlightLight.copy(alpha = 0.85f),
    shadowColor: Color = AfkariColors.ShadowWarm
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = shadowColor.copy(alpha = 0.55f),
        spotColor = shadowColor.copy(alpha = 0.65f)
    )
    .clip(shape)
    .background(Brush.verticalGradient(listOf(topColor, bottomColor)), shape)
    .border(width = 1.dp, color = borderColor, shape = shape)

fun Modifier.soft3DInset(
    shape: Shape = RoundedCornerShape(26.dp),
    backgroundColor: Color = AfkariColors.WellBackground
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                AfkariColors.WellTop,
                backgroundColor,
                AfkariColors.WellBottom
            )
        ),
        shape
    )
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(
                AfkariColors.ShadowSoft.copy(alpha = if (AfkariColors.isDark) 0.85f else 0.65f),
                AfkariColors.HighlightLight.copy(alpha = if (AfkariColors.isDark) 0.5f else 0.8f)
            )
        ),
        shape = shape
    )

fun Modifier.sagePeachGradient(shape: Shape = RoundedCornerShape(20.dp)): Modifier = this
    .shadow(
        elevation = 8.dp,
        shape = shape,
        ambientColor = AfkariColors.SageStart.copy(alpha = 0.4f),
        spotColor = AfkariColors.PeachEnd.copy(alpha = 0.45f)
    )
    .clip(shape)
    .background(
        Brush.linearGradient(
            listOf(
                AfkariColors.SageStart,
                AfkariColors.SageMid,
                AfkariColors.PeachEnd
            )
        ),
        shape
    )
    .border(1.dp, Color.White.copy(alpha = if (AfkariColors.isDark) 0.25f else 0.55f), shape)

fun Modifier.audioCard3D(shape: Shape = RoundedCornerShape(22.dp)): Modifier = this
    .shadow(
        elevation = 10.dp,
        shape = shape,
        ambientColor = AfkariColors.AudioSage.copy(alpha = 0.45f),
        spotColor = AfkariColors.AudioTerracotta.copy(alpha = 0.5f)
    )
    .clip(shape)
    .background(
        Brush.horizontalGradient(
            listOf(
                AfkariColors.AudioTerracotta,
                AfkariColors.AudioMid,
                AfkariColors.AudioSage
            )
        ),
        shape
    )
    .border(1.dp, Color.White.copy(alpha = if (AfkariColors.isDark) 0.2f else 0.45f), shape)

@Composable
fun Soft3DCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    topColor: Color = AfkariColors.CardTop,
    bottomColor: Color = AfkariColors.CardBottom,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "circlePress"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .soft3DSurface(
                shape = CircleShape,
                elevation = if (pressed) 3.dp else 7.dp,
                topColor = topColor,
                bottomColor = bottomColor
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(0.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 0.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun Soft3DPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false,
    topColor: Color = AfkariColors.CardTop,
    bottomColor: Color = AfkariColors.CardBottom,
    contentPaddingHorizontal: Dp = 14.dp,
    contentPaddingVertical: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "pillPress"
    )
    val shape = RoundedCornerShape(50)
    val baseMod = if (isAccent) {
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .sagePeachGradient(shape)
    } else {
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .soft3DSurface(
                shape = shape,
                elevation = if (pressed) 2.dp else 5.dp,
                topColor = topColor,
                bottomColor = bottomColor
            )
    }
    Box(
        modifier = baseMod
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = contentPaddingHorizontal, vertical = contentPaddingVertical),
        contentAlignment = Alignment.Center,
        content = content
    )
}
