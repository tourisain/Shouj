package com.tourisain.shouj.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.tourisain.shouj.data.Cover
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DetailScreen(
    cover: Cover,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val overlayBackdrop = rememberLayerBackdrop()
    val bitmap = rememberCoverBitmap(cover.imagePath, 1400)
    val shape = RoundedCornerShape(26.dp)
    val date = remember(cover.addedAt) {
        SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date(cover.addedAt))
    }
    val cjkTitle = isCjkText(cover.title)

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Limestone)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(overlayBackdrop)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(58.dp)
                        .alpha(0.22f),
                    contentScale = ContentScale.Crop
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Palette.Limestone.copy(alpha = 0.84f),
                                Palette.Limestone.copy(alpha = 0.93f),
                                Palette.Limestone
                            )
                        )
                    )
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 74.dp, bottom = 118.dp)
                    .padding(horizontal = 22.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 430.dp)
                        .fillMaxWidth(0.87f)
                        .aspectRatio(cover.kind.aspect)
                        .shadow(
                            elevation = 30.dp,
                            shape = shape,
                            ambientColor = Color(0x2612110E),
                            spotColor = Color(0x3312110E)
                        )
                        .clip(shape)
                        .background(Palette.LimestoneDeep)
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = cover.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        CoverPlaceholder(Modifier.fillMaxSize())
                    }
                }

                Spacer(Modifier.height(30.dp))
                BasicText(
                    text = "${cover.kind.label.uppercase()} · ${cover.kind.english}",
                    style = EyebrowStyle.copy(fontSize = 8.5.sp, letterSpacing = 2.6.sp)
                )
                Spacer(Modifier.height(12.dp))
                BasicText(
                    text = cover.title,
                    style = if (cjkTitle) {
                        SerifDisplayStyle.copy(fontSize = 30.sp, lineHeight = 40.sp)
                    } else {
                        DisplayStyle.copy(fontSize = 40.sp, lineHeight = 45.sp)
                    },
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = cover.kind.creatorLabel,
                        style = EyebrowStyle.copy(
                            fontSize = 7.5.sp,
                            letterSpacing = 2.0.sp,
                            color = Palette.Muted.copy(alpha = 0.8f)
                        )
                    )
                    Spacer(Modifier.size(12.dp))
                    BasicText(
                        text = cover.displayCreator,
                        style = SerifTitleStyle.copy(
                            fontFamily = titleFamily(cover.displayCreator),
                            fontSize = 17.sp
                        )
                    )
                }

                if (cover.genre.isNotBlank() || cover.rating.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            text = cover.genre,
                            style = LabelStyle.copy(fontSize = 11.sp, color = Palette.Muted),
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cover.rating.isNotBlank()) {
                            Spacer(Modifier.size(12.dp))
                            BasicText(
                                text = "★ ${cover.rating}",
                                style = MonoMetaStyle.copy(fontSize = 10.sp, color = Palette.InkSoft)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(26.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.7.dp)
                        .background(Palette.Hairline)
                )
                Spacer(Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = "YEAR",
                        style = EyebrowStyle.copy(
                            fontSize = 7.5.sp,
                            letterSpacing = 2.0.sp,
                            color = Palette.Muted.copy(alpha = 0.8f)
                        )
                    )
                    Spacer(Modifier.size(14.dp))
                    BasicText(
                        text = cover.displayYear,
                        style = MonoMetaStyle.copy(fontSize = 10.sp, color = Palette.InkSoft)
                    )
                    Spacer(Modifier.weight(1f))
                    BasicText(
                        text = "ADDED $date",
                        style = MonoMetaStyle.copy(fontSize = 8.5.sp)
                    )
                }

                if (cover.summary.isNotBlank()) {
                    Spacer(Modifier.height(24.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(0.7.dp)
                            .background(Palette.Hairline)
                    )
                    Spacer(Modifier.height(16.dp))
                    BasicText(
                        text = "SYNOPSIS · 简介",
                        style = EyebrowStyle.copy(fontSize = 7.5.sp, letterSpacing = 2.0.sp)
                    )
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        text = cover.summary,
                        style = SerifTitleStyle.copy(
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = Palette.InkSoft
                        ),
                        maxLines = 9,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        GlassIconButton(
            backdrop = overlayBackdrop,
            onClick = onClose,
            contentDescription = "关闭",
            size = 42.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 10.dp, end = 20.dp)
        ) {
            CloseGlyph(Modifier.size(17.dp))
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            GlassPillButton(
                backdrop = overlayBackdrop,
                label = "编辑",
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                dark = true,
                height = 52.dp
            )
            GlassPillButton(
                backdrop = overlayBackdrop,
                label = "移除",
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                dark = false,
                height = 52.dp
            )
        }
    }
}
