package com.itos.coui.progressbar

import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 流体云锥光进度条的可变着色器与绘制缓存。
 *
 * 每个 [ProgressBar] 节点须持有独立实例，禁止跨节点复用。
 * 锥光 `RuntimeShader` 延迟到首次绘制锥光或调用 [prepareCone] 时编译，初始化失败会直接抛出，不在绘制时吞错；
 * plain（不绘制锥光）用法不触发编译。宿主可通过 `remember { runCatching { CouiConicProgressRenderer().also { it.prepareCone() } } }`
 * 在开启锥光时预创建并捕获失败切换降级 UI；组件自身也在开启锥光时调用 [prepareCone]。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class CouiConicProgressRenderer {
    private val trackPath = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightMatrix = Matrix()
    private var gradientWidthPx = 0
    private var lastHighlightWidthPx = 0
    private val cone by lazy { RuntimeShader(ConicProgressShader) }
    private val light = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        blendMode = BlendMode.SCREEN
    }

    /** 编译锥光着色器并绑定到绘制画笔；失败直接抛出，重复调用无副作用。 */
    fun prepareCone() {
        light.shader = cone
    }

    internal fun draw(
        canvas: Canvas,
        width: Float,
        centerY: Float,
        backgroundHeight: Float,
        progressHeight: Float,
        progress: Float,
        bufferedProgress: Float?,
        bufferedColor: Color,
        showConicLight: Boolean,
        playing: Boolean,
        dragging: Boolean,
        rtl: Boolean,
        color: Color,
        trackColor: Color,
        motion: ConicProgressMotion,
    ) {
        if (width <= 0f || backgroundHeight <= 0f || progressHeight <= 0f) return
        val backgroundRadius = backgroundHeight / 2f
        val backgroundTop = centerY - backgroundRadius
        val backgroundBottom = centerY + backgroundRadius
        fill.color = trackColor.toArgb()
        canvas.drawRoundRect(0f, backgroundTop, width, backgroundBottom, backgroundRadius, backgroundRadius, fill)
        val radius = progressHeight / 2f
        val top = centerY - radius
        val bottom = centerY + radius

        val currentHighlightWidthPx = (width * conicHighlightFraction(progress, playing, dragging)).roundToInt()
        if (currentHighlightWidthPx > 0) lastHighlightWidthPx = currentHighlightWidthPx
        val head = width * progress
        val saved = canvas.save()
        try {
            if (rtl) {
                canvas.translate(width, 0f)
                canvas.scale(-1f, 1f)
            }
            val bufferedWidth = width * (bufferedProgress ?: 0f)
            if (bufferedWidth > head) {
                fill.color = bufferedColor.toArgb()
                canvas.drawRoundRect(0f, top, bufferedWidth, bottom, radius, radius, fill)
            }
            if (head > 0f) {
                trackPath.rewind()
                trackPath.addRoundRect(0f, top, width, bottom, radius, radius, Path.Direction.CW)
                val clip = canvas.save()
                canvas.clipPath(trackPath)
                val argb = color.toArgb()
                fill.color = argb
                canvas.drawRoundRect(0f, top, head, bottom, radius, radius, fill)
                val alpha = (motion.highlightAlpha * 255f).toInt().coerceIn(0, 255)
                if (alpha > 0 && lastHighlightWidthPx > 0) {
                    if (gradientWidthPx != lastHighlightWidthPx) {
                        gradientWidthPx = lastHighlightWidthPx
                        highlight.shader = LinearGradient(
                            0f, 0f, gradientWidthPx.toFloat(), 0f, 0x00FFFFFF, -1, Shader.TileMode.CLAMP,
                        )
                    }
                    val left = head - gradientWidthPx
                    highlightMatrix.setTranslate(left, 0f)
                    highlight.shader?.setLocalMatrix(highlightMatrix)
                    highlight.alpha = alpha
                    canvas.drawRoundRect(left, top, head, bottom, radius, radius, highlight)
                }
                canvas.restoreToCount(clip)
            }
            if (showConicLight && motion.drawsCone && motion.falloff > 0f) {
                drawCone(canvas, width, centerY, progress, rtl, color.toArgb(), motion)
            }
        } finally {
            canvas.restoreToCount(saved)
        }
    }

    private fun drawCone(
        canvas: Canvas,
        width: Float,
        centerY: Float,
        progress: Float,
        rtl: Boolean,
        argb: Int,
        motion: ConicProgressMotion,
    ) {
        val lightHeight = CouiProgressBarDefaults.lightHeight
        val pad = CouiProgressBarDefaults.lightPadding
        // 原厂以物理横坐标调制高度，再在片元中按 RTL 翻转光尾。
        val physicalProgress = if (rtl) 1f - progress else progress
        val modulation = conicLightModulation(physicalProgress)
        cone.setFloatUniform("origin", width * progress + pad, lightHeight / 2f)
        cone.setFloatUniform(
            "tint", ((argb shr 16) and 255) * .003921f,
            ((argb shr 8) and 255) * .003921f, (argb and 255) * .003921f,
        )
        cone.setFloatUniform(
            "shape", motion.height * modulation, motion.falloff * modulation, motion.slope, motion.baseWidth,
        )
        cone.setFloatUniform("strength", motion.alpha1, motion.alpha2)
        cone.setFloatUniform("spotRadius", CouiProgressBarDefaults.spotRadius)
        canvas.translate(-pad, centerY - lightHeight / 2f)
        canvas.drawRect(0f, 0f, width + pad * 2f, lightHeight, light)
    }
}

private fun conicLightModulation(position: Float): Float {
    val threshold = CouiProgressBarDefaults.playingHighlight
    if (position > threshold) return 1f
    val x = (position / (threshold + .01f)).coerceIn(0f, 1f)
    // 原厂先由曲线的 x 反求参数，再求 y。固定八次迭代保留接近端点的结果。
    var t = .5f
    repeat(8) {
        val error = (3f - 2f * t) * t * t - x
        val derivative = abs((6f - 6f * t) * t).coerceAtLeast(.000001f)
        t = (t - error / derivative).coerceIn(0f, 1f)
    }
    return (3f - 2f * t) * t * t
}

// 两束同色锥光共用空间衰减。保留两路 alpha 合成及 RGB 主导时的预乘约束。
private const val ConicProgressShader = """
    uniform float2 origin;
    uniform float3 tint;
    uniform float4 shape;
    uniform float2 strength;
    uniform float spotRadius;

    half4 main(float2 pixel) {
        float2 offset = pixel - origin;
        if (offset.x >= 0.0 || shape.y <= 0.0) return half4(0.0);
        float trailDistance = -offset.x;
        float vertical = abs(offset.y);
        float coneWidth = shape.w * spotRadius + shape.z * trailDistance;
        float span = spotRadius * shape.x;
        float radial = vertical / (coneWidth + 0.0001);
        float falloff = 1.0 - pow(clamp(trailDistance / (span + 0.0001), 0.0, 1.0), shape.y);
        falloff *= exp(-3.0 * (trailDistance - span) / spotRadius * step(span, trailDistance));
        float intensity = (1.0 - smoothstep(0.0, 2.0 * spotRadius, vertical - coneWidth))
            * exp(-radial * radial) * falloff * exp(-2.0 * trailDistance / spotRadius)
            * smoothstep(0.0, 0.03 * spotRadius, trailDistance);
        float2 alphas = intensity * strength;
        float alpha = alphas.x * (1.0 - alphas.y) + alphas.y;
        float3 single = tint * intensity;
        float dominance = abs(alphas.x - alphas.y) / max(alpha, 0.000001);
        float3 rgb = clamp(mix(min(float3(1.0), single + single), single, dominance), 0.0, 1.0);
        float brightest = max(rgb.r, max(rgb.g, rgb.b));
        return half4(rgb, clamp(max(alpha, brightest), 0.0, 1.0));
    }
"""
