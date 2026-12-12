package com.itos.coui.demo

import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.CouiGlassPanelDefaults
import com.itos.coui.effect.couiGlassPanel
import com.itos.coui.layout.Group
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.theme.CouiTheme

/**
 * 同一图案上对比纯色、模糊与玻璃三档面板表面; 玻璃档在选中时才装配浮动表面。
 * 滑条按档位分工: 纯色对应不透明度, 模糊对应模糊系数, 玻璃对应玻璃透度。
 */
@RequiresApi(34)
@Composable
internal fun FloatingPanelSample(dark: Boolean) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var solidAlpha by rememberSaveable { mutableFloatStateOf(1f) }
    var blurDp by rememberSaveable { mutableFloatStateOf(16f) }
    var glassTransmit by rememberSaveable { mutableFloatStateOf(1f) }
    val labels = listOf(
        stringResource(R.string.glass_mode_solid),
        stringResource(R.string.glass_mode_blur),
        stringResource(R.string.glass_mode_glass),
    )
    // 三档共用同一主题基色与 dark 推导: 纯色不透明、模糊半透、玻璃按导航配方, 同色系只差处理。
    val surface = CouiTheme.colorSchemeFor(dark).surface
    val density = LocalDensity.current
    val backdrop = rememberCouiBackdrop()
    Group {
        Box(Modifier.fillMaxWidth().height(240.dp).clip(DemoShapes.item)) {
            // 独立采样源只包含图案, 其上的面板不能录入该源。
            Canvas(Modifier.fillMaxSize().couiBackdrop(backdrop)) {
                val palette = listOf(Color(0xFF7FB2E5), Color(0xFF9ED3A8), Color(0xFFF2C879), Color(0xFFE8A0B4))
                drawRect(palette[0])
                repeat(4) { index ->
                    drawRect(
                        palette[(index + 1) % palette.size],
                        Offset(index * size.width / 5f, 0f),
                        Size(size.width / 9f, size.height),
                    )
                }
                drawCircle(
                    palette[3],
                    radius = size.height * 0.3f,
                    center = Offset(size.width * 0.78f, size.height * 0.3f),
                )
                drawCircle(
                    palette[1],
                    radius = size.height * 0.2f,
                    center = Offset(size.width * 0.18f, size.height * 0.72f),
                )
            }
            val panelModifier = Modifier.align(Alignment.Center).padding(24.dp).fillMaxWidth().height(116.dp)
            when (mode) {
                2 -> {
                    val rendering = remember { runCatching { CouiFloatingRenderer.standalone() } }
                    val renderer = rendering.getOrNull()
                    val failure = rendering.exceptionOrNull()
                    val extension = with(density) { 4.dp.roundToPx() }
                    val baseMaterial = CouiGlassPanelDefaults.material(dark, extension = extension)
                    val glassMaterial = remember(baseMaterial, glassTransmit) {
                        baseMaterial.copy(
                            firstColor = baseMaterial.firstColor.copy(alpha = baseMaterial.firstColor.alpha * glassTransmit),
                            secondColor = baseMaterial.secondColor.copy(alpha = baseMaterial.secondColor.alpha * glassTransmit),
                        )
                    }
                    Box(
                        if (renderer != null) {
                            panelModifier.couiGlassPanel(
                                backdrop = backdrop,
                                renderer = renderer,
                                dark = dark,
                                shape = DemoShapes.effect,
                                material = glassMaterial,
                            )
                        } else {
                            panelModifier.clip(DemoShapes.effect)
                                .background(surface.copy(alpha = solidAlpha))
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        FloatingPanelContent(
                            if (failure != null) {
                                stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName)
                            } else {
                                stringResource(R.string.floating_panel_preview)
                            },
                            error = failure != null,
                        )
                    }
                }
                1 -> Box(
                    panelModifier
                        .drawCouiBackdrop(
                            backdrop,
                            shape = { DemoShapes.effect },
                            effects = { blur(with(density) { blurDp.dp.toPx() }) },
                            onDrawSurface = {
                                drawRect(surface.copy(alpha = 0.55f))
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    FloatingPanelContent(stringResource(R.string.floating_panel_preview), error = false)
                }
                else -> Box(
                    panelModifier
                        .clip(DemoShapes.effect)
                        .background(surface.copy(alpha = solidAlpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    FloatingPanelContent(stringResource(R.string.floating_panel_preview), error = false)
                }
            }
        }
    }
    Group {
        DemoSliderPreference(
            title = stringResource(
                when (mode) {
                    0 -> R.string.glass_solid_opacity
                    1 -> R.string.glass_blur_coefficient
                    else -> R.string.glass_translucency
                },
            ),
            value = when (mode) {
                0 -> solidAlpha
                1 -> blurDp
                else -> glassTransmit
            },
            onValueChange = { value ->
                when (mode) {
                    0 -> solidAlpha = value
                    1 -> blurDp = value
                    else -> glassTransmit = value
                }
            },
            valueRange = if (mode == 1) 0f..32f else 0f..1f,
            valueText = if (mode == 1) "${blurDp.toInt()} dp"
            else "${((if (mode == 0) solidAlpha else glassTransmit) * 100).toInt()}%",
        )
    }
    Group {
        SegmentedControl(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            labels = labels,
            selectedIndex = mode,
            onSelected = { mode = it },
            dark = dark,
        )
    }
}

@Composable
private fun FloatingPanelContent(text: String, error: Boolean) {
    Text(
        text,
        Modifier.padding(horizontal = 16.dp),
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyMedium,
    )
}
