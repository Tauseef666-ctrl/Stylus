# Product

<!-- impeccable:product-schema 1 -->

## Platform

adaptive

## Stack

Static HTML, CSS and minimal vanilla JavaScript in `docs/`, deployed with GitHub Pages from the `port/cross-platform` branch. No build step or external runtime.

## Users

Primary product users are music listeners on Android, Linux and Windows who want a full YouTube Music client: search, local files, playlists, radio, lyrics, offline cache and desktop media controls.

Primary website visitors are those same listeners arriving to find out what Stylus is and download the current release for their platform in seconds. Secondary visitors are developers and open-source contributors checking the repository, licence and build instructions.

## Product Purpose

Stylus is a personal, cross-platform music player built on the open-source ViTune Android app. It keeps the upstream Android library, adds a shared Kotlin core, and brings the same music experience to Linux and Windows through a Compose Desktop app.

Success means a listener can download the right artifact and start playing, and can tell from the site that Stylus is a complete client rather than an Android-only port.

## Positioning

One music client across Android, Linux and Windows: the upstream Android app plus a purpose-built desktop app with the original ViTune desktop layout, the same smart radio engine and the same ten-theme set. Desktop adds a local library, offline cache, synced lyrics, MPRIS2 media controls and system tray controls. Android adds **Auto (phone)** theming that follows the system mode and live wallpaper accent.

## Operating Context

- Downloads are published as GitHub Releases on `Tauseef666-ctrl/Stylus`; the current release is **1.0.2**.
- Android: universal APK (arm64-v8a + x86_64).
- Linux: portable `.tar.gz` and `.deb`; bundled `yt-dlp`, Deno and static FFmpeg, MPRIS2 and tray support.
- Windows: `.msi` installer and `.zip` portable build; CI-built and not yet manually tested on physical Windows hardware.
- Desktop live YouTube playback can hit YouTube's bot check and needs user-supplied cookies in Netscape format.
- The site is hosted at `https://tauseef666-ctrl.github.io/Stylus/` from `docs/`.
- Stylus is a fork of ViTune by bartoostveen and 25huizengek1, licensed GPL-3.0, and is not affiliated with YouTube or Google.

## Capabilities and Constraints

- YouTube Music search, queue management and persistent playback settings.
- Smart radio autoplay: related-track blending, artist cooldown, duplicate-upload handling, low-quality upload filtering, occasional discovery pick; shared by Android and desktop.
- Local library for MP3, M4A, AAC, FLAC, WAV, OGG, OPUS, WEBM and WMA files.
- Playlists, offline cache, synced LRCLIB lyrics with line highlighting and auto-scroll.
- Ten themes: Spotify (desktop default), Crimson, Violet, Sunset, Lime, Midnight, Amber, Ocean, Rose, Graphite.
- Android: upstream features and settings preserved; **Auto (phone)** default, ten accent presets, Material You.
- Desktop: original ViTune layout, shuffle/repeat/volume, yt-dlp + Deno + FFmpeg playback, MPRIS2, tray controls.
- Web/WASM client is planned, not shipped. Do not present it as available.
- Do not invent prices, user counts, benchmarks, testimonials, awards, or commercial claims. Stylus is free and open source under GPL-3.0.

## Brand Commitments

- Product name is **Stylus**; app id `app.stylus.android`; MPRIS name `org.mpris.MediaPlayer2.stylus`.
- Logo: supplied original geometric mark — a black rounded square containing a white rounded square with five black rounded cut-out shapes. Assets: `desktopApp/icons/icon.svg`, `app/src/main/ic_launcher-playstore.png`.
- Theme identity: Spotify default green `#1db954` on black `#000000` / `#121212`; Crimson red `#ff3b30` on black; the remaining themes use the accent values in `core/ui/src/main/kotlin/app/stylus/core/ui/ColorPalette.kt`.
- Voice: plain, concise, technical enough to be credible, no hype or marketing superlatives.
- Preserve GPL-3.0 attribution and upstream ViTune credit everywhere.

## Evidence on Hand

- Real desktop screenshots: `docs/screenshots/desktop-library.png`, `desktop-playing.png`, `desktop-playlists.png`, `desktop-search.png`.
- Real Android captures: `docs/screenshots/android-lyrics.png` (emulator landscape) and six phone screenshots from `fastlane/metadata/android/en-US/images/phoneScreenshots/` copied to `docs/screenshots/android-*.png`.
- Real logo assets: `desktopApp/icons/icon.svg`, `desktopApp/icons/icon.png`, `app/src/main/ic_launcher-playstore.png`.
- Feature and platform details: `README.md`, `RELEASES.md`, `todo.txt`.
- Release artifacts: GitHub Releases for `v1.0.2` (Android APK; Linux `.tar.gz`/`.deb`; Windows `.zip`/`.msi`; `SHA256SUMS`).
- Android runtime verified on an emulator: full track playback past 30 seconds and full lyrics display. Desktop local playback verified; live YouTube desktop playback blocked by bot-check in the test network.
- Android phone screenshots come from the app's real `fastlane` store captures, not mocks.

## Product Principles

1. One player, three platforms: every page and release treats Android, Linux and Windows as first-class.
2. Show the working app: real screenshots and real capabilities beat abstract promises.
3. Download in one move: platform choices are visible immediately and point at the current release.
4. Honest open source: credits, licence, limitations and build details stay visible.
5. Keep the door open: the site is static, fast, accessible and easy to maintain in the same repo as the app.

## Accessibility & Inclusion

No formal accessibility audit has been recorded for the apps or the website yet. The website should meet WCAG AA contrast, work with keyboard only, respect reduced-motion preferences, and remain legible from 320px phones to wide desktops.
