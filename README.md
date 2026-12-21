<div align="center">
    <img src="./app/src/main/ic_launcher-playstore.png" width="128" height="128" style="display: block; margin: 0 auto"/>
    <h1>Stylus</h1>
    <p>A cross-platform YouTube Music client for Android, Linux and Windows</p>
</div>

---

Stylus is a personal, cross-platform music player built on the open-source
[ViTune](https://github.com/bartoostveen/ViTune) project by
[bartoostveen](https://github.com/bartoostveen) and
[25huizengek1](https://github.com/25huizengek1). It keeps the upstream Android
library and adds a shared Kotlin layer plus a Compose Desktop application for
Linux and Windows. Stylus is not affiliated with the upstream project; all
upstream copyright notices and GPL-3.0 licensing remain in place.

## Latest release

**Stylus 1.0.2** is out now:
[download for Android, Linux and Windows](https://github.com/Tauseef666-ctrl/Stylus/releases/tag/v1.0.2) ·
[website](https://tauseef666-ctrl.github.io/Stylus/) ·
[release notes](RELEASES.md#102--android-icon-fix-and-phone-captures).

This release replaces the last old Android logo assets with the Stylus mark
and adds six real Android phone screenshots to the website. It carries the
same desktop layout, ten themes and playback fixes as 1.0.1.

## Desktop preview

| Local library | Local playback |
| --- | --- |
| ![Local library](docs/screenshots/desktop-library.png) | ![Playing](docs/screenshots/desktop-playing.png) |
| **Playlists** | **Search** |
| ![Playlists](docs/screenshots/desktop-playlists.png) | ![Search](docs/screenshots/desktop-search.png) |

## Platform status

| Platform | Artifact | Status |
| --- | --- | --- |
| Android | APK (arm64-v8a, x86_64) | Upstream features, smart radio autoplay, Auto phone theme + Stylus themes |
| Linux x86_64 | `.tar.gz` and `.deb` | Search, libraries, playlists, offline cache, radio, lyrics, themes |
| Windows x86_64 | `.zip` and `.msi` | Same desktop build; needs manual testing |
| Web / WASM | — | Planned |

### Smart radio autoplay

All three platforms share the same smart radio engine (`shared/radio`). It
keeps the music going when a queue or playlist ends and builds a varied mix
instead of repeating the same seed:

- blends related tracks from the current track and the last few played tracks
- boosts same-artist, same-album and similar-length tracks while enforcing an
  artist cooldown so the mix does not get stuck on one artist
- avoids repeating tracks, and treats different uploads of the same song as
  duplicates
- filters low-quality lyric/karaoke uploads and occasionally surfaces a
  discovery pick from deeper in the pool
- works from local Android songs too (the seed is matched against YouTube
  Music)

On desktop, use the radio button on any search result or **Start fresh radio
mix** in the sidebar. On Android, it powers **Start radio** and the
**Smart radio autoplay** setting (on by default).

### Desktop

The desktop app supports:

- YouTube Music search, queue management and persistent playback settings
- Smart radio autoplay and "Made for you" recommendations
- Local library: add music folders and scan MP3, M4A, AAC, FLAC, WAV, OGG,
  OPUS, WEBM and WMA files; local tracks can seed smart radio too
- Playlists: create/delete playlists, add tracks from search or local library,
  play a playlist and remove tracks
- Offline cache: download songs to the local cache and play them from disk
  next time (shown with a saved icon in track lists)
- Synced LRCLIB lyrics with line highlighting and auto-scroll
- Ten themes: Spotify (default), Crimson, Violet, Sunset, Lime, Midnight,
  Amber, Ocean, Rose and Graphite
- Original ViTune desktop layout: header with theme picker, Search/Library/
  Playlists tabs, search row, content pane, right-hand now-playing sidebar and
  a bottom player bar with shuffle, repeat and volume controls
- Stream resolution through yt-dlp (with Deno for JavaScript challenges)
- Playback through FFmpeg and Java Sound
- Optional cookies for age-restricted or bot-checked requests
- MPRIS2 media controls on Linux: play, pause, stop, next/previous, seek,
  volume and track metadata in the desktop media widget and lock screen
- System tray controls on Linux and Windows: play/pause, next/previous, show
  the window and quit; closing the window keeps Stylus running in the tray

Windows media-key/SMTC integration is still on the [roadmap](./todo.txt).

### Android customization

Upstream appearance, layout and player options are all preserved: Material You
and dynamic color, light/dark/AMOLED modes, fonts, thumbnail roundness, hideable
home/settings tabs, player layouts, seek bar styles, lyrics options and more.
Stylus adds ten theme presets (Spotify, Crimson, Violet, Sunset, Lime, Midnight,
Amber, Ocean, Rose, Graphite) to **Settings → Appearance → Accent color
source**, matching the desktop themes.

**Auto (phone)** is the default on fresh installs: it follows the phone's
system light or dark mode and pulls the live wallpaper accent (Material You) so
Stylus matches the rest of the phone UI. On dark mode it uses deep black
surfaces, and when the system accent is unavailable it falls back to
red-on-black (Crimson). Pick **Crimson** if you want that red/black look
permanently regardless of the phone's system theme.

## Installation

Download the latest artifacts from the
[releases page](https://github.com/Tauseef666-ctrl/Stylus/releases).

### Android

Install the universal APK:

- `stylus-<version>-android-universal.apk` — contains both arm64-v8a and x86_64
  native libraries and works on phones, tablets and emulators

Release APKs are signed when the repository signing secrets are configured.
Otherwise CI publishes unsigned APKs that Android will refuse to install until
you sign them yourself.

### Linux

Use the `.deb` on Debian/Ubuntu:

```bash
sudo apt install ./stylus-<version>-linux-x86_64.deb
```

Or unpack the portable archive anywhere:

```bash
tar -xzf stylus-<version>-linux-x86_64.tar.gz
./Stylus/bin/Stylus
```

The archive and the `.deb` bundle `yt-dlp`, Deno and a static FFmpeg, so no
system packages are required beyond a desktop environment and Java Sound
support (`libasound2`).

On Linux, Stylus registers `org.mpris.MediaPlayer2.stylus` on the session bus.
Desktop shells such as GNOME, KDE, Cinnamon and Xfce show it in their media
widgets automatically. If the widget does not appear, make sure the app is
running inside a normal desktop session with a D-Bus session bus.

### Windows

Use the `.msi` installer or unpack the `.zip` and run `Stylus\Stylus.exe`.
The bundled `tools` directory contains `yt-dlp.exe`, `deno.exe` and
`ffmpeg.exe`.

Windows builds are produced by CI but have not been manually tested on a
physical Windows machine yet. Please report issues.

## YouTube cookies (desktop)

YouTube increasingly asks automated clients to prove they are not a bot.
yt-dlp works best with cookies exported from a browser you are signed in with.
Export them in Netscape format and place the file at:

- Linux: `~/.config/stylus/cookies.txt`
- Windows: `%APPDATA%\Stylus\cookies.txt`

Or point `STYLUS_COOKIES` at the file. Cookies stay on your machine and are
never uploaded.

On networks with broken IPv6 routing, yt-dlp can hang while fetching the watch
page. Stylus passes `--force-ipv4` by default; set `STYLUS_YTDLP_IPV6=1` to
keep IPv6 for IPv6-only machines.

## Build from source

### Prerequisites

- JDK 25
- Android SDK with platform 37.2, build-tools 37.0.0, NDK 30.0.16248370 and
  CMake 4.1.2 (only for the Android app)

The Gradle wrapper downloads Gradle itself.

### Desktop (Linux / Windows)

```bash
./gradlew -Pstylus.desktopOnly=true :desktopApp:run
```

`-Pstylus.desktopOnly=true` skips the Android-only modules, so no Android SDK is
needed. During development the app looks for `yt-dlp`, `deno` and `ffmpeg` in
`tools/`, `.toolchain/bin/`, the working directory and `PATH`. You can also set
`STYLUS_YTDLP`, `STYLUS_FFMPEG` and `STYLUS_TOOLS` explicitly.

Build a distributable and add the helper binaries:

```bash
./gradlew -Pstylus.desktopOnly=true :desktopApp:createDistributable
scripts/fetch-tools.sh          # Linux
# scripts/fetch-tools.ps1       # Windows (PowerShell)
```

The result is in `desktopApp/build/compose/binaries/main/app/Stylus`.

For Linux packages:

```bash
./gradlew -Pstylus.desktopOnly=true :desktopApp:packageDeb
```

For Windows, install [WiX Toolset 3](https://wixtoolset.org/) and run:

```powershell
./gradlew -Pstylus.desktopOnly=true :desktopApp:packageMsi
```

### Android

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

## Release process

Push a tag such as `v1.0.2`. The
[release workflow](./.github/workflows/release.yml) builds all platforms and
publishes a GitHub Release containing:

- Android APKs (universal, arm64-v8a + x86_64)
- Linux `.tar.gz` and `.deb`
- Windows `.zip` and `.msi`
- `SHA256SUMS`

Optional Android signing secrets:

- `STYLUS_KEYSTORE_BASE64` — base64 of the keystore file
- `STYLUS_KEYSTORE_PASSWORD`
- `STYLUS_KEYSTORE_ALIAS`

Version handling: tags drive the version name (`v1.0.2` becomes `1.0.2`) and
the Android version code (`1.0.2` becomes `10000200`). `ANDROID_VERSION_CODE`
can still override the code for local experiments.

## Testing

See [TESTING.md](./TESTING.md) for the manual checklist and the CLI smoke
tests. CI covers shared unit tests, the Android debug APK, and a Linux desktop
bundle smoke test.

## Project layout

```text
app/                 Android application (upstream)
core/, compose/, providers/   upstream Android/shared modules
shared/core/         cross-platform models and utilities
shared/network/      search, stream resolution and lyrics
shared/player/       playback engine abstraction + FFmpeg engine
shared/radio/        smart radio engine shared by Android and desktop
desktopApp/          Compose Desktop application
scripts/             helper-binary download scripts
```

See [todo.txt](./todo.txt) for the full port plan and current progress.

## Acknowledgments

- [**bartoostveen/ViTune**](https://github.com/bartoostveen/ViTune) and
  [**25huizengek1/ViTune**](https://github.com/25huizengek1/ViTune) — the
  upstream Android application.
- [**YouTube-Internal-Clients**](https://github.com/zerodytrash/YouTube-Internal-Clients):
  A Python script that discovers hidden YouTube API clients. Just a research project.
- [**ionicons**](https://github.com/ionic-team/ionicons): Premium hand-crafted icons built by Ionic,
  for Ionic apps and web apps everywhere.
- The Stylus logo is an original design created for this fork.
- [**yt-dlp**](https://github.com/yt-dlp/yt-dlp), [**Deno**](https://deno.com/) and
  [**FFmpeg**](https://ffmpeg.org/) for making desktop playback possible.

## License

GPL-3.0. See [LICENSE](./LICENSE). All upstream copyright notices remain in
place; this fork is distributed under the same license.

## Disclaimer

This project and its contents are not affiliated with, funded, authorized, endorsed by, or in any
way associated with YouTube, Google LLC or any of its affiliates and subsidiaries.

Any trademark, service mark, trade name, or other intellectual property rights used in this project
are owned by the respective owners.
