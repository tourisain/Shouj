package com.tourisain.shouj.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

val CapsuleShape = RoundedCornerShape(50)
val GlassSurface = Color(0xFFF6F4EE)

/**
 * The one button in Shouj. It is a real refracted glass surface: the collection
 * behind it is sampled, softly blurred, tinted and bent through a lens at the rim.
 */
@Composable
fun LiquidGlassButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CapsuleShape,
    dark: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp),
    contentDescription: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 720f),
        label = "glass-press"
    )
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.38f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 600f),
        label = "glass-enabled"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(2.5f.dp.toPx())
                    lens(
                        refractionHeight = 11.dp.toPx(),
                        refractionAmount = 20.dp.toPx()
                    )
                },
                highlight = {
                    Highlight(
                        width = 0.7.dp,
                        alpha = if (dark) 0.42f else 0.72f
                    )
                },
                shadow = {
                    Shadow(
                        radius = 12.dp,
                        offset = DpOffset(0.dp, 4.dp),
                        color = Color(0x1C12110E)
                    )
                },
                onDrawSurface = {
                    if (dark) {
                        drawRect(Palette.Ink.copy(alpha = 0.95f))
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.05f)
                                )
                            )
                        )
                    } else {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.46f),
                                    Color.White.copy(alpha = 0.10f)
                                )
                            )
                        )
                        drawRect(GlassSurface.copy(alpha = 0.08f))
                    }
                }
            )
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics(mergeDescendants = true) {
                        this.contentDescription = contentDescription
                    }
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun GlassIconButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassButton(
        backdrop = backdrop,
        onClick = onClick,
        modifier = modifier.height(size).width(size),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        contentDescription = contentDescription,
        content = content
    )
}

@Composable
fun GlassPillButton(
    backdrop: Backdrop,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dark: Boolean = false,
    height: Dp = 52.dp
) {
    LiquidGlassButton(
        backdrop = backdrop,
        onClick = onClick,
        modifier = modifier.height(height),
        shape = CapsuleShape,
        dark = dark,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 22.dp)
    ) {
        BasicText(
            text = label,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                letterSpacing = 0.9.sp,
                color = if (dark) Palette.LimestoneBright else Palette.Ink
            )
        )
    }
}

/**
 * A floating segmented control. The outer capsule is liquid glass; the selected
 * segment is a solid ink lozenge, animated between positions.
 */
@Composable
fun GlassSegmentedBar(
    backdrop: Backdrop,
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    contentDescription: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val shape = CapsuleShape

    Row(
        modifier = modifier
            .height(height)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(4.dp.toPx())
                    lens(14.dp.toPx(), 24.dp.toPx())
                },
                highlight = { Highlight(width = 0.8.dp, alpha = 0.7f) },
                shadow = {
                    Shadow(
                        radius = 18.dp,
                        offset = DpOffset(0.dp, 7.dp),
                        color = Color(0x2012110E)
                    )
                },
                onDrawSurface = {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.46f),
                                Color.White.copy(alpha = 0.14f)
                            )
                        )
                    )
                    drawRect(Palette.LimestoneBright.copy(alpha = 0.14f))
                }
            )
            .clip(shape)
            .padding(5.dp)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val background by animateColorAsState(
                targetValue = if (selected) Palette.Ink else Color.Transparent,
                animationSpec = androidx.compose.animation.core.tween(260),
                label = "segment-fill"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) Palette.LimestoneBright else Palette.Muted,
                animationSpec = androidx.compose.animation.core.tween(200),
                label = "segment-text"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CapsuleShape)
                    .background(background)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab
                    ) {
                        if (!selected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelected(index)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = label,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp,
                        color = textColor
                    )
                )
            }
        }
    }
}

/** A text row button for the quieter actions inside sheets. */
@Composable
fun GlassTextAction(
    backdrop: Backdrop,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    LiquidGlassButton(
        backdrop = backdrop,
        onClick = onClick,
        modifier = modifier.height(44.dp),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        BasicText(
            text = label,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                color = Palette.InkSoft
            )
        )
    }
}
