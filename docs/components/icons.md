# 图标

核心模块 `coui` 的 `io.github.wfc35286.coui.icon.Icon` 在 Compose 中绘制矢量、`Painter` 或位图，支持 API 31+。需要预置的 ColorOS 图形时可添加 `coui-icons`。

## 基本显示

导入 `io.github.wfc35286.coui.icon.Icon`，按图形源使用具名参数 `imageVector`、`painter` 或 `bitmap` 传入宿主提供的 `ImageVector`、`Painter` 或 `ImageBitmap`。单色图标省略 `tint` 即可继承 `CouiTheme.contentColor`（读取 `LocalCouiContentColor`，外层未提供时回退 `CouiTheme.colorScheme.onSurface`）：

~~~kotlin
Icon(
    imageVector = iconVector,
    contentDescription = iconLabel,
)
~~~

- **尺寸**：有固有尺寸时按固有尺寸测量；绘制源缺少固有尺寸，或固有宽高同时为无限时，采用 `24.dp` 后备尺寸。父布局约束与调用方 `Modifier` 优先，图形在布局区域内居中并等比缩放（`ContentScale.Fit`）。
- **无障碍**：有独立含义的图标由调用方提供本地化的 `contentDescription`；仅作装饰或父节点已提供描述时传 `null`。
- **原色与互操作**：显式传 `tint = Color.Unspecified` 保留图形自身的颜色和透明度。同一文件混用 COUI 与 Material 3 的 `Icon` 时可用 `import io.github.wfc35286.coui.icon.Icon as CouiIcon`。启用 [Material 3 适配](../guide/appearance.md#内容插槽与最小交互尺寸)后，COUI 内容插槽中的 Material 3 `Icon` 也可继承插槽色；需要原色时同样显式传 `tint = Color.Unspecified`。

## 怎么选图标

由于 ColorOS 各应用的图标风格不完全一致，仅以下场景推荐使用 COUI 图标。

- **底栏导航**采用同名的 `Outlined` 和 `Filled` 图标，分别用于未选中和选中状态。装配方式见[底栏](navigation-bar.md)。
- **ColorOS 特有图形**可选用对应的 COUI 图标，例如设置选择行的上下双箭头 `Popup`。
- **组件操作图标**可选用 `CouiIcons.Filled.Add` 作为 FAB 的加号，`CouiIcons.Outlined.Search` 作为自定义搜索按钮的图标。`SearchBar` 和 `TopAppBarSearch` 已内置搜索图标。

**其他通用图标**建议优先考虑 [Lucide Icons](https://lucide.dev/icons/)。

## 接入 COUI 图标

`io.github.wfc35286.coui.icons.CouiIcons` 在 Composable 中提供 `ImageVector` 与位图 `Painter`，并根据当前 `CouiTheme` 自动加载日间或夜间资源。点击热区与交互状态由宿主或外层组件承担。

在调用模块添加与核心库同渠道、同版本的 `coui-icons`。下面使用 Maven Central 坐标，JitPack 用户请按[快速开始](../guide/getting-started.md#jitpack)添加依赖：

~~~kotlin
val couiVersion = "<version>"

dependencies {
    implementation("io.github.wfc35286:coui-icons:$couiVersion")
}
~~~

省略 `tint` 会按当前 `CouiTheme.contentColor` 单色着色（适合按钮、顶栏、单选行等统一前景的槽位）；要保留 `CouiIcons` 内置的日夜配色与透明度（包括蓝/绿/黄/橙/红功能色矢量、半透明中性图标、多色渐变矢量、`AppUpdate(color)` 以及位图），请显式传入 `tint = Color.Unspecified`：

~~~kotlin
Icon(
    imageVector = CouiIcons.Filled.Wifi,
    contentDescription = iconLabel,
    tint = Color.Unspecified,
)
~~~

| 变体与规则 | 说明 |
| --- | --- |
| `CouiIcons.Filled` / `CouiIcons.Outlined` | 矢量图标按实心与描边两套提供；部分单色图形（如 `Back`、`Next`、`Popup`、`Close`、`Add` 等）在两套样式中共用同一图形，另有仅提供单一风格的图标（如 `Search`、`Keyboard`、`Translate` 等仅提供 `Outlined`），完整清单见 [CouiIcons.kt](../../coui-icons/src/main/java/io/github/wfc35286/coui/icons/CouiIcons.kt)。 |
| 默认配色与 RTL 镜像 | 图标按原厂日夜配色提供中性黑白、半透明中性或功能色（蓝/绿/黄/橙/红）；仅 `Back` 与 `Next` 支持 RTL 自动镜像。 |
| `Search` / `Back` / `Next` 等单色图标边界 | `Search`、`Back`、`Next`、`Close`、`Add`、`DarkLight`、`CloudData`、`Album` 与 `WandSpark` 的可见图形均为不透明单色；底栏状态透明度由 `NavigationBar` 自动应用，独立 `Fab` 默认以不透明白色染色（可通过 `contentColor` 覆盖）。 |
| 传统 View 引用 | 矢量图形保存在 VectorDrawable 资源中（如 `@drawable/coui_wifi_filled`），传统 View 可直接引用并按 Android 日夜配置自动切换。 |

## 显示位图

`CouiIcons.Bitmap` 返回 `Painter`。传入 `painter`，用 `Modifier.size` 指定显示尺寸，并显式保留 PNG 的原色与透明度：

~~~kotlin
Icon(
    modifier = Modifier.size(24.dp),
    painter = CouiIcons.Bitmap.DevicePair,
    contentDescription = contentDescription,
    tint = Color.Unspecified,
)
~~~

- **日夜切换与插槽用法**：`DevicePair` 根据当前 `CouiTheme` 选择日间或夜间原图；放在 [Item](item.md) 的 `icon` 插槽内时可将 `contentDescription` 设为 `null`，由列表标签说明含义。
- **传统 View**：可直接引用 `@drawable/coui_device_pair`。

## 指定颜色与特殊图标

`CouiColor.Day` 和 `CouiColor.Night` 均提供常用色盘与 `GRAY`（`#474747`）、`DARK_GRAY`（`#191919`）预设：

- **单色图标指定 `tint`**：结合 `CouiTheme.isDark` 从 `CouiColor.Day` / `CouiColor.Night` 取色后传给 `Icon`：

  ~~~kotlin
  val iconTint = if (CouiTheme.isDark) CouiColor.Night.BLUE else CouiColor.Day.BLUE
  Icon(
      imageVector = CouiIcons.Filled.Album,
      contentDescription = contentDescription,
      tint = iconTint,
  )
  ~~~

- **多色图标**：`AI`、`Google`、`SettingDetail`、`Phone` 内置多色或渐变路径。使用 `Icon(..., tint = Color.Unspecified)` 保留原有配色。
- **菜单选择箭头（`Popup`）**：`CouiIcons.Outlined.Popup` 与 `CouiIcons.Filled.Popup` 共用同一份上下双箭头矢量。在弹出菜单的设置行尾部使用时按页面主题传入 `tint`，详见[菜单选择行的图标](menu.md#菜单选择行的图标)。
- **消息输入栏图标**：Demo 的[消息输入栏](message-input-bar.md)使用 `Outlined.Camera`、`Outlined.AddCircle` 和 `Filled.Send`。`Outlined.Send` 使用圆环和箭头，`Filled.AddCircle` 使用带镂空加号的实心圆。`Outlined.Keyboard` 用于 Demo 目录入口。这些图标使用约 90% 不透明度的日间黑色和夜间白色。使用 `Icon` 显示原色时传入 `tint = Color.Unspecified`。
- **应用更新图标（`AppUpdate`）**：自定义圆形背景色时调用 `CouiIcons.Filled.AppUpdate(color = ...)`，并在 `Icon` 中传 `tint = Color.Unspecified` 以保留白色前景：

  ~~~kotlin
  val badgeColor = if (CouiTheme.isDark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
  Icon(
      imageVector = CouiIcons.Filled.AppUpdate(color = badgeColor),
      contentDescription = contentDescription,
      tint = Color.Unspecified,
  )
  ~~~

## 约束与避坑

- **参数顺序与 Material 3 `Icon` 相反**：`io.github.wfc35286.coui.icon.Icon` 的三个重载均以 `modifier: Modifier = Modifier` 为首位参数，不可沿用 M3 `Icon(vector, desc)` 的位置参数写法，请始终使用具名参数（`imageVector = ...` / `painter = ...` / `bitmap = ...`）。
- **条件着色读取 `CouiTheme.contentColor`**：`tint = Color.Unspecified` 表示不染色以保留原色。需要动态切换原色与默认内容色时，应读取 `CouiTheme.contentColor`，勿将可能为 `Color.Unspecified` 的 `LocalCouiContentColor.current` 直接传给 `tint`。
- **位图尺寸与内置原色**：`ImageBitmap` 与 `CouiIcons.Bitmap.*` 均按位图原始像素固有尺寸测量（不会回退 `24.dp`），须配合 `Modifier.size(...)` 指定逻辑显示尺寸；显示彩色位图或保留 `CouiIcons` 内置功能色、半透明中性色与多色矢量时，须显式传 `tint = Color.Unspecified`。

## 源码与完整示例

- **公开入口与预设**：[Icon.kt](../../coui/src/main/java/io/github/wfc35286/coui/icon/Icon.kt)、[CouiIcons.kt](../../coui-icons/src/main/java/io/github/wfc35286/coui/icons/CouiIcons.kt)、[CouiColor.kt](../../coui/src/main/java/io/github/wfc35286/coui/theme/CouiColor.kt)
- **Demo 完整示例**：[DemoCatalog.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoCatalog.kt)、[DemoButton.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoButton.kt)
