# 运行 Demo

在 Android Studio 中打开仓库根目录，完成 Gradle Sync，选择 `demo` 模块并运行。

如需直接安装 APK，可从 GitHub Actions 对应构建的 Artifacts 下载。排查 release 版崩溃时，使用同一次构建的 R8 mapping 文件。[CI 构建与下载](../development/ci.md#触发与产物)

## 主题样式

设置页的「主题样式」提供星河蓝、森野绿、星云紫、暮光橙、樱花粉与碧海青六套强调色。切换后会立即应用到 COUI 组件与示例页面，并写入本地偏好；每套样式分别提供浅色与深色强调色，中性表面、文字和卡片仍沿用原生日夜预设。

- 关闭「使用 Material 主题配色」时，整页使用 COUI 原生色板，页面、卡片与控件的强调色一起变化。
- 开启「使用 Material 主题配色」时，表面与背景继续跟随壁纸动态色，强调色按所选样式覆盖 M3 `primary`，主要控件与底栏附件仍保持同一样式。

宿主实现同类切换不需要修改 COUI：按所选样式复制 `CouiPresets.Light` / `CouiPresets.Dark`，同步覆盖 `accent`、`accentOnSurface` 及其派生的 `checkboxAccent`、`menuCheckboxAccent`，再传给 `CouiTheme` 即可，参考[外观与预设](appearance.md#局部原生或自定义外观)。

## 本地签名

本地开发可直接使用默认 debug keystore。需要覆盖安装使用 `itos` 签名的 Demo 时，新 APK 须使用同一证书。维护者可将仓库根目录的 [signing.properties.example](../../signing.properties.example) 复制为 `signing.properties`，填写仓库外的密钥路径、别名和密码。`debug` 和 `release` 共用此配置。

## 查找接入示例

从[组件文档](../components/README.md)或[效果文档](../effects/README.md)查看公开 API 的用法。完整调用可在 [Demo 源码](../../demo/src/main/java/com/itos/coui/demo/)中查阅。
