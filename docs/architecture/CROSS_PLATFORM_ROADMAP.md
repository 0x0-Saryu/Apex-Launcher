# Apex Launcher Cross-Platform Ecosystem & Next-Gen Roadmap

> **Vision:** Deliver a unified, dual-runtime Minecraft launcher spanning **Android** and **Desktop** (Windows, Linux, macOS)—pairing full Java Edition mod compatibility with native Rust performance (`horizon-rust/horizon`) and hardware-tuned ARM Mali graphics.

---

## 1. Cross-Platform Support Matrix

| Platform | Architecture / Target | Graphics Stack | Runtime Engines |
|---|---|---|---|
| **Android** (API 26+) | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | **MobileGlues v2.0.1.1**, NG-GL4ES 0.4.5, **Kopper/Zink + PanVK** (`/dev/mali0`), Panfrost (`/dev/dri`), native Vulkan | **Dual Runtime:** Java JVM (`JRE 8/17/21/25`) + Horizon Rust Android layer (`arm64-v8a` from `starling-client/starling`) |
| **Windows** (Desktop Edition) | `x86_64`, `ARM64` | Native OpenGL & Vulkan | **Dual Runtime:** Java JVM + upstream `horizon-rust/horizon` (Prism Launcher fork) |
| **Linux** (Desktop Edition) | `x86_64`, `aarch64` (AppImage / Flatpak) | Mesa / Vulkan / OpenGL | **Dual Runtime:** Java JVM + upstream `horizon-rust/horizon` (Prism Launcher fork) |
| **macOS** (Desktop Edition) | Apple Silicon (`arm64`) | Metal / MoltenVK (Vulkan) | **Dual Runtime:** Java JVM + upstream `horizon-rust/horizon` (Prism Launcher fork) |

---

## 2. Four Core Pillars Beyond Single-Runtime Launchers

### A. Dual Runtime Without Breaking Java Mods
Single-runtime Rust migrations—such as [Nux Launcher](https://www.nuxlauncher.site/)'s move from Nux v1 (Java, discontinued Dec 2026) to Nux v2 (Rust-only, targeted Jan–Feb 2027)—require players to give up Java `.jar` mods. **Apex Launcher** avoids that trade-off:
1. **Java Edition Runtime (`1.7.2 – 26.x`):** Full Fabric, Forge, NeoForge, Quilt, Sodium, Iris, Create, and modpack support with on-demand SHA-256 verified JREs (`runtimes-v1`).
2. **Horizon Rust Runtime (`26.3+`):** Upstream [`horizon-rust/horizon`](https://gitlab.com/horizon-rust/horizon) paired on Android strictly with [`starling-client/starling`](https://github.com/starling-client/starling) Android/Vulkan optimizations—delivering zero-GC native gameplay for vanilla, data packs, and `.hmod` Wasm mods.

### B. First-Class ARM Mali Hardware Engineering
Mid-range and flagship Mali/Immortalis SoCs receive generation-aware optimization out of the box:
- **Render-Thread Affinity:** `bigcore_set_affinity_once()` pins GLFW and SDL3 render threads onto Prime/Performance CPU cores (`APEX_BIGCORE_ENABLE=1`).
- **MobileGlues v2.0.1.1 + Mali Presets:** Storage-scaled GLSL shader caches (`48–256 MiB`), disabled Midgard/Bifrost timer-query sync stalls, Valhall `native`-before-`unroll` multidraw ordering, and bounded surface teardown (`APEX_SURFACE_WAIT_MS`).
- **PanVK & Panfrost:** Rootless Vulkan `1.3–1.4` over `/dev/mali0` (`liblinkerhook`) with `MESA_NO_ERROR=1` and `MESA_DISK_CACHE_DATABASE=1`.

### C. Unified Cross-Device Continuity
- **Shared World Format & Google Drive Sync:** Both Android and **Apex Launcher Desktop Edition** (Prism Launcher `GPL-3.0` fork) share the `ApexLauncherBackups` `drive.file` backup archive layout so worlds travel seamlessly between phone and PC.
- **Unified Brand & Identity:** Material 3 Expressive Charcoal Gray + Dark Crimson (`#9E1B32`) UI on Android, mirrored by a Qt6 Charcoal/Crimson theme on Desktop.

### D. Open Ecosystem & Verifiable Supply Chain
- **GPL-3.0 + Section 7 (`APEX_LICENSE.md`)** across Android and Desktop, preserving MIT notices for Horizon/Starling and LGPL-2.1/MIT credits for MobileGlues and NG-GL4ES.
- Automated CI gates (`apex-ci-layered.yml`, `renderer-mali-quick-test.yml`) verifying `renderer-libs.sha256` and ARM Mali architecture matrices.

---

## 3. Ecosystem Landscape Snapshot

| Capability | Legacy Java-Only Launchers | Rust-Only Mobile Launchers (e.g., Nux v2 Target) | **Apex Launcher (Android + Desktop)** |
|---|---|---|---|
| Supported OS Targets | Android only | Android only | **Android + Windows + Linux + macOS** |
| Java Mods (Fabric/Forge/NeoForge) | Yes | No | **Yes (Full Java JVM)** |
| Native Rust Engine (Zero JVM GC) | No | Yes | **Yes (Horizon + Starling Android layer)** |
| ARM Mali Generation Tuning | Basic / Manual | Unspecified | **Midgard / Bifrost / Valhall / 5th-Gen + PanVK** |
| Online Microsoft Auth | Yes | Offline / WIP upstream | **Full MSA OAuth on Java JVM** *(Horizon Rust follows upstream offline/auth status)* |
| Cloud Save Sync Across Devices | No | No | **Google Drive (`drive.file`)** |

---

## 4. Phased Delivery Milestones

1. **Phase 1 (Current):** Ship MobileGlues v2.0.1.1, verified binary provenance, big.LITTLE render-thread pinning, and per-generation Mali optimizations across all renderers.
2. **Phase 2 (Dual Runtime on Android):** Integrate `horizon-rust/horizon` + `starling-client/starling` Android optimization crates behind a per-profile `RuntimeMode` (`JAVA_JVM` / `HORIZON_RUST` / `AUTO`).
3. **Phase 3 (Desktop Edition & Sync):** Launch `Apex-Launcher-Desktop` (Prism Launcher fork) with dual JVM/Horizon profiles and shared `ApexLauncherBackups` Drive sync across desktop and mobile.
