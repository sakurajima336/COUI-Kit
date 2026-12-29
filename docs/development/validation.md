# 验证与评审

按改动选择能暴露差异的最小用例。PR 写明实际入口、输入、检查结果，以及相关但未执行的检查、原因和待验收项

## 原厂对照与设备验收

- 按[开发流程](workflow.md#双向核查与交付)完成原厂与移植的双向核查。对比事件前后、动画中段、退出和再次进入，不能只看最终位置
- 视觉和输入对照使用同一原厂版本、尺寸、density、明暗主题、字体和操作序列。按影响检查隐藏恢复、RTL、键盘和无障碍。性能结论须有可复现的设备条件与测量数据
- 分别说明源码核对、原库执行、构建和真机结果。参数一致或 CI 通过不能证明 1:1，具体证据范围见[复刻指南](replication-guide.md#6-验证原理不伪造验收)

## 文档与静态检查

检查 UTF-8 编码、相对链接、章节锚点和目录可达性。示例与当前公开 API 对照，移动页面时检查其他文档、PR 模板、AGENTS 和活跃 Note 的入站链接

在仓库根目录运行 `git diff --check`。复现 Note 检查时使用 Node.js 24，无需安装 npm 依赖

~~~sh
node --experimental-strip-types .agents/skills/write-notes-like-deepseek/scripts/verify-agent-note-tree.ts
node --experimental-strip-types .agents/skills/write-notes-like-deepseek/scripts/verify-agent-note-format.ts
node --experimental-strip-types .agents/skills/write-notes-like-deepseek/scripts/verify-archived-agent-notes.ts
~~~

Note 检查只覆盖目录、格式、链接和归档封印。检查整个分支的归档变动时，将 `AGENT_NOTE_ARCHIVE_BASE_REF` 设为与目标分支的共同基点，PR CI 使用 base SHA

## Android 与远端检查

贡献者可以自行构建 Demo 并在设备上验证，无需维护者密钥。在仓库根目录可复现 [PR 工作流](../../.github/workflows/pr-checks.yml)的主要检查

~~~sh
node .github/scripts/central-release-version.cjs --self-check
./gradlew :coui:lintDebug :coui-material3:lintDebug :coui-icons:lintDebug :demo:lintRelease :demo:assembleDebug :demo:assembleRelease \
  :coui:publishAllPublicationsToLocalRepository :coui-material3:publishAllPublicationsToLocalRepository :coui-icons:publishAllPublicationsToLocalRepository
node .github/scripts/verify-maven-artifacts.cjs
~~~

本地 Maven 产物仅用于检查，未上传。自动检查不含单测或设备测试，详见 [CI 与 PR 检查](ci.md)。固定签名与[发布](publishing.md)由维护者负责，带凭据的 Gradle 任务使用 `--no-configuration-cache`

自动化行为测试的选择与建设顺序见[测试建议](testing-plan.md)。

## 开发诊断

[CouiRenderDiagnostics](../../coui/src/main/java/io/github/wfc35286/coui/diagnostic/CouiRenderDiagnostics.kt) 与 renderDiagnosticProbe 在主线程按需启停。诊断结果用于定位录制、缓存或绘制成本，不成为业务状态，不默认启用截图或逐帧日志。

提交前清理本任务产生的临时检查器、日志和实验入口，保留复现所需的证据及当前有效结果。实际执行的命令、输入、原库对照和待验收项写入 PR。
