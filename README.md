# Apex Launcher

[![CI](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml/badge.svg)](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml)
[![Release](https://img.shields.io/github/v/release/kaito65452/Apex-Launcher)](https://github.com/kaito65452/Apex-Launcher/releases)
[![Downloads](https://img.shields.io/github/downloads/kaito65452/Apex-Launcher/total)](https://github.com/kaito65452/Apex-Launcher/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

[English](README.md) | [English (US)](README_EN_US.md) | [繁體中文](README_ZH_TW.md) | [Bahasa Indonesia](README_ID.md)

> [!IMPORTANT]
> **Apex Launcher** is an independent, unofficial derivative fork of [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2) (created by MovTery and contributors), built on top of [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher/tree/v3_openjdk/app_pojavlauncher/src/main/jni)'s launching core under the **GPL-3.0** license. It is separate from official Zalith Launcher / Zalith Launcher 2 releases.

**Apex Launcher** is a modern [Minecraft: Java Edition](https://www.minecraft.net/) launcher for **Android devices**, built with **Jetpack Compose** and **Material 3 Expressive**.

---

## Vision & Philosophy

### Vision
Make modern *Minecraft: Java Edition* on Android genuinely fast, reliable, and visually cohesive across **real-world ARM Mali devices** — not just flagship Snapdragon chips — without shipping a bloated installer.

### Core Pillars

1. **Mali-First Hardware Respect**
   - Detects GPU vendor and ARM Mali generations (`Midgard`, `Bifrost`, `Valhall`, and `5th Gen` Immortalis/Mali) alongside Vulkan driver capabilities (`multiDrawIndirect`, `fillModeNonSolid`) via `GpuInfo` and `VulkanCapabilities`.
   - Applies non-destructive, per-generation **MobileGlues** tuning presets (`MaliRendererAdvisor` in `MaliGpuTuning.kt`), **Kopper / Zink** system-driver Vulkan environment overrides (`POJAV_ZINK_PREFER_SYSTEM_DRIVER`, lazy descriptors, single-file Mesa shader disk cache), and **Panfrost** support on devices with `/dev/dri` kernel support.
   - Ships native C/JNI fixes tailored for heterogeneous mobile SoCs:
     - **big.LITTLE CPU Affinity (`bigcoreaffinity.c`):** Binds game threads across all performance/prime cores (`>= 70%` of maximum core frequency, or custom `APEX_BIGCORE_MASK`) rather than pinning to a single core.
     - **EGL & Surface Wait Fixes (`gl_bridge.c`, `egl_bridge.c`):** Automatic 24-bit → 16-bit depth fallback for older Mali/ANGLE configurations, bounded surface polling (`APEX_SURFACE_WAIT_MS`), and Panfrost single-file Mesa shader cache (`MESA_DISK_CACHE_SINGLE_FILE`).

2. **Slim Installer, On-Demand Runtimes**
   - Decouples heavy Java 8, 17, 21, and 25 runtime archives from the APK (`scripts/generate_runtimes_manifest.py` and the `runtimes-v1` GitHub Release).
   - `JreRuntimeDownloader` fetches [`runtimes-manifest.json`](https://github.com/kaito65452/Apex-Launcher/releases/download/runtimes-v1/runtimes-manifest.json), downloads only the universal package and target ABI archive (`arm`, `arm64`, `x86`, `x86_64`) needed by the selected Minecraft version, and verifies **SHA-256** checksums before extraction.
   - CI enforces slim APK builds via `enforce_slim_apk` in `.github/workflows/apex-ci-layered.yml`.

3. **Expressive Gray & Crimson Identity**
   - Built with **Jetpack Compose** (`composeBom 2026.11.01`) and **Material 3 Expressive** (`material3 1.5.0`) following [`DESIGN_RULES.md`](DESIGN_RULES.md).
   - Adaptive `ApexNavigationShell` switches cleanly between a bottom `NavigationBar` on compact portrait screens and a side `NavigationRail` on medium/expanded displays with edge-to-edge `safeDrawing` window insets.
   - Default `APEX_CRIMSON` theme pairs neutral Charcoal Gray surfaces (`#121214`–`#36343A`, `#18181B` brand backdrop) with Dark Crimson accents (`#9E1B32` / `#8E0E24`), with full light/dark parity and optional Android 12+ Material You `DYNAMIC` color support.

4. **Player-Owned Convenience & Community**
   - **Flexible Profile Avatars (`ApexProfileManager`):** Choose between your Minecraft skin avatar, an optional **Google OAuth 2.0 PKCE** loopback sign-in profile photo (`GoogleOAuthRepository`), or a local image selected via the Android Photo Picker (`PickVisualMedia`).
   - **Google Drive World Backups (`GoogleDriveBackupRepository`, `WorldBackupManager`):** Optional resumable chunked backup and restore of Minecraft world archives restricted strictly to the `drive.file` scope (accessing only files created by Apex Launcher).
   - **Read-Only Discord Community News (`DiscordNewsCard`):** Surfaces community announcements directly inside the Home screen via an external cached JSON relay (`DISCORD_NEWS_URL`; see [`templates/discord-news-worker/`](templates/discord-news-worker/README.md)) with **zero Discord Bot Tokens embedded in the APK**.

5. **Open-Source Attribution**
   - Apex Launcher stands on the shoulders of [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2) (MovTery & contributors), [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher), [**MobileGlues**](https://github.com/MobileGL-Dev/MobileGlues), [**Mesa / Kopper Zink / Panfrost**](https://mesa3d.org/), and the broader GPLv3 mobile Minecraft community.

---

## Downloads & Releases

Pre-built APKs and on-demand Java runtime manifests are published on the [**Apex Launcher Releases**](https://github.com/kaito65452/Apex-Launcher/releases) page:

- **Launcher APKs:** Available as universal (`all`) or per-ABI (`arm64`, `arm`, `x86_64`, `x86`) builds.
- **On-Demand Java Runtimes (`runtimes-v1`):** Managed automatically inside the app via `runtimes-manifest.json`.

---

## Build Instructions (For Developers)

> The following instructions are for developers who want to build or contribute to Apex Launcher locally.

### Requirements

- **Android Studio** (recent stable supporting AGP `9.3.0`) or Gradle CLI
- **JDK 21** (required for AGP `9.3.0` / Gradle build)
- **Android SDK:**
  - `minSdk`: **26** (Android 8.0)
  - `targetSdk`: **34** (Android 14)
  - `compileSdk`: **37** (`minorApiLevel = 2`)
- **Android NDK:** `25.2.9519653` (or `27.0.12077973` in CI)
- **Rust toolchain** (`stable`) with Android targets (`aarch64-linux-android`, `armv7-linux-androideabi`, `i686-linux-android`, `x86_64-linux-android`) and `cargo-ndk` (required for `PetLib/rust`)

### Setup & Build Steps

1. **Clone the repository with submodules:**
   ```bash
   git clone --recursive https://github.com/kaito65452/Apex-Launcher.git
   cd Apex-Launcher
   ```

2. **Generate local `.env` configuration:**
   ```bash
   python3 scripts/setup_keys.py --generate-missing
   ```
   Review [`.env.example`](.env.example) for optional integration variables (`OAUTH_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_ID`, `CURSEFORGE_API_KEY`, `DISCORD_NEWS_URL`, `DISCORD_INVITE_URL`, `RUNTIME_MANIFEST_URL`). Never commit `.env` or `.jks` keystores to Git.

3. **Build & verify locally:**
   ```bash
   # Build Debug APK (all ABIs, or pass -Darch=arm64 for arm64-v8a only)
   ./gradlew :ZalithLauncher:assembleDebug

   # Run Design Rules & Android Lint checks
   ./gradlew :ZalithLauncher:detektDesign :ZalithLauncher:lintDebug
   ```

### GitHub Actions Workflows

- [`.github/workflows/apex-ci-layered.yml`](.github/workflows/apex-ci-layered.yml) — Secret guard, manifest validation, `detektDesign`, `lintDebug`, unit tests, and slim APK verification.
- [`.github/workflows/build.yml`](.github/workflows/build.yml) / [`release_ci.yml`](.github/workflows/release_ci.yml) — Multi-architecture (`all`, `arm`, `arm64`, `x86`, `x86_64`) Debug & Release APK builds.
- [`.github/workflows/apex-runtimes-release.yml`](.github/workflows/apex-runtimes-release.yml) — Generates and publishes `runtimes-manifest.json` and decoupled Java 8/17/21/25 runtime archives.
- [`.github/workflows/apex-generate-keystore.yml`](.github/workflows/apex-generate-keystore.yml) — Generates base64 release keystore credentials for CI signing.

---

## License & Upstream Attribution

This project is licensed under the **[GPL-3.0 license](LICENSE)**.

### Upstream Attribution & GPLv3 Section 7 Terms

Apex Launcher is a derivative work of **Zalith Launcher 2** (`Copyright (C) 2025-2026 MovTery and contributors`). In accordance with **GPL-3.0** and upstream Zalith Launcher 2 Section 7 terms:

1. **Distinct Branding (GPLv3, 7(c)):** Modified versions must clearly distinguish their name and version from upstream Zalith Launcher (`ZalithLauncher` / `ZL`) and identify themselves as unofficial modified/derivative versions. Apex Launcher configures its distinct branding in [`ZalithLauncher/gradle.properties`](ZalithLauncher/gradle.properties) (`Apex Launcher`, `.apex` application ID suffix).
2. **Copyright Preservation (GPLv3, 7(b)):** All upstream copyright notices and license headers are preserved across source files and documentation.
3. **Proprietary Legal Documents Exclusion:** Upstream Zalith Launcher 2's User Agreement and Privacy Policy (`legal-docs`) are proprietary documents not covered by the GPL-3.0 license. Fork/community builds without `LEGAL_DOCS_TOKEN` do not bundle them and skip that upstream consent screen.

- Upstream project: [ZalithLauncher/ZalithLauncher2](https://github.com/ZalithLauncher/ZalithLauncher2)
- Upstream author sponsorship (MovTery): [Afdian](https://afdian.com/a/MovTery)

---

## Open Source Libraries and Licenses

This software uses the following open source libraries:

| Library                               | Copyright                                                                                                     | License              | Official Link                                                                      |
|---------------------------------------|---------------------------------------------------------------------------------------------------------------|----------------------|------------------------------------------------------------------------------------|
| androidx-appcompat                    | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Link↗](https://developer.android.com/jetpack/androidx/releases/appcompat)         |
| androidx-constraintlayout-compose     | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Link↗](https://developer.android.com/develop/ui/compose/layouts/constraintlayout) |
| androidx-webkit                       | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Link↗](https://developer.android.com/jetpack/androidx/releases/webkit)            |
| ANGLE                                 | Copyright 2018 The ANGLE Project Authors                                                                      | BSD 3-Clause License | [Link↗](http://angleproject.org/)                                                  |
| Apache Commons Codec                  | -                                                                                                             | Apache 2.0           | [Link↗](https://commons.apache.org/proper/commons-codec)                           |
| Apache Commons Compress               | -                                                                                                             | Apache 2.0           | [Link↗](https://commons.apache.org/proper/commons-compress)                        |
| Apache Commons IO                     | -                                                                                                             | Apache 2.0           | [Link↗](https://commons.apache.org/proper/commons-io)                              |
| ByteHook                              | Copyright © 2020-2024 ByteDance, Inc.                                                                         | MIT License          | [Link↗](https://github.com/bytedance/bhook)                                        |
| BuildKeys                             | Copyright © 2026 MovTery                                                                                      | Apache 2.0           | [Link↗](https://github.com/MovTery/BuildKeys)                                      |
| Coil Compose                          | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [Link↗](https://github.com/coil-kt/coil)                                           |
| Coil Gifs                             | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [Link↗](https://github.com/coil-kt/coil)                                           |
| Coil SVG                              | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [Link↗](https://github.com/coil-kt/coil)                                           |
| Fishnet                               | Copyright © 2025 Kyant                                                                                        | Apache 2.0           | [Link↗](https://github.com/Kyant0/Fishnet)                                         |
| gl4es_extra_extra                     | Copyright © 2016-2018 Sebastien Chevalier; Copyright (c) 2013-2016 Ryan Hileman                               | MIT License          | [Link↗](https://github.com/PojavLauncherTeam/gl4es_extra_extra)                    |
| Gson                                  | Copyright © 2008 Google Inc.                                                                                  | Apache 2.0           | [Link↗](https://github.com/google/gson)                                            |
| kotlinx.coroutines                    | Copyright © 2000-2020 JetBrains s.r.o.                                                                        | Apache 2.0           | [Link↗](https://github.com/Kotlin/kotlinx.coroutines)                              |
| ktor-client-content-negotiation       | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Link↗](https://ktor.io)                                                           |
| ktor-client-core                      | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Link↗](https://ktor.io)                                                           |
| ktor-client-okhttp                    | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Link↗](https://ktor.io)                                                           |
| ktor-http                             | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Link↗](https://ktor.io)                                                           |
| ktor-serialization-kotlinx-json       | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Link↗](https://ktor.io)                                                           |
| LWJGL - Lightweight Java Game Library | Copyright © 2012-present Lightweight Java Game Library All rights reserved.                                   | BSD 3-Clause License | [Link↗](https://github.com/LWJGL/lwjgl3)                                           |
| material-color-utilities              | Copyright 2021 Google LLC                                                                                     | Apache 2.0           | [Link↗](https://github.com/material-foundation/material-color-utilities)           |
| Maven Artifact                        | Copyright © The Apache Software Foundation                                                                    | Apache 2.0           | [Link↗](https://github.com/apache/maven/tree/maven-3.9.9/maven-artifact)           |
| Media3                                | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Link↗](https://developer.android.com/jetpack/androidx/releases/media3)            |
| Mesa                                  | Copyright © The Mesa Authors                                                                                  | MIT License          | [Link↗](https://mesa3d.org/)                                                       |
| MobileGlues                           | Copyright © 2025-2026 MobileGL-Dev                                                                           | LGPL-2.1 License     | [Link↗](https://github.com/MobileGL-Dev/MobileGlues)                             |
| MMKV                                  | Copyright © 2018 THL A29 Limited, a Tencent company.                                                          | BSD 3-Clause License | [Link↗](https://github.com/Tencent/MMKV)                                           |
| Navigation 3                          | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Link↗](https://developer.android.com/jetpack/androidx/releases/navigation3)       |
| NG-GL4ES                              | Copyright © 2016-2018 Sebastien Chevalier; Copyright © 2013-2016 Ryan Hileman; Copyright (c) 2025-2026 BZLZHH | MIT License          | [Link↗](https://github.com/BZLZHH/NG-GL4ES)                                        |
| OkHttp                                | Copyright © 2019 Square, Inc.                                                                                 | Apache 2.0           | [Link↗](https://github.com/square/okhttp)                                          |
| Okio                                  | Copyright © 2013 Square, Inc.                                                                                 | Apache 2.0           | [Link↗](https://square.github.io/okio/)                                            |
| OpenNBT                               | Copyright © 2013-2021 Steveice10.                                                                             | MIT License          | [Link↗](https://github.com/GeyserMC/OpenNBT)                                       |
| Process Phoenix                       | Copyright © 2015 Jake Wharton                                                                                 | Apache 2.0           | [Link↗](https://github.com/JakeWharton/ProcessPhoenix)                             |
| proxy-client-android                  | -                                                                                                             | LGPL-3.0 License     | [Link↗](https://github.com/TouchController/TouchController)                        |
| Reorderable                           | Copyright © 2023 Calvin Liang                                                                                 | Apache 2.0           | [Link↗](https://github.com/Calvin-LL/Reorderable)                                  |
| sdl2-compat                           | Copyright (C) 2026 Sam Lantinga <slouken@libsdl.org>                                                          | Zlib License         | [Link↗](https://github.com/libsdl-org/sdl2-compat)                                 |
| SDL3                                  | Copyright (C) 1997-2026 Sam Lantinga <slouken@libsdl.org>                                                     | Zlib License         | [Link↗](https://github.com/libsdl-org/SDL)                                         |
| SimpleFPEWrapper                      | Copyright © 2026 MobileGL-Dev                                                                                | LGPL-3.0 License     | [Link↗](https://github.com/MobileGL-Dev/SimpleFPEWrapper)                        |
| sora-editor                           | Copyright (C) 2020-2026  Rosemoe                                                                              | LGPL-2.1 License     | [Link↗](https://github.com/Rosemoe/sora-editor)                                    |
| StringFog                             | Copyright © 2016-2023, Megatron King                                                                          | Apache 2.0           | [Link↗](https://github.com/MegatronKing/StringFog)                                 |
| tm4e (TextMate for Eclipse)           | Copyright © Eclipse Foundation                                                                                | EPL-2.0 License      | [Link↗](https://github.com/eclipse-tm4e/tm4e)                                      |
| XZ for Java                           | Copyright © The XZ for Java authors and contributors                                                          | 0BSD License         | [Link↗](https://tukaani.org/xz/java.html)                                          |
