<p align="center">
  <img src="images/apex_logo.png" alt="Apex Launcher" width="128" />
</p>

# Apex Launcher

[![CI](https://github.com/apex-launcher-dev/Apex-Launcher/actions/workflows/apex-ci-layered.yml/badge.svg)](https://github.com/apex-launcher-dev/Apex-Launcher/actions/workflows/apex-ci-layered.yml)
[![Release](https://img.shields.io/github/v/release/apex-launcher-dev/Apex-Launcher)](https://github.com/apex-launcher-dev/Apex-Launcher/releases)
[![Downloads](https://img.shields.io/github/downloads/apex-launcher-dev/Apex-Launcher/total)](https://github.com/apex-launcher-dev/Apex-Launcher/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Website](https://img.shields.io/badge/Website-GitHub%20Pages-e03c4d)](https://apex-launcher-dev.github.io/Apex-Launcher/)

[English](README.md) | [English (US)](README_EN_US.md) | [繁體中文](README_ZH_TW.md) | [Bahasa Indonesia](README_ID.md)

> [!WARNING]
> **回報閃退前請先閱讀：** 若遊戲以 **退出碼 `0`** 或常見的 Java／模組正常退出（例如 **模組不相容 (mod incompatible)**、缺少前置模組、設定檔衝突等）結束，請先查看 `latest.log` 或詢問 AI 協助排查。
> 僅在遇到突發原生 **`SIGSEGV`**、致命錯誤（**fatal error**）或無法恢復的 **致命閃退（fatal crash）** 時，再前往 [**GitHub Issues**](https://github.com/apex-launcher-dev/Apex-Launcher/issues) 開立回報或寄信至 **`apexdevlauncher@gmail.com`**。回報將於工作時間處理，最慢約 **1 週至 1 個月** 內回覆。

> [!IMPORTANT]
> **Apex Launcher** 是基於 [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2)（MovTery 與貢獻者開發）的獨立非官方衍生分支，並建立在 [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher/tree/v3_openjdk/app_pojavlauncher/src/main/jni) 啟動核心之上，採 **GPL-3.0** 開源授權。

**Apex Launcher** 是一款以 **Jetpack Compose** 與 **Material 3 Expressive** 打造的 Android *Minecraft: Java Edition* 啟動器，專注於改善 ARM Mali GPU 裝置的效能與穩定性，並維持精簡輕量的安裝體驗。

---

## 願景與理念

### 願景
讓現代 *Minecraft: Java Edition* 在 **日常使用的 ARM Mali 裝置** 上（而不僅限於高階 Snapdragon 旗艦晶片）依然流暢、穩定且介面一致，同時避免臃腫的安裝包體積。

### 核心支柱

1. **Mali 優先的硬體支援與 PanVK 整合**
   - 自動偵測 GPU 廠商、ARM Mali 架構世代（`Midgard v4/v5`、`Bifrost v6/v7`、`Valhall JM v9 / CSF v10–v11`、`5th Gen v12–v14`）、`/dev/mali0` kbase 節點及 Vulkan 驅動能力（`GpuInfo`、`VulkanCapabilities`）。
   - 支援在 Android 12+（`Bifrost` / `Valhall` / `5th Gen`）透過 `liblinkerhook` 與 `/dev/mali0` 載入免 Root 自訂 **PanVK** Vulkan 驅動（[`JimVulkan/mali-panvk`](https://github.com/JimVulkan/mali-panvk)），開啟 Vulkan `1.3–1.4` 與 **Kopper / Zink** 能力，並搭配 Mesa 磁碟著色器快取（`MESA_DISK_CACHE_DATABASE=1`、`MESA_SHADER_CACHE_MAX_SIZE=256M`）及安全的 `.zip` 驅動匯入（zip-slip 防護與 SHA-256 驗證）。*(PanVK 在手機 kbase 上仍屬**實驗性**；日常穩定遊玩仍建議以 **MobileGlues** 作為預設。)*
   - 依世代套用非破壞性 **MobileGlues** 調校預設，並在支援 `/dev/dri` 核心裝置上提供 **Panfrost** 支援。
   - 針對行動裝置 SoC 提供原生 C/JNI 修正：big.LITTLE 多效能核心 CPU 親和性（`bigcoreaffinity.c`）、24-bit → 16-bit EGL 深度緩衝回退（`gl_bridge.c`）與有限等待表面輪詢。

2. **精簡 APK、隨選 Java**
   - 將 Java 8、17、21 與 25 壓縮套件從 APK 中抽離（`runtimes-v1`）。
   - 僅於首次開啟或安裝版本時，下載並驗證（`SHA-256`）對應目標裝置與 Minecraft 版本所需的 Java 執行環境。

3. **Expressive 炭灰與緋紅設計**
   - 採用 Material 3 Expressive 自適應導覽（窄螢幕底部 `NavigationBar`、寬螢幕側邊 `NavigationRail`）與邊緣到邊緣視窗內距。
   - 以中性炭灰（Charcoal Gray）搭配深緋紅（Dark Crimson）作為核心配色，支援完整淺色／深色模式與 Android 12+ Material You 動態取色。

4. **玩家身分與世界備份**
   - 支援 Minecraft 皮膚頭像、選用 **Google OAuth 2.0 PKCE** 頭像或透過 Android 相片選擇器匯入自訂圖片。
   - 支援選用且嚴格限定於 `drive.file` 權限的 **Google Drive** 世界存檔可續傳備份與還原。

---

## 下載與官方網站

預建 APK 與隨選 Java 執行期資源發佈於 [**Releases**](https://github.com/apex-launcher-dev/Apex-Launcher/releases)，完整介紹與螢幕截圖預覽請見 [**官方網站**](https://apex-launcher-dev.github.io/Apex-Launcher/)。

### 架構與開發藍圖
> [!WARNING]
> **實驗性分支（`feat/dual-runtime`）：** 雙執行期（Horizon Rust + Starling Android 最佳化層）與跨平台桌面版功能目前皆屬**實驗性質、尚不穩定，並非日常標準使用方案**。日常穩定遊玩請維持使用 `main` 分支的 Java JVM 模式與 MobileGlues。

- [**跨平台生態系與開發藍圖**](docs/architecture/CROSS_PLATFORM_ROADMAP.md) — 整合 Android 與桌面端（Windows/Linux/macOS）、雙執行期與雲端同步規劃
- [**ARM Mali 效能工程指南**](docs/architecture/MALI_PERFORMANCE_ARCHITECTURE.md) — big.LITTLE 渲染執行緒綁核、MobileGlues v2.0.1.1 預設、PanVK 與快取縮放
- [**雙執行期架構（Java + Horizon Rust + Starling Android）**](docs/architecture/DUAL_RUNTIME_HORIZON_STARLING.md) — 結合 `horizon-rust/horizon` 核心與 `starling-client/starling` Android 最佳化層
- [**Apex Launcher 桌面版規劃**](docs/architecture/DESKTOP_EDITION_PRISM_FORK.md) — 基於 Prism Launcher（`GPL-3.0`）分支並支援 Horizon Rust 與 Google Drive 存檔同步

---

## 從原始碼建置

- **環境要求：** JDK 21、Android SDK（`minSdk 26`、`targetSdk 34`、`compileSdk 37`）、Android NDK（`25.2.9519653`）及 Rust（`stable` + `cargo-ndk`，供 `PetLib/rust` 使用）。

```bash
git clone --recursive https://github.com/apex-launcher-dev/Apex-Launcher.git
cd Apex-Launcher
./gradlew :ZalithLauncher:assembleDebug
```

若需於本機設定選用的 OAuth 用戶端 ID 或簽署金鑰，請參閱 [`.env.example`](.env.example) 建立 `.env`（切勿將 `.env` 或 `.jks` 金鑰庫提交至 Git）。

---

## 授權與致謝

本專案依 **[GPL-3.0](LICENSE)** 協議授權，並針對 Apex Dev 原創與品牌內容適用 [**Apex License（`APEX_LICENSE.md`，GPL-3.0 第七條附加條款）**](APEX_LICENSE.md)。

依 **GPL-3.0**、**Apex License（第七條）** 與 Zalith Launcher 2 第七條附加條款：
- **獨立識別：** 設定為 `Apex Launcher`（`com.apexlauncher.dev`），明確區分於上游 Zalith Launcher 2；第三方修改分支亦須替換應用程式名稱、圖示標誌與獨立套件 ID。
- **保留版權聲明：** 完整保留所有上游版權與授權標頭。
- **排除專有法律文件：** 未設定 `LEGAL_DOCS_TOKEN` 的分支建置不包含上游專有 `legal-docs`。

### 開源致謝
- 上游專案：[**ZalithLauncher/ZalithLauncher2**](https://github.com/ZalithLauncher/ZalithLauncher2)、[**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher)
- 渲染器與原生橋接：[**MobileGlues**](https://github.com/MobileGL-Dev/MobileGlues)、[**NG-GL4ES**](https://github.com/BZLZHH/NG-GL4ES)、[**SimpleFPEWrapper**](https://github.com/MobileGL-Dev/SimpleFPEWrapper)、[**Mesa / PanVK**](https://mesa3d.org/)、[**JimVulkan/mali-panvk**](https://github.com/JimVulkan/mali-panvk)、[**ANGLE**](http://angleproject.org/)、[**SDL3**](https://github.com/libsdl-org/SDL)、[**ByteHook**](https://github.com/bytedance/bhook)
- Android 與網路元件：Jetpack Compose、Material 3、Navigation 3、Coil、Ktor、OkHttp、Okio、MMKV、OpenNBT、Sora Editor
