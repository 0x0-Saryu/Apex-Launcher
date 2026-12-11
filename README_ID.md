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
> **Peringatan Sebelum Mengirim Laporan Crash:** Jika Minecraft keluar dengan **kode `0`** atau kode keluar normal lainnya (misalnya **mod incompatible**, dependensi mod kurang, konflik konfigurasi, dsb.), silakan cek `latest.log` atau tanya AI terlebih dahulu.
> Hanya buka [**GitHub Issue**](https://github.com/apex-launcher-dev/Apex-Launcher/issues) atau hubungi email **`apexdevlauncher@gmail.com`** jika mengalami **`SIGSEGV` tiba-tiba**, **fatal error**, atau **fatal crash**. Laporan diproses pada jam kerja dengan estimasi waktu **1 minggu hingga paling lambat 1 bulan**.

> [!IMPORTANT]
> **Apex Launcher** adalah fork turunan independen (tidak resmi) dari [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2) (karya MovTery dan kontributor), yang dibangun di atas inti [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher/tree/v3_openjdk/app_pojavlauncher/src/main/jni) di bawah lisensi **GPL-3.0**.

**Apex Launcher** adalah peluncur *Minecraft: Java Edition* untuk Android berbasis **Jetpack Compose** dan **Material 3 Expressive**, dirancang khusus untuk dukungan GPU ARM Mali yang lebih optimal serta pengalaman instalasi yang ringan.

---

## Visi & Filosofi

### Visi
Membuat *Minecraft: Java Edition* di Android berjalan cepat, stabil, dan tampil kohesif di **perangkat ARM Mali sehari-hari** — bukan hanya flagship Snapdragon — tanpa membebani pengguna dengan ukuran APK yang membengkak.

### Pilar Utama

1. **Dukungan Hardware Mali Terlebih Dahulu & Integrasi PanVK**
   - Mendeteksi vendor GPU, generasi ARM Mali (`Midgard v4/v5`, `Bifrost v6/v7`, `Valhall JM v9 / CSF v10–v11`, `5th Gen v12–v14`), node `/dev/mali0` kbase, dan kapabilitas Vulkan secara otomatis (`GpuInfo`, `VulkanCapabilities`).
   - Mendukung driver Vulkan custom rootless **PanVK** ([`JimVulkan/mali-panvk`](https://github.com/JimVulkan/mali-panvk)) di atas `/dev/mali0` pada Android 12+ (`Bifrost` / `Valhall` / `5th Gen`) via `liblinkerhook`, membuka dukungan Vulkan `1.3–1.4` & **Kopper / Zink** bersama Mesa Disk Cache Database (`MESA_DISK_CACHE_DATABASE=1`, `MESA_SHADER_CACHE_MAX_SIZE=256M`) serta impor driver `.zip` aman (cek zip-slip & SHA-256). *(PanVK di kbase masih bersifat **eksperimental**; **MobileGlues** tetap menjadi default stabil harian.)*
   - Menerapkan preset **MobileGlues** per generasi secara non-destruktif serta mendukung **Panfrost** pada perangkat dengan dukungan kernel `/dev/dri`.
   - Menyertakan perbaikan native C/JNI untuk SoC mobile: afinitas CPU multi-core big.LITTLE (`bigcoreaffinity.c`), fallback depth EGL 24-bit → 16-bit (`gl_bridge.c`), serta polling surface berbatas.

2. **APK Ramping, Java On-Demand**
   - Memisahkan arsip Java 8, 17, 21, dan 25 dari dalam APK (`runtimes-v1`).
   - Mengunduh dan memverifikasi (`SHA-256`) hanya runtime Java dan ABI yang diperlukan versi Minecraft pilihan pengguna saat pertama kali dijalankan atau saat memasang versi.

3. **Desain Expressive Gray & Crimson**
   - Dibangun dengan navigasi adaptif Material 3 Expressive (`NavigationBar` pada layar ringkas, `NavigationRail` pada layar lebar) dan inset layar penuh edge-to-edge.
   - Permukaan Charcoal Gray netral dipadukan aksen Dark Crimson, mendukung mode terang/gelap serta warna dinamis Material You pada Android 12+.

4. **Identitas Pemain & Cadangan World**
   - Mendukung avatar skin Minecraft, foto profil opsional via **Google OAuth 2.0 PKCE**, atau foto lokal melalui Android Photo Picker.
   - Mendukung cadangan dan pemulihan world ke **Google Drive** (resumable) dengan ruang lingkup ketat `drive.file`.

---

## Unduhan & Website Resmi

APK siap pakai dan paket runtime Java tersedia di halaman [**Releases**](https://github.com/apex-launcher-dev/Apex-Launcher/releases), serta dokumentasi lengkap & galeri screenshot tersedia di [**Website Resmi**](https://apex-launcher-dev.github.io/Apex-Launcher/).

### Arsitektur & Roadmap
> [!WARNING]
> **Cabang Eksperimental (`feat/dual-runtime`):** Komponen dual-runtime (Horizon Rust + lapisan optimasi Android Starling) serta Desktop Edition bersifat **eksperimental, belum stabil, dan bukan standar penggunaan harian**. Gunakan mode Java JVM + MobileGlues di `main` untuk penggunaan harian yang stabil.

- [**Ekosistem Lintas Platform & Roadmap**](docs/architecture/CROSS_PLATFORM_ROADMAP.md) — visi terpadu Android + Desktop (Windows/Linux/macOS), dual-runtime, dan sinkronisasi cloud
- [**Rekayasa Performa ARM Mali**](docs/architecture/MALI_PERFORMANCE_ARCHITECTURE.md) — pinning thread render big.LITTLE, preset MobileGlues v2.0.1.1, PanVK, dan penskalaan cache
- [**Arsitektur Dual-Runtime (Java + Horizon Rust + Starling Android)**](docs/architecture/DUAL_RUNTIME_HORIZON_STARLING.md) — integrasi `horizon-rust/horizon` dengan optimasi khusus Android dari `starling-client/starling`
- [**Apex Launcher Desktop Edition**](docs/architecture/DESKTOP_EDITION_PRISM_FORK.md) — rencana fork Prism Launcher (`GPL-3.0`) dengan Horizon Rust & sinkronisasi Google Drive

---

## Build Dari Source

- **Persyaratan:** JDK 21, Android SDK (`minSdk 26`, `targetSdk 34`, `compileSdk 37`), Android NDK (`25.2.9519653`), dan Rust (`stable` + `cargo-ndk` untuk `PetLib/rust`).

```bash
git clone --recursive https://github.com/apex-launcher-dev/Apex-Launcher.git
cd Apex-Launcher
./gradlew :ZalithLauncher:assembleDebug
```

Lihat [`.env.example`](.env.example) bila ingin menyediakan client ID OAuth atau konfigurasi penandatanganan lokal di `.env` (jangan pernah commit `.env` atau keystore `.jks`).

---

## Lisensi & Atribusi

Dilisensikan di bawah **[GPL-3.0](LICENSE)** dengan ketentuan pengaman tambahan **GPL-3.0 Bagian 7** dalam [**Apex License (`APEX_LICENSE.md`)**](APEX_LICENSE.md).

Sesuai ketentuan **GPL-3.0**, **Apex License (Bagian 7)**, dan Zalith Launcher 2 Bagian 7:
- **Identitas Terpisah:** Dikonfigurasi sebagai `Apex Launcher` (`com.apexlauncher.dev`) untuk membedakannya secara jelas dari Zalith Launcher 2 upstream; fork modifikasi pihak ketiga juga wajib mengganti nama aplikasi, logo, dan ID paket sendiri.
- **Pelestarian Hak Cipta:** Seluruh pemberitahuan hak cipta upstream tetap dipertahankan.
- **Pengecualian Dokumen Legal:** Berkas proprietary `legal-docs` upstream tidak disertakan pada build fork tanpa `LEGAL_DOCS_TOKEN`.

### Kredit Open-Source
- Upstream: [**ZalithLauncher/ZalithLauncher2**](https://github.com/ZalithLauncher/ZalithLauncher2), [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher)
- Renderer & Bridge Native: [**MobileGlues**](https://github.com/MobileGL-Dev/MobileGlues), [**NG-GL4ES**](https://github.com/BZLZHH/NG-GL4ES), [**SimpleFPEWrapper**](https://github.com/MobileGL-Dev/SimpleFPEWrapper), [**Mesa / PanVK**](https://mesa3d.org/), [**JimVulkan/mali-panvk**](https://github.com/JimVulkan/mali-panvk), [**ANGLE**](http://angleproject.org/), [**SDL3**](https://github.com/libsdl-org/SDL), [**ByteHook**](https://github.com/bytedance/bhook)
- Android & Jaringan: Jetpack Compose, Material 3, Navigation 3, Coil, Ktor, OkHttp, Okio, MMKV, OpenNBT, Sora Editor
