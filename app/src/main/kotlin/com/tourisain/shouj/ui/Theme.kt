package com.tourisain.shouj.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tourisain.shouj.R

/**
 * Lime limestone, iron ink, and nothing else. No accent colour competes with a cover.
 */
object Palette {
    val Limestone = Color(0xFFF1EFE7)
    val LimestoneBright = Color(0xFFFAF8F2)
    val LimestoneDeep = Color(0xFFE4DFD2)
    val Ink = Color(0xFF12110E)
    val InkSoft = Color(0xFF3D3A33)
    val Muted = Color(0xFF7B756A)
    val Hairline = Color(0x1F12110E)
    val GlassTint = Color(0x33FFFFFF)
}

val DisplayFamily = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic)
)

val MonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Bold, FontStyle.Normal)
)

/** Latin titles get the fashion serif; Chinese titles get the device's Noto Serif. */
fun titleFamily(text: String): FontFamily =
    if (isCjkText(text)) {
        FontFamily.Serif
    } else {
        DisplayFamily
    }

fun isCjkText(text: String): Boolean = text.any { char ->
    char.code in 0x3400..0x9FFF ||
        char.code in 0xF900..0xFAFF ||
        char.code in 0x3040..0x30FF ||
        char.code in 0xAC00..0xD7AF
}

val WordmarkStyle = TextStyle(
    fontFamily = DisplayFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    letterSpacing = (-0.5).sp,
    color = Palette.Ink
)

val DisplayStyle = TextStyle(
    fontFamily = DisplayFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 34.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.4).sp,
    color = Palette.Ink
)

val EyebrowStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 9.sp,
    lineHeight = 12.sp,
    letterSpacing = 2.4.sp,
    color = Palette.Muted
)

val LabelStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 12.5.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp,
    color = Palette.InkSoft
)

val MonoMetaStyle = TextStyle(
    fontFamily = MonoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 9.sp,
    lineHeight = 13.sp,
    letterSpacing = 0.5.sp,
    color = Palette.Muted
)

val SerifTitleStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Normal,
    fontSize = 18.sp,
    lineHeight = 23.sp,
    letterSpacing = 0.1.sp,
    color = Palette.Ink
)

val SerifDisplayStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Normal,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    letterSpacing = 0.sp,
    color = Palette.Ink
)
