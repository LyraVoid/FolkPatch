<div align="center">
<img src="logo.png" width="180" alt="FolkPatch logo">

[![Latest Release](https://img.shields.io/github/v/release/LyraVoid/FolkPatch?label=Release&logo=github)](https://github.com/LyraVoid/FolkPatch/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-FolkPatch-blue?logo=telegram)](https://t.me/FolkPatch)
[![License](https://img.shields.io/github/license/LyraVoid/FolkPatch?logo=gnu)](/LICENSE)

</div>

**言語：** [English](./README.md) / [中文](./README_CN.md) / [日本語](./README_JA.md)

FolkPatch は [KernelPatch](https://github.com/LyraVoid/KernelPatch) を基盤とする Android 向けの root ソリューションです。マネージャーでは、アプリごとの root 権限、システムモジュールとカーネルモジュール、内蔵の拡張機能を管理し、対応するデータをバックアップ・復元できます。

---

## 概要

FolkPatch は以下を提供します。

- カーネルの再コンパイルが不要な KernelPatch ベースの root と、アプリごとの権限管理
- APM システムモジュールと KPM カーネルモジュール
- マネージャーから制御できる内蔵 FolkZygisk エンジン
- Shizuku API 対応アプリにサービスを提供する内蔵 Sui 拡張
- 軽量な APD Lua プラグイン
- ローカルと WebDAV へのバックアップ、書き込み前のブートイメージのバックアップ
- `.fpt` テーマのインポート、壁紙、カスタムフォント、複数のホームレイアウト

## 動作要件

- Android 8.0 以降を搭載した ARM64（arm64-v8a）デバイス
- KernelPatch 対応カーネル。root の初期設定には、現在のファームウェアに対応する純正イメージが必要です

互換性とインストール手順の詳細は[ドキュメント](https://fp.mysqil.com/)を参照してください。

## マネージャー

- ListUI、GridUI、FocusUI、CircleUI、DashboardUI、StatsUI に対応
- 配色、ページごとの壁紙、フォント、ランチャーアイコンを変更可能
- 機能、セキュリティ、バックアップなどを分類した設定画面
- ナビゲーション、ダッシュボードカード、更新確認を設定可能

## モジュールと拡張機能

### APM

APM は Magisk に似た形式のシステムモジュールです。マネージャーからインストール、有効化、無効化、削除ができ、一括操作やモジュールのバックアップにも対応します。

### KPM

KPM モジュールは KernelPatch を介してカーネル内で動作します。マネージャーからモジュールを読み込み、起動時の自動読み込みを設定できます。

### FolkZygisk

FolkZygisk は内蔵の Zygisk エンジンです。マネージャーはインストール、有効化、状態パネルの機能を提供します。外部の Zygisk provider が動作している場合、`apd` は内蔵エンジンを自動的に退避させるため、provider モジュールを通常どおりインストールして実行できます。

### Sui

Sui は Shizuku API を利用するアプリ向けの内蔵 Shizuku API バックエンドです。Zygisk モジュールとして動作し、利用可能な Zygisk provider が必要です。マネージャーはアプリごとの権限一覧、既定の権限、非表示アプリ、診断を提供します。

### APD Lua プラグイン

APD プラグインは `apd` のライフサイクルイベントに応じて Lua スクリプトを実行します。設定、クイックアクション、バックグラウンドタスク、ログの保存に対応します。詳しくはプラグインガイド（[英語](https://fp.mysqil.com/en/modules/plugin/) / [中国語](https://fp.mysqil.com/modules/plugin/)）を参照してください。

## セキュリティ

SuperKey は通常の Root セッションより強い権限を持ちます。弱い鍵や漏洩した鍵は、デバイスが不正に操作される原因になります。強固な鍵を使用し、外部に公開しないでください。

## 翻訳

英語と中国語を参照言語とします。翻訳の修正は対象言語のファイルのみを送信してください。新しい言語を追加する場合は、完成した翻訳ファイルを Pull Request に含めてください。

## ダウンロードとインストール

1. [リリースページ](https://github.com/LyraVoid/FolkPatch/releases/latest)から最新パッケージをダウンロードします。
2. デバイスにマネージャーの APK をインストールします。
3. [インストールガイド](https://fp.mysqil.com/)とアプリ内の案内に従い、使用しているデバイスに合わせて設定します。

## ソースからのビルド

JDK 21、プロジェクトで指定された Android SDK と NDK、および `aarch64-linux-android` ターゲットと `cargo-ndk` を使える Rust ツールチェーンを用意してください。詳しくは [CI のビルド環境](./.github/actions/setup-build-env/action.yml)を参照してください。

```bash
./gradlew :app:assembleDebug
```

APK は `app/build/outputs/apk/debug/` に出力されます。

## 謝辞

- [KernelPatch](https://github.com/LyraVoid/KernelPatch)：Root 実装の基盤
- [Magisk](https://github.com/topjohnwu/Magisk)：magiskpolicy
- [KernelSU](https://github.com/tiann/KernelSU)：アプリ UI とモジュールシステムの参考
- [SukiSU-Ultra](https://github.com/SukiSU-Ultra/SukiSU-Ultra)：インターフェース設計の参考
- [APatch](https://github.com/bmax121/APatch)：上流プロジェクト
- [ReZygisk](https://github.com/PerformanC/ReZygisk)：FolkZygisk は ReZygisk から移植されています
- [Sui](https://github.com/XiaoTong6666/Sui)：内蔵 Shizuku API バックエンド
- [Shizuku-API](https://github.com/RikkaApps/Shizuku-API)：Shizuku クライアント API ライブラリ
- [MMRL](https://github.com/MMRLApp/MMRL)：モジュールリポジトリ形式の参考
- [LoliAPI](https://www.loliapi.com/docs/acg/)：壁紙図鑑のオンライン壁紙ソース

## ライセンス

FolkPatch は [GNU General Public License v3](./LICENSE) の下で公開されています。

## コミュニティ

- Telegram：[**@FolkPatch**](https://t.me/FolkPatch)
