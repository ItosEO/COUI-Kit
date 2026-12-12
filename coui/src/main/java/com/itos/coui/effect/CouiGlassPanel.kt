package com.itos.coui.effect

import android.graphics.BlendMode
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.LocalCouiBackdrop
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme

/**
 * 给任意容器盖一层单主体玻璃表面: 背景采样、两层混色、轮廓光与投影, 前景内容保持原样录制。
 *
 * 本入口自持渲染器、内容图层与包围盒并复用单主体浮动表面装配，供弹窗、浮窗等非按钮容器使用；
 * 纯模糊不需要本入口，直接使用背景采样绘制的模糊效果即可。渲染器和内容图层绑定当前绘制节点，
 * 不可跨节点复用；第二个节点须单独应用本修饰符。调用方不要在外层裁剪，否则会裁掉投影与外光晕。
 * 默认渲染器构造失败时异常直接传给宿主，宿主可自行构造渲染器并传入，或改用纯色与模糊表面。
 *
 * @param backdrop 需要覆盖当前容器的不透明背景源，不得包含当前节点本身
 * @param renderer 单主体渲染器，默认在当前节点新建；宿主替换时仍须保证每个节点独立持有
 * @param dark 深浅色模式，省略时读取当前主题并决定默认材质与染色
 * @param shape 表面轮廓，[CouiShape] 会自动提供圆角半径与权重
 * @param material 材质，省略时使用取原厂 BottomSheet 面板颜色与换算半径的玻璃预设（带 4dp 外扩）
 * @param shadow 投影，省略时委托底部导航透明投影的非胶囊分支
 * @param contourGlowEnabled 是否启用轮廓光与外光晕，省略时读取主题开关
 * @param foregroundComposition 只输出玻璃前景并叠加到已绘制页面，背景源须覆盖不透明页面
 * @param alpha 表面透明度倍率，必须是 0 到 1 之间的有限值
 */
@RequiresApi(34)
@Composable
fun Modifier.couiGlassPanel(
    backdrop: CouiBackdrop = checkNotNull(LocalCouiBackdrop.current) {
        "玻璃面板需要显式 backdrop 或 COUI Scaffold 的独立栏位"
    },
    renderer: CouiFloatingRenderer = remember { CouiFloatingRenderer.standalone() },
    dark: Boolean = CouiTheme.isDark,
    shape: Shape = CouiGlassPanelDefaults.shape,
    material: CouiFloatingMaterial? = null,
    shadow: CouiFloatingShadow? = null,
    contourGlowEnabled: Boolean = LocalCouiContourGlowEnabled.current,
    foregroundComposition: Boolean = true,
    alpha: Float = 1f,
): Modifier {
    require(alpha.isFinite() && alpha in 0f..1f) { "玻璃面板透明度必须是 0 到 1 之间的有限值" }
    val density = LocalDensity.current.density
    val themeTint = CouiTheme.materialTintFor(dark)
    val extension = with(LocalDensity.current) { 4.dp.roundToPx() }
    val resolvedMaterial = material ?: CouiGlassPanelDefaults.material(dark, themeTint, extension)
    val resolvedShadow = shadow ?: CouiGlassPanelDefaults.shadow(dark, density, contourGlowEnabled)
    val contentLayer = rememberGraphicsLayer()
    var boundsSize by remember { mutableStateOf(IntSize.Zero) }
    val couiShape = shape as? CouiShape
    return this.onSizeChanged { boundsSize = it }
        .couiFloatingSurface(
            backdrop,
            renderer,
            resolvedMaterial,
            resolvedShadow,
            shape,
            contentLayer,
            contourGlowEnabled,
            foregroundComposition = foregroundComposition,
        ) {
            CouiFloatingSurface(
                bounds = Rect(
                    Offset.Zero,
                    Size(boundsSize.width.toFloat(), boundsSize.height.toFloat()),
                ),
                // 非 CouiShape 没有可反推的轮廓参数, 圆角半径交给浮动表面按短边默认处理。
                cornerWeight = couiShape?.cornerWeight ?: 2f,
                cornerRadius = couiShape?.radius?.value?.times(density),
                alpha = alpha,
            )
        }
        .drawWithContent { contentLayer.record { this@drawWithContent.drawContent() } }
}

/** 玻璃面板的默认形状、材质与投影；颜色与模糊半径取原厂 BottomSheet 面板系数，边缘参数按面板面积标定，投影委托底部导航预设。 */
object CouiGlassPanelDefaults {
    val shape: Shape = CouiPageDefaults.shape

    @Composable
    fun material(
        dark: Boolean,
        themeTint: Color = Color.Transparent,
        extension: Int = 0,
    ): CouiFloatingMaterial = CouiNavigationBarDefaults.material(dark, themeTint = themeTint).copy(
        extension = extension,
        // 颜色取原厂 BottomSheet 面板资源: 浅色 mix #DCC8C8C8 / blend #376E6E6E,
        // 深色 mix #A4515151 / blend #B30F0F0F; mix 层按亮度混合、blend 层按 OVERLAY,
        // 与原厂材质的亮度混合加叠加语义一致并保留底图色相。
        // 窗口模糊整数半径 400 换算为 Compose 高斯半径约 120 (实测约 0.3 倍)。
        firstColor = Color(if (dark) 0xA4515151 else 0xDCC8C8C8),
        firstBlendMode = BlendMode.LUMINOSITY,
        secondColor = Color(if (dark) 0xB30F0F0F else 0x376E6E6E),
        secondBlendMode = BlendMode.OVERLAY,
        blurRadius = 120f,
        edgeAlpha = if (dark) 0.8f else 0.45f,
        edgeWidthDp = 3.5f,
        innerGlowAlpha = if (dark) 0.12f else 0.22f,
    )

    fun shadow(dark: Boolean, density: Float, contourGlowEnabled: Boolean): CouiFloatingShadow =
        CouiNavigationBarDefaults.transparentShadow(dark, density, contourGlowEnabled, Color.White, capsule = false)
}
