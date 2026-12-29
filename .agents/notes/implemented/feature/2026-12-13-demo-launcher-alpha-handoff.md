<!-- Copyright © 2026 wfc35286-coui -->

# Agent Note: Demo 行缩放的启动器式内容交接

Status: implemented

## Problem

行缩放退回时，窗口边界和详情内容共用不同的退场时机：窗口已经缩到目录行附近，详情文字仍保持不透明，形成被裁切的标题和控件；方向在动画中反转时，按开合方向重新计算透明度还会跳变。退回中途可观察到这个中段。

## Decision

[RowZoomHost](../../../../coui/src/main/java/com/itos/coui/motion/RowZoomHost.kt) 为窗口几何和内容透明度分别持有弹簧状态；[Demo 装配](../../../../demo/src/main/java/com/itos/coui/demo/DemoRowZoom.kt)不再复制实现。`ZoomPage.move` 在取消旧任务前捕获透明度当前速度，与 X/Y 几何通道一起指向开合目标；反向时从现有 alpha 值与速度续接。透明度通道沿用 Y 轴刚度和宿主阻尼，默认刚度为 200；X/Y 默认刚度均为 200。`contentAlpha()` 只读取该通道，不再根据 `opening` 和几何进度套用不同的分段阈值。

桌面启动器本机安装版 `com.android.launcher` 17.3.12 的图标启动入口由 `IconLaunchAnimatorCreator` 转至 `startAppLaunchWindowAnim`，返回图标时由 `AppCloseAnimatorCreator` 转至 `startAppCloseWindowAnim`。反编译伪代码中的 `CustomRectFSpringAnim` 为 centerX、rectY、width、radius 和 alpha 等通道分别建弹簧，默认刚度 200、阻尼比 1.0；其反向状态复制路径保留 alpha 当前帧。Demo 只借鉴独立 alpha 通道、同值连续交接及可反向弹簧，不移植 OEM surface、半径权重、异步合成或私有接口。

返回到目录即释放输入权：`active` 立刻置空，目录恢复普通语义与焦点，行点击马上可用；收回动画在后台继续播完，不再阻塞操作。退场页只在自身可见卡片矩形内、且内容尚未淡尽时消费触摸，卡片外区域始终可以点到目录。同一路由再次打开会新建一层窗口，正在退回的旧层保留到自己的动画结束，因此多目录可以并行播放。

目录模糊取各页 `blurProgress` 的最大值，窗口收放到约 55% 时模糊已归零，比卡片更早结束。

退场页与前台页同处目录上方：`ZoomWindow` 让两页都保持 `zIndex(2f)`，退场页只关闭语义与焦点，并在卡片当前可见矩形内消费触摸，因此收回动画不会被目录盖住，点击也不会穿透到下方列表行。条目打开另一页时立即结束仍在退回的旧页，屏幕上始终只有一层转场窗口。

`WindowBounds`、来源行实时定位、首帧行图像交接、圆角轨迹和输入所有权保持各自职责。详细页面与底色仍由原有窗口裁剪与绘制链处理。此处是 Demo 基于公开 Compose 动画 API 的平台适配，不声明与启动器整条系统动画等价。

## Evidence

- 行缩放返回帧显示：详情内容在窄窗口里仍可辨认，直到接近结束才淡出。第二段录屏显示系统桌面从图标展开应用并收回的层次关系。
- `IconLaunchAnimatorCreator.create` 调用 `OplusLauncherAppTransitionHelperV2.startAppLaunchWindowAnim`；该入口构造 `CustomRectFSpringAnim` 并设置窗口目标圆角。`AppCloseAnimatorCreator.create` 调用 `startAppCloseWindowAnim`。
- `CustomRectFSpringAnim` 反编译伪代码的构造器为 alpha 创建刚度 200、阻尼比 1.0 的弹簧；`copyNextAnimState` 读取下一帧 alpha。桌面启动器版本和 dex 伪代码可确认这些代码事实，但 APK 哈希、设备实际选中的异步/回退分支和系统合成结果没有确认。
- `AppLaunchAnimUtil` 的轻量回退分支把窗口缩放与透明度设成不同时间段；本 Demo 的图标启动参考走 `CustomRectFSpringAnim` 入口，因此选择并行 alpha 弹簧，不把回退分支的固定时长当作主路径参数。

## Alternatives considered

- **继续按开合方向把 alpha 从几何进度分段计算**：不增加状态，且能用阈值控制内容出现时间；方向切换时分段公式可能不连续，现有退回阈值还会让文字留到窗口很窄。
- **使用固定时长 tween 淡出**：实现简单、时间可预测；中途重开时不能自然继承当前 alpha 速度，与现有几何弹簧的接续方式不同。
- **保留末段淡出并缩短页面停留时间**：不改内容绘制语义；裁切发生在窗口变小而详情仍不透明期间，单独改总时长仍会保留该中间帧。
- **让退场页排在目录下方只绘制不接收触摸**：能彻底挡住穿透，但目录会整块盖住收回过程，实测变成“关闭时直接消失”；改为同层绘制、仅拦截卡片范围内的触摸。
- **把页面底色单独留在窗口里**：内容可以先淡出且不留透明洞，但窗口缩到行附近时只剩一块空卡片，正是需要修正的现象。

## Consequences

详情内容随自身 alpha 通道逐步退场；中途反向继续当前透明度与速度，不再因切换 `opening` 公式而重设画面。来源行的真实列表项仍在末段接管，整行几何和圆角无需增加绘制节点。代价是每个活动 `ZoomPage` 多持有一个 `Animatable`，页面关闭完成时间要等待 alpha 与几何通道都结束；alpha 跟随 Y 轴刚度，调节纵向边界速度时内容透明度同步改变。若设备实测出现明显的末段等待或透明度与卡片边界脱节，应按同一桌面目标重新核对各通道后再调整。

它部分覆盖[Demo 整行展开与返回落点](2026-12-13-demo-row-zoom.md)中的旧内容退场时机；来源行定位、手势取消、路由清理和窗口边界决定仍由旧 Note 持有。

## Consequences

退场页与前台页同层绘制后，收回过程中卡片不再被目录遮住，触摸也不会漏到列表行；代价是退场期间多一层卡片绘制，且必须在绘制阶段逐帧取行坐标来限定拦截范围。打开时若目标行已注销，仍沿用关闭瞬间的落点。

## Verification

静态复核 `DemoDestinationRow` → `ZoomPage.move` → `ZoomWindow` 的 alpha 读取与状态路径。Note 目录/相对链接、Note 格式、归档校验及 `git diff --check` 均通过；未运行源码构建、单测或 Android 设备验收。开合中段、快速反向、侧滑取消和真实 GPU 合成仍待目标设备验收。
