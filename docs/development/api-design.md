# 公开 API 设计

## 可见性与命名

- 默认用 `internal` 或 `private`，只为实际外部需求公开接口。测试和 Demo 不需要访问内部定位、动画帧或控制器
- 公开 UI 组件不加 `Coui` 前缀，同名时用 `import as`。配置、Defaults、Style、状态、`CouiTheme`、`rememberCoui…` 工厂与 `coui…` 效果保留前缀
- 修改公开声明前，核对库内、Demo 和已知宿主的调用。保留既有参数顺序，破坏性变更按[文档维护规范](documentation.md)提供迁移方式

## 默认外观

省略外观参数时，直接使用当前原生或 Material 3 主题的推荐外观。主操作等角色默认取主题色，显式覆盖优先。固定预设归组件族 Defaults，调用方无需自行判断系统版本、查找窗口源或拼装预设

`Dialog` 系列的 `material` 默认为 `null`，启用材质需要显式传入。新浮层不要沿用这个特例，应默认解析可用窗口源与平台能力

## 状态与交互

- 业务状态用只读值加回调，或显式受控状态对象。不要仿照 `BottomSheet` 新增由组件直接改写的 `MutableState<T>` 参数
- 需要退场动画或同步采样时，组件常驻组合，通过 `visible` 或 `expanded` 配合 `onDismissRequest` 控制。避免用 `null` 隐式切换窗口动画
- 组件内部处理禁用和加载期间的输入。明确整行与子控件谁提交事件，避免要求宿主重复实现点击拦截

## 参数顺序与归属

新增公开 Composable 按以下顺序声明参数

1. `modifier: Modifier = Modifier`
2. 必填状态或数据
3. 必填事件回调
4. 行为开关
5. 环境依赖
6. 外观覆盖，同类参数超过三个时归入 `CouiXxxColors` 或 `CouiXxxStyle`
7. 尾随内容槽位

仅在默认值依赖后置参数时对相关配置使用 `Unspecified` 或可空默认值

- 外部布局和独立装饰使用 [Modifier](https://developer.android.com/develop/ui/compose/modifiers)，在根布局应用一次，内部默认尺寸随后追加并服从父级约束
- `enabled`、`onClick` 和影响内部测量或运动的配置保留为组件参数。多个子节点的排列与联动使用组合或内容槽，不包装标准 Modifier 或增加纯转发组件
- 裁剪与效果共享几何依据。`CouiShape` 可提供圆角半径与权重，任意 Shape 无法反推时保留显式配置

## 平台与失败行为

在 KDoc 中说明输入限制、平台门槛、资源生命周期和失败行为

- 调用方违反契约时，在入口用 `require` 或 `check` 立即失败并附简体中文上下文
- 高版本入口标注 `@RequiresApi`。同族组件统一缺少采样源时的行为，明确允许纯色回退还是必须提供源。GPU、Shader 或 renderer 创建失败须让宿主感知，不静默替换算法
- 便捷入口与底层接口共用同一后端，例如阴影的 Modifier 和 Canvas 入口。不得通过复制 Modifier 在节点间共享可变资源，见[状态与资源](architecture.md#状态与资源)
