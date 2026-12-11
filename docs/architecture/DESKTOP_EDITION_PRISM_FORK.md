# Apex Launcher Desktop Edition (Prism Launcher Fork + GitLab Horizon Rust)

> **Goal:** Deliver **Apex Launcher Desktop Edition** by forking **Prism Launcher** (`C++` / `Qt6`, `GPL-3.0`) and integrating **only** upstream [`horizon-rust/horizon`](https://gitlab.com/horizon-rust/horizon) (`MIT`, GitLab) as the native Rust runtime—**excluding `starling-client/starling`**, which is strictly for Android.

---

## 1. Upstream Provenance & Scope Boundary

| Component | Source | License | Role on Desktop Edition |
|---|---|---|---|
| **Launcher Shell & Mod Management** | [`PrismLauncher/PrismLauncher`](https://github.com/PrismLauncher/PrismLauncher) | `GPL-3.0` | Multi-instance manager, MSA auth, Modrinth/CurseForge pack downloads, Java detection, Qt6 UI |
| **Native Rust Runtime (`26.3+`)** | [`horizon-rust/horizon`](https://gitlab.com/horizon-rust/horizon) (`fe32ec4765d9`) | `MIT` | Native Vulkan/Metal Rust client (`horizon-client`), `horizon-prepare`, `horizon-server`, `.hmod` Wasm mods, `horizon-ctl` / MCP |
| **Android Layer (Excluded)** | `starling-client/starling` | — | **Not used on Desktop** (Android-only NDK/AAudio/touch optimizations stay confined to Apex Android) |

---

## 2. Supported Desktop Platforms & Graphics Backends

| OS | Architectures | Packaging Targets | Horizon Graphics Backend |
|---|---|---|---|
| **Windows** | `x86_64`, `ARM64` | Portable `.zip`, MSI / Inno installer | Native Vulkan |
| **Linux** | `x86_64`, `aarch64` | AppImage, Flatpak, tarball | Native Vulkan (Mesa / NVIDIA / AMDVLK) |
| **macOS** | Apple Silicon (`arm64`) | `.dmg` / `.app` bundle | Metal (via Horizon's Apple Silicon renderer) |

---

## 3. Prism Launcher Integration Architecture

### A. Instance Configuration (`instance.cfg`)
Extend Prism's per-instance config keys without breaking existing Prism instances:
- `RuntimeEngine=java` *(default for all `< 26.3` and modded Fabric/Forge/NeoForge/Quilt profiles)*
- `RuntimeEngine=horizon` *(available for `26.3+` vanilla, resource/data packs, and `.hmod` Wasm mods)*
- `RuntimeEngine=auto` *(routes `26.3+` vanilla/no-Java-modloader to Horizon; falls back to Java JVM when Java mod loaders or online-mode Java auth are required)*

### B. Launch & Preparation Pipeline (C++ / Qt6 -> Horizon Rust)
1. **Asset Verification (Prism Core):** Prism downloads and SHA-1/SHA-256 verifies Minecraft `26.3` assets and client JAR, plus Java 25 (used once by `horizon-prepare`).
2. **One-Time Horizon Preparation (`HorizonPrepareTask`):** Runs `horizon-prepare` (from `horizon-rust/horizon`) against the instance's verified `26.3` client JAR to build Horizon's local cache without bundling any Mojang files.
3. **Launch Dispatch (`MinecraftInstance::createLaunchTask`):**
   - When `RuntimeEngine=java`: executes standard Prism `LaunchController` JVM launch.
   - When `RuntimeEngine=horizon`: launches `horizon-client` directly with `--game-dir`, `--saves-dir`, and optional `--hmod-dir` pointing into the instance folder, plus optional `horizon-ctl` / `horizon-ctl mcp` exposure for scripting/agent tooling.
4. **Java Modloader Guardrail:** If Fabric, Forge, NeoForge, or Quilt is enabled in `mmc-pack.json`, `auto` forces `java` and the UI disables `horizon` unless the user switches to a `.hmod`/vanilla profile.

### C. Build & Submodule Layout (`Apex-Launcher-Desktop`)
```text
Apex-Launcher-Desktop/
├── launcher/                  # Forked Prism Launcher C++/Qt6 sources (GPL-3.0)
│   ├── minecraft/launch/      # HorizonLaunchStep, HorizonPrepareTask, RuntimeEngine policy
│   └── cloud/gdrive/          # Dedicated Desktop OAuth loopback + PKCE Drive backup client
├── third_party/horizon/       # Git submodule -> https://gitlab.com/horizon-rust/horizon.git (MIT)
├── themes/apex-crimson/       # Charcoal Gray (#121214..#36343A) + Dark Crimson (#9E1B32) Qt6 QSS
├── CMakeLists.txt             # Builds Prism Qt6 + invokes cargo build --release for horizon binaries
└── COPYING.md                 # GPL-3.0 + Prism/MultiMC + Horizon MIT notices
```

---

## 4. Apex Visual Identity, Cloud World Sync & OAuth

| Area | Upstream Prism Launcher | Apex Launcher Desktop Edition |
|---|---|---|
| **Visual Identity** | Default Prism themes | **Charcoal Gray + Dark Crimson (`#9E1B32` / `#8E0E24`)** Qt6 Fusion/QSS theme matching Apex Android |
| **Cloud World Sync** | Local saves only | Optional **Google Drive (`drive.file`)** sync sharing the `ApexLauncherBackups` archive layout with Apex Android |
| **Profile Portability** | `.mrpack` / `.zip` | Cross-device export (worlds, resource/data packs, `.hmod` metadata) compatible with Apex Android |

### Desktop Google Drive OAuth Requirement
- Google Drive sync in C++/Qt6 **must use a dedicated Google OAuth Desktop App Client ID** with a local loopback redirect (`http://127.0.0.1:<port>`) and PKCE.
- **Never reuse the Android OAuth Client ID** on Desktop (Google Desktop OAuth clients handle `client_secret` differently from Android installed clients).
- Scope stays strictly limited to `https://www.googleapis.com/auth/drive.file`, managing only archives inside `ApexLauncherBackups`.
- Before switching an existing world between `java` and `horizon`, Desktop Edition creates a local snapshot and optional cloud backup.

---

## 5. Branding & License Compliance

Per `APEX_LICENSE.md` (GPL-3.0 Section 7) and Prism Launcher's trademark policy:
- Repository & binary names: `Apex-Launcher-Desktop` / `apex-launcher-desktop` (distinct application ID, settings directory, and `apex_logo.png` icon set).
- Preserve all upstream **Prism Launcher**, **MultiMC** (`GPL-3.0`), and **Horizon** (`MIT`) copyright notices in `COPYING.md` and the Qt About dialog.
