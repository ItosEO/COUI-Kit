package com.itos.coui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.progressbar.LoadingIndicator
import com.itos.coui.theme.CouiTheme

private object LoadingDialogDefaults {
    val windowWidth = 180.dp
    val contentWidth = 152.dp
    val minHeight = 120.dp
    val horizontalPadding = 16.dp
    val verticalPadding = 28.dp
    val spacing = 12.dp
}

/**
 * 居中显示循环加载动画和非空单行提示。将调用留在组合中，由 [visible] 控制窗口显隐。
 * 提供 [onDismissRequest] 时，返回键会请求宿主关闭。外点请求还需启用 [dismissOnClickOutside]。
 * 任务的完成和取消由宿主处理。
 * [material] 使用 API 33 及以上的窗口背景源，可显式传入 [backdrop]。
 * [themeTint] 为模糊材质染色基准色（强度由库统一控制，Color.Transparent 关闭染色，仅 material != null 时生效）。
 */
@Composable
fun LoadingDialog(
    modifier: Modifier = Modifier,
    visible: Boolean,
    message: String,
    onDismissRequest: (() -> Unit)? = null,
    dark: Boolean = CouiTheme.isDark,
    colors: CouiDialogColors = CouiDialogDefaults.themeColors(dark),
    material: CouiDialogMaterial? = null,
    backdrop: CouiBackdrop? = null,
    dismissOnClickOutside: Boolean = false,
    themeTint: Color = CouiTheme.materialTintFor(dark),
) {
    require(message.isNotBlank()) { "加载提示不能为空" }
    CouiDialogWindow(
        modifier = modifier,
        onDismissRequest = onDismissRequest ?: {},
        colors = colors,
        dark = dark,
        placement = CouiDialogPlacement.Center,
        properties = DialogProperties(
            dismissOnBackPress = onDismissRequest != null,
            dismissOnClickOutside = dismissOnClickOutside && onDismissRequest != null,
            usePlatformDefaultWidth = false,
        ),
        material = material,
        backdrop = backdrop,
        visible = visible,
        maxWidth = LoadingDialogDefaults.windowWidth,
        horizontalMargin = 0.dp,
        themeTint = themeTint,
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center)
                .widthIn(max = LoadingDialogDefaults.contentWidth)
                .fillMaxWidth()
                .heightIn(min = LoadingDialogDefaults.minHeight)
                .padding(horizontal = LoadingDialogDefaults.horizontalPadding, vertical = LoadingDialogDefaults.verticalPadding)
                .semantics(mergeDescendants = true) {
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LoadingDialogDefaults.spacing, Alignment.CenterVertically),
        ) {
            LoadingIndicator(modifier = Modifier.clearAndSetSemantics {}, dark = dark)
            BasicText(
                text = message,
                style = rememberDialogTextStyle(DialogTextKind.Loading).copy(color = colors.message, textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
