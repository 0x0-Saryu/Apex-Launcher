# ARM Mali Performance Engineering Guide

> **Objective:** Eliminate stutter, CPU draw-call amplification, shader recompilation hitches, and thread-migration drops across ARM Mali (`Midgard`, `Bifrost`, `Valhall`, `5th-Gen / Immortalis`) in Apex Launcher.

---

## 1. Root Causes of Mali Performance Drops on Android

ARM Mali GPUs use **Tile-Based Deferred Rendering (TBDR)** paired with **big.LITTLE / DynamIQ** mobile CPUs and **unified system memory**:

1. **Idle / Unpinned Render Thread Migration (`bigcoreaffinity.c`):**
   - When the GL/Vulkan render thread blocks briefly on Mali tile/fence completion, Linux CFS often wakes it on a LITTLE core (`Cortex-A55`/`A520`), slashing draw-call submission throughput.
   - *Fix in Apex:* Fixed the `sched_setaffinity` buffer-size bug (`CPU_SETSIZE` bit count passed instead of `sizeof(cpu_set_t)` bytes) and wired one-shot `bigcore_set_affinity_once()` directly into **both** `pojavMakeCurrent()` (`egl_bridge.c`) and SDL3 window creation (`sdl_hook.c`) whenever `APEX_BIGCORE_ENABLE=1`.

2. **MobileGlues Default Settings Not Applied Outside First-Run (`GameLauncher.kt`):**
   - Previously, `MaliRendererAdvisor.applyMobileGluesPreset()` only ran once if `RendererSettings.renderer` was empty, and `applyMaliLaunchEnv()` only configured Zink/PanVK. Existing users or renderer switchers stayed on unoptimized MobileGlues defaults (`maxGlslCacheSize=32`, `enableExtTimerQuery=true`).
   - *Fix in Apex:* `GameLauncher.initRendererConfig()` now calls `applyMaliMobileGluesDefaultsIfUnset()` before launch whenever `maliAutoOptimize` is active, applying Mali presets without overwriting user-customized fields.

3. **Draw-Call Unrolling (`unroll`) on Valhall (`MaliGpuTuning.kt`):**
   - Putting `unroll` ahead of `native` in `multidrawOrder` turns 1 `glMultiDraw*` call with $N$ draws into $N$ JNI/driver calls ($D \times c$ CPU time; e.g. $3{,}000 \times 4\text{ }\mu\text{s} = 12\text{ ms}$ against a $16.7\text{ ms}$ 60 FPS frame budget).
   - *Fix in Apex:* Valhall `multidrawOrder` now prioritizes `multiindirect,multibasevertex,native,multiarrays,indirect,basevertex,unroll,compute`.

4. **Shader Cache Thrashing (`32 MiB` Default vs. Real Shader Packs):**
   - Shader packs and Sodium/Iris routinely compile $300\text{–}1{,}000$ programs ($\sim 50\text{–}200\text{ KiB}$ each $\Rightarrow 50\text{–}150\text{ MiB}$). A `32 MiB` limit causes eviction and in-game compile stutter.
   - *Fix in Apex:* Added `recommendedGlslCacheSizeMb(arch, availableStorageMb)` scaling with free device storage (up to `96 MiB` on Midgard to protect low-RAM devices, and up to `256 MiB` on Bifrost/Valhall/5th-Gen), clamped safely to `[-1, 512]` MiB in `MobileGluesRenderer`.

5. **TBDR Pipeline Stalls (`enableExtTimerQuery`) & Validation Overhead (`MESA_NO_ERROR`):**
   - Disabling `GL_EXT_timer_query` on Midgard/Bifrost avoids mid-frame GPU tile flush bubbles.
   - Enabling `MESA_NO_ERROR=1` on Mali Zink paths removes redundant per-call GL error checks.

6. **Surface Teardown Stalls (`APEX_SURFACE_WAIT_MS`):**
   - Tuned surface-release wait bounds per Mali generation (`100 ms` on 5th-Gen / Valhall CSF, `150 ms` on Valhall JM / Bifrost, `200 ms` on Midgard) via `maliCommonLaunchEnv()`.

---

## 2. Per-Generation Tuning Summary

| Mali Family | Recommended Daily | ANGLE Mode | Timer Query | Compute Shaders | GLSL Cache Baseline (Scaled Max) | Surface Wait |
|---|---|---|---|---|---|---|
| **Midgard** (`T6xx–T8xx`) | MobileGlues v2.0.1.1 | Force Disable (`2`) | Off | Off | `48 MiB` (`96 MiB`) | `200 ms` |
| **Bifrost** (`G31–G76`) | MobileGlues v2.0.1.1 (or PanVK exp.) | Enable When Possible (`1`) | Off | Off | `64 MiB` (`256 MiB`) | `150 ms` |
| **Valhall** (`JM v9`: `G57–G78`; `CSF v10–v11`: `G310/G510/G610/G615/G710/G715`) | MobileGlues v2.0.1.1 / PanVK | Enable When Possible (`1`) | On | Off (safe) | `96 MiB` (`256 MiB`) | `100–150 ms` |
| **5th-Gen** (`v12–v14`: `Mali-G620/G720/G625/G725/G1` & `Immortalis-G720/G925`; `Immortalis-G715` uses 5th-Gen preset) | Kopper Zink (Vulkan 1.3+) or MobileGlues | Enable When Possible (`1`) | On | On | `128 MiB` (`256 MiB`) | `100 ms` |

---

## 3. Low-RAM Unified Memory Guardrails

Because Mali GPUs allocate textures and shader buffers out of system DRAM alongside the JVM heap:
- Devices $\le 3.2\text{ GB}$ RAM cap initial JVM heap baseline at **`640 MB`** (`LOW_RAM_3GB_MALI_HEAP_MB`).
- Devices $\le 4.3\text{ GB}$ RAM cap initial JVM heap baseline at **`768 MB`** (`LOW_RAM_4GB_MALI_HEAP_MB`).
- Both remain user-editable in Game Settings for heavy modpacks.
