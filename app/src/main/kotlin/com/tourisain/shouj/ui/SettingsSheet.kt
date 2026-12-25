package com.tourisain.shouj.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.Shadow
import com.tourisain.shouj.BuildConfig

@Composable
fun SettingsOverlay(
    visible: Boolean,
    backdrop: Backdrop,
    coverCount: Int,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x1A12110E))
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onDismiss() })
                    }
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                animationSpec = tween(420, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(240)),
            exit = slideOutVertically(
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            SettingsCard(
                backdrop = backdrop,
                coverCount = coverCount,
                onClear = onClear
            )
        }
    }
}

@Composable
private fun SettingsCard(
    backdrop: Backdrop,
    coverCount: Int,
    onClear: () -> Unit
) {
    val shape = RoundedCornerShape(32.dp)
    val noInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(10.dp.toPx())
                    lens(20.dp.toPx(), 32.dp.toPx())
                },
                shadow = {
                    Shadow(
                        radius = 32.dp,
                        offset = DpOffset(0.dp, 14.dp),
                        color = Color(0x2812110E)
                    )
                },
                onDrawSurface = {
                    drawRect(Palette.Limestone.copy(alpha = 0.92f))
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.30f),
                                Color.Transparent,
                                Palette.LimestoneDeep.copy(alpha = 0.12f)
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
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .width(34.dp)
                .height(3.dp)
                .background(Palette.Ink.copy(alpha = 0.14f), RoundedCornerShape(50))
        )

        Spacer(Modifier.height(26.dp))

        BasicText(
            text = "Settings",
            style = DisplayStyle.copy(fontSize = 32.sp, lineHeight = 37.sp)
        )
        Spacer(Modifier.height(7.dp))
        BasicText(
            text = "设置 · 仅在本机",
            style = EyebrowStyle.copy(letterSpacing = 1.8.sp)
        )

        Spacer(Modifier.height(26.dp))
        Hairline()
        Spacer(Modifier.height(20.dp))

        BasicText(
            text = "ABOUT · 关于",
            style = EyebrowStyle.copy(fontSize = 8.sp, letterSpacing = 2.0.sp)
        )
        Spacer(Modifier.height(10.dp))
        BasicText(
            text = "Shouj",
            style = DisplayStyle.copy(fontSize = 29.sp, lineHeight = 33.sp)
        )
        Spacer(Modifier.height(10.dp))
        SettingRow("VERSION", BuildConfig.VERSION_NAME)
        Spacer(Modifier.height(11.dp))
        SettingRow("DEVELOPER", "tourisain@163.com")

        Spacer(Modifier.height(22.dp))
        Hairline()
        Spacer(Modifier.height(18.dp))

        SettingRow("COVERS", coverCount.toString().padStart(2, '0'))
        Spacer(Modifier.height(14.dp))
        SettingRow("STORAGE", "ON DEVICE")

        Spacer(Modifier.height(22.dp))
        Hairline()
        Spacer(Modifier.height(18.dp))

        BasicText(
            text = "封面、标题与年份都保存在这台设备上。搜索时才会联网查询豆瓣、IMDb、iTunes、网易云音乐与 QQ 音乐。",
            style = LabelStyle.copy(
                fontStyle = FontStyle.Italic,
                fontSize = 12.sp,
                lineHeight = 19.sp,
                color = Palette.Muted
            )
        )

        Spacer(Modifier.height(22.dp))

        GlassPillButton(
            backdrop = backdrop,
            label = "清空收藏",
            onClick = onClear,
            modifier = Modifier.fillMaxWidth(),
            enabled = coverCount > 0,
            dark = false,
            height = 48.dp
        )

        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun SettingRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = label,
            style = EyebrowStyle.copy(fontSize = 7.5.sp, letterSpacing = 2.0.sp)
        )
        BasicText(
            text = value,
            style = MonoMetaStyle.copy(fontSize = 9.5.sp, color = Palette.InkSoft)
        )
    }
}

@Composable
private fun Hairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.7.dp)
            .background(Palette.Hairline)
    )
}
