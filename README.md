# PSMCPro APK

PSMC 迫击炮计算器的 Android 全量离线版。把 PSMC 网页打包进安装包，打开即可使用，不需要联网。

## 当前版本：v1.6

| 项目 | 值 |
|---|---|
| 安装包 | [PSMCPro-v1.6-full-offline.apk](https://github.com/GT730/psmcapk/releases/download/v1.6/PSMCPro-v1.6-full-offline.apk) |
| 应用名 | PSMCPro |
| 包名 | com.gt730.psmcpro |
| 版本 | 1.6（versionCode 7） |
| 大小 | 323,056,319 字节（约 308.09 MB） |
| 系统要求 | Android 7.0+（minSdk 24，targetSdk 34） |
| APK SHA-256 | 1a37a9e158f459c9c01d6a005ecdabe4a1e0674aaf565aab3b752e765bfc3b84 |
| 签名证书 SHA-256 | afbfaae5ae2faac9043a3f50163db8ee5bde6d66739ec119ae6cba269b49e002 |

## 安装

1. 打开上面的 APK 下载链接（或到本仓库的 Releases 页面下载 v1.6 附件）。
2. 在手机上允许“安装未知来源应用”。
3. 安装后打开即可。与 v1.5 使用同一签名，可覆盖升级。

## 说明

- 全量离线：内置 PSMC 网页与地图瓦片，由 App 内置的 localhost HTTP 服务提供，无需外网。
- 外链交给系统浏览器打开；返回键退回桌面，不杀进程。
- AndroidManifest 仅声明 INTERNET 权限。
- ⚠️ v1.6 内嵌的网页快照早于 2026-12 的更新，不包含 Chapter Red 武器扩展、后续 GitHub 链接调整等新内容；最新网页版请访问 https://psmc.gt730.top 。

## 仓库内容

- `android/`：Android WebView 壳源码（MainActivity.java、WebServer.java、AndroidManifest.xml、资源）
- `RELEASE_NOTES.md`：版本说明
- `LICENSE`：PSMC 项目的 MIT 许可与署名

APK 作为 GitHub Release 附件发布，不放进 Git 仓库（安装包约 308 MB，超过 GitHub 的 100 MB 单文件限制）。本仓库不包含签名 keystore 和 356 MB 的网页资源快照。

## 相关项目

- PSMC 网页版源码：https://github.com/GT730/psmc
- 在线版：https://psmc.gt730.top
