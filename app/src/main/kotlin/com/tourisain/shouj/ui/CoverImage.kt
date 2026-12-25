package com.tourisain.shouj.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.tourisain.shouj.util.ImageStore

@Composable
fun rememberCoverBitmap(path: String, maxDimension: Int = 900): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, path, maxDimension) {
        value = ImageStore.load(path, maxDimension)
    }
    return image
}

@Composable
fun CoverImage(
    path: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    maxDimension: Int = 900,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bitmap = rememberCoverBitmap(path, maxDimension)
    Box(modifier.background(Palette.LimestoneDeep.copy(alpha = 0.55f))) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        } else {
            BasicText(
                text = "S",
                style = DisplayStyle.copy(
                    fontSize = 46.sp,
                    lineHeight = 52.sp,
                    color = Palette.Ink.copy(alpha = 0.12f),
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
fun CoverPlaceholder(modifier: Modifier = Modifier, tint: Color = Palette.Ink.copy(alpha = 0.10f)) {
    Box(modifier.background(Palette.LimestoneDeep.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
        BasicText(
            text = "S",
            style = DisplayStyle.copy(fontSize = 52.sp, lineHeight = 58.sp, color = tint)
        )
    }
}
