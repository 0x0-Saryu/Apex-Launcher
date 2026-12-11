# Apex Launcher Desktop Edition (Prism Launcher Fork Plan)

> **Goal:** Deliver a desktop companion to Apex Launcher Android by forking **Prism Launcher** (`C++` / `Qt6`, `GPL-3.0`) with Dual-Runtime support (Java JVM + `horizon-rust/horizon`) and cross-device world sync.

---

## 1. Why Prism Launcher Is the Ideal Base

1. **GPL-3.0 License Alignment:** Prism Launcher is licensed under **GPL-3.0**, matching Apex Launcher (`LICENSE` + `APEX_LICENSE.md` Section 7). Code, asset schemas, and brand guidelines can share a unified license posture.
2. **Battle-Tested Desktop Core:** Prism already solves multi-instance isolation, Microsoft/offline accounts, Modrinth & CurseForge modpack downloads, Java runtime detection, and native packaging for **Windows (x64/ARM64)**, **Linux (AppImage/Flatpak/x86_64/aarch64)**, and **macOS (Apple Silicon/Universal)**.
3. **Lightweight Footprint:** Native Qt6 UI avoids Electron RAM bloat, leaving system memory free for Minecraft and Horizon.

---

## 2. Apex Desktop Edition Differentiators

| Area | Upstream Prism Launcher | Apex Launcher Desktop Edition |
|---|---|---|
| **Visual Identity** | Default Prism themes | **Charcoal Gray + Dark Crimson (`#9E1B32` / `#8E0E24`)** Qt6 Fusion/QSS theme matching Apex Android |
| **Runtime Engines** | Java JVM only | **Dual Runtime:** Java JVM (any version/modloader) + native [`horizon-rust/horizon`](https://gitlab.com/horizon-rust/horizon) (`26.3+` client & `horizon-server`) |
| **Cloud World Sync** | Local saves only | Optional **Google Drive (`drive.file`)** sync via dedicated Desktop loopback OAuth (`http://127.0.0.1:<port>` + PKCE) sharing the `ApexLauncherBackups` archive layout |
| **Profile Portability** | `.mrpack` / `.zip` | Cross-device instance export (resource packs, data packs, worlds, and `.hmod` metadata) compatible with Apex Android |
| **Agent / CLI Tooling** | CLI launch flags | Built-in exposure of Horizon's `horizon-ctl` / `horizon-ctl mcp` alongside standard Prism `--launch` |

---

## 3. Dual-Runtime Architecture on Desktop

1. **Instance Type Flag (`instance.cfg`):**
   - `RuntimeEngine=java` (default for modded & legacy versions `< 26.3`)
   - `RuntimeEngine=horizon` (available for `26.3+` on Vulkan-capable Windows/Linux or Apple Silicon macOS)
2. **Shared Asset Pipeline:**
   - Prism downloads vanilla `26.3` assets and JARs once.
   - `horizon-prepare` (from `horizon-rust/horizon`) builds Horizon's local data cache from those verified files.
3. **Save Safety & Desktop Google Drive OAuth:**
   - Before switching an existing Java world to Horizon or vice versa, Desktop Edition triggers a local snapshot + optional upload to `ApexLauncherBackups`.
   - Google Drive sync in the C++/Qt6 Desktop Edition **must use a dedicated Google OAuth Desktop App Client ID** with a local loopback redirect (`http://127.0.0.1:<port>`) and PKCE—never reusing the Android OAuth Client ID (avoiding Android vs. Desktop installed-app `client_secret` constraints)—while keeping strict `drive.file` scope and compatible `ApexLauncherBackups` archives.

---

## 4. Branding & GPL-3.0 Section 7 Compliance

Per `APEX_LICENSE.md` and Prism Launcher's trademark guidelines:
- Fork repository name: `Apex-Launcher-Desktop` (distinct binary name `apex-launcher-desktop`, distinct application ID, distinct icons `apex_logo.png`).
- Retain all upstream **Prism Launcher**, **MultiMC**, and **Horizon** copyright headers and license notices in `COPYING.md` / About dialog.
