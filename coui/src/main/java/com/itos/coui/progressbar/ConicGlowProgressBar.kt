package com.itos.coui.progressbar

import android.animation.ValueAnimator
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.itos.coui.input.isCouiTouchCancelled
import com.itos.coui.motion.CouiTouchMotion
import com.itos.coui.motion.CouiVelocityTracker
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 流体云歌曲进度样式。宿主持有 [progress]（0 到 1）和 [playing]。
 *
 * [onSeek] 为空时只展示进度。点击跳转在动画到达目标后提交归一化进度，
 * 慢拖在松手时提交，快甩在惯性结束时提交，键盘和无障碍调节即时提交。
 * 取消后恢复宿主值。
 * 锥光会画到轨道外，外层容器可按需要裁剪。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun ConicGlowProgressBar(
    modifier: Modifier = Modifier,
    progress: Float,
    playing: Boolean,
    color: Color = CouiTheme.colorScheme.controlAccent,
    trackColor: Color = Color(0x26FFFFFF),
    onSeek: ((Float) -> Unit)? = null,
) {
    ConicGlowProgressBar(modifier, progress, playing, null, null, color, trackColor, onSeek)
}

/** [elapsedLabel] 在横拖与惯性期间接收预览位置，点击跳转在到达目标时更新时间。两侧标签与轨道同步横移。 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun ConicGlowProgressBar(
    modifier: Modifier = Modifier,
    progress: Float,
    playing: Boolean,
    elapsedLabel: (@Composable (Float) -> Unit)?,
    durationLabel: (@Composable () -> Unit)?,
    color: Color = CouiTheme.colorScheme.controlAccent,
    trackColor: Color = Color(0x26FFFFFF),
    onSeek: ((Float) -> Unit)? = null,
) {
    require(progress.isFinite()) { "进度必须为有限值" }
    val value = progress.coerceIn(0f, 1f)
    val interactive = onSeek != null
    val commit by rememberUpdatedState(onSeek)
    val latestProgress by rememberUpdatedState(value)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current.density
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val motion = remember { ConicProgressMotion() }
    val touch = remember(scope, density) { CouiTouchMotion(scope, density, deformationEnabled = false) }
    val renderer = remember { ConicProgressRenderer() }
    var dragging by remember(interactive, rtl) { mutableStateOf(false) }
    val visibleProgress = when {
        dragging -> motion.dragProgress
        interactive -> motion.animatedProgress ?: value
        else -> value
    }
    val tracking = dragging || (interactive && motion.tapProgress != null)
    SideEffect {
        if (!interactive) motion.stopPlaybackMotion()
        motion.update(playing, tracking, visibleProgress, ValueAnimator.areAnimatorsEnabled())
    }
    DisposableEffect(motion) {
        onDispose { motion.dispose() }
    }
    DisposableEffect(touch) {
        onDispose { touch.dispose() }
    }

    val seekActions = if (interactive) {
        Modifier
            .semantics {
                setProgress { next ->
                    if (!next.isFinite()) false else {
                        motion.stopPlaybackMotion()
                        commit?.invoke(next.coerceIn(0f, 1f))
                        true
                    }
                }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val step = CouiConicProgressDefaults.KeyIncrement
                val current = motion.animatedProgress ?: value
                val next = when (event.key) {
                    Key.DirectionLeft -> current + if (rtl) step else -step
                    Key.DirectionRight -> current + if (rtl) -step else step
                    Key.DirectionUp -> current + step
                    Key.DirectionDown -> current - step
                    Key.MoveHome -> 0f
                    Key.MoveEnd -> 1f
                    else -> return@onKeyEvent false
                }
                motion.stopPlaybackMotion()
                commit?.invoke(next.coerceIn(0f, 1f))
                true
            }
            .focusable()
    } else Modifier
    val seekInput = if (interactive) {
        Modifier
            .onGloballyPositioned { touch.coordinates = it }
            .pointerInput(rtl, touch, view) {
                val inputContext = currentCoroutineContext()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (size.width <= 0) return@awaitEachGesture
                    val coordinates = touch.coordinates?.takeIf { it.isAttached }
                    fun startTracker(pointer: PointerInputChange): CouiVelocityTracker? {
                        val layout = coordinates?.takeIf { it.isAttached } ?: return null
                        return CouiVelocityTracker(pointer.uptimeMillis).also { it.add(pointer, layout, start = true) }
                    }
                    var tracker = startTracker(down)
                    var seekVelocity = startTracker(down)
                    var active = down.id
                    var releaseVelocity = Offset.Zero
                    var expanded = false
                    fun fraction(x: Float): Float {
                        val physical = x / size.width
                        return if (rtl) 1f - physical else physical
                    }
                    try {
                        val start = down.position
                        if (ValueAnimator.areAnimatorsEnabled()) touch.begin(start, size) else touch.reset()
                        while (size.width > 0) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == active } ?: break
                            if (event.isCouiTouchCancelled() || change.isConsumed) break
                            if (!change.pressed && event.changes.any { it.pressed }) {
                                val next = event.changes.first { it.pressed }
                                touch.switchPointer(change.position, next.position)
                                active = next.id
                                tracker?.recycle()
                                seekVelocity?.recycle()
                                tracker = startTracker(next)
                                seekVelocity = startTracker(next)
                                continue
                            }
                            if (change.pressed && event.type != PointerEventType.Move) continue
                            if (coordinates?.isAttached == true) tracker?.add(change, coordinates)
                            val position = change.position
                            val localX = position.x
                            if (!change.pressed) {
                                releaseVelocity = Offset(tracker?.releaseVelocity()?.x ?: 0f, 0f)
                                if (dragging ||
                                    (localX in 0f..size.width.toFloat() && position.y in 0f..size.height.toFloat())
                                ) {
                                    change.consume()
                                    val animate = ValueAnimator.areAnimatorsEnabled()
                                    val target = quantizeSeek(fraction(localX).coerceIn(0f, 1f))
                                    if (dragging) {
                                        val speed = if (animate) seekVelocity?.calculateVelocity(1000, 8000f)?.x ?: 0f else 0f
                                        val hz = view.display?.refreshRate?.takeIf { it > 0f } ?: 60f
                                        motion.releaseDrag(target, size.width, if (rtl) -speed else speed, 1f / hz) {
                                            commit?.invoke(it)
                                        }
                                    } else {
                                        motion.expand(animate)
                                        expanded = true
                                        motion.moveTap(latestProgress, target, size.width, animate) {
                                            commit?.invoke(it)
                                        }
                                    }
                                }
                                break
                            }
                            val animate = ValueAnimator.areAnimatorsEnabled()
                            if (animate) touch.move(Offset(localX, start.y)) else touch.reset()
                            val dragStart = if (dragging) null else {
                                val delta = Offset(localX, position.y) - start
                                val horizontal = abs(delta.x)
                                val vertical = abs(delta.y)
                                if (maxOf(horizontal, vertical) <= viewConfiguration.touchSlop) {
                                    // 主事件阶段之后，父级仍可能消费这次移动。
                                    if (awaitPointerEvent(PointerEventPass.Final).changes.any {
                                            it.id == active && it.isConsumed
                                        }
                                    ) break
                                    continue
                                }
                                if (horizontal <= vertical) break
                                val current = motion.animatedProgress ?: latestProgress
                                motion.stopPlaybackMotion()
                                motion.expand(animate)
                                expanded = true
                                current
                            }
                            val raw = fraction(localX)
                            val target = if (dragStart == null) raw.coerceIn(-1f, 2f) else raw.coerceIn(0f, 1f)
                            // 轨道平移观察全部事件，进度惯性只采集方向仲裁实际转发的 MOVE。
                            if (coordinates?.isAttached == true) seekVelocity?.add(change, coordinates)
                            motion.moveDrag(dragStart, target, size.width, animate)
                            dragging = true
                            change.consume()
                        }
                    } finally {
                        if (dragging) motion.stopDrag()
                        dragging = false
                        val animate = inputContext.isActive && ValueAnimator.areAnimatorsEnabled()
                        if (expanded) motion.release(animate)
                        if (animate) touch.release(releaseVelocity) else touch.reset()
                        tracker?.recycle()
                        seekVelocity?.recycle()
                    }
                }
            }
    } else Modifier

    val rail: @Composable (Modifier) -> Unit = { railModifier ->
        Box(
            railModifier
                .fillMaxWidth()
                .defaultMinSize(minWidth = 144.dp, minHeight = CouiConicProgressDefaults.ViewHeight)
                .graphicsLayer { translationX = touch.translationX.value }
                .then(seekInput),
        ) {
            Canvas(Modifier.matchParentSize()) {
                renderer.draw(
                    canvas = drawContext.canvas.nativeCanvas,
                    width = size.width,
                    centerY = (size.height.toInt() / 2).toFloat(),
                    height = minOf(size.height, CouiConicProgressDefaults.TrackHeight.toPx() +
                        CouiConicProgressDefaults.TrackExpansion.toPx() * motion.expansion),
                    progress = visibleProgress,
                    playing = playing,
                    dragging = tracking,
                    rtl = rtl,
                    color = color,
                    trackColor = trackColor,
                    motion = motion,
                )
            }
        }
    }
    if (elapsedLabel == null && durationLabel == null) {
        rail(modifier.progressSemantics(visibleProgress).then(seekActions))
    } else {
        Row(
            modifier.fillMaxWidth().progressSemantics(visibleProgress).then(seekActions),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val labelOffset = Modifier.graphicsLayer { translationX = touch.translationX.value }
            if (elapsedLabel != null) {
                Box(labelOffset.padding(end = CouiConicProgressDefaults.LabelGap)) {
                    elapsedLabel(if (interactive && (dragging || motion.animatedProgress != null)) motion.elapsedProgress else value)
                }
            }
            rail(Modifier.weight(1f))
            if (durationLabel != null) {
                Box(labelOffset.padding(start = CouiConicProgressDefaults.LabelGap)) {
                    durationLabel()
                }
            }
        }
    }
}

internal fun quantizeSeek(progress: Float): Float {
    val steps = CouiConicProgressDefaults.SeekUnits
    return (progress * steps).roundToInt() / steps.toFloat()
}

internal object CouiConicProgressDefaults {
    val ViewHeight = 24.dp
    val TrackHeight = 4.dp
    val TrackExpansion = 2.dp
    val LabelGap = 4.dp
    const val SeekUnits = 1000
    const val KeyIncrement = .05f
    const val PlayingHighlight = .2f
    const val DraggingHighlight = .1f
    const val LightHeight = 450f
    const val LightPadding = 300f
    const val SpotRadius = 500f
}
