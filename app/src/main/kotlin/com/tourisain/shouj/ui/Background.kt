package com.tourisain.shouj.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.random.Random

/**
 * A quiet limestone paper. The barely-there grain and warm light give the glass
 * something real to refract, without introducing a colour accent.
 */
@Composable
fun ShoujBackground(
    modifier: Modifier = Modifier,
    brightness: Float = 1f
) {
    val grain = remember { makeGrain() }
    val grainBrush = remember(grain) {
        ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
    }

    Canvas(modifier) {
        drawRect(
            Brush.verticalGradient(
                colors = listOf(
                    Palette.LimestoneBright,
                    Palette.Limestone,
                    Palette.LimestoneDeep.copy(alpha = 0.62f)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x148C846F).copy(alpha = 0.08f * brightness),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.84f, size.height * 0.12f),
                radius = max(size.width, size.height) * 0.72f
            ),
            radius = max(size.width, size.height) * 0.72f,
            center = Offset(size.width * 0.84f, size.height * 0.12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x10B9AF97).copy(alpha = 0.05f * brightness),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.12f, size.height * 0.94f),
                radius = max(size.width, size.height) * 0.60f
            ),
            radius = max(size.width, size.height) * 0.60f,
            center = Offset(size.width * 0.12f, size.height * 0.94f)
        )
        drawRect(brush = grainBrush, alpha = 0.42f)
    }
}

/** Paper plus a very large, very quiet serif S used behind sheets. */
@Composable
fun PaperBackdrop(
    modifier: Modifier = Modifier,
    showWatermark: Boolean = true
) {
    Box(modifier.clipToBounds()) {
        ShoujBackground(Modifier.fillMaxSize())
        if (showWatermark) {
            BasicText(
                text = "S",
                style = DisplayStyle.copy(
                    fontSize = 270.sp,
                    lineHeight = 300.sp,
                    color = Palette.Ink.copy(alpha = 0.035f)
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 38.dp, y = 80.dp)
            )
        }
    }
}

private fun makeGrain(): ImageBitmap {
    val size = 128
    val random = Random(41)
    val pixels = IntArray(size * size)
    for (index in pixels.indices) {
        val alpha = random.nextInt(0, 12)
        pixels[index] = (alpha shl 24)
    }
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
    return bitmap.asImageBitmap()
}
