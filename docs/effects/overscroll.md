<!-- Copyright © 2026 wfc35286-coui -->

# 边界回弹

`Modifier.couiVerticalScroll` 提供 COUI 纵向惯性滚动、到达边界后的阻尼拉动与松手回弹，`Modifier.couiHorizontalScroll` 为横向滚动容器提供相同边界机制。两者都不绘制平台 glow 或 Compose stretch；即使在短内容或空内容的留白区域，也能接收拖动并回弹。

- **平台门槛**：支持库最低系统版本（**API 31+**）。
- **公开入口**：
  - **便捷滚动入口**：`Modifier.couiVerticalScroll(state, enabled, overscrollEffect, interactionSource)`；`Modifier.couiHorizontalScroll(...)` 的常规滚动方向为水平。
  - **边界效果工厂**：`rememberCouiOverscrollEffect(hapticFeedbackEnabled, axis = CouiScrollAxis.Vertical)`（返回实现 `OverscrollEffect` 的 `CouiOverscrollEffect`）；横向传入 `CouiScrollAxis.Horizontal`。

## 基本用法

下面示例在宿主 Composable 中为一个纵向容器装配 COUI 惯性与边界回弹；容器占满交互视口，使短内容与空内容的留白区域也能响应拖动：

~~~kotlin
@Composable
fun OverscrollPage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        modifier
            .fillMaxSize()
            .couiVerticalScroll(scroll),
        content = content,
    )
}
~~~

横向滚动容器使用相同 `ScrollState` 约定：

~~~kotlin
@Composable
fun HorizontalOverscrollRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val scroll = rememberScrollState()
    Row(modifier.couiHorizontalScroll(scroll), content = content)
}
~~~

接入时注意以下三点：

1. **单容器独立实例**：默认参数会为当前容器创建并记住一个独立的 `CouiOverscrollEffect`，不可多个节点共用同一个实例。
2. **禁止叠加其他滚动**：不要在同一容器上同时叠加 Compose 原生 `verticalScroll` / `horizontalScroll` 或另一套 `overscroll`。
3. **关闭边界效果**：需要关闭越界回弹时传入 `overscrollEffect = null`，正常滚动仍保留 COUI 惯性。横向列表的原厂 `MenuSection.A0` 仅对超过 4 项开启边界回弹；不需要时可传 `null`。

## 状态与拖动观察

- **真实滚动状态归属**：宿主的 `ScrollState` 持有真实滚动位置、范围和滚动互斥；`value`、`maxValue`、`isScrollInProgress`、`scrollTo`、`animateScrollTo` 与 `stopScroll` 均操作同一个 `ScrollState`。边界越界位移在 `ScrollState` 之外，松手后由弹簧回 0。
- **边界物理与方向**：`CouiScrollPhysics` 的 RK4 弹簧与惯性预测由两轴共享。横向回弹使用 Gallery `COUIRecyclerView` 的 `HORIZONTAL_SPRING_BACK_TENSION_MULTIPLE=3.2f`；纵向默认 `2.15f` 保持不变。拖动阻尼与 fling 映射使用同一显示器维度和 `.3731f` 上限公式，横向惯性映射用宽度，纵向用高度。Compose 横向 `scrollable` 使用 `reverseDirection = true`，与手指左滑为正 delta 的约定一致，防止滑动跟随反向。
- **临时暂停滚动（`enabled = false`）**：底层的回弹节点保持挂载，**不会打断内容的当前手势**，禁用时新触摸不进入滚动。
- **观察手指拖动（`interactionSource`）**：`couiVerticalScroll` / `couiHorizontalScroll` 的手指拖动事件通过可选参数 `interactionSource` 发出，**不会发送到只读的 `ScrollState.interactionSource`**：

~~~kotlin
@Composable
fun ObservedOverscrollColumn(
    modifier: Modifier = Modifier,
    onDraggedChange: (Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val interactions = remember { MutableInteractionSource() }
    val dragged by interactions.collectIsDraggedAsState()
    LaunchedEffect(dragged) { onDraggedChange(dragged) }
    Column(
        modifier
            .fillMaxSize()
            .couiVerticalScroll(scroll, interactionSource = interactions),
        content = content,
    )
}
~~~

## 生命周期与触觉

- **节点独占与位移清理**：一个 `CouiOverscrollEffect` 实例只能挂到一个布局节点。越界位移归该实例持有，不写入业务 `ScrollState.value`，也不持久化为页面状态。再次按下会停止旧回弹运动，松手与取消按各自路径恢复边界；移除效果节点时停止协程任务并清理位移。
- **边缘触觉开关**：触边与越界释放（排除短点按）使用当前 `View` 的 COUI 边缘反馈码，并遵守系统触觉设置；不支持该反馈码的 ROM 不会替换为其他波形。关闭边缘触觉的方式如下（在 Composable 内使用）：

~~~kotlin
val edge = rememberCouiOverscrollEffect(hapticFeedbackEnabled = false, axis = CouiScrollAxis.Horizontal)
val scrolling = Modifier.couiHorizontalScroll(scroll, overscrollEffect = edge)
~~~

## 接入其他滚动容器

| 接入方式 | 正常惯性与触边交接行为 | 适用场景 |
| --- | --- | --- |
| `Modifier.couiVerticalScroll(...)` / `Modifier.couiHorizontalScroll(...)` | 使用 COUI 方向惯性，并在**触边同一帧**把剩余位移与速度交给边界物理轴；已吸收的轴向速度返回 `0f`，不会再次交给父级重复消费 | 普通纵向页面、短内容与空内容页；图片编辑横向工具栏 |
| 将 `CouiOverscrollEffect` 传给其他容器（如 `LazyColumn`） | 正常惯性仍由宿主容器的 `FlingBehavior` 负责；由于标准 `OverscrollEffect` 接口不提供每帧速度，effect 只能在宿主 `performFling` 返回后接收剩余速度，**触边时序与 `couiVerticalScroll` / `couiHorizontalScroll` 不同** | 需要沿用外部列表容器自身的 `FlingBehavior` 时 |

与折叠顶栏、系统栏 `Insets` 和 `IME` 的页面级组合方式见[宿主页面接入](../guide/secondary-pages.md)。横向入口用于列表边界运动，不用于横向分页或侧滑删除；这些手势需要业务确认。

## 公开入口

- **边界效果与滚动入口**：[CouiOverscrollEffect.kt](../../coui/src/main/java/io/github/wfc35286/coui/scroll/CouiOverscrollEffect.kt)
- **两轴惯性与回弹实现**：[CouiScrollPhysics.kt](../../coui/src/main/java/io/github/wfc35286/coui/scroll/CouiScrollPhysics.kt)、[CouiScrollFlingBehavior.kt](../../coui/src/main/java/io/github/wfc35286/coui/scroll/CouiScrollFlingBehavior.kt)
