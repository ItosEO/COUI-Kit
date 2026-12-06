package com.itos.coui.demo

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets

/**
 * Demo 可选主题样式：只替换强调色与强调前景色，中性表面、文字和卡片继续沿用原生预设。
 * 日夜分别取色，避免深色表面直接复用浅色强调色造成对比不足。
 */
internal enum class DemoThemeStyle(
    val id: String,
    @StringRes val label: Int,
    private val dayAccent: Color,
    private val dayAccentOnSurface: Color,
    private val nightAccent: Color,
    private val nightAccentOnSurface: Color,
) {
    BLUE("blue", R.string.theme_style_blue, CouiColor.Day.BLUE, CouiColor.Day.BLUE,
        CouiColor.Night.BLUE, Color(0xFF5C9DFF)),
    GREEN("green", R.string.theme_style_green, Color(0xFF00915C), Color(0xFF008052),
        CouiColor.Night.GREEN, Color(0xFF4CD964)),
    PURPLE("purple", R.string.theme_style_purple, Color(0xFF7C4DFF), Color(0xFF6A3DF0),
        Color(0xFF9B7BFF), Color(0xFFC0AAFF)),
    ORANGE("orange", R.string.theme_style_orange, Color(0xFFE86A00), Color(0xFFD95F00),
        CouiColor.Night.ORANGE, Color(0xFFFFB067)),
    PINK("pink", R.string.theme_style_pink, Color(0xFFE03A75), Color(0xFFD63A70),
        Color(0xFFF76C9E), Color(0xFFFF9BC0)),
    CYAN("cyan", R.string.theme_style_cyan, Color(0xFF0090AE), Color(0xFF00839E),
        Color(0xFF2FB8D6), Color(0xFF6BD8EE));

    fun accent(dark: Boolean): Color = if (dark) nightAccent else dayAccent

    /** 派生完整原生色板；显式强调色覆盖预设，其余角色保持原生日夜中性色。 */
    fun colorScheme(dark: Boolean): CouiColorScheme {
        val preset = if (dark) CouiPresets.Dark else CouiPresets.Light
        val accentColor = accent(dark)
        val accentOnSurfaceColor = if (dark) nightAccentOnSurface else dayAccentOnSurface
        return preset.copy(accent = accentColor, accentOnSurface = accentOnSurfaceColor,
            checkboxAccent = accentColor, menuCheckboxAccent = accentOnSurfaceColor)
    }

    companion object {
        /** 本地偏好按稳定 id 保存；未知或缺失时回到 COUI 原生蓝色。 */
        fun from(value: String?): DemoThemeStyle = entries.firstOrNull { it.id == value } ?: BLUE
    }
}
