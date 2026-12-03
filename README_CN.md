<div align="center">
<img src="logo.png" width="180" alt="FolkPatch logo">

[![Latest Release](https://img.shields.io/github/v/release/LyraVoid/FolkPatch?label=Release&logo=github)](https://github.com/LyraVoid/FolkPatch/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-FolkPatch-blue?logo=telegram)](https://t.me/FolkPatch)
[![License](https://img.shields.io/github/license/LyraVoid/FolkPatch?logo=gnu)](/LICENSE)

</div>

**语言：** [English](./README.md) / [中文](./README_CN.md) / [日本語](./README_JA.md)

FolkPatch 是基于 [KernelPatch](https://github.com/LyraVoid/KernelPatch) 的 Android Root 方案。管理器提供逐应用 Root 授权、系统模块与内核模块管理、内置扩展，以及备份与恢复功能。

---

## 功能概览

FolkPatch 提供：

- 基于 KernelPatch 的 Root，无需重新编译内核，支持逐应用授权
- APM 系统模块与 KPM 内核模块
- 内置 FolkZygisk 引擎，提供管理器控制
- 内置 Sui 扩展，为支持的应用提供 Shizuku API
- 轻量级 APD Lua 插件
- 本地与 WebDAV 备份，可在刷写前备份启动镜像
- 支持导入 `.fpt` 主题，以及壁纸、自定义字体与多种首页布局

## 前置要求

- 运行 Android 8.0 或更高版本的 ARM64（arm64-v8a）设备
- 内核须兼容 KernelPatch；首次配置 Root 时需要取得与设备当前固件对应的原厂镜像

完整兼容性与安装步骤请参阅[文档](https://fp.mysqil.com/)。

## 管理器

- 支持 ListUI、GridUI、FocusUI、CircleUI、DashboardUI 和 StatsUI
- 可配置配色、各页面壁纸、字体和启动器图标
- 分类设置中心，设有功能、安全与备份等独立页面
- 可配置导航模式、仪表盘卡片和更新检查

## 模块与扩展

### APM

APM 是类 Magisk 的系统模块格式。管理器支持安装、启用、禁用和卸载模块，并提供批量操作与模块备份。

### KPM

KPM 模块通过 KernelPatch 在内核中运行。管理器可以加载模块，也可以设置开机自动加载。

### FolkZygisk

FolkZygisk 是内置的 Zygisk 引擎。管理器提供安装、激活和状态面板；已有外置 Zygisk provider 时，`apd` 会让内置引擎自动让位，因此 provider 模块可正常安装和运行。

### Sui

Sui 是内置的 Shizuku API 后端，为使用 Shizuku API 的应用提供服务。它以 Zygisk 模块运行，需要可用的 Zygisk provider；管理器提供逐应用权限列表、默认权限、隐藏应用与诊断。

### APD Lua 插件

APD 插件在 `apd` 的生命周期事件中运行 Lua 脚本，支持配置、快捷操作、后台任务和持久化日志。详见插件文档：[中文](https://fp.mysqil.com/modules/plugin/) / [英文](https://fp.mysqil.com/en/modules/plugin/)。

## 安全提示

SuperKey 的权限高于普通 Root 会话。弱密钥或已泄露的密钥可能导致设备被未授权控制。请使用强密钥并妥善保管。

## 翻译

英语和中文是参考语言。翻译修正请只提交对应语言的文件。新增语言时，请在 Pull Request 中提供完整翻译文件。

## 下载与安装

1. 从[发布页面](https://github.com/LyraVoid/FolkPatch/releases/latest)下载最新安装包。
2. 在设备上安装管理器 APK。
3. 查阅[安装文档](https://fp.mysqil.com/)，按应用内引导完成适用于当前设备的配置。

## 从源码构建

准备 JDK 21、项目指定的 Android SDK 和 NDK，以及包含 `aarch64-linux-android` 目标和 `cargo-ndk` 的 Rust 工具链。具体配置参阅 [CI 构建环境](./.github/actions/setup-build-env/action.yml)。

```bash
./gradlew :app:assembleDebug
```

APK 输出至 `app/build/outputs/apk/debug/`。

## 开源致谢

- [KernelPatch](https://github.com/LyraVoid/KernelPatch)：核心 Root 实现
- [Magisk](https://github.com/topjohnwu/Magisk)：magiskpolicy
- [KernelSU](https://github.com/tiann/KernelSU)：应用 UI 与模块系统参考
- [SukiSU-Ultra](https://github.com/SukiSU-Ultra/SukiSU-Ultra)：界面设计参考
- [APatch](https://github.com/bmax121/APatch)：上游项目
- [ReZygisk](https://github.com/PerformanC/ReZygisk)：FolkZygisk 移植自 ReZygisk
- [Sui](https://github.com/XiaoTong6666/Sui)：内置 Shizuku API 后端
- [Shizuku-API](https://github.com/RikkaApps/Shizuku-API)：Shizuku 客户端 API 库
- [MMRL](https://github.com/MMRLApp/MMRL)：模块仓库格式参考
- [LoliAPI](https://www.loliapi.com/docs/acg/)：壁纸图鉴的在线壁纸来源

## 许可证

FolkPatch 以 [GNU General Public License v3](./LICENSE) 授权发布。

## 社区

- Telegram：[**@FolkPatch**](https://t.me/FolkPatch)
