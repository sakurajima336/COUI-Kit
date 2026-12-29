<!-- Copyright © 2026 wfc35286-coui -->

# 运动与跟随回弹

使用运动状态工厂及输入 Modifier，可以在自定义绘制中复用 COUI 动效。宿主负责显示目标、业务点击、滚动和提交。

- **平台门槛**：支持库最低系统版本（**API 31+**）。
- **公开入口**：
  - **缩放显隐**：`rememberCouiScaleVisibility` + `Modifier.couiScaleVisibility`。
  - **双主体跟随回弹**：`rememberCouiMetaballFollowingTranslation`（预设来自 `CouiSwipeRevealDefaults`）。
  - **触摸形变与拉伸**：`rememberCouiTouchMotion` + `Modifier.couiTouchMotion`（底层手动类 `CouiTouchMotion`）。
  - **普通按压缩放**：`rememberCouiPressMotion` + `Modifier.couiPressMotion`（底层手动类 `CouiPressMotion`）。
  - **整行展开**：`RowZoomHost` + `Modifier.couiRowZoomSource`，可选配合 `Modifier.couiRowZoomTitle` 共享标题位置（配置见 `CouiRowZoomDefaults`）。

## 缩放显隐

工具栏或浮动内容出现时放大回弹、淡入并恢复清晰，收起时向中心缩小、淡出并变模糊。改变 `visible` 即可触发动画，中途反向会从当前画面接续。前景模糊跟随系统材质和省电设置。

~~~kotlin
val motion = rememberCouiScaleVisibility(visible = showBar)
if (motion.isPresent) {
    Box(Modifier.couiScaleVisibility(motion)) {
        BarContent(enabled = showBar)
    }
}
~~~

首次组合直接呈现目标状态。收起后，`isPresent` 保持到缩放、透明度和前景模糊全部结束。宿主可以用 `showBar` 当即禁用按钮。需要固定占位时，将动画内容放在尺寸固定的外层容器中。

自绘组件可以读取 `motion.scale.value` 和 `motion.alpha.value`，并将 `motion.foregroundBlurEffect` 赋给前景图层的 `renderEffect`。独立绘制的浮动图标共用同一效果，页面背景由原有材质单独采样。

## 双主体跟随

下面片段位于 Compose 内容中；`revealPx` 是宿主可观察的位移状态（单位为 **px**），读取 `translation` 时把结果用于当前几何或绘制变换：

~~~kotlin
val density = LocalDensity.current
val subjectSizePx = with(density) { CouiSwipeRevealDefaults.fusedActionSize.toPx() }
val followingDistancePx = with(density) { CouiSwipeRevealDefaults.menuFollowingDistance.roundToPx().toFloat() }
val translation by rememberCouiMetaballFollowingTranslation(
    distancePx = { revealPx },
    subjectSizePx = subjectSizePx,
    followingDistancePx = followingDistancePx,
)
~~~

跟随契约：

- **单位与参数约束**：`distancePx`、`subjectSizePx` 与 `followingDistancePx` 均使用 **px**；`subjectSizePx` 和 `followingDistancePx` 须为有限非负值且**两者之和为有限正数**，`distancePx()` 返回值须有限。
- **阶段行为**：距离递增时按比例跟随；跨过 `subjectSizePx + followingDistancePx`（或跟随达到 `-followingDistancePx`）后按 `reboundSpec`（默认 `CouiSwipeRevealDefaults.menuReboundSpec`）从当前位置回弹至 `0f`；距离归零（`<= 0f`）时取消回弹并立即重置为 `0f`。
- **与融合绘制联动**：本入口不接管手势，RTL 与目标坐标由宿主映射；配合[横向双主体融合](metaball.md)使用时，应同时更新背景与内容遮罩的坐标。预设直接引用 `CouiSwipeRevealDefaults`，无需复制固定常量。

## 触摸与按压

| 入口 | 生命周期管理 | 坐标与输出 | 适用场景 |
| --- | --- | --- | --- |
| `rememberCouiTouchMotion(expanded)` + `Modifier.couiTouchMotion(motion, expanded, targetSize)` | 随 Compose 节点自动释放与取消 | 内部映射窗口坐标触点；输出只读 `translationX`、`translationY`（**px**）与 `scaleX`、`scaleY`（倍率） | 按钮、卡片或浮层的拖拽拉伸与形变 |
| `CouiTouchMotion(scope, density, deformationEnabled)` | 调用方传入主线程 `CoroutineScope` 管理生命周期 | 手动驱动 `begin`/`move`/`release`；`deformationEnabled = false` 时仅保留位移拉伸 | 非 Modifier 触摸流或需要手动控制轴运动 |
| `rememberCouiPressMotion()` + `Modifier.couiPressMotion(press, enabled, cancelOnConsumedMove)` | 随 Compose 节点自动释放与取消 | 观察按下与取消；输出只读 `scale`（倍率） | 普通按压缩放回弹 |
| `CouiPressMotion(scope, density)` | 调用方传入主线程 `CoroutineScope` 管理生命周期 | 手动驱动 `press(size)` / `release()` | 自定义触摸会话中的按压缩放 |

下面示例在 **Compose** 内容中组合 `rememberCouiTouchMotion` 与 `rememberCouiPressMotion`，业务点击仍由宿主自己的 `clickable` 处理：

~~~kotlin
@Composable
fun TouchAndPressSurface(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = rememberCouiTouchMotion(expanded = true)
    val press = rememberCouiPressMotion()
    Box(
        modifier
            .graphicsLayer {
                translationX = motion.translationX.value
                translationY = motion.translationY.value
                scaleX = motion.scaleX.value + press.scale.value - 1f
                scaleY = motion.scaleY.value + press.scale.value - 1f
            }
            .couiTouchMotion(motion, expanded = true)
            .couiPressMotion(press)
            .clickable(onClick = onClick),
        content = content,
    )
}
~~~

接入时注意以下四点：

1. **在绘制阶段读取 `.value`**：`CouiTouchMotion` 的四轴和 `CouiPressMotion.scale` 都是只读 `State<Float>`，请在 `graphicsLayer { ... }` 或绘制阶段读取 `.value`，避免触发无谓重组。
2. **形变与按压的缩放组合公式**：同一触摸组合内的形变缩放与按压缩放必须**增量相加**（`motion.scaleX.value + press.scale.value - 1f`），**不要相乘**；独立外层的展开/收起缩放则按父子变换自然相乘，自定义动画由宿主单独持有。
3. **主线程与 `CoroutineScope` 约束**：运动对象必须在**主线程**创建、调用和释放。显式构造 `CouiTouchMotion` / `CouiPressMotion` 时须传入主线程 `CoroutineScope`；取消该 `scope` 后弹簧停止且实例不再接收输入。Compose `remember*` 工厂会自动随节点移除释放资源，无需另建作用域。触点、位移及 `IntSize` 使用 **px**，缩放为倍率。
4. **`targetSize` 与 `cancelOnConsumedMove`**：`couiTouchMotion` 的 `targetSize: ((Offset) -> IntSize?)?` 用于按局部命中范围决定是否开启形变（返回 `null` 不启动），已按住的拖拽在出界后仍持续到 `UP` 或 `CANCEL`。`couiPressMotion` 的 `cancelOnConsumedMove = true` 用于滚动子项：父容器消费移动后立即释放，并在本次触摸结束前保持取消。

### 主动控制运动

手动驱动 `CouiTouchMotion` 与 `CouiPressMotion` 时，按各方法的明确职责调用：

| 类型 | 方法 | 行为说明 |
| --- | --- | --- |
| `CouiTouchMotion` | `begin(position, size)` | 开始触摸会话（`position` 为触点 **px**，`size` 为目标尺寸 **px**） |
| `CouiTouchMotion` | `switchPointer(previous, next)` | 多指切换活动指针时衔接平移与形变原点 |
| `CouiTouchMotion` | `move(position)` | 更新当前触点位置（**px**） |
| `CouiTouchMotion` | `release(velocity)` | 以输入速度（`Offset`，**px/s** 经内部权重处理）执行弹簧回弹 |
| `CouiTouchMotion` | `cancel()` | 停在当前位置，保留速度并清除尚未处理的目标；再次开始触摸时由新的输入确定目标（**不等于**恢复未变形状态） |
| `CouiTouchMotion` | `reset()` | 立即恢复未变形状态，清除旧动画、速度与触摸会话，并保留 `coordinates` 绑定以便后续开始新触摸 |
| `CouiPressMotion` | `press(size)` / `release()` | 按目标尺寸（**px**）启动按压缩放 / 回弹至 `1f` |

选择、光效、按压与滚动各自持有独立状态 owner，不能用某一路已取消推断其他路径都已收尾。

## 整行展开

`RowZoomHost` 在同一窗口内把来源行展开为详情页，支持系统预测返回、开合中途反向和来源行跟手落点。核心位于 `io.github.wfc35286.coui.motion`，使用 AndroidX 返回事件，不接管宿主的返回栈、主题、保存策略或业务状态。适合目录、设置等单层或嵌套列表；最低 API 31。

```kotlin
var selected by rememberSaveable { mutableStateOf<String?>(null) }

RowZoomHost(
    activeKey = selected,
    onDismissRequest = { selected = null },
    home = {
        val host = checkNotNull(LocalCouiRowZoomHostState.current)
        Column {
            items.forEachIndexed { index, item ->
                val key = item.id
                Row(Modifier.fillMaxWidth()
                    .couiRowZoomSource(key, first = index == 0, last = index == items.lastIndex)
                    .clickable {
                        host.open(key, key)
                        selected = key
                    }) {
                    Text(item.title, Modifier.couiRowZoomTitle(item.title, sourceKey = key), maxLines = 1)
                }
            }
        }
    },
) { key ->
    val title = items.first { it.id == key }.detailTitle
    Text(title, Modifier.padding(24.dp).couiRowZoomTitle(title),
        style = MaterialTheme.typography.headlineLarge, maxLines = 1)
}
```

示例使用 Material 3 的 `Text` 和 `MaterialTheme`。`items` 使用稳定的字符串 ID，详情标题由宿主按 ID 提供。来源行内的标题传入与该行相同的 `sourceKey`，详情页标题省略它。两端各标记一个单行文字节点，内边距、图标及背景放在标记外。用实际显示的文字作为 `text`，无需传字号、颜色或屏幕坐标。

Host 在窗口内录制标题，按行内和页内的实际位置衔接。同名标题沿同一路径转换大小和样式，异名标题在移动中段交叉淡化。仅标记一端时，标题跟随所属行或页面。窗口释放时一并释放图层。标题共享与导航互相独立，其他转场无需这些标记。

详情页首组控件下面有独立的预览区或长表单时，可用 `RowZoomDeferredContent` 把次要内容的首次组合移到详情首帧录制之后。多个并列内容块可分别指定非负的 `frameOffset`，从 0 开始，数值为额外等待的帧数。只在详情首帧前已经声明的内容块需要等待。全屏恢复、没有来源、退场中重开已录制的同一窗口或未使用整行展开时，直接组合内容。

用固定高度或宽高比为预览留出空间。高度随输入变化的表单可按最小行高占位，从上到下分批装配，参考 [输入框示例](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoTextField.kt)。共享标题、返回按钮、首组控件和需要立即获取焦点的输入框应始终放在延后加载区域之外。

```kotlin
RowZoomDeferredContent(Modifier.fillMaxWidth().height(360.dp)) {
    // 在这里创建预览的绘制器、背景源和控件。
    preview()
}
```

- **身份与点击**：`activeKey` 是受控值，`onDismissRequest` 只请求宿主关闭。来源 `key` 在 Host 内唯一且稳定，不能使用可能重复的标题；首尾按筛选后当前可见顺序传入。`sourceKey` 仅在页面身份不能直接代表来源行时映射，不能用它绕过唯一性。不要把标记套在所有可点击行上，弹窗与业务动作继续普通点击。
- **转场期间的页面**：在点击回调里先调用 `host.open(activeKey, sourceKey)`，再同步更新选中项。详情按传入的 key 绘制，避免返回栈刚弹出时就清空画面。保留目录及其父级背景直到收回结束。有来源的新窗口先绘制目录行，再组合详情，导航状态应在点击时更新。返回时 Host 移除详情交互并重放最后一帧，目录可以立即响应新点击。顶栏和目录的背景色与 Host 一致时，缩放过程中不会露出异色边条。
- **来源与窗口**：`couiRowZoomSource` 放在行的底色、内容与按压绘制之前，才会录制完整来源画面；点击由宿主负责。来源行移动或滚动时退场跟随其布局；行移除后保留关闭瞬间落点。Host 必须常驻并占据稳定尺寸，避免来源或退场窗口被其他容器缩放。
- **圆角与全屏**：展开末段逐角对齐系统上报的窗口圆角，未上报的角按直角处理。展开完成后详情铺满 Host，解除转场裁剪，侧滑或返回时恢复轮廓。无需给详情另加整页圆角。不透明的 `backgroundColor` 允许全屏时跳过目录及遮罩绘制，半透明背景会保留下方画面。
- **页面与返回**：详情内容应把自身返回按钮接到同一个受控值；后台页面用 `LocalCouiRowZoomPageActive` 禁用自身系统返回处理。宿主 Tab 切换使退场落点失效时调用 `LocalCouiRowZoomDiscardExitedPages`。多级导航可在详情的 `RowZoomHost` 中嵌套下一层，每层持有自己的来源页；不共享全局返回栈。首次组合或无有效来源布局时直接全屏。
- **配置与性能**：`backdropBlurEnabled`、`thresholdHapticEnabled` 和 `CouiRowZoomTuning` 控制模糊、触觉与双轴弹簧；配置在开始打开时读取，退场保留原值，全部数值须为有限正数。来源 `GraphicsLayer` 只在对应页面活动中创建；退场页复用 Demo 的录制层重放。动画与视觉验收须在真实设备检查，纯几何/状态测试不能替代 GPU 绘制。

此动效由 Kit Demo 的整行展开模式提取，窗口轨迹并非 COUI/Oplus 原厂默认行为。Demo 装配见 [DemoRowZoom.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoRowZoom.kt)，公开实现见 [RowZoomHost.kt](../../coui/src/main/java/io/github/wfc35286/coui/motion/RowZoomHost.kt)。

## 公开入口

- **缩放显隐**：[CouiScaleVisibility.kt](../../coui/src/main/java/io/github/wfc35286/coui/motion/CouiScaleVisibility.kt)及[底栏缩放示例](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoChromeDetail.kt)
- **双主体跟随**：[CouiMetaballFollowing.kt](../../coui/src/main/java/io/github/wfc35286/coui/motion/CouiMetaballFollowing.kt)、[CouiSwipeRevealDefaults.kt](../../coui/src/main/java/io/github/wfc35286/coui/swipereveal/CouiSwipeRevealDefaults.kt)
- **触摸与按压输入**：[CouiTouchInput.kt](../../coui/src/main/java/io/github/wfc35286/coui/motion/CouiTouchInput.kt)、[CouiTouchMotion.kt](../../coui/src/main/java/io/github/wfc35286/coui/motion/CouiTouchMotion.kt)、[CouiPressMotion.kt](../../coui/src/main/java/io/github/wfc35286/coui/motion/CouiPressMotion.kt)
- **侧滑跟随装配示例**：[DemoRecordSwipeRow.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoRecordSwipeRow.kt)
