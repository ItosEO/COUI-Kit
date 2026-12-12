# Agent Note: 单主体玻璃面板便捷入口

Status: implemented

## Problem

单主体浮动表面的完整装配（自持 `CouiFloatingRenderer.standalone()`、宿主录制前景 `contentLayer`、跟踪包围盒、传入材质/投影/轮廓光）在每个宿主节点重复出现：文档的最小装配示例约三十行，且前景录制漏写时只表现为内容丢失。已有消费者 Fab、悬浮操作栏均在组件内部完成这套装配，但非按钮容器（弹窗、浮窗、面板）没有等价的便捷入口，只能逐处复制装配样板并自行拼装材质与投影参数。

材质混色（背景采样加一层渲染效果）不能替代这一装配：它只做均匀混色，没有形状距离场驱动的边缘高光、内晕、形外投影与前景内容层序，离散浮层需要的空间分离感无法由它表达。

## Decision

[CouiGlassPanel](../../../../coui/src/main/java/com/itos/coui/effect/CouiGlassPanel.kt) 提供 `Modifier.couiGlassPanel` 作为既有单主体浮动表面后端的便捷装配层，不新增渲染管线或 Shader。它在当前节点内自持渲染器（默认参数创建，构造失败直传宿主）、内容图层和包围盒，并把命中与布局留给被修饰节点的内容，与 Fab 等消费者共用同一条单主体装配路径。

默认外观：材质颜色与模糊半径直接套用原厂 BottomSheet 面板系数（浅色 mix `#DCC8C8C8`、blend `#376E6E6E`，深色 mix `#A4515151`、blend `#B30F0F0F`，blur radius 400 换算为 Compose 高斯半径 120，两层按亮度混合与 OVERLAY 平铺以保留底图色相）并由装配层补 4dp 外扩；边缘强度、线宽与内晕按面板面积在底栏预设之上微调（底栏的 25px 模糊与弱边缘按胶囊小控件标定，大面板上不足以形成磨砂与可辨边缘），投影委托底栏透明投影的非胶囊分支，形状复用页面卡片形状，与悬浮操作栏委托底栏预设的做法一致（微调项为本入口的几何适配）。`backdrop` 沿用 Fab 一族的策略：省略时读取所属 Scaffold 的独立栏位，没有采样源时在入口处以简体中文 `checkNotNull` 失败；`foregroundComposition` 默认开启，与操作栏/消息输入栏等单主体消费者一致，前提是背景源覆盖不透明 SDR 页面。纯模糊不经本入口，继续使用背景采样的模糊效果。

## 原厂依据与适配边界

本入口不引入新的原厂分支：材质颜色与模糊半径取原厂 BottomSheet 面板资源（`coui_bottomdialog_blur_radius` 400、`coui_bottomdialog_list_mix/blend_blur_*` 色值），投影参数复用已按原厂底栏材质落地的 [CouiNavigationBarDefaults](../../../../coui/src/main/java/com/itos/coui/navigation/CouiNavigationBarDefaults.kt)，光照与边缘衰减沿用 [CouiFloatingSurfaces](../../../../coui/src/main/java/com/itos/coui/effect/CouiFloatingSurfaces.kt) 既有后端。原厂窗口模糊的整数半径与 Compose `RenderEffect` 高斯半径不是同一标尺：400 在真机上糊成平板，实测约 0.3 倍（120px）达到同等磨砂强度，本入口取该换算值，两层混合按原厂材质的亮度混合加叠加语义映射。宽面板中长边中段的高光衰减是该后端按参考尺寸标定的既有行为，不在本入口内另行标定。

对手方的 MIUX `glassPanel` 含无采样源时降级纯色的 fallback 分支；本库规范要求采样源缺失与渲染器构造失败向宿主暴露、禁止静默换算法，故本入口保留 `checkNotNull` 与异常直传，宿主需要替代 UI 时自行构造渲染器传入或改用纯色/模糊表面。把捕获的静态帧经 `drawSource` 喂入 backdrop 属于既有背景源契约内的宿主用法，不改变库的合成语义。

## Existing-note audit

- [统一材质主题染色](../architecture/2026-11-23-unified-material-theme-tint.md)：部分重叠；本入口的 `themeTint` 沿用同一 `materialTintFor` 解析，不翻转该决定。
- [悬浮操作栏](2026-11-12-coui-floating-toolbar.md)：部分重叠；两者都委托底栏材质与透明投影，本篇只为非按钮容器补便捷装配，不改变操作栏的消费者决定。
- [栏位采样与材质修复](../bug-fix/2026-11-21-coui-bar-sampling-and-material.md)：部分重叠；背景源归属与逐节点持有渲染器的约束保持不变。
- 活跃 Note 中没有同一玻璃面板便捷入口的提案或实现需要归档。

## Alternatives considered

- 基于材质混色迭代：把形状距离场光照塞进背景采样的效果作用域。最强理由是只需维护一张效果链且可达 API 33；否定原因是效果作用域按形状裁剪，形外投影与发光无法表达，且会在渲染效果域内重写一遍浮动表面的 patch、阴影和内容层序，形成第二套光照后端。
- 复制一套面板专用材质与投影常量：写起来最直接；否定原因是与底栏预设数值重复，日后配方调整会漂移，故收敛为委托。
- 照抄 MIUX 的 `glassPanel` fallback（无背景源时静默纯色）：宿主体验最省事；否定原因是违反本库失败分层，采样源缺失与 Shader 编译失败必须由宿主看见并决定替代路径。
- 继续让每个宿主手写单主体装配：不增加任何公开面；否定原因是装配样板在文档与外部宿主中持续复制且易漏录制前景层。

## Consequences

固定尺寸的单主体容器可以用一行修饰符获得底栏同源的玻璃材质、投影与前景层序，默认参数自动跟随底栏配方。代价是入口只覆盖 API 34 及以上、每个节点仍各自持有渲染器实例（默认参数在当前节点新建）、默认前景合成要求背景源覆盖不透明页面，背景无法覆盖完整页面时宿主须显式关闭该模式。宽面板的边缘高光遵循既有后端的参考尺寸衰减，中段弱于胶囊控件，这一点继承在案、不在本入口内修正。

公开用法见[浮动表面文档](../../../../docs/effects/floating-surfaces.md)，Demo 在浮动面板页对比纯色、模糊与玻璃三档。
