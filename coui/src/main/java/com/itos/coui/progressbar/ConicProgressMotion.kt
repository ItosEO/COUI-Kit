package com.itos.coui.progressbar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.itos.coui.motion.CouiSeekBarFling
import com.itos.coui.motion.CouiSpring
import kotlin.math.abs
import kotlin.math.min

internal class ConicProgressMotion {
    private val shape = CouiSpring(1f, minimumChange = .0001f)
    private val opacity = CouiSpring(1f, minimumChange = .0001f)
    private val highlight = CouiSpring(1f, minimumChange = .0001f)
    private val press = CouiSpring(0f, minimumChange = .01f)
    private val seek = CouiSpring(0f)
    private val tap = CouiSpring(0f)
    private val fling = CouiSeekBarFling()
    private var from = Mode.Off.profile
    private var mode = Mode.Off
    private var highlightVisible = false
    private var highlightFrom = 0f
    private var highlightTarget = 0f
    private var releaseAfterExpansion = false
    private var catchingUp = false
    private var labelProgress by mutableFloatStateOf(0f)
    private var flinging by mutableStateOf(false)
    private var tapping by mutableStateOf(false)

    val expansion: Float get() = press.value.coerceIn(0f, 1f)
    val dragProgress: Float get() = seek.value.coerceIn(0f, 1f)
    val tapProgress: Float? get() = if (tapping) tap.value.coerceIn(0f, 1f) else null
    val animatedProgress: Float? get() = if (flinging) dragProgress else tapProgress
    val elapsedProgress: Float get() = labelProgress
    val highlightAlpha: Float get() = lerp(highlightFrom, highlightTarget, highlight.value)
    val drawsCone: Boolean get() = mode != Mode.Off || shape.isRunning || opacity.isRunning
    val height: Float get() = lerp(from.height, mode.profile.height, shape.value)
    val falloff: Float get() = lerp(from.falloff, mode.profile.falloff, shape.value)
    val slope: Float get() = lerp(from.slope, mode.profile.slope, shape.value)
    val baseWidth: Float get() = lerp(from.baseWidth, mode.profile.baseWidth, shape.value)
    val alpha1: Float get() = lerp(from.alpha1, mode.profile.alpha1, opacity.value)
    val alpha2: Float get() = lerp(from.alpha2, mode.profile.alpha2, opacity.value)

    fun update(playing: Boolean, dragging: Boolean, progress: Float, animate: Boolean) {
        val next = when {
            playing && dragging -> Mode.Dragging
            playing -> Mode.Playing
            else -> Mode.Off
        }
        if (next != mode) {
            from = Profile(height, falloff, slope, baseWidth, alpha1, alpha2)
            mode = next
            shape.restart(if (next == Mode.Playing) .9f else .4f, animate)
            opacity.restart(if (next == Mode.Playing) .3f else .4f, animate)
        }
        val showHighlight = progress > 0f && (playing || dragging)
        if (progress > 0f && showHighlight != highlightVisible) {
            highlightFrom = highlightAlpha
            highlightTarget = if (showHighlight) 1f else 0f
            highlightVisible = showHighlight
            highlight.restart(.5f, animate)
        }
        if (!animate) {
            if (shape.isRunning) shape.snapTo(1f)
            if (opacity.isRunning) opacity.snapTo(1f)
            if (highlight.isRunning) highlight.snapTo(1f)
        }
    }

    fun dispose() {
        stopDrag()
        stopPlaybackMotion()
        shape.cancel()
        opacity.cancel()
        highlight.cancel()
        press.cancel()
    }

    fun expand(animate: Boolean) {
        releaseAfterExpansion = false
        if (!animate) {
            press.snapTo(1f)
            return
        }
        press.animateTo(1f, response = .5f) {
            if (releaseAfterExpansion) release(true)
        }
    }

    fun release(animate: Boolean) {
        // 歌曲条的最小增高量与完整增高量相同，快速抬手仍先到达 6dp。
        releaseAfterExpansion = animate && press.isRunning && expansion < 1f
        if (!releaseAfterExpansion) {
            if (animate) press.animateTo(0f, response = .5f) else press.snapTo(0f)
        }
    }

    fun moveDrag(start: Float?, target: Float, width: Int, animate: Boolean) {
        if (start != null) {
            seek.snapTo(start)
            labelProgress = start
            catchingUp = abs(target.coerceIn(0f, 1f) - start) > 1f / CouiConicProgressDefaults.SeekUnits
        }
        val clamped = target.coerceIn(0f, 1f)
        if (!animate) {
            seek.snapTo(clamped)
            labelProgress = quantizeSeek(clamped)
        } else if (catchingUp) {
            val units = CouiConicProgressDefaults.SeekUnits
            seek.animateTo(target, response = .15f, minimumChange = 1f / width, onFrame = {
                labelProgress = (it.coerceIn(0f, 1f) * units).toInt() / units.toFloat()
            })
        } else {
            labelProgress = quantizeSeek(clamped)
            seek.animateTo(clamped, response = .15f, minimumChange = 1f / CouiConicProgressDefaults.SeekUnits)
        }
    }

    fun stopDrag() {
        seek.cancelComplete()
        catchingUp = false
    }

    fun releaseDrag(target: Float, width: Int, speed: Float, frameSeconds: Float, onEnd: (Float) -> Unit) {
        if (abs(speed) < 100f) {
            onEnd(target)
            return
        }
        seek.snapTo(target)
        labelProgress = target
        flinging = true
        fling.start(target * width, speed, frameSeconds, endPosition = width.toFloat(), onFrame = { x, _ ->
            seek.snapTo((x / width).coerceIn(0f, 1f))
            labelProgress = quantizeSeek(dragProgress)
            true
        }, onEnd = {
            flinging = false
            onEnd(labelProgress)
        })
    }

    fun moveTap(current: Float, target: Float, width: Int, animate: Boolean, onEnd: (Float) -> Unit) {
        val start = animatedProgress ?: current
        if (!flinging && !tapping) labelProgress = current
        stopPlaybackMotion()
        if (!animate || start == target) {
            onEnd(target)
            return
        }
        tap.snapTo(start)
        tapping = true
        // 原厂以像素求解位置弹簧，最小可见变化为 1px。
        tap.animateTo(target, response = .3f, minimumChange = 1f / width) {
            tapping = false
            onEnd(target)
        }
    }

    fun stopPlaybackMotion() {
        if (flinging) {
            fling.cancel()
            flinging = false
        }
        if (!tapping) return
        tap.cancelComplete()
        tapping = false
    }

    private fun CouiSpring.restart(response: Float, animate: Boolean) {
        snapTo(if (animate) 0f else 1f)
        if (animate) animateTo(1f, response)
    }

    private enum class Mode(val profile: Profile) {
        Off(Profile(.1f, 0f, 0f, 0f, 0f, 0f)),
        Playing(Profile(.6f, .6f, .2f, .008f, 1f, .6f)),
        Dragging(Profile(.2f, 2f, 0f, .014f, .3f, .3f)),
    }

    private data class Profile(
        val height: Float,
        val falloff: Float,
        val slope: Float,
        val baseWidth: Float,
        val alpha1: Float,
        val alpha2: Float,
    )
}

internal fun conicHighlightFraction(progress: Float, playing: Boolean, dragging: Boolean): Float =
    when {
        playing -> min(progress, CouiConicProgressDefaults.PlayingHighlight)
        dragging -> min(progress, CouiConicProgressDefaults.DraggingHighlight)
        else -> 0f
    }

private fun lerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction.coerceIn(0f, 1f)
