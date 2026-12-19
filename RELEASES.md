# Releases

This fork uses GitHub Releases. Every tag matching `v*` triggers
`.github/workflows/release.yml`, which builds all platforms and attaches the
artifacts plus `SHA256SUMS`.

## Artifact naming

| Platform | File |
| --- | --- |
| Android universal | `stylus-<version>-android-universal.apk` |
| Linux portable | `stylus-<version>-linux-x86_64.tar.gz` |
| Linux Debian | `stylus-<version>-linux-x86_64.deb` |
| Windows portable | `stylus-<version>-windows-x86_64.zip` |
| Windows installer | `stylus-<version>-windows-x86_64.msi` |
| Checksums | `SHA256SUMS` |

## Creating a release

```bash
git checkout port/cross-platform
git pull --ff-only
git tag v1.0.0
git push origin v1.0.0
```

You can also run the workflow manually from the Actions tab and provide a
version. The workflow uses the version for the Android `versionName`, the
desktop package version and the artifact names.

### Optional signing secrets

Configure these repository secrets to sign Android release APKs:

- `STYLUS_KEYSTORE_BASE64`
- `STYLUS_KEYSTORE_PASSWORD`
- `STYLUS_KEYSTORE_ALIAS`

Without them the Android artifacts are unsigned. Desktop artifacts are not
code-signed yet; Windows SmartScreen may show a warning.

## Version history

### 1.0.0 — first Stylus release

First release under the Stylus name. Android keeps the upstream ViTune feature
set and library; the desktop application adds:

- Shared Kotlin modules: `shared/core`, `shared/network`, `shared/player`,
  `shared/radio`
- Smart radio autoplay shared by Android and desktop: multi-seed blending,
  artist cooldown, duplicate-upload filtering, discovery picks, endless refill
- Compose Desktop application for Linux and Windows with search, local music
  library folders, playlists, offline download cache, synced LRCLIB lyrics,
  ten themes, persistent settings/queue and the original ViTune desktop layout
- Android keeps the full upstream library and adds the Stylus theme presets
  and smart radio autoplay setting
- yt-dlp + Deno stream resolution with optional cookies
- FFmpeg + Java Sound playback engine
- Bundled-tool download scripts for Linux and Windows
- Linux MPRIS2 integration: play/pause/stop, next/previous, seek, volume and
  track metadata in desktop media widgets
- System tray controls on Linux and Windows, with close-to-tray and quit
- CI for shared tests, Android APK, Linux desktop bundle and Windows desktop
  bundle smoke tests
- Tag-driven release workflow for Android, Linux and Windows

Known limitations:

- Desktop local-track metadata is parsed from `Artist - Title` filenames;
  embedded audio tags are not read yet.
- Offline cache keeps downloaded files until removed manually; there is no
  cache-size setting or clear-cache UI yet.
- Unauthenticated YouTube requests may fail or truncate without a cookies.txt
  (bot check); streaming, radio and downloads all benefit from cookies.
- Windows artifacts pass CI packaging/smoke checks but have not been manually
  verified on a physical Windows machine.
- Windows media-key/SMTC integration is pending; the system tray provides
  play/pause and next/previous controls on Windows.
