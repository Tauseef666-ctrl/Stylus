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
git tag v1.0.2
git push origin v1.0.2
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

The current Android release signing key is stored outside the repository at
`~/.config/stylus/android-signing/` (`stylus-release.keystore` plus
`password.txt`). Back that folder up: losing it would force another signature
change for future updates.

## Version history

### 1.0.2 — Android icon fix and phone captures

- Replaced the last old-logo Android assets (`ic_launcher-playstore.png`
  and the Fastlane store icon) with the Stylus mark so every Android icon,
  the README and the store metadata match the rest of the app.
- Added six real Android phone screenshots to the website: now playing,
  Quick picks, albums, search, artist and album pages, all from the Android
  store captures in `fastlane/`.
- Website copy, navigation and downloads updated for 1.0.2.
- Re-signed the Android APK with a replacement 4096-bit RSA release key
  (`CN=Stylus, O=Stylus, C=IN`, SHA-256
  `A6:C5:2E:41:38:0A:9D:69:84:C5:DF:26:FF:3B:13:13:FE:58:08:9D:44:B4:2F:45:FF:1F:55:AF:97:3D:64:CD`)
  because the original 1.0.1 signing key was no longer available. Android
  users upgrading from 1.0.1 must uninstall it before installing 1.0.2.

### 1.0.1 — desktop layout and Android fixes

- Restored the original ViTune desktop layout: header with theme picker,
  Search/Library/Playlists tabs, search row, content pane, right-hand
  now-playing sidebar and bottom player bar with shuffle, repeat and volume.
- Added Spotify and Crimson plus the Violet, Sunset and Lime presets to the
  desktop and Android theme pickers (ten themes total).
- Android **Auto (phone)** theme follows the system light/dark mode and live
  wallpaper accent, with a red-on-black fallback.
- Playback resilience on Android and desktop: transient network, timeout,
  HTTP 403/416/429/5xx and expired-stream failures are classified and retried
  with bounded backoff instead of showing "unknown playback error". Streams are
  re-resolved and playback resumes near the last position; Android also retries
  immediately when connectivity returns. Requests now have timeouts and yt-dlp
  failures are classified with a direct Innertube fallback.
- Layout fixes: the desktop player bar no longer overflows at narrow window
  widths and empty-state suggestion chips wrap; Android keeps its upstream
  layout and hides the playback error overlay while a retry is pending.
- Android lyrics: LRCLIB results now require a real title match and blank
  cached rows are retried instead of blocking later fetches.
- Android playback: when yt-dlp is blocked, the player falls back to Innertube
  direct audio URLs. Verified on an emulator: full track playback (past the
  30-second mark) and full lyrics display.
- Applied the supplied Stylus logo to Android adaptive/legacy/round/monochrome
  icons, TV banner, Play Store/Fastlane icon, desktop PNG/ICO/SVG, tray icon
  and README.
- Refreshed the desktop screenshots and documentation; CI is green on Android,
  Linux and Windows.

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
