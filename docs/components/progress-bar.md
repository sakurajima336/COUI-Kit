# ProgressBar 进度条

播放器可用 `io.github.wfc35286.coui.progressbar.ProgressBar` 显示已播和缓冲位置。宿主持有播放位置、缓冲位置与播放状态，传入 `onSeek` 即可让用户点击或拖动跳转。

- **系统版本要求**：要求 Android 13（**API 33+**），组件与绘制器均标注 `@RequiresApi(Build.VERSION_CODES.TIRAMISU)`。
- 默认显示跟随主题的 4 dp 细轨，按压时背景尺寸保持不变。背景展开和播放锥光均可单独开启，无需 `CouiBackdrop` 背景采样源。

## 最小可用用法

宿主传入归一化位置 `progress`（0 至 1）与播放状态 `playing`，并在 `onSeek` 中更新播放器位置：

~~~kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ProgressBar(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics { contentDescription = playbackLabel },
        progress = playbackFraction,
        playing = isPlaying,
        onSeek = { fraction -> seekTo(fraction) },
    )
}
~~~

默认填充和锥光使用当前主题的 `controlAccent`。底轨和时间文字在浅色表面使用半透明黑，在深色表面使用半透明白。

- **只读展示（`onSeek = null`）** 不响应触摸、键盘与无障碍调节，也不向无障碍服务报告禁用状态。
- **暂时禁用（`onSeek != null` 且 `enabled = false`）** 向无障碍服务报告禁用状态，同时屏蔽触摸与键盘输入。

### 交互与提交时机

`onSeek` 在一次跳转结束时提交目标位置。宿主应在回调中更新传给 `progress` 的显示值。如果播放器异步确认跳转，宿主负责处理回执与播放时钟的先后顺序。

| 用户操作 | 过程行为 | `onSeek` 提交时机 |
| --- | --- | --- |
| 点击轨道 | 进度头按 0.3 秒弹簧滑向触点（关闭系统动画时直接到达） | 动画到达目标后触发一次；途中再次点击会改向新目标 |
| 慢速拖动 | 轨道随手指产生横向弹性位移，进度头与 `elapsedText` 实时预览 | 松手时触发一次 |
| 快速甩动 | 松手后继续按阻尼积分惯性滑行，持续预览进度与 `elapsedText` | 惯性完全停止时触发一次 |
| 键盘与 TalkBack | 方向键、`Home`/`End` 或无障碍 `setProgress` 调节 | 立即触发一次 |
| 手势取消 / 竖滑接管 | 竖向滚动交还外层滚动容器，终止本次手势 | 不触发提交，进度与文案恢复宿主 `progress` |

## 高频场景

### 流体云媒体卡片与两侧时间

根据进度条所在卡片的实际底色选择光效。**浅色背景下不推荐开启追光（锥光）**，光翼对比度低，建议保留默认值 `showConicLight = false`。即使应用使用浅色主题，固定深色卡片也可以设置 `dark = true` 和 `showConicLight = true`。

`dark` 控制配色，`showConicLight` 单独控制播放锥光。开启后，光翼在播放时向已播方向展开。按下轨道或关闭锥光时，光翼沿用暂停动画收起。松手后若仍在播放且锥光已开启，光翼会重新展开。

下例显式传入 `color`，让固定深色卡片沿用宿主主题的强调色。

~~~kotlin
val durationText = remember(durationSeconds) { DateUtils.formatElapsedTime(durationSeconds) }
Box(
    Modifier
        .clip(RoundedCornerShape(20.dp))
        .background(Color(0xFF202343))
        .padding(horizontal = 20.dp, vertical = 7.dp),
) {
    ProgressBar(
        modifier = Modifier.fillMaxWidth().height(48.dp)
            .semantics { contentDescription = playbackLabel },
        progress = playbackFraction,
        playing = isPlaying,
        onSeek = { fraction -> seekTo(fraction) },
        showConicLight = true,
        dark = true,
        color = CouiTheme.colorScheme.controlAccent,
        elapsedText = { fraction ->
            DateUtils.formatElapsedTime((fraction * durationSeconds).toLong())
        },
        durationText = durationText,
    )
}
~~~

- **必须读取回调入参 `fraction`**：`elapsedText` 在横拖与惯性期间接收组件内部的实时预览进度，点击跳转动画在到达目标后才更新该值；直接读取外部 `progress` 会导致拖动时左侧时间静止。
- **默认排版防抖动**：`textStyle` 默认使用 `CouiProgressBarDefaults.textStyle()`（`10.dp` 固定字号并开启等宽数字 `tnum`），可避免秒数跳变引起轨道宽度抖动。

### 轨道粗细、按压背景与缓冲段

用 `thickness` 设置可见轨道的粗细，用 `Modifier.height` 设置控件高度。下例开启背景展开，轨道与 [Slider](slider.md) 同样粗。按住时背景扩到 28 dp，已播段、缓冲段和白色亮边保持 20 dp。

~~~kotlin
ProgressBar(
    modifier = Modifier.fillMaxWidth().height(48.dp),
    progress = playbackFraction,
    playing = isPlaying,
    bufferedProgress = bufferedFraction,
    onSeek = { fraction -> seekTo(fraction) },
    expandBackgroundOnPress = true,
    thickness = 20.dp,
)
~~~

`expandBackgroundOnPress` 默认为 `false`，轨道两端不预留展开空间，跟手光、锥光和跳转手势仍可使用。

开启后，轨道两端会预留展开空间，按压过程中进度坐标保持不变。空间充足时，背景向四周各展开轨道厚度的 20%，每侧至少 2 dp。例如，4 dp 轨道按住后背景为 8 dp，松手后回落。

轨道厚度超过 4 dp 时，光芯随前景加粗，播放时上下光翼沿轨道边缘展开，保持 4 dp 时的亮度和张角。

和 [Slider](slider.md) 一样，按下时[跟手光](../effects/lighting.md)在背景内渐入，随触点移动，松手后淡出。横拖时进度头保持高亮。暂停播放或关闭 `showConicLight` 时仍有跟手光。

把播放器的缓冲比例传给 `bufferedProgress`，省略或传 `null` 可隐藏缓冲段。缓冲段画在底轨与已播填充之间，拖动预览不会改变它的位置。默认缓冲色提高底轨色的不透明度。使用不透明底轨时，传入不同的 `bufferedColor` 以区分两段。

### 版本门控与 Shader 失败降级

省略 `renderer` 时，组件首次开启锥光才编译锥光着色器。宿主需要处理锥光编译失败时，可在 `remember` 中自行构造 `CouiConicProgressRenderer()`。公开构造函数会立即编译，失败时由宿主选择替代界面。跟手光使用独立的着色器，首次绘制时创建。

下面的示例用于固定深色卡片，`fallbackProgressBar()` 由宿主提供。

~~~kotlin
if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
    fallbackProgressBar()
    return
}
val rendering = remember { runCatching { CouiConicProgressRenderer() } }
val renderer = rendering.getOrNull()
if (renderer == null) {
    fallbackProgressBar()
    return
}
ProgressBar(
    modifier = Modifier.fillMaxWidth().height(48.dp),
    progress = playbackFraction,
    playing = isPlaying,
    onSeek = { fraction -> seekTo(fraction) },
    showConicLight = true,
    renderer = renderer,
    dark = true,
)
~~~

### 自定义外观

- **封面取色**：按媒体卡片主色覆写 `color`（同时影响已播填充与锥光光尾色，两者不单独拆分）。
- **局部文本样式** 自定义 `textStyle` 未指定颜色时，时间文字使用 `CouiProgressBarDefaults.textColor(dark)`。

## 约束与避坑

- **数值范围** `progress` 与非空的 `bufferedProgress` 须为有限值，越界时钳制到 `0f..1f`。`thickness` 须为有限正值。非法输入抛出 `IllegalArgumentException`。
- **尺寸与触摸热区** 默认最小尺寸为 `144.dp × 24.dp`，开启背景展开后会预留所需高度。父级限制高度时优先保留前景，空间不足时缩小背景的展开幅度。交互场景可使用 `Modifier.fillMaxWidth().height(48.dp)` 扩大命中区。
- **卡片裁剪与光尾空间**：锥光会向轨道外侧扩散，裁剪应施加在带有足够内边距的外层媒体卡片上；紧贴轨道裁剪会截断锥光光尾。关闭锥光（`showConicLight = false`，新组件默认）时仍保留播放/拖动时的头部亮边渐变。
- **节点独立 `renderer`**：每个 `ProgressBar` 必须持有独立的 `CouiConicProgressRenderer`，禁止跨组件共享。
- **方向** RTL 下自动镜像进度方向、缓冲段与光尾朝向。

## 源码与完整示例

- [ProgressBar.kt](../../coui/src/main/java/io/github/wfc35286/coui/progressbar/ProgressBar.kt)、[CouiProgressBarDefaults.kt](../../coui/src/main/java/io/github/wfc35286/coui/progressbar/CouiProgressBarDefaults.kt)、[CouiConicProgressRenderer.kt](../../coui/src/main/java/io/github/wfc35286/coui/progressbar/CouiConicProgressRenderer.kt)
- 兼容入口 [ConicGlowProgressBar.kt](../../coui/src/main/java/io/github/wfc35286/coui/progressbar/ConicGlowProgressBar.kt) 保留 4 dp 到 6 dp 的整条增高和原有的拖动锥光。
- **Demo 完整示例**：[DemoProgressBar.kt](../../demo/src/main/java/io/github/wfc35286/coui/demo/DemoProgressBar.kt)
