# LoadingIndicator 加载指示器

在页面内用 `com.itos.coui.progressbar.LoadingIndicator` 表示进度未知的任务。组件支持 API 31 及以上，进入组合后循环播放，离开组合后停止。

~~~kotlin
if (isLoading) {
    LoadingIndicator()
}
~~~

圆环默认外径为 36 dp，颜色随主题明暗切换。用 `Modifier.size` 调整外径，用 `strokeWidth` 单独设置线宽。

~~~kotlin
LoadingIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
~~~

圆环在可用区域内居中，外径取短边。省略线宽时，线宽为外径的 1/14。指定线宽须为有限正值，否则抛出 `IllegalArgumentException`。加粗时外径保持不变，线宽最大为半径。

需要同时显示遮罩和单行提示时，使用[加载弹窗](dialog.md#显示加载弹窗)。绘制实现见 [LoadingIndicator.kt](../../coui/src/main/java/com/itos/coui/progressbar/LoadingIndicator.kt)。
