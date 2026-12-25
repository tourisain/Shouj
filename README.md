# Shouj

A quiet, local-only collection for film posters, book / manga covers and music
album art. Built with Kotlin and Jetpack Compose, with liquid-glass controls from
[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
(`io.github.kyant0:backdrop:2.0.2`).

- Package: `com.tourisain.shouj`
- Min SDK: 26 · Target SDK: 37 · compileSdk 37.2
- Palette: limestone `#F1EFE7`, ink `#12110E`
- App icon: italic Instrument Serif **S**, black on limestone
- Top bar: wordmark on the far left, settings glass button on the far right, no icon
- Ships with 15 curated high-resolution defaults: five film posters, five albums,
  five book / manga covers. They are imported once into private storage; after
  the user removes them they stay removed.
- All covers stay in the app's private storage. The INTERNET permission is used
  only when the user searches for a new film, album, book or manga.
- Add screen searches IMDb and Douban for films, iTunes plus NetEase Cloud Music
  and QQ Music for albums, and iTunes Books plus Douban Books for books/manga.
  Chinese and international queries are supported. Choosing a result downloads its cover
  and fills the title, creator, year, genre, rating and synopsis automatically;
  film director and synopsis come from Douban details or OMDb.

## Build a release

`./release.sh` automatically increments `versionCode` by one and the semantic
patch version (`1.0.0` → `1.0.1`), then builds, signs, verifies and copies the APK
to `dist/` and `/sdcard/Download/DSH-Go/`.

Use `./release.sh --no-bump` to build the current `version.properties` unchanged,
or `./release.sh --minor` / `--major` for those semantic steps.

Android version rules used here:

- `versionCode` is a positive, monotonically increasing integer (never reused).
- `versionName` is `MAJOR.MINOR.PATCH`; patch increments for normal updates.
- The same signing key must be used for every update so Android accepts the upgrade.

Signing material lives in `signing/shouj-release.jks` and `keystore.properties`.
Keep both private and backed up; losing the key means future versions cannot be
installed over an existing Shouj installation.

## 开源许可

本项目**源代码**采用 [PolyForm Noncommercial License 1.0.0](LICENSE)（该许可属于「源码可用」许可，并非 OSI 定义的开源许可）：

- 可以自由学习、研究、修改、二次开发和再分发；
- **仅限非商业用途**；任何商业使用都必须事先取得作者的书面许可；
- 再分发或发布修改版本时，须保留本许可证及原有的版权与署名声明。

如需商业授权，请联系作者：tourisain <tourisain@163.com>。

Copyright © 2026 tourisain

注意：

- 本仓库不包含发布签名密钥（`*.jks`、`keystore.properties`、`local.properties`）与构建产物，自行构建请使用自己的签名配置。
- 第三方组件、字体、素材仍遵循其原有许可证，详见正文中的第三方声明 / 许可与署名或仓库内的许可文件。
- 特别注意：`third_party/p7zip/` 以及由它构建的 `app/src/main/jniLibs/libp7zip.so` 等属于第三方代码，遵循 GNU LGPL 2.1 / GPL 2.0 及 unRAR 许可限制，**不受本项目的非商业许可覆盖**；再分发时须同时遵守其原有许可并提供对应源码。

