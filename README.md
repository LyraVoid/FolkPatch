<div align="center">
<img src="logo.png" width="180" alt="FolkPatch logo">

[![Latest Release](https://img.shields.io/github/v/release/LyraVoid/FolkPatch?label=Release&logo=github)](https://github.com/LyraVoid/FolkPatch/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-FolkPatch-blue?logo=telegram)](https://t.me/FolkPatch)
[![License](https://img.shields.io/github/license/LyraVoid/FolkPatch?logo=gnu)](/LICENSE)

</div>

**Language:** [English](./README.md) / [中文](./README_CN.md) / [日本語](./README_JA.md)

FolkPatch is an Android root solution built on [KernelPatch](https://github.com/LyraVoid/KernelPatch). Its manager handles per-app root access, system and kernel modules, and extensions, and provides tools for backing up and restoring supported data.

---

## Overview

FolkPatch provides:

- KernelPatch-based root without recompiling the kernel, with per-app access management
- APM system modules and KPM kernel modules
- A built-in FolkZygisk engine with manager controls
- The built-in Sui extension, which serves the Shizuku API to supported apps
- Lightweight APD Lua plugins
- Local and WebDAV backups, with an option to back up the boot image before flashing
- Importable `.fpt` themes, wallpapers, custom fonts, and multiple home layouts

## Requirements

- An ARM64 (arm64-v8a) device running Android 8.0 or later
- A KernelPatch-compatible kernel and access to the stock image for the device's current firmware when setting up root

The exact compatibility matrix and installation steps are available in the [documentation](https://fp.mysqil.com/).

## Manager

- Multiple home layouts, including ListUI, GridUI, FocusUI, CircleUI, DashboardUI, and StatsUI
- Configurable colors, per-page wallpapers, fonts, and launcher icons
- A settings hub grouped by category, with separate pages for features, security, and backups
- Configurable navigation, dashboard cards, and update checks

## Modules and Extensions

### APM

APM is the Magisk-style system module format. The manager installs, enables, disables, and removes modules, and supports batch operations and module backups.

### KPM

KPM modules run in the kernel through KernelPatch. The manager can load them and configure automatic loading at boot.

### FolkZygisk

FolkZygisk is a built-in Zygisk engine. The manager provides installation, activation and a status panel; when an external Zygisk provider is active, `apd` steps the built-in engine aside so provider modules install and run normally.

### Sui

Sui is the built-in Shizuku API backend for apps that use the Shizuku API. It runs as a Zygisk module and needs a working Zygisk provider; the manager hosts its per-app permission list, default permission, hidden apps and diagnostics.

### APD Lua Plugins

APD plugins run Lua scripts at lifecycle events in `apd` and can expose settings, quick actions, background tasks, and persistent logs. See the plugin guide in [English](https://fp.mysqil.com/en/modules/plugin/) or [Chinese](https://fp.mysqil.com/modules/plugin/).

## Security

The SuperKey has higher privileges than a normal Root session. A weak or exposed key can allow unauthorized control of the device. Use a strong key and keep it private.

## Translation

English and Chinese are the reference languages. Translation corrections should be submitted only for the target language. New language contributions are welcome when the entire translated file is included in the pull request.

## Download and Installation

1. Download the latest package from the [Releases page](https://github.com/LyraVoid/FolkPatch/releases/latest).
2. Install the manager APK on the device.
3. Follow the [installation documentation](https://fp.mysqil.com/) and the manager's setup flow for your device.

## Building from Source

Use JDK 21, the Android SDK and NDKs specified by the project, and a Rust toolchain with the `aarch64-linux-android` target and `cargo-ndk`. See the [CI build environment](./.github/actions/setup-build-env/action.yml) for the setup.

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

## Credits

- [KernelPatch](https://github.com/LyraVoid/KernelPatch) - core Root implementation
- [Magisk](https://github.com/topjohnwu/Magisk) - magiskpolicy
- [KernelSU](https://github.com/tiann/KernelSU) - application UI and module system reference
- [SukiSU-Ultra](https://github.com/SukiSU-Ultra/SukiSU-Ultra) - interface design reference
- [APatch](https://github.com/bmax121/APatch) - upstream project
- [ReZygisk](https://github.com/PerformanC/ReZygisk) - FolkZygisk is adapted from it
- [Sui](https://github.com/XiaoTong6666/Sui) - the built-in Shizuku API backend
- [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) - the Shizuku client API library
- [MMRL](https://github.com/MMRLApp/MMRL) - module repository format reference
- [LoliAPI](https://www.loliapi.com/docs/acg/) - online wallpaper source for the wallpaper gallery

## License

FolkPatch is licensed under the [GNU General Public License v3](./LICENSE).

## Community

- Telegram: [@FolkPatch](https://t.me/FolkPatch)
