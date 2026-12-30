package com.itos.coui.progressbar

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.util.lerp
import com.itos.coui.theme.CouiTheme

private object LoadingIndicatorDefaults {
    val size = 36.dp
    const val strokeRatio = 6f / 84f
    const val durationMillis = 1267
    const val lastKeyframe = 75f
    const val shortestArcKeyframe = 37f
    val trimFirst = CubicBezierEasing(.167f, .167f, .833f, 1f)
    val trimSecond = CubicBezierEasing(.167f, 0f, .833f, .833f)
}

/**
 * 循环旋转的加载圆环，默认外径为 36 dp，可通过 [modifier] 调整尺寸。
 * [strokeWidth] 为 [Dp.Unspecified] 时随外径等比缩放。指定线宽须为有限正值，绘制时不超过半径。
 */
@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    dark: Boolean = CouiTheme.isDark,
    strokeWidth: Dp = Dp.Unspecified,
) {
    require(!strokeWidth.isSpecified || (strokeWidth.value.isFinite() && strokeWidth > 0.dp)) {
        "加载圆环线宽必须为有限正值"
    }
    val frame by rememberInfiniteTransition(label = "LoadingIndicator").animateFloat(
        initialValue = 0f,
        targetValue = LoadingIndicatorDefaults.lastKeyframe + 1f,
        animationSpec = infiniteRepeatable(tween(LoadingIndicatorDefaults.durationMillis, easing = LinearEasing)),
        label = "Frame",
    )
    val color = if (dark) Color.White else Color.Black
    Canvas(modifier.size(LoadingIndicatorDefaults.size).progressSemantics()) {
        val current = frame.coerceAtMost(LoadingIndicatorDefaults.lastKeyframe)
        val middle = LoadingIndicatorDefaults.shortestArcKeyframe
        val trim: Float
        val offset: Float
        if (current <= middle) {
            val progress = current / middle
            trim = lerp(.24f, .86f, LoadingIndicatorDefaults.trimFirst.transform(progress))
            offset = lerp(-90f, -41f, progress)
        } else {
            val progress = (current - middle) / (LoadingIndicatorDefaults.lastKeyframe - middle)
            trim = lerp(.86f, .24f, LoadingIndicatorDefaults.trimSecond.transform(progress))
            offset = lerp(-41f, 270f, progress)
        }
        // 合并原厂椭圆与两级旋转，Trim Paths 的起点和终点共用同一帧。
        val rotation = lerp(90f, 450f, current / LoadingIndicatorDefaults.lastKeyframe)
        val outerDiameter = size.minDimension
        val width = if (strokeWidth.isSpecified) {
            strokeWidth.toPx().coerceAtMost(outerDiameter / 2f)
        } else {
            outerDiameter * LoadingIndicatorDefaults.strokeRatio
        }
        val diameter = outerDiameter - width
        drawArc(
            color = color,
            startAngle = rotation + offset + trim * 360f,
            sweepAngle = (1f - trim) * 360f,
            useCenter = false,
            topLeft = center - Offset(diameter / 2f, diameter / 2f),
            size = Size(diameter, diameter),
            alpha = 216f / 255f,
            style = Stroke(width = width),
        )
    }
}
