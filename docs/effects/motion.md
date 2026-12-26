# 运动与跟随回弹

使用运动状态工厂及输入 Modifier，可以在自定义绘制中复用 COUI 动效。宿主负责显示目标、业务点击、滚动和提交。

- **平台门槛**：支持库最低系统版本（**API 31+**）。
- **公开入口**：
  - **缩放显隐**：`rememberCouiScaleVisibility` + `Modifier.couiScaleVisibility`。
  - **双主体跟随回弹**：`rememberCouiMetaballFollowingTranslation`（预设来自 `CouiSwipeRevealDefaults`）。
  - **触摸形变与拉伸**：`rememberCouiTouchMotion` + `Modifier.couiTouchMotion`（底层手动类 `CouiTouchMotion`）。
  - **普通按压缩放**：`rememberCouiPressMotion` + `Modifier.couiPressMotion`（底层手动类 `CouiPressMotion`）。
  - **整行展开**：`RowZoomHost` + `Modifier.couiRowZoomSource`（配置见 `CouiRowZoomDefaults`）。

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

`RowZoomHost` 在同一窗口内把来源行展开为详情页，支持系统预测返回、开合中途反向和来源行跟手落点。核心位于 `com.itos.coui.motion`，使用 AndroidX 返回事件，不接管宿主的返回栈、主题、保存策略或业务状态。适合目录、设置等单层或嵌套列表；最低 API 31。

```kotlin
var selected by rememberSaveable { mutableStateOf<String?>(null) }

RowZoomHost(
    activeKey = selected,
    onDismissRequest = { selected = null },
    home = {
        for ((index, item) in items.withIndex()) {
            val key = item.id
            Row(
                Modifier.fillMaxWidth().couiRowZoomSource(
                    key = key, first = index == 0, last = index == items.lastIndex,
                ).clickable { selected = key },
            ) { Text(item.title) }
        }
    },
) { key ->
    DetailPage(key, onBack = { selected = null })
}
```

- **身份与点击**：`activeKey` 是受控值，`onDismissRequest` 只请求宿主关闭。来源 `key` 在 Host 内唯一且稳定，不能使用可能重复的标题；首尾按筛选后当前可见顺序传入。`sourceKey` 仅在页面身份不能直接代表来源行时映射，不能用它绕过唯一性。不要把标记套在所有可点击行上，弹窗与业务动作继续普通点击。

  **反复出现的坑**：① `activeKey` 与来源 `key` 不一致却没有提供 `sourceKey`，Host 找不到来源时会突然全屏打开，没有从条目展开；必须把导航页面身份映射到实际注册的来源 key。② 关闭时若在 `activeKey = null` 的同一帧切换 `home` 分支、卸载来源行或释放其父卡片，退场 `GraphicsLayer` 会变成空壳，表现为白屏/白壳；`home` 和来源行必须保持组合到退场结束。③ 返回栈若已弹出目标页，`content` 仍必须在退场期间按 page key 渲染该详情；只从当前栈查找并在找不到时返回空内容会直接产生纯白窗口。④ 关闭动画中途再次点开同一页时，`closing` 会在详情子树重新进入组合之前变回 false；若绘制此时立即重新录制，会录到空内容，闪一帧只有底色的空白卡片（打断/重开）。重新录制前必须确认详情子树已回到组合，未就绪时继续画关闭前快照或旧图层。 ⑥ 关闭期不要保留详情子树组合、也不要给退场窗口挂 `pointerInput` 拦截，否则详情 clickable 或外层拦截都会吞掉来源行点击，退场动画无法打断；必须像 Demo 一样卸载详情子树、只 `drawLayer(frame)` 重放，退场窗口不设输入修饰符。不要把只包含文字/内容、缺少父卡片背景和圆角的子节点当作来源层。另外背景色要放在随目录缩放的图层内；留在外层根 Box 时，背景下沉会在顶部露出固定底色边条。目录里与 Host 背景不同色的顶栏/栏位（例如白色 surface 顶栏）在缩放时也会显出矩形边，建议 home 的顶栏底色与 `backgroundColor` 一致。
  **圆角收敛**：全屏时窗口圆角必须收敛到设备屏幕圆角（`WindowInsets.getRoundedCorner`），读不到时按 0 处理、页面保持直角，由系统窗口裁剪四角；不要回退成固定 dp，也不要把固定圆角轨迹（如 37dp）当终点，否则全屏后四角露出被压暗的底色。
- **来源与窗口**：`couiRowZoomSource` 放在行的底色、内容与按压绘制之前，才会录制完整来源画面；点击由宿主负责。来源行移动或滚动时退场跟随其布局；行移除后保留关闭瞬间落点。Host 必须常驻并占据稳定尺寸，避免来源或退场窗口被其他容器缩放。
- **页面与返回**：详情内容应把自身返回按钮接到同一个受控值；后台页面用 `LocalCouiRowZoomPageActive` 禁用自身系统返回处理。宿主 Tab 切换使退场落点失效时调用 `LocalCouiRowZoomDiscardExitedPages`。多级导航可在详情的 `RowZoomHost` 中嵌套下一层，每层持有自己的来源页；不共享全局返回栈。首次组合或无有效来源布局时直接全屏。
- **配置与性能**：`backdropBlurEnabled`、`thresholdHapticEnabled` 和 `CouiRowZoomTuning` 控制模糊、触觉与双轴弹簧；配置在开始打开时读取，退场保留原值，全部数值须为有限正数。来源 `GraphicsLayer` 只在对应页面活动中创建；退场页复用 Demo 的录制层重放。动画与视觉验收须在真实设备检查，纯几何/状态测试不能替代 GPU 绘制。
- **首点与命中**：来源行点击必须在同一事件内调用 `LocalCouiRowZoomHostState.open(activeKey, sourceKey)`，再同步切换 `activeKey`；否则页面要等下一轮 `SideEffect` 才创建，会出现「首次只亮按压阴影、再点一次才展开」。

此动效由 Kit Demo 的整行展开模式提取，窗口轨迹并非 COUI/Oplus 原厂默认行为。Demo 装配见 [DemoRowZoom.kt](../../demo/src/main/java/com/itos/coui/demo/DemoRowZoom.kt)，公开实现见 [RowZoomHost.kt](../../coui/src/main/java/com/itos/coui/motion/RowZoomHost.kt)。

## 公开入口

- **缩放显隐**：[CouiScaleVisibility.kt](../../coui/src/main/java/com/itos/coui/motion/CouiScaleVisibility.kt)及[底栏缩放示例](../../demo/src/main/java/com/itos/coui/demo/DemoChromeDetail.kt)
- **双主体跟随**：[CouiMetaballFollowing.kt](../../coui/src/main/java/com/itos/coui/motion/CouiMetaballFollowing.kt)、[CouiSwipeRevealDefaults.kt](../../coui/src/main/java/com/itos/coui/swipereveal/CouiSwipeRevealDefaults.kt)
- **触摸与按压输入**：[CouiTouchInput.kt](../../coui/src/main/java/com/itos/coui/motion/CouiTouchInput.kt)、[CouiTouchMotion.kt](../../coui/src/main/java/com/itos/coui/motion/CouiTouchMotion.kt)、[CouiPressMotion.kt](../../coui/src/main/java/com/itos/coui/motion/CouiPressMotion.kt)
- **侧滑跟随装配示例**：[DemoRecordSwipeRow.kt](../../demo/src/main/java/com/itos/coui/demo/DemoRecordSwipeRow.kt)
