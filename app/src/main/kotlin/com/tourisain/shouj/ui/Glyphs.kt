package com.tourisain.shouj.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun TuneGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.35.dp.toPx()
        val cy1 = h * 0.34f
        val cy2 = h * 0.66f
        drawLine(color, Offset(w * 0.16f, cy1), Offset(w * 0.84f, cy1), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.16f, cy2), Offset(w * 0.84f, cy2), stroke, StrokeCap.Round)
        drawCircle(color, radius = 2.35.dp.toPx(), center = Offset(w * 0.35f, cy1))
        drawCircle(color, radius = 2.35.dp.toPx(), center = Offset(w * 0.65f, cy2))
    }
}

@Composable
fun PlusGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        drawLine(color, Offset(w * 0.5f, h * 0.24f), Offset(w * 0.5f, h * 0.76f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.24f, h * 0.5f), Offset(w * 0.76f, h * 0.5f), stroke, StrokeCap.Round)
    }
}

@Composable
fun CloseGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.4.dp.toPx()
        drawLine(color, Offset(w * 0.30f, h * 0.30f), Offset(w * 0.70f, h * 0.70f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.70f, h * 0.30f), Offset(w * 0.30f, h * 0.70f), stroke, StrokeCap.Round)
    }
}

@Composable
fun ChevronLeftGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        drawLine(color, Offset(w * 0.58f, h * 0.28f), Offset(w * 0.38f, h * 0.50f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.58f, h * 0.72f), stroke, StrokeCap.Round)
    }
}


@Composable
fun SearchGlyph(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.4.dp.toPx()
        drawCircle(
            color = color,
            radius = w * 0.25f,
            center = Offset(w * 0.42f, h * 0.42f),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.61f, h * 0.61f),
            end = Offset(w * 0.82f, h * 0.82f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
