# Agent Note: 流体云歌曲进度的锥光和跳转

Status: implemented

## Problem

SleepDown 将流体云的锥光应用在朗读进度上，宿主版还叠加了分割线转场、浅色外层染色和旧平台近似光斑。独立进度条需要保留歌曲进度真正使用的绘制次序和状态。只按 SleepDown 的轨道几何移植会把原厂没有的两端外扩带进组件。

## Decision

[进度条](../../../../docs/components/progress-bar.md)使用流体云歌曲卡片的锥光材质分支。PLK110 17.0.1.201(CN01) 的 `com.oplus.systemui.plugins` 版本为 17.000.002，APK SHA-256 为 `ce7f0315112f9f444011545a9893175fe060cc0e044c35f280c22ec70ae07922`。同版本号的 PMX110 17.0.0.115 包哈希为 `43fc34f7d4aa9ce1882e454e449d84d610a9454cf36fe8c7c5fc97954b678372`，混淆符号需要按包核对。

PLK110 的 `media_card_section` 装配 `DirectionAwareSeekBar`。`x1` 配置 1000 格、绝对位置拖动和媒体取色。布局显式关闭 `couiSeekBarEnableVibrator`，因此歌曲条不分发步进或端点触觉。普通 Slider 的反馈由它自己的使用场景决定。

材质分支先画背景，再裁剪固色进度与白色亮边，最后在裁剪外用 SCREEN 合成锥光。播放时亮边最多占整条的五分之一，暂停拖动时最多占十分之一。RTL 下光尾方向镜像，低进度光强仍取决于原厂的物理横坐标。光形、两束光的透明度和白色亮边分别用[弹簧](../../../../coui/src/main/java/com/itos/coui/motion/CouiSpring.kt)过渡。

`DirectionAwareSeekBar` 暂存 DOWN。横向移动超过阈值时重放 DOWN 并开始拖动，小位移点击在 UP 时重放 DOWN，竖向滑动交还父级。高度通道在开始处理 DOWN 后从 4 dp 增至 6 dp，快速抬手也须达到完整高度再回落。位置动画独立运行。首次横拖离显示位置超过一格时，像素弹簧持续接收本次手势的后续目标；近处起拖走归一化跟手通道。点击位置弹簧的响应为 0.3 秒，跟手响应为 0.15 秒。

`core.a.j` 按释放速度选择直接结束或启动惯性。公共组件复用 Slider 的单轴阻尼积分。歌曲条按 `Na` 的碰撞模式 4 求解端点约束，可见进度夹紧在轨道内，速度和距约束目标的距离均低于阈值时才结束。播放状态由 `COUIIntentSeekBar.U` 先判定：播放中跟手显示拖动锥光，暂停跟手只显示短亮边。

`COUIIntentSeekBar$1` 把轨道平移量同步给两侧时间文字。`r1.a` 在横拖或惯性期间更新当前时间，点击动画的中间帧只更新进度头。`r1.b` 收到结束通知后由宿主发送媒体命令。组件在正常完成时调用一次 `onSeek`，取消或移除丢弃待提交操作。宿主保有时钟、时间格式与播放器回执。

## Alternatives considered

- 直接搬用 SleepDown 渲染器。该路径已有朗读场景，但浅色 SRC_OVER、轨道端点外扩与径向替代均属于宿主选择。
- 复用字体设置式 [Slider](2026-10-21-coui-slider.md) 的整条绘制。它已经处理滚动仲裁、键盘和触觉，但依赖字体滑条的几何、拇指和跟手运动。锥光需要不同的光场与合成位置。`CouiSpotlight` 的光心来自触点，轮廓光与融合 Shader 也无法表达沿播放位置移动的双束衰减。

## Consequences

轨道、白边、锥光和可选时间标签共用[触摸平移](../../../../coui/src/main/java/com/itos/coui/motion/CouiTouchMotion.kt)。非平移轨道 `Box` 接收指针输入并将窗口坐标送入 `CouiTouchMotion`，轨道 `Canvas` 与时间标签各自在绘制/图层阶段读取 `translationX`；进度坐标换算与点击命中扣除轨道平移量，避免负反馈。统一 `Layout` 让外层尺寸同时覆盖轨道命中区，动画弹簧进度延后到绘制与独立时间标签作用域读取。Android 13 及以上使用公开的 `Canvas` 与 `RuntimeShader`，通过公开的 [CouiConicProgressRenderer](../../../../coui/src/main/java/com/itos/coui/progressbar/CouiConicProgressRenderer.kt) 暴露初始化失败边界，默认样式预设归属 [CouiConicProgressDefaults](../../../../coui/src/main/java/com/itos/coui/progressbar/CouiConicProgressDefaults.kt)，卡片裁剪和媒体取色由宿主提供。

## 后续演进

入口已通用化为 [进度条通用化](2026-12-13-coui-progress-bar.md)：原歌曲锥光形态由关闭态的通用进度条以锥光开启、进度倍率 1.5 还原，旧入口保留废弃转发；本文的材质分支、状态与合成决定继续有效。
