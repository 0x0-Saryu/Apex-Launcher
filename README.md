<p align="center">
  <img src="images/apex_logo.png" alt="Apex Launcher" width="128" />
</p>

# Apex Launcher

[![CI](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml/badge.svg)](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml)
[![Release](https://img.shields.io/github/v/release/kaito65452/Apex-Launcher)](https://github.com/kaito65452/Apex-Launcher/releases)
[![Downloads](https://img.shields.io/github/downloads/kaito65452/Apex-Launcher/total)](https://github.com/kaito65452/Apex-Launcher/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

[English](README.md) | [English (US)](README_EN_US.md) | [繁體中文](README_ZH_TW.md) | [Bahasa Indonesia](README_ID.md)

> [!WARNING]
> **Before Reporting a Crash:** If Minecraft exits with **exit code `0`** or a normal Java/mod exit (such as incompatible mods, missing dependencies, duplicate mods, or configuration errors), please inspect your `latest.log` or ask an AI assistant first.
> Only open a [**GitHub Issue**](https://github.com/apex-launcher-dev/Apex-Launcher/issues) or email **`apexdevlauncher@gmail.com`** when you encounter a sudden native **`SIGSEGV`**, fatal native error, or unrecoverable **fatal crash**. Reports are handled during working hours and may take **1 week up to 1 month** at the latest.

> [!IMPORTANT]
> **Apex Launcher** is an independent, unofficial derivative fork of [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2) (by MovTery and contributors), built on [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher/tree/v3_openjdk/app_pojavlauncher/src/main/jni)'s core under **GPL-3.0**.

**Apex Launcher** is a *Minecraft: Java Edition* launcher for Android, designed with **Jetpack Compose** and **Material 3 Expressive** to deliver first-class support for ARM Mali GPUs and a streamlined, lightweight install experience.

---

## Vision & Philosophy

### Vision
Make *Minecraft: Java Edition* on Android fast, stable, and visually cohesive on **real-world ARM Mali devices** — not only Snapdragon flagships — without shipping a bloated APK.

### Core Pillars

1. **Mali-First Hardware Support**
   - Detects GPU vendor, ARM Mali generation (`Midgard`, `Bifrost`, `Valhall`, `5th Gen` Immortalis/Mali), and Vulkan driver capabilities automatically (`GpuInfo`, `VulkanCapabilities`).
   - Applies non-destructive, per-generation **MobileGlues** presets, **Kopper / Zink** Vulkan overrides, and **Panfrost** support where kernel `/dev/dri` is available.
   - Includes native C/JNI improvements for mobile SoCs: big.LITTLE multi-core performance affinity (`bigcoreaffinity.c`), 24-bit → 16-bit EGL depth fallback (`gl_bridge.c`), and bounded surface polling.

2. **Slim APK, On-Demand Java**
   - Removes bundled Java 8, 17, 21, and 25 archives from the APK (`runtimes-v1`).
   - Downloads and verifies (`SHA-256`) only the Java runtime and ABI archive needed for the selected Minecraft version on first launch or game install.

3. **Expressive Gray & Crimson Design**
   - Built with Material 3 Expressive adaptive navigation (`NavigationBar` on compact screens, `NavigationRail` on wide screens) and edge-to-edge window insets.
   - Charcoal Gray neutral surfaces paired with Dark Crimson accents, with full light/dark polarity and optional Android 12+ Material You dynamic color.

4. **Player Identity & World Backups**
   - Supports Minecraft skin avatars, optional **Google OAuth 2.0 PKCE** profile photos, or local custom photos via Android Photo Picker.
   - Supports optional resumable **Google Drive** world backups and restores scoped strictly to `drive.file`.

---

## Downloads

Pre-built APKs and on-demand Java runtime assets are available on [**Releases**](https://github.com/kaito65452/Apex-Launcher/releases).

---

## Build From Source

- **Requirements:** JDK 21, Android SDK (`minSdk 26`, `targetSdk 34`, `compileSdk 37`), Android NDK (`25.2.9519653`), and Rust (`stable` + `cargo-ndk` for `PetLib/rust`).

```bash
git clone --recursive https://github.com/kaito65452/Apex-Launcher.git
cd Apex-Launcher
./gradlew :ZalithLauncher:assembleDebug
```

See [`.env.example`](.env.example) if you want to supply local OAuth client IDs or build signing settings in `.env` (never commit `.env` or `.jks` keystores).

---

## License & Attribution

Licensed under **[GPL-3.0](LICENSE)**.

In accordance with **GPL-3.0** and Zalith Launcher 2 Section 7 terms:
- **Distinct Identity:** Configured as `Apex Launcher` (`.apex` application ID suffix) to distinguish it clearly from upstream Zalith Launcher 2.
- **Copyright Preservation:** All upstream copyright notices are preserved.
- **Legal Docs Exclusion:** Upstream proprietary `legal-docs` are excluded from fork builds without `LEGAL_DOCS_TOKEN`.

### Open Source Credits
- Upstream: [**ZalithLauncher/ZalithLauncher2**](https://github.com/ZalithLauncher/ZalithLauncher2), [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher)
- Renderers & Native Bridges: [**MobileGlues**](https://github.com/MobileGL-Dev/MobileGlues), [**NG-GL4ES**](https://github.com/BZLZHH/NG-GL4ES), [**SimpleFPEWrapper**](https://github.com/MobileGL-Dev/SimpleFPEWrapper), [**Mesa**](https://mesa3d.org/), [**ANGLE**](http://angleproject.org/), [**SDL3**](https://github.com/libsdl-org/SDL), [**ByteHook**](https://github.com/bytedance/bhook)
- Android & Networking: Jetpack Compose, Material 3, Navigation 3, Coil, Ktor, OkHttp, Okio, MMKV, OpenNBT, Sora Editor
