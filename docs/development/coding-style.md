# 代码规范

## Kotlin 与 Compose

- 文件用 UTF-8 无 BOM，语言遵循[贡献指南](../../CONTRIBUTING.md#交流语言--language)。命名和声明顺序参照同族组件，公开接口见 [API 设计](api-design.md)
- 无状态预设用 `object`。列表使用稳定且唯一的 `key`。注释解释依据、约束和非直观意图，区分原厂行为与当前适配
- 不新增 `!!`，不吞错或模拟成功。协程捕获 `CancellationException` 后重抛
- 用户文案放在所属模块的字符串资源，默认英文，同步已有语言，Demo 维护简体中文。不为单个组件升级无关依赖或引入另一套样式框架

## 输入与滚动

- 点击只由一处提交。整行交互时子控件不再绑定点击，保留禁用、键盘、焦点、TalkBack 与语义。观察输入不抢占点击或滚动，`CANCEL` 不提交
- 绘制裁剪或渐隐不改变命中范围。动画停止、父容器接管和节点移除时，分别结束受影响的手势、按压与光效
- 放在可滚动页面中的独立可拖拽按钮和浮动控件，由组件内部的 [couiTouchMotion](../../coui/src/main/java/io/github/wfc35286/coui/motion/CouiTouchInput.kt) 在越过触摸阈值后于 `Initial` 阶段接管移动，设置 `consumeDrag = true`，触摸、按压及跟手光使用 `cancelOnConsumedMove = false`
- 可滚动弹窗按钮栏等需要自身滚动的密集操作区例外，向父级让出拖动并使用 `cancelOnConsumedMove = true`。不要在宿主禁用整页滚动或拦截空白区域

## 绘制与诊断

遵循[资源归属](architecture.md#状态与资源)和[失败约定](api-design.md#平台与失败行为)。诊断按需启用，使用回调，不引入宿主日志依赖或逐帧日志
