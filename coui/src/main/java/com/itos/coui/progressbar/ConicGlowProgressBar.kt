package com.itos.coui.progressbar

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.itos.coui.theme.CouiTheme

/**
 * 已由 [ProgressBar] 通用入口取代；本重载保持原有锥光开启与触控增高行为（进度增高 1.5 倍、背景不单独增高），请改用 `ProgressBar(..., showConicLight = true, progressEnlargeScale = 1.5f)`。
 */
@Deprecated("请改用 ProgressBar，并显式传入 showConicLight = true 以保持锥光开启；触控增高对应 progressEnlargeScale = 1.5，backgroundEnlargeScale 保持默认 1。")
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun ConicGlowProgressBar(
    modifier: Modifier = Modifier,
    progress: Float,
    playing: Boolean,
    onSeek: ((Float) -> Unit)? = null,
    enabled: Boolean = true,
    renderer: CouiConicProgressRenderer = remember { CouiConicProgressRenderer() },
    color: Color = CouiTheme.colorScheme.controlAccent,
    trackColor: Color = CouiConicProgressDefaults.trackColor(),
    textStyle: TextStyle = CouiConicProgressDefaults.textStyle(),
    elapsedText: ((Float) -> String)? = null,
    durationText: String? = null,
) {
    ProgressBar(
        modifier = modifier,
        progress = progress,
        bufferedProgress = null,
        playing = playing,
        onSeek = onSeek,
        enabled = enabled,
        showConicLight = true,
        renderer = renderer,
        color = color,
        trackColor = trackColor,
        bufferedColor = Color.Unspecified,
        textStyle = textStyle,
        progressEnlargeScale = 1.5f,
        backgroundEnlargeScale = 1f,
        elapsedText = elapsedText,
        durationText = durationText,
    )
}
