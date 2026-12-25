package com.tourisain.shouj.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.Shadow

@Composable
fun ConfirmOverlay(
    backdrop: Backdrop,
    title: String,
    message: String,
    actionLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x2A12110E))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onDismiss() })
            },
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(30.dp)
        val noInteraction = remember { MutableInteractionSource() }

        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(10.dp.toPx())
                        lens(18.dp.toPx(), 30.dp.toPx())
                    },
                    shadow = {
                        Shadow(
                            radius = 34.dp,
                            offset = DpOffset(0.dp, 16.dp),
                            color = Color(0x3312110E)
                        )
                    },
                    onDrawSurface = {
                        drawRect(Palette.Limestone.copy(alpha = 0.95f))
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.32f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                )
                .clip(shape)
                .clickable(
                    interactionSource = noInteraction,
                    indication = null
                ) {}
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            BasicText(
                text = title,
                style = DisplayStyle.copy(fontSize = 28.sp, lineHeight = 34.sp)
            )
            Spacer(Modifier.height(12.dp))
            BasicText(
                text = message,
                style = LabelStyle.copy(fontSize = 12.sp, lineHeight = 19.sp, color = Palette.Muted)
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassPillButton(
                    backdrop = backdrop,
                    label = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    dark = false,
                    height = 48.dp
                )
                GlassPillButton(
                    backdrop = backdrop,
                    label = actionLabel,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    dark = true,
                    height = 48.dp
                )
            }
        }
    }
}
