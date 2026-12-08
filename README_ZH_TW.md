# Apex Launcher

[![CI](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml/badge.svg)](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml)
[![Release](https://img.shields.io/github/v/release/kaito65452/Apex-Launcher)](https://github.com/kaito65452/Apex-Launcher/releases)
[![Downloads](https://img.shields.io/github/downloads/kaito65452/Apex-Launcher/total)](https://github.com/kaito65452/Apex-Launcher/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

[English](README.md) | [English (US)](README_EN_US.md) | [Bahasa Indonesia](README_ID.md)

> [!IMPORTANT]
> **Apex Launcher** 是基於 [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2)（由 MovTery 與貢獻者開發）的獨立非官方衍生分支，依 **GPL-3.0** 授權條款建構，並沿用 [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher/tree/v3_openjdk/app_pojavlauncher/src/main/jni) 作為啟動核心。本專案與官方 Zalith Launcher / Zalith Launcher 2 發行版相互獨立。

**Apex Launcher** 是一款面向 **Android 裝置** 的現代化 [Minecraft: Java Edition](https://www.minecraft.net/) 啟動器，採用 **Jetpack Compose** 與 **Material 3 Expressive** 打造。

---

## 願景與核心理念

### 願景
讓現代 *Minecraft: Java Edition* 在 **真實世界的 ARM Mali 裝置** 上（而不僅僅是旗艦 Snapdragon 晶片）同樣流暢、穩定且視覺一致，同時維持輕量精簡的安裝包體積。

### 核心支柱

1. **Mali 優先的硬體尊重**
   - 透過 `GpuInfo` 與 `VulkanCapabilities` 自動偵測 GPU 廠商、ARM Mali 架構世代（`Midgard`、`Bifrost`、`Valhall` 及 `5th Gen` Immortalis/Mali）以及 Vulkan 驅動能力（如 `multiDrawIndirect`、`fillModeNonSolid`）。
   - 依世代套用非破壞性的 **MobileGlues** 調校預設（`MaliRendererAdvisor`／`MaliGpuTuning.kt`）、**Kopper / Zink** 系統 Vulkan 驅動環境覆寫（`POJAV_ZINK_PREFER_SYSTEM_DRIVER`、延遲描述符、單檔 Mesa 著色器快取），並在具備 `/dev/dri` 核心支援的裝置上支援 **Panfrost**。
   - 針對異構行動 SoC 內建原生 C/JNI 最佳化與相容修正：
     - **big.LITTLE CPU 親和性（`bigcoreaffinity.c`）：** 將執行緒綁定至所有效能／大核心（最高頻率 `>= 70%` 的核心，或透過 `APEX_BIGCORE_MASK` 自訂遮罩），而非只綁定單一核心。
     - **EGL 與等待輪詢修正（`gl_bridge.c`、`egl_bridge.c`）：** 為舊款 Mali/ANGLE 設定提供 24-bit → 16-bit 深度緩衝回退、有限時間的表面輪詢（`APEX_SURFACE_WAIT_MS`），以及 Panfrost 單檔 Mesa 著色器快取（`MESA_DISK_CACHE_SINGLE_FILE`）。

2. **精簡安裝包與隨選執行期**
   - 將體積龐大的 Java 8、17、21 與 25 執行期壓縮檔從 APK 中抽離（由 `scripts/generate_runtimes_manifest.py` 與 `runtimes-v1` GitHub Release 管理）。
   - `JreRuntimeDownloader` 會讀取 [`runtimes-manifest.json`](https://github.com/kaito65452/Apex-Launcher/releases/download/runtimes-v1/runtimes-manifest.json)，僅下載所選 Minecraft 版本與裝置架構（`arm`、`arm64`、`x86`、`x86_64`）所需的 `universal.tar.xz` 與二進位套件，並在解壓前進行 **SHA-256** 校驗。
   - CI 透過 `.github/workflows/apex-ci-layered.yml` 的 `enforce_slim_apk` 檢查確保安裝包維持精簡。

3. **Expressive 炭灰與緋紅識別設計**
   - 依循 [`DESIGN_RULES.md`](DESIGN_RULES.md)，採用 **Jetpack Compose**（`composeBom 2026.11.01`）與 **Material 3 Expressive**（`material3 1.5.0`）。
   - 自適應 `ApexNavigationShell` 在窄螢幕直向模式使用底部 `NavigationBar`，於中／寬螢幕自動切換為側邊 `NavigationRail`，並支援 `safeDrawing` 邊緣到邊緣視窗內距。
   - 預設 `APEX_CRIMSON` 主題結合中性炭灰表面（`#121214`–`#36343A`、`#18181B` 品牌背景）與深緋紅強調色（`#9E1B32` / `#8E0E24`），完整支援淺色／深色模式及 Android 12+ Material You `DYNAMIC` 動態取色。

4. **玩家自主的便利功能與社群連結**
   - **彈性個人頭像（`ApexProfileManager`）：** 可選擇 Minecraft 皮膚頭像、透過選用 **Google OAuth 2.0 PKCE** 回環登入取得的 Google 頭像（`GoogleOAuthRepository`），或使用 Android 相片選擇器（`PickVisualMedia`）自訂本機圖片。
   - **Google Drive 世界存檔備份（`GoogleDriveBackupRepository`、`WorldBackupManager`）：** 支援可續傳分塊上傳與還原世界存檔，權限嚴格限制於 `drive.file` 範圍（僅存取本啟動器建立的備份檔）。
   - **唯讀 Discord 社群新聞（`DiscordNewsCard`）：** 透過外部快取 JSON 中繼（`DISCORD_NEWS_URL`，範本見 [`templates/discord-news-worker/`](templates/discord-news-worker/README.md)）於首頁顯示社群公告，**APK 內絕不嵌入任何 Discord Bot Token**。

5. **開源致謝**
   - 衷心感謝 [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2)（MovTery 與貢獻者）、[**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher)、[**MobileGlues**](https://github.com/MobileGL-Dev/MobileGlues)、[**Mesa / Kopper Zink / Panfrost**](https://mesa3d.org/) 及全體 GPLv3 開源社群。

---

## 下載與發行版

預先建置的 APK 與隨選 Java 執行期清單發佈於 [**Apex Launcher Releases**](https://github.com/kaito65452/Apex-Launcher/releases)：

- **啟動器 APK：** 提供通用版本（`all`）與分架構版本（`arm64`、`arm`、`x86_64`、`x86`）。
- **隨選 Java 執行期（`runtimes-v1`）：** 透過 `runtimes-manifest.json` 於應用程式內自動下載管理。

---

## 構建方式（開發者）

> 以下內容適用於希望自行編譯或參與開發 Apex Launcher 的使用者。

### 環境要求

- **Android Studio**（支援 AGP `9.3.0` 的近期穩定版）或 Gradle CLI
- **JDK 21**（AGP `9.3.0` / Gradle 建置所需）
- **Android SDK：**
  - `minSdk`：**26**（Android 8.0）
  - `targetSdk`：**34**（Android 14）
  - `compileSdk`：**37**（`minorApiLevel = 2`）
- **Android NDK：** `25.2.9519653`（CI 環境為 `27.0.12077973`）
- **Rust 工具鏈**（`stable`），含 Android 編譯目標（`aarch64-linux-android`、`armv7-linux-androideabi`、`i686-linux-android`、`x86_64-linux-android`）及 `cargo-ndk`（用於編譯 `PetLib/rust`）

### 設定與編譯步驟

1. **複製倉庫與子模組：**
   ```bash
   git clone --recursive https://github.com/kaito65452/Apex-Launcher.git
   cd Apex-Launcher
   ```

2. **產生本機 `.env` 設定檔：**
   ```bash
   python3 scripts/setup_keys.py --generate-missing
   ```
   可參閱 [`.env.example`](.env.example) 設定選用的整合參數（`OAUTH_CLIENT_ID`、`GOOGLE_OAUTH_CLIENT_ID`、`CURSEFORGE_API_KEY`、`DISCORD_NEWS_URL`、`DISCORD_INVITE_URL`、`RUNTIME_MANIFEST_URL`）。請勿將 `.env` 或 `.jks` 金鑰庫提交至 Git。

3. **本機建置與檢查：**
   ```bash
   # 建置 Debug APK（全架構；若僅需單一架構可加上 -Darch=arm64）
   ./gradlew :ZalithLauncher:assembleDebug

   # 執行設計規範與 Android Lint 檢查
   ./gradlew :ZalithLauncher:detektDesign :ZalithLauncher:lintDebug
   ```

### GitHub Actions 工作流程

- [`.github/workflows/apex-ci-layered.yml`](.github/workflows/apex-ci-layered.yml) — 機密檢查、清單驗證、`detektDesign`、`lintDebug`、單元測試與精簡 APK 驗證。
- [`.github/workflows/build.yml`](.github/workflows/build.yml) / [`release_ci.yml`](.github/workflows/release_ci.yml) — 多架構（`all`、`arm`、`arm64`、`x86`、`x86_64`）Debug 與 Release APK 建置。
- [`.github/workflows/apex-runtimes-release.yml`](.github/workflows/apex-runtimes-release.yml) — 產生並發佈 `runtimes-manifest.json` 與分離式 Java 8/17/21/25 執行期套件。
- [`.github/workflows/apex-generate-keystore.yml`](.github/workflows/apex-generate-keystore.yml) — 產生用於 CI 簽署的 base64 發行金鑰庫憑證。

---

## 授權與上游聲明

本專案程式碼遵循 **[GPL-3.0 license](LICENSE)** 開源授權協議。

### 上游致謝與 GPLv3 第七條附加條款

Apex Launcher 為 **Zalith Launcher 2**（`Copyright (C) 2025-2026 MovTery and contributors`）之衍生版本。依據 **GPL-3.0** 與上游 Zalith Launcher 2 第七條附加條款：

1. **明確區分名稱（GPLv3, 7(c)）：** 修改版本必須合理更改名稱與版本號，不得冒用或混淆官方名稱（`ZalithLauncher` / `ZL`），並須清楚標示為非官方修改／衍生版本。Apex Launcher 已於 [`ZalithLauncher/gradle.properties`](ZalithLauncher/gradle.properties) 設定獨立識別名稱與 `.apex` 套件後綴。
2. **保留版權聲明（GPLv3, 7(b)）：** 所有原始碼與文件中之既有版權聲明均完整保留，不得移除。
3. **專有法律文件排除：** 上游 Zalith Launcher 2 之《使用者協議》與《隱私政策》（`legal-docs`）屬專有法律文件，不在 GPL-3.0 授權範圍內；未設定 `LEGAL_DOCS_TOKEN` 的社群／分支建置不會捆綁這些檔案，並將於啟動時跳過該協議同意頁面。

- 上游專案：[ZalithLauncher/ZalithLauncher2](https://github.com/ZalithLauncher/ZalithLauncher2)
- 上游作者贊助（MovTery）：[愛發電](https://afdian.com/a/MovTery)

---

## 引用開源專案

本軟體使用以下開源函式庫：

| Library                               | Copyright                                                                                                     | License              | Official Link                                                                    |
|---------------------------------------|---------------------------------------------------------------------------------------------------------------|----------------------|----------------------------------------------------------------------------------|
| androidx-appcompat                    | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [連結↗](https://developer.android.com/jetpack/androidx/releases/appcompat)         |
| androidx-constraintlayout-compose     | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [連結↗](https://developer.android.com/develop/ui/compose/layouts/constraintlayout) |
| androidx-webkit                       | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [連結↗](https://developer.android.com/jetpack/androidx/releases/webkit)            |
| ANGLE                                 | Copyright 2018 The ANGLE Project Authors                                                                      | BSD 3-Clause License | [連結↗](http://angleproject.org/)                                                  |
| Apache Commons Codec                  | -                                                                                                             | Apache 2.0           | [連結↗](https://commons.apache.org/proper/commons-codec)                           |
| Apache Commons Compress               | -                                                                                                             | Apache 2.0           | [連結↗](https://commons.apache.org/proper/commons-compress)                        |
| Apache Commons IO                     | -                                                                                                             | Apache 2.0           | [連結↗](https://commons.apache.org/proper/commons-io)                              |
| ByteHook                              | Copyright © 2020-2024 ByteDance, Inc.                                                                         | MIT License          | [連結↗](https://github.com/bytedance/bhook)                                        |
| BuildKeys                             | Copyright © 2026 MovTery                                                                                      | Apache 2.0           | [連結↗](https://github.com/MovTery/BuildKeys)                                      |
| Coil Compose                          | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [連結↗](https://github.com/coil-kt/coil)                                           |
| Coil Gifs                             | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [連結↗](https://github.com/coil-kt/coil)                                           |
| Coil SVG                              | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [連結↗](https://github.com/coil-kt/coil)                                           |
| Fishnet                               | Copyright © 2025 Kyant                                                                                        | Apache 2.0           | [連結↗](https://github.com/Kyant0/Fishnet)                                         |
| gl4es_extra_extra                     | Copyright © 2016-2018 Sebastien Chevalier; Copyright (c) 2013-2016 Ryan Hileman                               | MIT License          | [連結↗](https://github.com/PojavLauncherTeam/gl4es_extra_extra)                    |
| Gson                                  | Copyright © 2008 Google Inc.                                                                                  | Apache 2.0           | [連結↗](https://github.com/google/gson)                                            |
| kotlinx.coroutines                    | Copyright © 2000-2020 JetBrains s.r.o.                                                                        | Apache 2.0           | [連結↗](https://github.com/Kotlin/kotlinx.coroutines)                              |
| ktor-client-content-negotiation       | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [連結↗](https://ktor.io)                                                           |
| ktor-client-core                      | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [連結↗](https://ktor.io)                                                           |
| ktor-client-okhttp                    | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [連結↗](https://ktor.io)                                                           |
| ktor-http                             | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [連結↗](https://ktor.io)                                                           |
| ktor-serialization-kotlinx-json       | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [連結↗](https://ktor.io)                                                           |
| LWJGL - Lightweight Java Game Library | Copyright © 2012-present Lightweight Java Game Library All rights reserved.                                   | BSD 3-Clause License | [連結↗](https://github.com/LWJGL/lwjgl3)                                           |
| material-color-utilities              | Copyright 2021 Google LLC                                                                                     | Apache 2.0           | [連結↗](https://github.com/material-foundation/material-color-utilities)           |
| Maven Artifact                        | Copyright © The Apache Software Foundation                                                                    | Apache 2.0           | [連結↗](https://github.com/apache/maven/tree/maven-3.9.9/maven-artifact)           |
| Media3                                | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [連結↗](https://developer.android.com/jetpack/androidx/releases/media3)            |
| Mesa                                  | Copyright © The Mesa Authors                                                                                  | MIT License          | [連結↗](https://mesa3d.org/)                                                       |
| MobileGlues                           | Copyright © 2025-2026 MobileGL-Dev                                                                           | LGPL-2.1 License     | [連結↗](https://github.com/MobileGL-Dev/MobileGlues)                             |
| MMKV                                  | Copyright © 2018 THL A29 Limited, a Tencent company.                                                          | BSD 3-Clause License | [連結↗](https://github.com/Tencent/MMKV)                                           |
| Navigation 3                          | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [連結↗](https://developer.android.com/jetpack/androidx/releases/navigation3)       |
| NG-GL4ES                              | Copyright © 2016-2018 Sebastien Chevalier; Copyright © 2013-2016 Ryan Hileman; Copyright (c) 2025-2026 BZLZHH | MIT License          | [連結↗](https://github.com/BZLZHH/NG-GL4ES)                                        |
| OkHttp                                | Copyright © 2019 Square, Inc.                                                                                 | Apache 2.0           | [連結↗](https://github.com/square/okhttp)                                          |
| Okio                                  | Copyright © 2013 Square, Inc.                                                                                 | Apache 2.0           | [連結↗](https://square.github.io/okio/)                                            |
| OpenNBT                               | Copyright © 2013-2021 Steveice10.                                                                             | MIT License          | [連結↗](https://github.com/GeyserMC/OpenNBT)                                       |
| Process Phoenix                       | Copyright © 2015 Jake Wharton                                                                                 | Apache 2.0           | [連結↗](https://github.com/JakeWharton/ProcessPhoenix)                             |
| proxy-client-android                  | -                                                                                                             | LGPL-3.0 License     | [連結↗](https://github.com/TouchController/TouchController)                        |
| Reorderable                           | Copyright © 2023 Calvin Liang                                                                                 | Apache 2.0           | [連結↗](https://github.com/Calvin-LL/Reorderable)                                  |
| sdl2-compat                           | Copyright (C) 2026 Sam Lantinga <slouken@libsdl.org>                                                          | Zlib License         | [連結↗](https://github.com/libsdl-org/sdl2-compat)                                 |
| SDL3                                  | Copyright (C) 1997-2026 Sam Lantinga <slouken@libsdl.org>                                                     | Zlib License         | [連結↗](https://github.com/libsdl-org/SDL)                                         |
| SimpleFPEWrapper                      | Copyright © 2026 MobileGL-Dev                                                                                | LGPL-3.0 License     | [連結↗](https://github.com/MobileGL-Dev/SimpleFPEWrapper)                        |
| sora-editor                           | Copyright (C) 2020-2026  Rosemoe                                                                              | LGPL-2.1 License     | [連結↗](https://github.com/Rosemoe/sora-editor)                                    |
| StringFog                             | Copyright © 2016-2023, Megatron King                                                                          | Apache 2.0           | [連結↗](https://github.com/MegatronKing/StringFog)                                 |
| tm4e (TextMate for Eclipse)           | Copyright © Eclipse Foundation                                                                                | EPL-2.0 License      | [連結↗](https://github.com/eclipse-tm4e/tm4e)                                      |
| XZ for Java                           | Copyright © The XZ for Java authors and contributors                                                          | 0BSD License         | [連結↗](https://tukaani.org/xz/java.html)                                          |
