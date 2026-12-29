# 运行 Demo

在 Android Studio 中打开仓库根目录，完成 Gradle Sync，选择 `demo` 模块并运行。

如需直接安装 APK，可从 GitHub Actions 对应构建的 Artifacts 下载。排查 release 版崩溃时，使用同一次构建的 R8 mapping 文件。[CI 构建与下载](../development/ci.md#触发与产物)

## 本地签名

本地开发可直接使用默认 debug keystore。需要覆盖安装使用 `itos` 签名的 Demo 时，新 APK 须使用同一证书。维护者可将仓库根目录的 [signing.properties.example](../../signing.properties.example) 复制为 `signing.properties`，填写仓库外的密钥路径、别名和密码。`debug` 和 `release` 共用此配置。

## 查找接入示例

从[组件文档](../components/README.md)或[效果文档](../effects/README.md)查看公开 API 的用法。完整调用可在 [Demo 源码](../../demo/src/main/java/io/github/wfc35286/coui/demo/)中查阅。
