# Agent Note: Demo 可选主题样式

Status: implemented

## Problem

Demo 设置页只提供深浅模式与 Material 动态色开关，无法直接比较 COUI 强调色在其他品牌色下的表现。若在每个示例中单独覆盖颜色，会重复装配，也容易只改浅色、漏掉深色或某些控件。

## Decision

Demo 新增 `DemoThemeStyle` 枚举，提供星河蓝、森野绿、星云紫、暮光橙、樱花粉与碧海青六套强调色。每套样式持有日夜 `accent` 与 `accentOnSurface`，通过复制 `CouiPresets.Light` / `CouiPresets.Dark` 生成完整原生色板；中性表面、文字、卡片与语义色不随样式变化。

[DemoPreferences](../../../../demo/src/main/java/com/itos/coui/demo/DemoPreferences.kt) 以稳定 id 持久化选择，[DemoTheme](../../../../demo/src/main/java/com/itos/coui/demo/DemoTheme.kt) 统一读取：关闭 Material 配色时把完整色板交给局部 `CouiTheme`；开启时保留壁纸动态表面，只用样式覆盖 M3 `primary`、`onPrimary`、`tertiary` 等强调角色，保证两种模式的主要控件同色。设置页通过现有 `DemoPopupPreference` 暴露选择与色点预览。

仅新增 Demo 资源与装配，不改 COUI 公共 API、原生默认蓝色或 Material 适配策略。

## Alternatives considered

- 把六套色板加进核心 `CouiPresets`：消费者可直接复用，但会把产品主题选择固化进库，并偏离原生 Theme.COUI 的蓝色基准；当前先以 Demo 展示复制预设的装配方式。
- 只改 `CouiTheme`（关闭 Material 配色时生效）：改动更小，但开启动态色后设置看似失效；改为覆盖 M3 强调角色，保留动态表面。
- 让每套样式同时替换页面底色和卡片：更像完整皮肤，但会破坏 COUI 中性表面层级，也让动态色开关失去意义。

## Consequences

设置页改动会立即应用到当前与后续打开的页面，并跨进程恢复。代价是 Demo 需要分别维护日夜强调色对比；新增样式必须同时提供两套色值。M3 模式下壁纸只决定表面与背景，强调色由 Demo 覆盖，需以实际壁纸主题验收视觉。

验证覆盖 Kotlin 语法解析、XML 资源解析、双语键、补丁应用与 `git diff --check`；未执行 Android 构建、Preview 或设备视觉检查。
