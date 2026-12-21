---
version: 1
slug: "docs-index-html"
primary_target: "docs/index.html"
related_targets: []
---

# Stylus website — docs/index.html

Mode: Persuade. Primary visitor: a music listener on Android, Linux or Windows who wants to know what Stylus is and download the current release in seconds. Secondary: developers checking the repo, licence and build.

Action: download Stylus 1.0.2 for the visitor's platform (direct links to the signed universal Android APK, Linux .deb/.tar.gz, Windows .msi/.zip) and, secondarily, open the GitHub repository. Proof: real desktop and Android screenshots, real logo, release artifacts and verified platform capabilities. No invented claims, benchmarks, testimonials or fake phone captures.

Scope: pages/sections on `docs/index.html`: header, first viewport with app proof and platform downloads, Smart Radio, Library / Playlists / Offline, Lyrics, Ten Themes (working ink switcher), Desktop controls (MPRIS2 + tray), Android (Auto phone theme), installation help with direct downloads and caveats, footer credits/licence. Static HTML/CSS/JS, no build step, no external runtime dependencies, self-hosted fonts, hosted via GitHub Pages from `docs/` on `port/cross-platform`.

## Direction contract

THESIS: Stylus is the one music client for Android, Linux and Windows; this site is a print-shop press proof of the app's ten-theme ink system, refusing the dark streaming-app landing page with floating phone mockups and glowing gradients.

OWN-WORLD: Proof-white sheet, black ink, halftone dot screens, registration crosses and crop marks; one active ink from the app's ten themes carried as large flat fields, bars and trim details; wide grotesk display type with technical label type. Paper, ink, halftone, active ink — nothing else.

STORY: A listener sees the real desktop player at full scale, understands it is a complete client on three platforms, downloads 1.0.2 for their platform from the ink bar, then discovers the music features and re-inks the page through the ten theme presets.

FIRST VIEWPORT: 1440x900 proof sheet: top masthead with logo, Stylus wordmark and nav; oversized "Stylus" display headline and one-line offer; full-width ten-ink control bar as interactive theme selector; Android/Linux/Windows edition download rows visible above the fold; real desktop screenshot as the dominant proof plate with crop marks and plate caption; spot-colour field behind the plate.

FORM: grounded direction #7 (Ten-Ink Print Proof), assigned roll; seed:8c17381d097996f5. Raises: mirrored registration/trim lines (Versailles); continuous full-bleed ten-ink horizon bar (Cyclorama); halftone dot screen on plates (Riley); locked paper/black/active-ink/halftone set (PC-98); marching-dash trim on selected swatch/edition (One-bit desktop); fixed tabular platform columns (Split-Flap).

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance.

## Unresolved decisions

- Exact display and body typefaces are chosen during build and recorded in DESIGN.md.
- Android phone screenshots use the six real store captures from `fastlane/metadata/android/en-US/images/phoneScreenshots/`; the player is also shown in landscape in the lyrics section. No faked phone frames.
