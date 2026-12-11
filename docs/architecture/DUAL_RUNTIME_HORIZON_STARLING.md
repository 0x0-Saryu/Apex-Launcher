# Dual-Runtime Architecture: Java JVM + Horizon Rust (Starling Android Layer)

> **Goal:** Combine Apex Launcher's existing JVM/Pojav backend (full Java mod compatibility) with a native Rust runtime built from upstream [`horizon-rust/horizon`](https://gitlab.com/horizon-rust/horizon), importing **only** the Android platform/performance optimizations from [`starling-client/starling`](https://github.com/starling-client/starling).

---

## 1. Upstream Boundaries & Provenance

| Component | Source Repository | License | What Apex Incorporates | What Apex Excludes |
|---|---|---|---|---|
| **Core Rust Engine** | [`horizon-rust/horizon`](https://gitlab.com/horizon-rust/horizon) | MIT | Minecraft 26.3 Rust game engine, `horizon-prepare`, vanilla world/protocol parity, `.hmod` (Wasm) runtime, `horizon-server` | Horizon's standalone desktop launcher UI |
| **Android Optimization Layer** | [`starling-client/starling`](https://github.com/starling-client/starling) | MIT | `crates/horizon-android` NDK glue, Android Vulkan swapchain/surface lifecycle, AAudio backend, Android input/keyboard/clipboard/vibration hooks, boot-fast & diagnostics thread fixes | Starling's standalone launcher UI, branding, telemetry, and account UI |
| **Java Edition Backend** | `Apex-Launcher` (`ZalithLauncher`) | GPL-3.0 | Existing JRE 8/17/21/25, LWJGL 3.3.3/3.4.1, MobileGlues v2.0.1.1, NG-GL4ES 0.4.5, Kopper/Zink + PanVK | — |

> **Licensing note:** Horizon and Starling are MIT-licensed; Apex Launcher is GPL-3.0 (with `APEX_LICENSE.md` Section 7 terms). MIT code can be statically/dynamically linked into GPL-3.0 builds provided all MIT copyright notices and `THIRD_PARTY_NOTICES.md` attributions are preserved.

---

## 2. Why Cherry-Pick Only Android Optimizations from Starling

Using `horizon-rust/horizon` as the canonical upstream engine while extracting only Android-specific fixes from `starling-client/starling` prevents divergence:
1. **Clean Upstream Sync:** Game mechanics, protocol updates, and the 281 vanilla differential test harnesses stay synchronized with `horizon-rust/horizon`.
2. **Focused Android Layer:** Only Android-native requirements are adapted from Starling:
   - `ANativeWindow` / Vulkan WSI surface recreation handling (orientation, split-screen, background/foreground).
   - AAudio low-latency sound output & Android IME/clipboard/haptic bridges.
   - 64-bit (`arm64-v8a`) sandboxed `.hmod` (Wasm) execution and Android TLS/keystore integration.
   - `boot-fast` startup sequencing and non-blocking diagnostics threading.
3. **Unified Apex UI & Controls:** Touch control layouts (`LayerController` / `InputMap`), Material 3 Expressive screens, Microsoft OAuth accounts (Java JVM mode), and Google Drive backups remain 100% native to Apex Launcher.

---

## 3. Runtime Selection & Fallback Rules

Every game profile (`VersionConfig`) gains a `RuntimeMode`:

| Mode | When Selected | Execution Path |
|---|---|---|
| `JAVA_JVM` (Default for modded) | Versions `< 26.3`, or any profile with Fabric / Forge / NeoForge / Quilt / Java `.jar` mods | Existing `GameLauncher` -> `VMLauncher` -> `libpojavexec.so` + selected GL/Vulkan renderer |
| `HORIZON_RUST` | Minecraft `26.3+` vanilla, data/resource packs, or `.hmod` Wasm mods | `HorizonLauncher` -> `libhorizon_android.so` (Vulkan) with shared saves & Apex touch/input bridge |
| `AUTO` | User-selectable smart mode | Uses `HORIZON_RUST` if version `>= 26.3`, `arm64-v8a`, Vulkan supported, and no Java mod loader is present; otherwise `JAVA_JVM` |

### Safety Guardrails
- **Modloader Protection:** If a profile enables Fabric, Forge, NeoForge, or Quilt, `AUTO` never routes to Rust (preventing silent mod loading failures).
- **Online-Mode Server Guard:** Horizon upstream cannot perform full Java authlib online-mode session joins yet; full Microsoft Account (MSA) OAuth online-mode server authentication applies in `JAVA_JVM` mode, while profiles targeting online-mode Java servers warn or route through `JAVA_JVM` instead of `HORIZON_RUST`.
- **Shared Save Isolation:** Both runtimes point `.minecraft/saves` and `resourcepacks` to the same version directory, with an automatic pre-upgrade zip snapshot before Horizon opens an older world.

---

## 4. Android Native Integration & Mali Vulkan Path

When running `HORIZON_RUST` on Android:
1. **Preparation (`horizon-prepare`):** Uses Apex's already-downloaded `26.3` client JAR and on-demand JRE 25 once to extract/compile local assets on-device (no copyrighted assets shipped in the APK).
2. **Mali Vulkan Driver Routing:**
   - **Valhall / 5th-Gen (stock Vulkan 1.1–1.3):** Runs directly on system `libvulkan.so` or rootless **PanVK** (`PAN_I_WANT_A_BROKEN_VULKAN_DRIVER=1`, `MESA_DISK_CACHE_DATABASE=1`) via `liblinkerhook.so`.
   - **Midgard / unsupported Vulkan:** Automatically falls back to `JAVA_JVM` + **MobileGlues v2.0.1.1**.
3. **CPU Thread Pinning:** Applies `bigcore_set_affinity_once()` (`APEX_BIGCORE_ENABLE=1`) to the Horizon render thread to avoid CFS scheduling onto LITTLE cores.
