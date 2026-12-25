# Shouj

> A quiet, local-only collection for film posters, book / manga covers and music album art.

![Shouj banner](docs/banner.png)

[![License](https://img.shields.io/badge/license-CC%20BY--NC--SA%204.0-111111)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/tourisain/Shouj?color=111111)](https://github.com/tourisain/Shouj/releases/latest)
![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
![Language](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)

[Download APK](https://github.com/tourisain/Shouj/releases/latest) · [Changelog](CHANGELOG.md) · [Issues](https://github.com/tourisain/Shouj/issues) · [Contributing](CONTRIBUTING.md)

## Overview

Shouj is a quiet, local-only collection for film posters, book / manga covers and music album art, built with Kotlin and Jetpack Compose. It uses liquid-glass controls from [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) (`io.github.kyant0:backdrop:2.0.2`), a limestone palette (`#F1EFE7` / `#12110E`), Instrument Serif and JetBrains Mono.

- **Package:** `com.tourisain.shouj`
- **Version:** 1.0.5 (versionCode 6)
- **Android:** 8.0+ (minSdk 26, targetSdk 37)
- **Stack:** Kotlin + Jetpack Compose

## Features

- Three collections in one quiet space: film posters, books / manga covers, and music album art.
- Ships with **15 curated high-resolution defaults**: five film posters, five albums and five book / manga covers. They are imported once into private storage; if the user removes them they stay removed.
- Add screen searches:
  - films via IMDb and Douban; metadata / director / synopsis via Douban film details or OMDb;
  - albums via iTunes, NetEase Cloud Music and QQ Music;
  - books and manga via iTunes Books and Douban Books.
- Chinese and international queries are supported. Choosing a result downloads its cover and fills title, creator, year, genre, rating and synopsis automatically.
- Cover artwork, details and edits stay in the app's private storage.
- The `INTERNET` permission is used only when the user searches for a new film, album, book or manga.
- No account, ads, analytics or background services.

## Preview

![Shouj icon](docs/icon.png)

## Download

The latest APK is published on [GitHub Releases](https://github.com/tourisain/Shouj/releases/latest):

- `Shouj-1.0.5.apk` ([download](https://github.com/tourisain/Shouj/releases/download/v1.0.5/Shouj-1.0.5.apk))
- SHA-256:

```text
b345806de5ae868af51a0765087ac3823f97ac560fc84742c597adf92028e349  Shouj-1.0.5.apk
```

```bash
adb install -r Shouj-1.0.5.apk
```

## Build and release

Requirements: JDK 21, Android SDK (platform 37.2 / build-tools 37.0.0), Gradle 9.9.3. Create `local.properties` (not committed):

```properties
sdk.dir=/path/to/Android/Sdk
```

```bash
bash gradlew :app:assembleDebug     # debug build
./release.sh --no-bump              # build the current version.properties
./release.sh                        # bump patch + versionCode, build, sign, verify
./release.sh --minor                # bump minor
./release.sh --major                # bump major
```

`gradlew` prefers an installed Gradle 9.9.3 and falls back to the wrapper jar. Release builds require your own signing key at `signing/shouj-release.jks` with matching `keystore.properties` (both ignored by git); the script verifies the signer against `signing/cert.sha256`. **No release signing key is included in this repository.**

## Project structure

```text
app/src/main/kotlin/com/tourisain/shouj/
  MainActivity.kt           edge-to-edge entry point
  ui/                       home, collection, add / search, detail, editor, settings
  data/                     models, local store, cover search and metadata services
  util/                     image and formatting helpers
app/src/main/res/font/      Instrument Serif, JetBrains Mono
app/src/main/assets/defaults/  15 bundled default cover images
docs/                       banner, icon and preview assets
release.sh                  version bump + build + sign + verify + archive
tools/                      version bump and ZIP alignment helpers
version.properties          current release version
```

## Tech stack

- Kotlin + Jetpack Compose (foundation / animation, no Material components)
- `io.github.kyant0:backdrop:2.0.2`, `io.github.kyant0:shapes:1.2.1` (AndroidLiquidGlass)
- AndroidX Core / Activity Compose
- Search services: IMDb suggestion, OMDb, Douban, NetEase Cloud Music, QQ Music, iTunes Search / Books APIs

## Permissions and privacy

| Permission | Purpose |
| --- | --- |
| `INTERNET` | Searching films, albums, books and manga and downloading selected cover images |

- No location, storage, camera or microphone permissions.
- Covers, metadata and edits are stored in the app's private storage; `allowBackup=false`.
- Search queries are sent to the public services listed above only when the user searches; no account or personal data is uploaded.
- Default cover artwork: see the rights note in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Third-party notices

- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass), Apache License 2.0
- Instrument Serif and JetBrains Mono, SIL Open Font License 1.1
- AndroidX / Jetpack Compose, Apache License 2.0
- Default cover artwork and search results remain the property of their respective owners and are **not** covered by this project's code license.

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for full details.

## License

The source code in this repository is licensed under the [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International (CC BY-NC-SA 4.0)](LICENSE):

- **Attribution** — give appropriate credit to tourisain, provide a link to the license, and indicate if changes were made;
- **NonCommercial** — you may not use the material for commercial purposes; commercial use requires prior written permission from the author;
- **ShareAlike** — adaptations must be distributed under the same CC BY-NC-SA 4.0 license.

This is not an OSI-approved software license.

For commercial licensing, contact tourisain <tourisain@163.com>.

Copyright © 2026 tourisain

This repository does not contain release signing keys (`*.jks`, `keystore.properties`, `local.properties`) or build artifacts; APKs are provided only through Releases. Third-party components and fonts keep their own licenses.
## Contributing

Bug reports and pull requests are welcome via [Issues](https://github.com/tourisain/Shouj/issues). Please read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) first. Report security issues privately as described in [SECURITY.md](SECURITY.md).

## Contact

- Author: tourisain
- Email: tourisain@163.com
