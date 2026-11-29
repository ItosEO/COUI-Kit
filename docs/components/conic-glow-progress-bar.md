# ConicGlowProgressBar 锥光进度条

`ConicGlowProgressBar` 提供 ColorOS 流体云歌曲进度的横向轨道、白色亮边与锥形光尾。组件位于 `com.itos.coui.progressbar`，由宿主持有播放位置与播放状态。

- **系统版本要求**：要求 Android 13（**API 33+**），组件与绘制器均标注 `@RequiresApi(Build.VERSION_CODES.TIRAMISU)`。
- **核心特性与依赖**：支持只读展示、点击与拖动/惯性跳转、可选两侧联动时间文本与无障碍调节；无需 `CouiBackdrop` 背景采样源。

## 最小可用用法

宿主传入归一化位置 `progress`（0 至 1）与播放状态 `playing`，并在 `onSeek` 中更新播放器位置：

~~~kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ConicGlowProgressBar(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics { contentDescription = playbackLabel },
        progress = playbackFraction,
        playing = isPlaying,
        onSeek = { fraction -> seekTo(fraction) },
    )
}
~~~

省略外观参数时，进度色自动读取当前 `CouiTheme.colorScheme.controlAccent`，轨道色默认为适配深色媒体卡片的半透明白。`onSeek` 与 `enabled` 共同控制交互模式：

- **只读展示（`onSeek = null`）**：不响应触摸、键盘与无障碍调节，也不向无障碍服务报告禁用状态，仍按当前 `progress` 和 `playing` 绘制进度与锥光。
- **暂时禁用（`onSeek != null` 且 `enabled = false`）**：保留交互语义并向无障碍服务标记为禁用，同时屏蔽触摸与键盘输入（适合直播或缓冲锁定期间）。

### 交互与提交时机

`onSeek` 不会在拖动期间逐帧回调，而是在一次跳转动作结束后提交最终目标值：

| 用户操作 | 过程行为 | `onSeek` 提交时机 |
| --- | --- | --- |
| 点击轨道 | 进度头按 0.3 秒弹簧滑向触点（关闭系统动画时直接到达） | 动画到达目标后触发一次；途中再次点击会改向新目标 |
| 慢速拖动 | 轨道随手指产生横向弹性位移，进度头与 `elapsedText` 实时预览 | 松手时触发一次 |
| 快速甩动 | 松手后继续按阻尼积分惯性滑行，持续预览进度与 `elapsedText` | 惯性完全停止时触发一次 |
| 键盘与 TalkBack | 方向键、`Home`/`End` 或无障碍 `setProgress` 调节 | 立即触发一次 |
| 手势取消 / 竖滑接管 | 竖向滚动交还外层滚动容器，终止本次手势 | 不触发提交，进度与文案恢复宿主 `progress` |

## 高频场景

### 媒体卡片与两侧时间

需要显示已播时长与总时长时，直接传入 `elapsedText` 和 `durationText` 格式化回调即可，无需宿主单独维护拖动中的临时时间状态。两侧文案与轨道同步做横向弹性平移，默认留出 `4.dp` 间距（`CouiConicProgressDefaults.labelGap`）：

~~~kotlin
val durationText = remember(durationSeconds) { DateUtils.formatElapsedTime(durationSeconds) }

Box(
    Modifier
        .clip(RoundedCornerShape(20.dp))
        .background(Color(0xFF202343))
        .padding(horizontal = 20.dp, vertical = 7.dp),
) {
    ConicGlowProgressBar(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics { contentDescription = playbackLabel },
        progress = playbackFraction,
        playing = isPlaying,
        onSeek = { fraction -> seekTo(fraction) },
        elapsedText = { fraction ->
            DateUtils.formatElapsedTime((fraction * durationSeconds).toLong())
        },
        durationText = durationText,
    )
}
~~~

- **必须读取回调入参 `fraction`**：`elapsedText` 在横拖与惯性期间接收组件内部的实时预览进度，点击跳转动画在到达目标后才更新该值；直接读取外部 `progress` 会导致拖动时左侧时间静止。
- **默认排版防抖动**：`textStyle` 默认使用 `CouiConicProgressDefaults.textStyle()`（`10.dp` 固定字号并开启等宽数字 `tnum`），可避免秒数跳变引起轨道宽度抖动。

### 版本门控与 Shader 失败降级

锥光依赖 `RuntimeShader`。需要捕捉设备 Shader 编译失败并提供替代 UI 时，可在 `remember` 中用 `runCatching` 预创建 `CouiConicProgressRenderer` 后传给 `renderer`：

~~~kotlin
if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
    fallbackProgressBar()
    return
}
val rendering = remember { runCatching { CouiConicProgressRenderer() } }
val renderer = rendering.getOrNull()
if (renderer == null) {
    fallbackProgressBar()
    return
}
ConicGlowProgressBar(
    modifier = Modifier.fillMaxWidth().height(48.dp),
    progress = playbackFraction,
    playing = isPlaying,
    onSeek = { fraction -> seekTo(fraction) },
    renderer = renderer,
)
~~~

### 自定义外观

- **封面取色**：按媒体卡片主色覆写 `color`（同时影响已播填充与锥光光尾色）。
- **浅色表面适配**：组件按流体云深色卡片设计，使用 `SCREEN` 混合光尾与白色亮边；放在浅色底面时可显式传入 `trackColor = CouiConicProgressDefaults.trackColor(dark = false)` 与 `textStyle = CouiConicProgressDefaults.textStyle(CouiConicProgressDefaults.textColor(dark = false))`。
- **局部文本样式**：传入自定义 `textStyle` 时若省略颜色，组件自动回退为 `CouiConicProgressDefaults.textColor()`。

## 约束与避坑

- **进度范围校验**：`progress` 必须为有限浮点值（传入 `NaN` 或无穷大在入口直接抛出 `IllegalArgumentException`），超出 `0f..1f` 的有限值会被钳制到有效范围。
- **尺寸与触摸热区**：默认最小尺寸为 `144.dp × 24.dp`（`CouiConicProgressDefaults.minWidth` / `minHeight`），不会自动占满父容器宽度；视觉轨道高 `4.dp`（按压增高至 `6.dp`）。交互场景建议显式追加 `Modifier.fillMaxWidth().height(48.dp)`，外层高度会同步覆盖两侧标签与轨道的触摸命中区。
- **卡片裁剪与光尾空间**：锥光会向轨道外侧扩散，裁剪应施加在带有足够内边距的外层媒体卡片上；紧贴轨道裁剪会截断锥光光尾。
- **节点独立 `renderer`**：每个 `ConicGlowProgressBar` 必须持有独立的 `CouiConicProgressRenderer`，禁止跨组件共享。
- **异步跳转与时钟归属**：播放器时钟、进度更新和异步 `seekTo` 回执均由宿主管理；组件仅在跳转完成时通知一次 `onSeek`。RTL 下自动镜像进度方向与光尾朝向。

## 源码与完整示例

- **公开入口、预设与绘制器**：[ConicGlowProgressBar.kt](../../coui/src/main/java/com/itos/coui/progressbar/ConicGlowProgressBar.kt)、[CouiConicProgressDefaults.kt](../../coui/src/main/java/com/itos/coui/progressbar/CouiConicProgressDefaults.kt)、[CouiConicProgressRenderer.kt](../../coui/src/main/java/com/itos/coui/progressbar/CouiConicProgressRenderer.kt)
- **Demo 完整示例**：[DemoConicGlowProgress.kt](../../demo/src/main/java/com/itos/coui/demo/DemoConicGlowProgress.kt)
