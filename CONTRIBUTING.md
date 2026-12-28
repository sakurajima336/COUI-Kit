# 参与 COUI-Kit 开发

## 交流语言 / Language

- Issue 的标题、正文和评论，以及 PR 的评审和回复，可使用中文或英文
- PR 标题和正文必须使用简体中文。提交信息、代码注释、KDoc 和开发文档也使用简体中文

Issues, comments, and PR reviews are welcome in Chinese or English. PR titles and descriptions, commit messages, code comments, KDoc, and development documentation must be in Simplified Chinese.

## 提交 Issue

反馈问题请提供库版本、设备与系统版本、复现步骤、预期和实际结果。视觉或交互问题请附截图或录屏，必要时提供最小调用示例

建议在实现新组件前先开 Issue 讨论目标场景和已有组件的差距。若计划主动改变原厂外观或交互，须先获得维护者认可

## 提交 PR

使用功能分支向 `main` 提交 PR，按 [PR 模板](.github/pull_request_template.md)说明改动和实际验证结果。简单改动可删去不适用的栏目

- 涉及原厂行为时，必须提供原厂依据、实际生效分支、原厂与移植入口的路径对照及已知差异，具体见[开发与评审流程](docs/development/workflow.md)
- 公开契约变化时，在同一 PR 更新受影响的使用文档和示例。按需要调整 Demo，仅当对外 Skill 的指引受影响时同步修改，详见[文档维护](docs/development/documentation.md)
- 可自行在本地构建和验证，无需维护者签名密钥。提交前说明[检查结果](docs/development/validation.md)及待验收项，[自动检查](docs/development/ci.md)通过后仍需维护者评审

按任务查阅[开发文档](docs/development/README.md)。固定签名打包和发布由维护者负责

## 使用 AI 辅助开发

本项目要求使用 Astra、Opus 等 SOTA 模型，不使用 DeepSeek 等模型承担项目开发

给 AI 指定最接近的组件、实际调用方和同类文档。先核对当前源码与目标的差异，再沿用已有写法和状态归属。提交者负责复核核心实现及依据，AI 代理遵守 [AGENTS.md](AGENTS.md)

## 许可与第三方内容

自有源码遵循 [MPL 2.0](LICENSE)。引入第三方代码或资源时，保留原许可、版权与来源声明，同步更新 [NOTICE](NOTICE)。分叉发行的名称与 Logo 见[名称与标识政策](TRADEMARKS.md)
