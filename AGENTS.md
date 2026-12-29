# COUI-Kit 协作指南

先读任务涉及的源码、资源和构建配置，核对实际调用方与生效条件。按任务查阅[开发文档](docs/development/README.md)，贡献规则与 AI 模型要求见[贡献指南](CONTRIBUTING.md)

## 从哪里开始

- 组件与效果从 [coui](coui/src/main/java/io/github/wfc35286/coui/) 的同类实现和 [Demo](demo/src/main/java/io/github/wfc35286/coui/demo/) 的实际调用查起。新增能力先核对[基础效果复用](docs/development/workflow.md#基础效果复用)
- 改视觉、动画或输入时，按[复刻指南](docs/development/replication-guide.md)追到实际消费者，查相关 Note。主实现者亲自复核原厂关键入口和当前实现，按[开发流程](docs/development/workflow.md)做双向对照
- 改模块或公开接口时核对[架构](docs/development/architecture.md)、[API 设计](docs/development/api-design.md)和受影响的调用方。实现习惯看[代码规范](docs/development/coding-style.md)，改 Demo 时看 [Demo 契约](docs/development/architecture.md#demo-契约)
- 改打包、签名或检查时，对照实际工作流和构建脚本，按需查 [CI](docs/development/ci.md) 与[发布指南](docs/development/publishing.md)

## 易错边界

- 同名类、setter、默认资源或截图都不能证明页面走了哪个分支。涉及 JNI 或系统扩展时继续追到 native 消费者。参数一致、动画终点相同或编译通过均不能证明 1:1
- 保留已认可的[项目特化](docs/guide/customizations.md)。公开 API 无法表达原厂路径时说明缺口和影响，不擅自替换算法、削减交互或引入厂商私有依赖
- 复用绘制算法时，每个节点仍须独立持有可变 renderer。检查背景源所在窗口、采样坐标、合成顺序与资源释放
- 输入问题要查父容器接管和未达阈值就抬手的路径。绘制裁剪不限制命中，不能靠禁用 Demo 整页滚动掩盖组件冲突
- 核心不读取宿主偏好或 MaterialTheme。Demo 只使用公开 API，不为示例暴露内部状态或将宿主业务搬进库

## 文档维护

- 按[文档维护规范](docs/development/documentation.md)同步公开契约。长期规则在所属文档原地修订，本文件仅记录代理操作限制、源码入口和易错边界
- 是否写 Note 以[决定记录](docs/development/workflow.md#决定记录)为准。需要时使用仓库内的 [write-notes-like-deepseek](.agents/skills/write-notes-like-deepseek/SKILL.md) 维护格式与生命周期，Skill 不额外触发记录或重复审批
- 文档与实现不符时核实设计意图，不凭历史笔记回退代码，也不把当前行为直接认定为规范

## 代理执行权限

- 输出、文档和提交说明用简体中文，UTF-8 无 BOM。修改前重读有变化的文件，保留已有修改
- 未经用户明确授权，不执行 Git 初始化、创建分支、commit、push、rebase、reset 或 merge。获准创建分支时默认用 `codex/` 前缀，贡献流程不授予 Git 操作权限
- 默认不新增测试，按风险执行[静态检查](docs/development/validation.md)。未经明确授权，不在本地运行 Android 构建、Gradle Sync、Preview、安装、签名或设备操作，不切换外部宿主依赖
- 已配置的 CI 可按既有触发条件运行。未经明确授权，不创建或推送发行 Tag，不新增远端上传任务或执行发布。凭据仅传给必要步骤，不写入仓库、日志或附件
