<!-- Copyright © 2026 wfc35286-coui -->

# Agent Note: Gallery 图片编辑工具栏的单选语义与几何

Status: implemented

## Problem

ColorOS Gallery 的图片编辑底栏由互斥工具标签组成：选中项只改变图标和文字颜色，胶囊内没有单项选中底块。已存在的 `FloatingToolbar` 对照便签操作栏设计，按独立动作增删与溢出组织；将图片编辑标签直接装入该接口，会让单选状态和动作列表的生命周期混在一起。

## Decision

Gallery 17.10.4 的 `com.coloros.gallery3d` 竖屏编辑页将 `main_menu_container` 用作锚点，实际胶囊位于 `main_menu_pill_container`，布局资源为 `picture3d_editor_preview_toolbar`。项目用独立 `com.itos.coui.edittoolbar.EditToolbar` 表达受控单选：宿主提供非空、值唯一且标签非空白的项目列表及有效选中值，组件负责 Tab 语义、按压反馈、整栏显隐和超宽时的横向滚动。

原厂竖屏胶囊高 56dp、最大宽 460dp；项目宽 51dp、高 56dp、间距 8dp，图标 24dp，标签 49dp 宽、8sp、单行尾部省略。`picture3d_editor_preview_toolbar` 的 `res/qOp.xml` 将 `layout_marginHorizontal=16dp` 放在外层 RelativeLayout；内部 `PillClipEditorLinearListView` 是 wrap-content 并居中，没有 AXML padding。普通竖屏 LTR 的 `MenuSection.x0()` 也将左右 padding 设为 0；Compose 因而只在父级保留 16dp 外边距，横向滚动 viewport 铺满胶囊，不得再向内缩 16dp。Gallery 的 RTL/其他 `EditorUIConfig.g()` 分支另有 padding 或首末 item margin，当前 Compose 不宣称覆盖该配置分支。

`photo_editor_main_menu_pill_bg`（res/CCd.xml）使用 `photo_editor_main_menu_pill_corner_radius=28dp`、填色 `#232323`；XML stroke 宽引用的是 `base_editor_menu_item_stroke_width=0.6700001dp` 与 `#0DFFFFFF`。资源表另有 `photo_editor_main_menu_pill_stroke_width=0.5dp`，但这不是该 XML 字段引用值，不能混用。`MainMenuPillContainerLayout$a.getOutline` 与 `PillClipEditorLinearListView$a.getOutline` 均 setRoundRect 28dp；`MenuSection.i` 覆盖安装的 `p1r.getOutline` 也读取同一 `photo_editor_main_menu_pill_corner_radius` 并 setRoundRect，因此最终 provider 改变但几何未变。

`MenuSection.i` 按 `feature_is_gradient_stroke_supported && COUIMaterialEffect.isMaterialVersion()` 选择分支。false 分支清除材料 foreground 前景，并装一个 transparent `GradientDrawable`，使用 base 0.6700001dp foreground stroke；true 分支清除 foreground，由列表后方 AXML sibling `main_menu_pill_stroke_layer` 绘制材料 stroke。`MenuSection.C()` 将 `TYPE_FRAMEWORK_CAPSULE_3` 参数放入 `r1q`，起点为 `TYPE_NO_EFFECT_BASE_1`，在 200ms 内调用 `OplusMaterialUtil` stroke effect 扩展；暗色参数为 edgeAlpha 0.8、edgeWidthDp 2.5、angle 0、shadowFadeIn 0.03、fadeOut 0、fadeScale 1，浅色为 0.25、2.5、0、0.1、0、1。参数没有颜色字段，绘制落到 APK 外的 Oplus Material extension，本库不能复用私有 ABI 或声称逐像素等价；`CouiEditToolbar` 以同一参数语义装配已有公开浮动材质 shader，作为跨平台适配，不另造 shader。

原厂 `MainMenuPillContainerLayout.dispatchDraw` 在 `super.dispatchDraw` 后，仅当 Material feature 与 `isSpotLightEffectEnable` 都为 true 时绘制独立 `COUISpotLightEffectDrawable(TYPE_CAPSULE_1)`。此 Spotlight 与 r1q 描边层分离；截图在没有 feature/material/spotlight 运行值时不能唯一映射到某个层。默认 COUI 关闭外部 shadow/caustic，并对整个 floating-surface effect 加外层 28dp RoundRect clip，避免 post-draw 矩形 material patch 越过圆端。自定义 shadow 外溢会一起被 clip。

原厂 `MainMenuPillContainerLayout` 构造的 `COUIViewTouchAnimator` 启用 deformation、rubber 与 pressScale，并在 `dispatchTouchEvent` 调用 `handleTouchEvent` 后返回 `super.dispatchTouchEvent`，不消费事件；`COUIDeformAnimatorUnit` / `COUIRubberAnimatorUnit` / `COUIPressAnimatorUnit` 分别贡献形变 scale、位移 translation 和按压缩放，原厂通过变换 View 属性作用于整个胶囊。COUI 的 `CouiTouchMotion` / `CouiPressMotion` 已承载同源计算；组件按 `NavigationBar` 的 `graphicsLayer` + `CouiFloatingSurface` 同值缩放/位移方式装配，而不是另造算法。与 `NavigationBar` 用 `consumeDrag=true` 的独立浮动控件不同，Gallery 的横向列表滚动与果冻反馈并行，所以 `EditToolbar` 的 `couiTouchMotion(..., cancelOnConsumedMove=false, consumeDrag=false)` 和 `couiPressMotion(..., cancelOnConsumedMove=false)` 均只观察触摸；否则会抢走滚动或在 consumed move 时杀掉果冻。

Gallery 横向滚动由 `PillClipEditorLinearListView` / `EditorLinearListView` 的 `COUIRecyclerView` 提供：越界拖动经 `COUIPhysicalAnimationUtil.calcRealOverScrollDist` 逐帧整数阻尼，越界松手走 `SpringOverScroller` 的 RK4 弹簧，横向张力倍率 3.2；`onOverScrolled` 的 fling 越界映射用视口宽 ×0.3731。`CouiOverscrollEffect` 已把原先纵向的边界运动扩展为 `CouiOverscrollAxis` 双轴，共享 `CouiScrollPhysics` 与 `CouiScrollFlingBehavior`，未新写物理算法；新增 `couiHorizontalScroll` / `CouiScrollAxis.Horizontal`，`EditToolbar` 的列表由 `horizontalScroll` 改接该入口。`MenuSection.A0` 在 `items.size > 4` 时开启原厂越界；COUI 入口保留调用方可传 `overscrollEffect=null` 的关闭能力，默认对滚动列表开放。越界位移在 `ScrollState` 之外，程序化选中滚入与实际边界行为一致仍待设备验证。

上拖时原外层 `.clip(28dp RoundRect)` 以未变换的父矩形裁静态布局，曾可能在 `graphicsLayer` 已位移/放大后把材质和前景在位移边界处遮住并留下矩形缺口。现移除该静态裁剪，把 `shape` 与 `clip = true` 写入同一 `graphicsLayer`，与 translation/scale 同帧输出；floating material 的 shader SDF 仍保持 28dp 圆角。Demo 预览槽高度从 136dp 扩到 208dp，并把胶囊居中摆放，给上移和果冻缩放留出余量；宿主预览区域也需留白，不应由紧贴底缘的小卡片截断拖动内容。

默认项目身份使用 `value`，选中状态由宿主控制。选择变化时把项目滚入可见范围；标签采用原厂的单行尾部省略规则。Gallery 工具图标资源不进入库，消费者通过 `ImageVector` 提供图标与本地化标签。

## Alternatives considered

- 扩展 `FloatingToolbar` 的优势是复用胶囊布局和表面装配；该接口的动作项围绕动态增删、独立点击和宽度溢出组织，加入持久选中值会把两种状态生命周期耦合。
- 使用 `ChipTabRow` 可直接取得横向单选和选中滚动；它的独立分类胶囊、边缘渐隐和宽度规则会改变 Gallery 单一固定胶囊的外观。

## Consequences

宿主须保证 `items` 非空且当前选中值仍在列表内；更新列表并移除当前值时，应在同次状态更新中指定新的有效选中值。默认视觉针对深色图片编辑画布，宿主可通过 `CouiEditToolbarColors` 和 `CouiEditToolbarStyle` 覆盖外观。第三方容器提供排除工具栏自身的不透明 SDR 正文源；每个节点持有独立 `CouiFloatingRenderer.standalone()`。组件不处理 IME 避让。

## Verification

Gallery 17.10.4 的原厂链还确认 `COUIViewTouchAnimator` / `COUIViewTouchAnimator` 与 `NavigationBar` 同源：触摸形变、位移和按压由 View 属性驱动，不消费横向滚动。COUI 已复用 `rememberCouiTouchMotion`、`rememberCouiPressMotion`、`couiTouchMotion`（`cancelOnConsumedMove=false, consumeDrag=false`）及 `couiPressMotion`（`cancelOnConsumedMove=false`），并把 `motion.translationX/Y`、`motion.scaleX/Y + press.scale - 1f` 同时传给浮动材质 surface 与前景 `graphicsLayer`。这与导航栏算法共用；导航栏独立拖拽的 `consumeDrag=true` 不应移植到 Gallery 横向列表，否则会抢走列表滚动。

原厂静止边缘灰影来自 `main_menu_pill_stroke_layer` 的常驻 `OplusMaterialShadowParams` inner shadow（`0.03` / `0.1`）；`COUISpotLightEffectDrawable(TYPE_CAPSULE_1)` 只在 `progress>0` 时绘制。更关键的是原厂 `EditorLinearListView` 的 `noPaddingFadingEdge` 使用 `base_editor_fading_edge_width=50dp` 的 DST_IN 遮罩，只作用于滚动内容；列表左/右 `FadingEdgeStrength` 大于 0 才在对应端绘制，不强占胶囊材质或边缘光。COUI 已移除错误尝试的 `CouiDrawableContour(CouiContourStyle.Button)`：一次落在独立前景 Box，会扫出上下直亮线且与 contentLayer 轨道脱节；一次放在未施加 motion 的 surface beforeContent 也会出现不跟随和上边发亮。当前两端效果由可滚动内容 Box 的独立 Offscreen 图形层以 50dp 水平渐变 DstIn 实现，仅在 `scrollState.value > 0`（左端有被裁内容）/`< maxValue`（右端有被裁内容）时渐隐两端图标文字，不修改材质或边缘光。共享内晕 alpha 不再乘以 0.5 的修正保留，材质本身仍可能与 Gallery private 输出不完全一致。

`./gradlew assembleRelease --console=plain` 在本轮移除错误的按钮 contour 路径并改为内容层 DST_IN 两端渐隐后成功，`git diff --check` 通过。没有安装新 APK 或做设备像素/手感对照；因此可确认代码/构建已移除上下扫描亮边，并使用原厂 50dp 内容边缘渐隐，但不能断言设备上的最终灰雾强度或触摸观感已验收。

## Existing-note audit

[悬浮操作栏记录](2026-11-12-coui-floating-toolbar.md)部分重叠，继续持有便签操作项的动态增删、溢出和动画决定；本篇记录 Gallery 图片编辑栏的单选语义与固定几何。[ChipTab 记录](2026-10-24-chip-tab.md)继续持有分类标签的材质与滚动决定，本组件只共享浮动表面后端。当前 Note 树没有 `proposed` 或 `rejected` 条目与本决定重叠。
