# Apex Launcher

[![CI](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml/badge.svg)](https://github.com/kaito65452/Apex-Launcher/actions/workflows/apex-ci-layered.yml)
[![Release](https://img.shields.io/github/v/release/kaito65452/Apex-Launcher)](https://github.com/kaito65452/Apex-Launcher/releases)
[![Downloads](https://img.shields.io/github/downloads/kaito65452/Apex-Launcher/total)](https://github.com/kaito65452/Apex-Launcher/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

[English](README.md) | [English (US)](README_EN_US.md) | [繁體中文](README_ZH_TW.md) | [Bahasa Indonesia](README_ID.md)

> [!IMPORTANT]
> **Apex Launcher** adalah fork turunan independen (tidak resmi) dari [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2) (karya MovTery dan para kontributor), yang dibangun di atas inti peluncuran [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher/tree/v3_openjdk/app_pojavlauncher/src/main/jni) di bawah lisensi **GPL-3.0**. Proyek ini terpisah dari rilis resmi Zalith Launcher / Zalith Launcher 2.

**Apex Launcher** adalah peluncur [Minecraft: Java Edition](https://www.minecraft.net/) modern untuk **perangkat Android**, dibangun dengan **Jetpack Compose** dan **Material 3 Expressive**.

---

## Visi & Filosofi

### Visi
Membuat *Minecraft: Java Edition* modern di Android berjalan cepat, stabil, dan tampil kohesif di **perangkat ARM Mali sehari-hari** — bukan hanya chipset Snapdragon flagship — tanpa membebani pengguna dengan ukuran APK yang membengkak.

### Pilar Utama

1. **Optimasi Berbasis Hardware Mali Terlebih Dahulu**
   - Mendeteksi vendor GPU dan generasi ARM Mali (`Midgard`, `Bifrost`, `Valhall`, serta `5th Gen` Immortalis/Mali) beserta kapabilitas driver Vulkan (`multiDrawIndirect`, `fillModeNonSolid`) melalui `GpuInfo` dan `VulkanCapabilities`.
   - Menerapkan preset **MobileGlues** per generasi secara non-destruktif (`MaliRendererAdvisor` di `MaliGpuTuning.kt`), konfigurasi driver Vulkan sistem untuk **Kopper / Zink** (`POJAV_ZINK_PREFER_SYSTEM_DRIVER`, lazy descriptors, single-file Mesa shader disk cache), serta dukungan **Panfrost** pada perangkat dengan dukungan kernel `/dev/dri`.
   - Menyertakan perbaikan native C/JNI untuk SoC mobile big.LITTLE dan kompatibilitas EGL:
     - **Afinitas CPU big.LITTLE (`bigcoreaffinity.c`):** Mengikat thread ke seluruh core performa/prime (`>= 70%` dari frekuensi maksimum, atau melalui `APEX_BIGCORE_MASK`) alih-alih hanya satu core.
     - **Perbaikan EGL & Surface Wait (`gl_bridge.c`, `egl_bridge.c`):** Fallback otomatis depth 24-bit → 16-bit untuk konfigurasi Mali/ANGLE lama, polling tunggu surface berbatas (`APEX_SURFACE_WAIT_MS`), dan cache shader Mesa berkas tunggal Panfrost (`MESA_DISK_CACHE_SINGLE_FILE`).

2. **Installer Ringan, Runtime Sesuai Kebutuhan**
   - Memisahkan arsip Java 8, 17, 21, dan 25 dari dalam APK (`scripts/generate_runtimes_manifest.py` dan rilis GitHub `runtimes-v1`).
   - `JreRuntimeDownloader` mengambil [`runtimes-manifest.json`](https://github.com/kaito65452/Apex-Launcher/releases/download/runtimes-v1/runtimes-manifest.json), mengunduh hanya paket universal dan arsip ABI perangkat (`arm`, `arm64`, `x86`, `x86_64`) yang diperlukan versi Minecraft pilihan Anda, lalu memverifikasi checksum **SHA-256** sebelum ekstraksi.
   - CI menjaga ukuran APK tetap ramping melalui pemeriksaan `enforce_slim_apk` di `.github/workflows/apex-ci-layered.yml`.

3. **Identitas Expressive Gray & Crimson**
   - Dibangun menggunakan **Jetpack Compose** (`composeBom 2026.11.01`) dan **Material 3 Expressive** (`material3 1.5.0`) mengikuti panduan [`DESIGN_RULES.md`](DESIGN_RULES.md).
   - `ApexNavigationShell` adaptif berpindah otomatis antara `NavigationBar` di bagian bawah pada layar potret ringkas dan `NavigationRail` di samping pada layar lebar, lengkap dengan inset layar penuh `safeDrawing`.
   - Tema default `APEX_CRIMSON` memadukan permukaan Charcoal Gray netral (`#121214`–`#36343A`, latar belakang `#18181B`) dengan aksen Dark Crimson (`#9E1B32` / `#8E0E24`), mendukung mode terang/gelap penuh serta warna dinamis Material You (`DYNAMIC`) pada Android 12+.

4. **Kenyamanan Milik Pemain & Komunitas**
   - **Avatar Profil Fleksibel (`ApexProfileManager`):** Pilih antara avatar skin Minecraft, foto profil opsional dari login **Google OAuth 2.0 PKCE** loopback (`GoogleOAuthRepository`), atau gambar lokal melalui Android Photo Picker (`PickVisualMedia`).
   - **Cadangan World Google Drive (`GoogleDriveBackupRepository`, `WorldBackupManager`):** Cadangan dan pemulihan arsip world Minecraft secara bertahap (resumable chunked) yang dibatasi ketat pada cakupan `drive.file` (hanya mengakses file yang dibuat oleh Apex Launcher).
   - **Berita Komunitas Discord Read-Only (`DiscordNewsCard`):** Menampilkan pengumuman komunitas langsung di layar Beranda melalui relay JSON eksternal (`DISCORD_NEWS_URL`; lihat [`templates/discord-news-worker/`](templates/discord-news-worker/README.md)) **tanpa pernah menyematkan Discord Bot Token di dalam APK**.

5. **Atribusi Open-Source**
   - Apex Launcher berdiri di atas fondasi [**Zalith Launcher 2**](https://github.com/ZalithLauncher/ZalithLauncher2) (MovTery & kontributor), [**PojavLauncher**](https://github.com/PojavLauncherTeam/PojavLauncher), [**MobileGlues**](https://github.com/MobileGL-Dev/MobileGlues), [**Mesa / Kopper Zink / Panfrost**](https://mesa3d.org/), dan seluruh komunitas Minecraft open-source GPLv3.

---

## Unduhan & Rilis

APK siap pakai dan manifest runtime Java tersedia di halaman [**Apex Launcher Releases**](https://github.com/kaito65452/Apex-Launcher/releases):

- **APK Launcher:** Tersedia dalam build universal (`all`) maupun per-ABI (`arm64`, `arm`, `x86_64`, `x86`).
- **Runtime Java On-Demand (`runtimes-v1`):** Dikelola otomatis dari dalam aplikasi melalui `runtimes-manifest.json`.

---

## Panduan Build (Untuk Pengembang)

> Bagian ini ditujukan bagi pengembang yang ingin mengompilasi atau berkontribusi secara lokal.

### Persyaratan

- **Android Studio** (versi stabil terbaru yang mendukung AGP `9.3.0`) atau Gradle CLI
- **JDK 21** (diperlukan untuk AGP `9.3.0` / build Gradle)
- **Android SDK:**
  - `minSdk`: **26** (Android 8.0)
  - `targetSdk`: **34** (Android 14)
  - `compileSdk`: **37** (`minorApiLevel = 2`)
- **Android NDK:** `25.2.9519653` (atau `27.0.12077973` di CI)
- **Toolchain Rust** (`stable`) dengan target Android (`aarch64-linux-android`, `armv7-linux-androideabi`, `i686-linux-android`, `x86_64-linux-android`) dan `cargo-ndk` (diperlukan untuk `PetLib/rust`)

### Langkah Setup & Build

1. **Kloning repositori beserta submodul:**
   ```bash
   git clone --recursive https://github.com/kaito65452/Apex-Launcher.git
   cd Apex-Launcher
   ```

2. **Buat konfigurasi `.env` lokal:**
   ```bash
   python3 scripts/setup_keys.py --generate-missing
   ```
   Lihat [`.env.example`](.env.example) untuk variabel integrasi opsional (`OAUTH_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_ID`, `CURSEFORGE_API_KEY`, `DISCORD_NEWS_URL`, `DISCORD_INVITE_URL`, `RUNTIME_MANIFEST_URL`). Jangan pernah melakukan commit file `.env` atau keystore `.jks` ke Git.

3. **Build & verifikasi lokal:**
   ```bash
   # Build Debug APK (semua ABI, atau tambahkan -Darch=arm64 khusus arm64-v8a)
   ./gradlew :ZalithLauncher:assembleDebug

   # Jalankan pemeriksaan Design Rules & Android Lint
   ./gradlew :ZalithLauncher:detektDesign :ZalithLauncher:lintDebug
   ```

### Alur Kerja GitHub Actions

- [`.github/workflows/apex-ci-layered.yml`](.github/workflows/apex-ci-layered.yml) — Pemeriksaan rahasia Git, validasi manifest, `detektDesign`, `lintDebug`, unit test, dan verifikasi APK ramping.
- [`.github/workflows/build.yml`](.github/workflows/build.yml) / [`release_ci.yml`](.github/workflows/release_ci.yml) — Build Debug & Release APK multi-arsitektur (`all`, `arm`, `arm64`, `x86`, `x86_64`).
- [`.github/workflows/apex-runtimes-release.yml`](.github/workflows/apex-runtimes-release.yml) — Menghasilkan dan mempublikasikan `runtimes-manifest.json` beserta arsip Java 8/17/21/25.
- [`.github/workflows/apex-generate-keystore.yml`](.github/workflows/apex-generate-keystore.yml) — Menghasilkan kredensial keystore rilis dalam format base64 untuk penandatanganan CI.

---

## Lisensi & Atribusi Upstream

Proyek ini dilisensikan di bawah **[GPL-3.0 license](LICENSE)**.

### Atribusi Upstream & Ketentuan Tambahan GPLv3 Bagian 7

Apex Launcher adalah karya turunan dari **Zalith Launcher 2** (`Copyright (C) 2025-2026 MovTery and contributors`). Sesuai dengan **GPL-3.0** dan ketentuan tambahan Zalith Launcher 2 Bagian 7:

1. **Identitas Berbeda (GPLv3, 7(c)):** Versi modifikasi wajib membedakan nama dan versinya dari Zalith Launcher asli (`ZalithLauncher` / `ZL`) serta menyatakan diri sebagai versi modifikasi/turunan tidak resmi. Apex Launcher mengatur identitasnya pada [`ZalithLauncher/gradle.properties`](ZalithLauncher/gradle.properties) (`Apex Launcher`, akhiran ID aplikasi `.apex`).
2. **Pelestarian Hak Cipta (GPLv3, 7(b)):** Seluruh pemberitahuan hak cipta dan header lisensi upstream tetap dipertahankan di seluruh kode sumber dan dokumentasi.
3. **Pengecualian Dokumen Legal Propietary:** Dokumen User Agreement dan Privacy Policy milik Zalith Launcher 2 (`legal-docs`) bersifat proprietary dan tidak tercakup dalam lisensi GPL-3.0. Build fork/komunitas tanpa `LEGAL_DOCS_TOKEN` tidak menyertakan berkas tersebut dan melewati layar persetujuan upstream saat aplikasi dimulai.

- Proyek upstream: [ZalithLauncher/ZalithLauncher2](https://github.com/ZalithLauncher/ZalithLauncher2)
- Dukungan penulis upstream (MovTery): [Afdian](https://afdian.com/a/MovTery)

---

## Pustaka Open-Source dan Lisensi

Perangkat lunak ini menggunakan pustaka open-source berikut:

| Library                               | Copyright                                                                                                     | License              | Official Link                                                                      |
|---------------------------------------|---------------------------------------------------------------------------------------------------------------|----------------------|------------------------------------------------------------------------------------|
| androidx-appcompat                    | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Tautan↗](https://developer.android.com/jetpack/androidx/releases/appcompat)         |
| androidx-constraintlayout-compose     | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Tautan↗](https://developer.android.com/develop/ui/compose/layouts/constraintlayout) |
| androidx-webkit                       | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Tautan↗](https://developer.android.com/jetpack/androidx/releases/webkit)            |
| ANGLE                                 | Copyright 2018 The ANGLE Project Authors                                                                      | BSD 3-Clause License | [Tautan↗](http://angleproject.org/)                                                  |
| Apache Commons Codec                  | -                                                                                                             | Apache 2.0           | [Tautan↗](https://commons.apache.org/proper/commons-codec)                           |
| Apache Commons Compress               | -                                                                                                             | Apache 2.0           | [Tautan↗](https://commons.apache.org/proper/commons-compress)                        |
| Apache Commons IO                     | -                                                                                                             | Apache 2.0           | [Tautan↗](https://commons.apache.org/proper/commons-io)                              |
| ByteHook                              | Copyright © 2020-2024 ByteDance, Inc.                                                                         | MIT License          | [Tautan↗](https://github.com/bytedance/bhook)                                        |
| BuildKeys                             | Copyright © 2026 MovTery                                                                                      | Apache 2.0           | [Tautan↗](https://github.com/MovTery/BuildKeys)                                      |
| Coil Compose                          | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [Tautan↗](https://github.com/coil-kt/coil)                                           |
| Coil Gifs                             | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [Tautan↗](https://github.com/coil-kt/coil)                                           |
| Coil SVG                              | Copyright © 2025 Coil Contributors                                                                            | Apache 2.0           | [Tautan↗](https://github.com/coil-kt/coil)                                           |
| Fishnet                               | Copyright © 2025 Kyant                                                                                        | Apache 2.0           | [Tautan↗](https://github.com/Kyant0/Fishnet)                                         |
| gl4es_extra_extra                     | Copyright © 2016-2018 Sebastien Chevalier; Copyright (c) 2013-2016 Ryan Hileman                               | MIT License          | [Tautan↗](https://github.com/PojavLauncherTeam/gl4es_extra_extra)                    |
| Gson                                  | Copyright © 2008 Google Inc.                                                                                  | Apache 2.0           | [Tautan↗](https://github.com/google/gson)                                            |
| kotlinx.coroutines                    | Copyright © 2000-2020 JetBrains s.r.o.                                                                        | Apache 2.0           | [Tautan↗](https://github.com/Kotlin/kotlinx.coroutines)                              |
| ktor-client-content-negotiation       | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Tautan↗](https://ktor.io)                                                           |
| ktor-client-core                      | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Tautan↗](https://ktor.io)                                                           |
| ktor-client-okhttp                    | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Tautan↗](https://ktor.io)                                                           |
| ktor-http                             | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Tautan↗](https://ktor.io)                                                           |
| ktor-serialization-kotlinx-json       | Copyright © 2000-2023 JetBrains s.r.o.                                                                        | Apache 2.0           | [Tautan↗](https://ktor.io)                                                           |
| LWJGL - Lightweight Java Game Library | Copyright © 2012-present Lightweight Java Game Library All rights reserved.                                   | BSD 3-Clause License | [Tautan↗](https://github.com/LWJGL/lwjgl3)                                           |
| material-color-utilities              | Copyright 2021 Google LLC                                                                                     | Apache 2.0           | [Tautan↗](https://github.com/material-foundation/material-color-utilities)           |
| Maven Artifact                        | Copyright © The Apache Software Foundation                                                                    | Apache 2.0           | [Tautan↗](https://github.com/apache/maven/tree/maven-3.9.9/maven-artifact)           |
| Media3                                | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Tautan↗](https://developer.android.com/jetpack/androidx/releases/media3)            |
| Mesa                                  | Copyright © The Mesa Authors                                                                                  | MIT License          | [Tautan↗](https://mesa3d.org/)                                                       |
| MobileGlues                           | Copyright © 2025-2026 MobileGL-Dev                                                                           | LGPL-2.1 License     | [Tautan↗](https://github.com/MobileGL-Dev/MobileGlues)                             |
| MMKV                                  | Copyright © 2018 THL A29 Limited, a Tencent company.                                                          | BSD 3-Clause License | [Tautan↗](https://github.com/Tencent/MMKV)                                           |
| Navigation 3                          | Copyright © The Android Open Source Project                                                                   | Apache 2.0           | [Tautan↗](https://developer.android.com/jetpack/androidx/releases/navigation3)       |
| NG-GL4ES                              | Copyright © 2016-2018 Sebastien Chevalier; Copyright © 2013-2016 Ryan Hileman; Copyright (c) 2025-2026 BZLZHH | MIT License          | [Tautan↗](https://github.com/BZLZHH/NG-GL4ES)                                        |
| OkHttp                                | Copyright © 2019 Square, Inc.                                                                                 | Apache 2.0           | [Tautan↗](https://github.com/square/okhttp)                                          |
| Okio                                  | Copyright © 2013 Square, Inc.                                                                                 | Apache 2.0           | [Tautan↗](https://square.github.io/okio/)                                            |
| OpenNBT                               | Copyright © 2013-2021 Steveice10.                                                                             | MIT License          | [Tautan↗](https://github.com/GeyserMC/OpenNBT)                                       |
| Process Phoenix                       | Copyright © 2015 Jake Wharton                                                                                 | Apache 2.0           | [Tautan↗](https://github.com/JakeWharton/ProcessPhoenix)                             |
| proxy-client-android                  | -                                                                                                             | LGPL-3.0 License     | [Tautan↗](https://github.com/TouchController/TouchController)                        |
| Reorderable                           | Copyright © 2023 Calvin Liang                                                                                 | Apache 2.0           | [Tautan↗](https://github.com/Calvin-LL/Reorderable)                                  |
| sdl2-compat                           | Copyright (C) 2026 Sam Lantinga <slouken@libsdl.org>                                                          | Zlib License         | [Tautan↗](https://github.com/libsdl-org/sdl2-compat)                                 |
| SDL3                                  | Copyright (C) 1997-2026 Sam Lantinga <slouken@libsdl.org>                                                     | Zlib License         | [Tautan↗](https://github.com/libsdl-org/SDL)                                         |
| SimpleFPEWrapper                      | Copyright © 2026 MobileGL-Dev                                                                                | LGPL-3.0 License     | [Tautan↗](https://github.com/MobileGL-Dev/SimpleFPEWrapper)                        |
| sora-editor                           | Copyright (C) 2020-2026  Rosemoe                                                                              | LGPL-2.1 License     | [Tautan↗](https://github.com/Rosemoe/sora-editor)                                    |
| StringFog                             | Copyright © 2016-2023, Megatron King                                                                          | Apache 2.0           | [Tautan↗](https://github.com/MegatronKing/StringFog)                                 |
| tm4e (TextMate for Eclipse)           | Copyright © Eclipse Foundation                                                                                | EPL-2.0 License      | [Tautan↗](https://github.com/eclipse-tm4e/tm4e)                                      |
| XZ for Java                           | Copyright © The XZ for Java authors and contributors                                                          | 0BSD License         | [Tautan↗](https://tukaani.org/xz/java.html)                                          |
