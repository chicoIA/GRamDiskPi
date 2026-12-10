<p align="right">English · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.es.md">Español</a> · <a href="README.it.md">Italiano</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.ru.md">Русский</a> · <a href="README.zh-CN.md">简体中文</a></p>

<div align="center">

<img src="android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="GRamDiskπ icon">

# GRamDiskπ

Security-hardened **macOS (Apple Silicon), Windows (x64) & Linux (x86_64)** fork of [TeleDrive](https://github.com/Mahmud0808/TeleDrive) — back up and browse your files using a private Telegram channel as storage.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#requirements)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#requirements)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#requirements)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/chicoIA/GRamDiskPi?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/chicoIA/GRamDiskPi/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/chicoIA/GRamDiskPi/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/chicoIA/GRamDiskPi/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)
<br><br>
<a href="#support-via-pix"><img src="https://img.shields.io/badge/☕_Buy_me_a_coffee_via_Pix-32BCAD?style=for-the-badge" alt="Support via Pix" /></a>
</div>

---

## Contents

- [About](#about) · [Security hardenings in GRamDiskπ](#security-hardenings-in-gramdiskπ) · [Features](#features) · [Screenshots](#screenshots)
- **Install**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Requirements](#requirements) · [Getting started](#getting-started) · [Packaging the desktop app](#packaging-the-desktop-app)
- [Bringing existing files in](#bringing-existing-files-in) · [Good to know](#good-to-know)
- [Architecture](#architecture) · [Security model](#security-model) · [Testing](#testing)
- [Contributing](#contributing) · [Support via Pix](#support-via-pix) · [License](#license)

---

## About

GRamDiskπ is a security-hardened fork of [Mahmud0808/TeleDrive](https://github.com/Mahmud0808/TeleDrive),
focused on **macOS (Apple Silicon)**, **Windows (x64)** and **Linux (x86_64)**
while keeping full Telegram channel compatibility (`#teledrive-storage` and the
`TeleDrive` channel prefix) with the upstream Android app.

It stores your files in a private Telegram channel on your own account. There is
no third-party server and no account to create outside Telegram. The app keeps a
local index so browsing and search stay fast and work offline.

One Compose Multiplatform codebase ships the Android app and the Windows, Linux
x86_64 and macOS desktop apps. They share the storage engine, encryption,
transfers and the entire UI layer, and all of them browse the same drive.

## Security hardenings in GRamDiskπ

Compared to upstream TeleDrive, GRamDiskπ introduces the following security and privacy improvements:

- **macOS Keychain master key (`MacKeychainCredentialCipher`)**: replaces the on-disk `master.key` file on macOS with a 256-bit AES-GCM master key stored natively in the macOS Login Keychain via JNA (`Security.framework` / `CoreFoundation`) using `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly` (never synced to iCloud Keychain, and automatically cleared on logout via `ResettableCredentialCipher`).
- **Hardened Windows DPAPI (`DpapiCredentialCipher`)**: seals local wrapped keys and credentials with Windows DPAPI bound to the current OS user plus application-specific entropy (`com.gramdisk.pi.dpapi.v1`) and `CRYPTPROTECT_UI_FORBIDDEN`, preventing unrelated apps under the same user account from unwrapping GRamDiskPi secrets.
- **Linux Secret Service keyring (`LinuxCredentialCipher` / `SecretToolKeychainStore`)**: stores the 256-bit AES-GCM master key in GNOME Keyring, KWallet, or KeePassXC via `secret-tool` (passing the secret over stdin, never command-line arguments, and clearing it on logout via `ResettableCredentialCipher`), with transparent fallback to owner-only `0600` `master.key` in headless or minimal environments.
- **Owner-only POSIX permissions (`0700` / `0600`)**: enforces `rwx------` on isolated app directories (`~/Library/Application Support/GRamDiskPi` on macOS, `~/.local/share/GRamDiskPi` on Linux, `files/`, `cache/`, `keys/`) and `rw-------` on wrapped key files (and on the Linux fallback `master.key`).
- **Authenticated local media streaming with RFC 9562 UUID v7**: desktop `MediaStreamServer` (bound to `127.0.0.1`) requires a per-stream UUID v7 token verified in constant time (`MessageDigest.isEqual`), restricts requests to `GET`/`HEAD`, and omits tokens from debug logs. `LocalStreamServer` and JVM ID generators also use `UuidV7` backed by `SecureRandom`.
- **Encrypted proxy credentials at rest**: `ProxyRepositoryImpl` encrypts proxy passwords and MTProto secrets (`enc1:` prefix via `CredentialCipher`) before persisting them in the local SQLite/Room database (preserving read compatibility with legacy plaintext rows).
- **Privacy-first defaults & zero upstream polling**: `encryptFiles = true` (E2EE enabled by default), `linkPreviews = false` (prevents sending saved URLs to Telegram's `GetLinkPreview`), and `updateCheckEnabled = false` with `UpdateChecker` disabled by default (`releasesUrl = null`), eliminating outbound HTTP requests to upstream GitHub releases.
- **Build supply-chain integrity (SHA-256 verification)**: `desktop/build.gradle.kts` verifies official SHA-256 checksums for bundled VLC `3.0.21` archives (`arm64.dmg` and `win64.zip`) before unpacking, and the Linux AppImage CI job verifies SHA-256 checksums for `appimagetool` and `linuxdeploy` before packaging.
- **Android compatibility preserved**: keeps the `#teledrive-storage` channel marker, `TeleDrive` channel prefix, `teledrive.folders.json`, and `teledrive.keybackup` intact so drives remain compatible with the upstream Android app.

## Features

- **Automatic backup**: chosen folders upload on their own, with schedules and exclusion patterns, plus Wi-Fi and charging rules on Android
- **No file size limit**: a 20 GB video is one file in the app, whatever Telegram caps a message at
- **Encryption**: optional AES-256-GCM for file bodies, names, captions and the folder tree
- **File management**: folders, favorites, hidden and archived items, trash and bulk actions
- **Streaming**: video and audio play straight from Telegram with seeking, encrypted files included
- **Previews**: images, text and ZIP contents open inline, and PDFs too on Android
- **Multiple drives**: separate channels for personal, work or photos on one account
- **Sharing**: files arrive from the Android share sheet, and identical bytes are never uploaded twice
- **Transfers**: parallel queue with pause and resume that survives reboots
- **Recovery**: reinstall, sign in, enter your passphrase, and the whole drive is back
- **Device security**: biometric app lock, screenshot blocking and an encrypted local cache

## Screenshots

<div align="center">
<img src=".github/screenshots/1.png" width="24%" alt="Home"> <img src=".github/screenshots/2.png" width="24%" alt="Files"> <img src=".github/screenshots/3.png" width="24%" alt="Gallery"> <img src=".github/screenshots/4.png" width="24%" alt="Settings">
</div>

## Install

### Windows

Download `GRamDiskPi-<version>.msi` and `SHA256SUMS.txt` from the
[releases page](../../releases) (built and verified automatically via GitHub
Actions on `windows-latest`). Before installing, you can verify the installer
checksum in PowerShell:

```powershell
Get-FileHash .\GRamDiskPi-<version>.msi -Algorithm SHA256
```

Run the `.msi` installer. Because the installer is not signed with a commercial
Authenticode certificate, Windows Defender SmartScreen may show a warning on
first launch — click **More info** → **Run anyway** if you trust the verified
build from this repository.

- **Per-user install:** requires no administrator prompt, uses its own
  `upgradeUuid` (does not conflict with an existing TeleDrive install), adds Start
  menu (`GRamDiskPi`) and desktop shortcuts, and uninstalls cleanly from Windows
  Settings.
- **Paths & startup:** session data, local index, and DPAPI-wrapped keys are
  stored in `%APPDATA%\GRamDiskPi`; default downloads go to
  `Downloads\GRamDiskPi`; optional auto-start registers
  `HKCU\Software\Microsoft\Windows\CurrentVersion\Run` (`GRamDiskPi`).
- **Key custody (`DpapiCredentialCipher`):** local wrapped keys and API/proxy
  secrets are sealed with Windows DPAPI bound to your signed-in Windows user
  plus application-specific entropy (`com.gramdisk.pi.dpapi.v1`) and
  `CRYPTPROTECT_UI_FORBIDDEN`.
- **Media playback:** bundles `vlc-3.0.21-win64.zip` (verified against its
  official SHA-256 `a0b7ec02b50adf6417eed014fb8df50af39690505a4225b85b3dc2ed17d14843`
  during build) and streams locally over `127.0.0.1` with a per-stream RFC 9562
  UUID v7 token.
- **Build locally on Windows:** requires JDK 17/21 and WiX Toolset (`./gradlew :desktop:packageMsi`).

### Linux (x86_64)

Download `GRamDiskPi-<version>-x86_64.AppImage` or `gramdiskpi_<version>_amd64.deb`
along with `SHA256SUMS.txt` from the [releases page](../../releases) (built and
verified automatically via GitHub Actions on Ubuntu). Verify the checksum before
installing:

```bash
sha256sum -c SHA256SUMS.txt --ignore-missing
```

**AppImage** (most distros from 2022 or later — Ubuntu 22.04+ glibc baseline)

1. Download `GRamDiskPi-<version>-x86_64.AppImage`.
2. Make it executable: right-click → **Properties** → **Allow executing file as
   program**, or `chmod +x GRamDiskPi-<version>-x86_64.AppImage`.
3. Double-click it or run `./GRamDiskPi-<version>-x86_64.AppImage`.

**.deb** (Ubuntu 24.04, Debian 13 or newer)

```bash
sudo apt install ./gramdiskpi_<version>_amd64.deb
```

Then open **GRamDiskπ** from the applications menu (or run
`/opt/gramdiskpi/bin/GRamDiskPi`).

- **Paths & startup:** session data and local index live in
  `~/.local/share/GRamDiskPi` (with `0700` permissions); default downloads go to
  `~/Downloads/GRamDiskPi`; optional auto-start creates
  `~/.config/autostart/gramdiskpi.desktop`.
- **Key custody (`LinuxCredentialCipher`):** stores the 256-bit AES-GCM master
  key in your desktop Secret Service keyring (`libsecret` / `secret-tool`,
  installed automatically as a `.deb` dependency) using stdin so secrets never
  appear in process arguments, and falls back to an owner-only `0600`
  `master.key` in headless/minimal environments.
- **Media playback:** the AppImage bundles libVLC with `patchelf` RPATH and
  required plugins; the `.deb` declares `libvlc5`, `vlc-plugin-base`,
  `vlc-plugin-video-output`, and `libsecret-tools` as package dependencies.

### macOS (Apple Silicon)

Download `GRamDiskπ-<version>.dmg` from the [releases page](../../releases) (or
build it locally with `./gradlew :desktop:packageDmg`), open it and drag
GRamDiskπ to Applications. The build is Apple Silicon only, because the Telegram
native library it uses has no Intel Mac build.

The app is not signed with an Apple Developer ID, so Gatekeeper blocks it on
first launch. Clear the quarantine flag once and it opens normally from then on:

```bash
xattr -dr com.apple.quarantine /Applications/GRamDiskπ.app
```

Your session and local data live in `~/Library/Application Support/GRamDiskPi`
(with owner-only `0700` permissions), while the master wrapping key is stored
in the **macOS Login Keychain** (`com.gramdisk.pi.master-key`).

Media preview works out of the box. Like the Windows build, the app ships its
own copy of libVLC, so there is nothing else to install. If it ever fails to
load, a VLC in `/Applications` is used instead, and failing that the app still
opens, browses, uploads and downloads, with preview falling back to opening the
file in your default application.

### Android

Grab an APK from the [releases page](../../releases). Builds are split per CPU
architecture, so pick the one that matches your device:

| APK | Use it when |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Almost every phone from the last several years |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Older 32-bit devices |
| `TeleDrive-<version>-x86_64-release.apk` | 64-bit emulators and x86 Chromebooks |
| `TeleDrive-<version>-x86-release.apk` | 32-bit x86, rare outside older emulators |
| `TeleDrive-<version>-universal-release.apk` | You are unsure, or sideloading somewhere unusual |

The universal one carries every architecture at once, so prefer a specific build
unless you need the fallback. Most of that size is TDLib, the official Telegram
library the app is built on.

## Requirements

- Android 8.0 (API 26) or newer, 64-bit Windows 10+, Linux x86_64, or macOS on
  Apple Silicon
- A Telegram account
- Your own Telegram API credentials, free from
  [my.telegram.org](https://my.telegram.org) under *API development tools*

To get credentials: sign in at [my.telegram.org](https://my.telegram.org), open
*API development tools*, and fill in an app name and short name. Anything
sensible works, and the platform and description do not matter. The page then
shows an **api_id** and an **api_hash**, which is what TeleDrive asks for on
first launch.

You enter the API ID and hash at runtime and they are stored encrypted on
device. They are never bundled into the app, written to logs, or sent anywhere
except Telegram. Because they are yours rather than shared, your usage is never
pooled with anyone else's, and a rate limit on someone else cannot affect you.

## Getting started

```bash
git clone https://github.com/chicoIA/GRamDiskPi.git
cd GRamDiskPi
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Then in the app:

1. Enter your API ID and hash.
2. Sign in, either by phone number and login code, or by choosing **Sign in by
   QR code**. If Telegram is installed on the same device, the QR step offers a
   **Confirm in Telegram** button instead, so nothing needs scanning.
3. Choose the folders to back up.
4. End-to-end encryption (**Encrypt files**) is enabled by default in GRamDiskπ —
   create a recovery passphrase in Settings before uploading sensitive files.

TDLib native libraries come prebuilt on every platform: the
[`tdlibx/td`](https://github.com/tdlibx/td) AAR via JitPack on Android and
[tdlight](https://github.com/tdlight-team/tdlight-java) on desktop (Windows,
Linux and Apple Silicon macOS), so no native toolchain is needed. The build
picks the native matching the host, so a package never carries an unused set.

### Packaging the desktop app

jpackage does the packaging, and the Android Studio runtime does not ship it.
Point the build at a full JDK with a `desktopJavaHome` property in your global
`~/.gradle/gradle.properties`, then:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` produces `desktop/build/deb/gramdiskpi_<version>_amd64.deb`. It
embeds a JVM runtime via jlink and declares its Debian dependencies (`libvlc5`,
`vlc-plugin-base`, `vlc-plugin-video-output`, `libsecret-tools`, etc.), so end
users only need `sudo apt install ./gramdiskpi_<version>_amd64.deb`. libVLC is
not bundled inside the `.deb`; it is pulled in as a package dependency instead.

`packageAppImage` produces
`desktop/build/appimage/GRamDiskPi-<version>-x86_64.AppImage` from the same app
folder and bundles the libVLC installed on the build machine along with the
libraries its plugins need. It runs
[`desktop/packaging/linux/build-appimage.sh`](desktop/packaging/linux/build-appimage.sh),
which needs `patchelf`, `desktop-file-utils`, the `libvlc5`, `libvlccore9`,
`vlc-plugin-base` and `vlc-plugin-video-output` packages,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) and
[appimagetool](https://github.com/AppImage/appimagetool). Put the last two on
the `PATH`, or pass `-Plinuxdeploy=/path/to/linuxdeploy` and
`-Pappimagetool=/path/to/appimagetool`. Build on the oldest distro you want to
support, since the bundled libraries set the minimum glibc; release builds use
Ubuntu 22.04.

## Bringing existing files in

Already have files sitting in a channel, a group, or Saved Messages? Forward
them into the drive TeleDrive created and they appear in the app after the next
sync. Forwarding happens on Telegram's servers, so nothing is downloaded or
uploaded again, and files of any size come across in seconds.

Select the messages in the Telegram app, forward them to your TeleDrive
channel, then pull to refresh in TeleDrive.

What to expect for forwarded files:

- Only messages sent **as documents** are picked up. A photo or video sent the
  normal way was compressed by Telegram into a media message, and those are
  skipped. Forward the original file version instead.
- **Captions are replaced.** TeleDrive stores each file's name, folder and
  flags in the caption, so the first rename, move or trash overwrites whatever
  text the message carried.
- **No checksum is recorded**, since the file is never read locally. Duplicate
  detection cannot match forwarded files, so uploading the same file later
  creates a second copy.
- Files land at the drive root and stay unencrypted, because they were already
  stored that way. Move them into folders in the app afterwards.

## Architecture

Kotlin Multiplatform with Clean Architecture and MVVM. The dependency rule is
`presentation -> domain <- data`, with `core` shared by both sides. No TDLib
type leaves `core/telegram`. Almost everything lives in common code; each
platform contributes only what the other cannot share, like workers, the
Keystore, DPAPI or the desktop file-key store, and the app shells.

```text
shared/               # KMP: storage engine, crypto, sync, transfers
├── commonMain/           # core, data, domain
├── jvmCommonMain/        # JVM pieces both apps use
├── androidMain/          # Android logging, MIME types and APK icons
└── desktopMain/          # tdlight client
ui/                   # KMP: every screen, theme and string resource
├── commonMain/           # compose resources
└── jvmCommonMain/        # the entire presentation layer
android/              # Android shell: Keystore, MediaStore, workers, media3 player
desktop/              # Desktop shell: window, tray, ciphers, schedulers, packaging
```

Stack: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib and tdlight.

## Security model

| Layer | What is protected |
| --- | --- |
| On device | Room and TDLib databases, API credentials, and proxy secrets (`enc1:` in Room) sealed with a random, platform-wrapped key (macOS Login Keychain, hardened Windows DPAPI with app entropy + `CRYPTPROTECT_UI_FORBIDDEN`, Linux Secret Service via `secret-tool` with `0600` local fallback, or Android Keystore). Directories and wrapped key files use `0700`/`0600` POSIX permissions. |
| Local streaming | Desktop `MediaStreamServer` and `LocalStreamServer` bind strictly to `127.0.0.1` and require a per-stream RFC 9562 UUID v7 token verified in constant time. |
| In Telegram | **E2EE is enabled by default**: the channel holds only AES-256-GCM sealed bytes, random file names, encrypted captions, and an encrypted folder tree. Link previews and upstream update checks are off by default. |
| Key custody | Content keys are random, wrapped by the platform master key, and never leave the device unwrapped. Logout zeroes/clears keys on macOS Keychain, Linux Secret Service (`secret-tool clear`), and local key files. |
| Recovery | The content key is backed up to your channel, sealed with your passphrase (PBKDF2, 310k iterations). Restoring it on a new device unlocks everything. |

Someone who reads the channel without your key learns only the file count,
sizes and timestamps. The passphrase has no reset path, which is the point, so
set a hint when you create it and keep the passphrase out of the hint.

## Good to know

- A file past Telegram's per-file cap is stored as several messages, so opening
  it in the Telegram app shows the parts rather than the whole file. Only
  TeleDrive puts it back together.
- Streaming authenticates the frames it plays, not the whole file. Downloading
  verifies everything, so use it when integrity matters more than starting fast.
- Telegram cannot rename a document inside a sent message, so a rename updates
  the caption manifest, which is what a rebuild reads.
- TDLib cannot resume a single upload, so pausing one that fits in one message
  restarts it. A split upload resumes at the last completed part, and downloads
  always resume.

## Testing

```bash
./gradlew :shared:desktopTest :desktop:test    # Crypto, Keychain (macOS), DPAPI (Windows), Secret Service (Linux), UUID v7, stream auth, proxy encryption, sync, DI graph
./gradlew :desktop:packageDmg                  # Verify VLC arm64 SHA-256 and package macOS arm64 .dmg
./gradlew :desktop:packageMsi                  # Verify VLC win64 SHA-256 and package Windows x64 .msi (on Windows with WiX)
./gradlew :desktop:packageDebUser              # Package Linux x86_64 .deb with libsecret-tools & VLC dependencies (on Linux)
./gradlew :desktop:packageAppImage             # Package Linux x86_64 AppImage with bundled libVLC (on Linux)
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
```

Platform-specific security tests (`MacKeychainCredentialCipherTest` on macOS,
`DpapiCredentialCipherTest` on Windows, and `LinuxCredentialCipherTest` for Linux
Secret Service + `0600` fallback) cover their respective OS custody flows.

## Contributing

Issues and pull requests are welcome. Keep the dependency rule intact, match the
surrounding code style, and add tests for changes in the domain or crypto
packages of `shared/`.

## Support via Pix

If **GRamDiskπ** helps you and you'd like to buy me a coffee via **Pix** (Brazil):

1. Open your banking app and go to **Pix → Transferir / Pagar com chave Pix**.
2. Choose one of the Pix keys below:
   - **Phone (Telefone):** `94991338410`
   - **E-mail:** `f.cleyson.braz@gmail.com`
3. Enter any amount and confirm. Thank you for supporting the project!

## License

[Apache License 2.0](LICENSE) — forked from [Mahmud0808/TeleDrive](https://github.com/Mahmud0808/TeleDrive).

TDLib is BSL-1.0. The prebuilt Android wrapper (`tdlibx/td`) is Apache-2.0.

---

<div align="center">
<sub>GRamDiskπ is an independent fork of TeleDrive, not affiliated with or endorsed by Telegram.</sub>
</div>
