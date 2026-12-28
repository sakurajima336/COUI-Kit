# COUI-Kit 开发文档

提交 Issue 或 PR 前请查看[贡献指南](../../CONTRIBUTING.md)。从改动涉及的源码和调用方入手，按需选择以下专题

## 开发与评审

| 任务 | 参考 |
| --- | --- |
| 新增组件、修复行为、判断是否复用基础效果 | [开发流程](workflow.md) |
| 确认模块职责、状态归属和 Demo 边界 | [架构](architecture.md) |
| 设计公开接口或调整现有调用 | [API 设计](api-design.md) · [代码规范](coding-style.md) |
| 选择验证用例、检查差异或复现 PR 检查 | [验证与评审](validation.md) |
| 判断哪些说明和示例需要同步 | [文档维护](documentation.md) |

## 原厂对照

- [原厂分析与 1:1 复刻](replication-guide.md)涵盖原厂分支定位、绘制与输入案例、常见差异和验证方法
- [与原厂的定制差异](../guide/customizations.md)列出已确认的项目特化
- [新增图标](icon-workflow.md)说明资源筛选、转换与预览核对

## 维护与发布

- [CI 与 PR 检查](ci.md) · [发布渠道与版本映射](publishing.md)
- [自动化测试建设建议](testing-plan.md)仅供规划，当前必需检查以实际工作流为准
- [AGENTS.md](../../AGENTS.md)规定 AI 代理的操作权限与易错边界
