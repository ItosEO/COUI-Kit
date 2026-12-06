# 按钮

`Button` 是 COUI 胶囊文字操作按钮，位于 `com.itos.coui.button`，可直接用于页面、分组卡片或自定义容器（`Dialog` 操作栏内部也复用同一胶囊绘制与手势基础）。按钮自带平滑胶囊形状、按压形变、跟手光与轮廓光，业务点击回调和禁用条件由宿主持有。

- **系统版本要求**：默认普通填色（`backdrop = null`）支持库最低版本（**API 31+**），API 33+ 叠加白光轮廓与跟手光；传入 `backdrop` 启用按钮自身实时背景模糊材质要求 **Android 14（API 34）** 及以上。
- **核心特性**：提供 `CouiButtonStyle.Secondary`（默认）、`CouiButtonStyle.Primary` 与 `CouiButtonStyle.Transparent` 三档层级，最小尺寸 `44.dp × 44.dp`（等宽高自动呈圆形），支持 1–2 行文案省略；按住拖拽越过触摸阈值时主动接管移动以完成形变，不带动父级可滚动页面。

## 基本用法

省略 `dark`、`colors` 与 `backdrop` 即可跟随当前 `CouiTheme`（含 `coui-material3` 的 `controlAccent` 与字体族）：

~~~kotlin
// 默认次按钮
Button(
    text = cancelLabel,
    onClick = onCancel,
)

// 主题色主按钮
Button(
    modifier = Modifier.fillMaxWidth(),
    text = saveLabel,
    onClick = onSave,
    enabled = canSave,
    style = CouiButtonStyle.Primary,
)
~~~

## 高频场景

### 主次操作并排与短文字按钮

在 `Row` 中使用 `Modifier.weight(1f)` 等分宽度并排次操作与主操作；不设固定宽度且文案较短（如单个字符）时，默认 `44.dp × 44.dp` 会自动呈正圆形：

~~~kotlin
Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    Button(
        modifier = Modifier.weight(1f),
        text = cancelLabel,
        onClick = onCancel,
        style = CouiButtonStyle.Secondary,
    )
    Button(
        modifier = Modifier.weight(1f),
        text = confirmLabel,
        onClick = onConfirm,
        enabled = canSubmit,
        style = CouiButtonStyle.Primary,
    )
}
~~~

对于「重试」「启用」这类两字独立操作按钮（默认最小 `44.dp × 44.dp`、左右内边距各 `12.dp`，视觉偏窄），除非水平空间非常紧张，推荐通过 `Modifier.widthIn(min = 80.dp)` 设置最小宽度；更长的文案仍可在可用空间内自动撑宽，高度沿用组件默认值：

~~~kotlin
Button(
    modifier = Modifier.widthIn(min = 80.dp),
    text = retryLabel,
    onClick = onRetry,
    style = CouiButtonStyle.Primary,
)
~~~

### 自定义内容槽位（图标 / 图标加文字）

省略 `text` 并传入尾随 `content` 槽位即可在胶囊内放置图标或图标加文字；内部通过 `ProvideCouiContent` 自动桥接当前启用/禁用态内容色：

~~~kotlin
// 纯图标胶囊按钮（宽 > 高呈平滑胶囊，等宽高呈正圆）
Button(
    modifier = Modifier.size(width = 52.dp, height = 36.dp),
    onClick = onToggle,
    style = if (active) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
) {
    Icon(imageVector = icon, contentDescription = label)
}
~~~

### 自定义强调色、警告色与透明按钮

优先通过 `CouiButtonDefaults.primaryColors`、`secondaryColors`、`transparentColors` 基于当前主题生成色板后再 `copy` 覆盖，避免手写全部 4 个启用/禁用角色：

~~~kotlin
// 自定义强调色 / 整颗警告色实心按钮（文字固定白色，禁用态自动按 77/255 透明）
Button(
    modifier = Modifier.fillMaxWidth(),
    text = deleteAllLabel,
    onClick = onDeleteAll,
    style = CouiButtonStyle.Primary,
    colors = CouiButtonDefaults.primaryColors(errorColor),
)

// 仅文字变色（警告色文字或自定义强调色文字）
Button(
    modifier = Modifier.fillMaxWidth(),
    text = removeLabel,
    onClick = onRemove,
    style = CouiButtonStyle.Secondary,
    colors = CouiButtonDefaults.secondaryColors().copy(
        content = errorColor,
        disabledContent = errorColor.copy(alpha = 0.38f),
    ),
)

// 普通透明按钮与透明警告色按钮
Button(
    modifier = Modifier.fillMaxWidth(),
    text = skipLabel,
    onClick = onSkip,
    style = CouiButtonStyle.Transparent,
)
Button(
    modifier = Modifier.fillMaxWidth(),
    text = clearLabel,
    onClick = onClear,
    style = CouiButtonStyle.Transparent,
    colors = CouiButtonDefaults.transparentColors().copy(
        content = errorColor,
        disabledContent = errorColor.copy(alpha = 0.38f),
    ),
)
~~~

### 按钮自身背景模糊材质（API 34+）

按钮直接浮在彩色底图或内容上方时，为底层兄弟节点挂 `.couiBackdrop(backdrop)`（参见[背景采样](../effects/backdrop.md)）并传入 `backdrop`，按钮自身会按原厂参数实时模糊后景并绘制胶囊轮廓光与内晕：

~~~kotlin
val backdrop = rememberCouiBackdrop()
val activeBackdrop = if (Build.VERSION.SDK_INT >= 34) backdrop else null

Box(Modifier.fillMaxWidth()) {
    Box(Modifier.matchParentSize().couiBackdrop(backdrop)) {
        // 不透明底图或正文内容（不能包含上方按钮）
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            modifier = Modifier.fillMaxWidth(),
            text = startLabel,
            onClick = onStart,
            backdrop = activeBackdrop,
            style = CouiButtonStyle.Primary,
        )
        Button(
            modifier = Modifier.fillMaxWidth(),
            text = moreLabel,
            onClick = onMore,
            backdrop = activeBackdrop,
            style = CouiButtonStyle.Secondary,
        )
        Button(
            modifier = Modifier.fillMaxWidth(),
            text = skipLabel,
            onClick = onSkip,
            backdrop = activeBackdrop,
            style = CouiButtonStyle.Transparent,
        )
    }
}
~~~

- `Primary`：`10px` 模糊 + 约 `90%`（禁用 `30%`）的 `colors.surface` / `colors.disabledSurface` 强调色与微亮层，不受 `themeTint` 染色影响（自定义警告色/主题色同样透底生效）。
- `Secondary`：`25px` 模糊 + 原厂半透明白层（浅 `80%` 白 / 深 `20%` 白），受 `themeTint` 染色，文字色由 `colors` 控制。
- `Transparent`：`25px` 模糊 + 原厂双层玻璃混色，受 `themeTint` 染色，文字色由 `colors` 控制。
- 置于已开启模糊材质的 `Dialog` 内时，直接通过 [Dialog](dialog.md) 的 `CouiDialogAction` 声明按钮，避免双重模糊。

## 约束与避坑

- **入口校验**：`text` 不能为空白，否则抛出 `IllegalArgumentException`；API 31–33 传入非空 `backdrop` 会抛出 `IllegalStateException`。
- **严禁自采样**：传入的 `backdrop` 必须是不含本按钮的不透明 SDR 兄弟节点，禁止把 `.couiBackdrop(backdrop)` 挂在包含按钮自身的父容器上。
- **与 M3 重名**：同文件同时使用 Material 3 的 `Button` 时，使用 `import com.itos.coui.button.Button as CouiButton`。
- **外部裁剪与形变**：按钮按压拖拽时有轻微位移与缩放，放入带 `clip` 的容器时保留适当内边距，避免形变边缘被硬切。
- **拖拽与页面滚动**：在可滚动页面内按住按钮拖拽超过系统触摸阈值时，按钮会接管移动以完成形变并阻止页面上下滚动（同时取消本次点击）；按钮外空白区域仍可正常滚动，宿主无需额外禁滚。
- **自定义尺寸**：默认 `defaultMinSize(44.dp, 44.dp)`，显式传约束（如 `Modifier.widthIn(min = 80.dp)` 或 `Modifier.height(...)`）时服从外层约束。

## 源码与完整示例

- **组件实现**：[Button.kt](../../coui/src/main/java/com/itos/coui/button/Button.kt)、[CouiButtonDefaults.kt](../../coui/src/main/java/com/itos/coui/button/CouiButtonDefaults.kt)
- **Demo 完整示例**：[DemoButton.kt](../../demo/src/main/java/com/itos/coui/demo/DemoButton.kt)
