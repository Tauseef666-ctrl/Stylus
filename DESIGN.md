---
name: Stylus
description: Print-shop press proof of the app's ten-theme ink system — the marketing site for the cross-platform YouTube Music client.
colors:
  primary: "#1db954"
  ink-crimson: "#ff3b30"
  ink-violet: "#a78bfa"
  ink-sunset: "#ff9f43"
  ink-lime: "#a3e635"
  ink-midnight: "#8ab4f8"
  ink-amber: "#e7be63"
  ink-ocean: "#5fd3c4"
  ink-rose: "#f08ca8"
  ink-graphite: "#d7dce3"
  paper: "#f4f4f1"
  paper-2: "#e8e8e4"
  ink-black: "#11110f"
  soft: "#56564f"
  line: "#cacac4"
  dark-soft: "#c6c4bb"
  dark-line: "#4b4a45"
typography:
  display:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "clamp(4.4rem, 13vw, 9.2rem)"
    fontWeight: 860
    lineHeight: 0.8
    letterSpacing: "-0.04em"
  display-mobile:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "clamp(3.8rem, 20vw, 5.6rem)"
    fontWeight: 860
    lineHeight: 0.8
    letterSpacing: "-0.04em"
  headline:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "clamp(2.1rem, 3.7vw, 3.45rem)"
    fontWeight: 800
    lineHeight: 0.98
    letterSpacing: "-0.035em"
  headline-band:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "clamp(2.4rem, 5vw, 4.55rem)"
    fontWeight: 850
    lineHeight: 0.93
    letterSpacing: "-0.04em"
  wordmark:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "1.65rem"
    fontWeight: 820
    lineHeight: 1
    letterSpacing: "-0.03em"
  wordmark-mobile:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "1.45rem"
    fontWeight: 820
    lineHeight: 1
    letterSpacing: "-0.03em"
  title-xl:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "clamp(1.3rem, 2vw, 1.68rem)"
    fontWeight: 800
    lineHeight: 1
    letterSpacing: "-0.02em"
  title-fluid:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "clamp(1.2rem, 1.9vw, 1.45rem)"
    fontWeight: 780
    lineHeight: 1.15
    letterSpacing: "-0.02em"
  title:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "1.32rem"
    fontWeight: 760
    lineHeight: 1.15
    letterSpacing: "-0.02em"
  title-sm:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "1.12rem"
    fontWeight: 740
    lineHeight: 1.15
    letterSpacing: "-0.01em"
  card-title:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "1.03rem"
    fontWeight: 760
    lineHeight: 1.2
    letterSpacing: "-0.01em"
  offer:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "clamp(1.02rem, 1.3vw, 1.2rem)"
    fontWeight: 500
    lineHeight: 1.4
    letterSpacing: "-0.005em"
  lead:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "1.01rem"
    fontWeight: 400
    lineHeight: 1.55
    letterSpacing: "0em"
  body:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "17px"
    fontWeight: 400
    lineHeight: 1.6
    letterSpacing: "0em"
  body-sm:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "0.92rem"
    fontWeight: 400
    lineHeight: 1.55
    letterSpacing: "0em"
  note:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "0.88rem"
    fontWeight: 400
    lineHeight: 1.6
    letterSpacing: "0em"
  button:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "0.9rem"
    fontWeight: 700
    lineHeight: 1
    letterSpacing: "0em"
  button-sm:
    fontFamily: "Archivo, Helvetica Neue, Arial, sans-serif"
    fontSize: "0.84rem"
    fontWeight: 700
    lineHeight: 1
    letterSpacing: "0em"
  compact:
    fontFamily: "Spline Sans Mono, SFMono-Regular, Consolas, monospace"
    fontSize: "0.8rem"
    fontWeight: 600
    lineHeight: 1.5
    letterSpacing: "0em"
  label:
    fontFamily: "Spline Sans Mono, SFMono-Regular, Consolas, monospace"
    fontSize: "0.75rem"
    fontWeight: 600
    lineHeight: 1.5
    letterSpacing: "0.08em"
  label-sm:
    fontFamily: "Spline Sans Mono, SFMono-Regular, Consolas, monospace"
    fontSize: "0.72rem"
    fontWeight: 600
    lineHeight: 1.5
    letterSpacing: "0.07em"
rounded:
  none: "0px"
spacing:
  gutter: "48px (40px <=1100px, 28px <=820px, 20px <=560px)"
  section: "96px 48px (80px 40px <=1100px, 64px 28px <=820px, 52px 20px <=560px)"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.ink-black}"
    typography: "{typography.button}"
    rounded: "{rounded.none}"
    padding: "0 16px"
    height: "44px"
  button-primary-hover:
    backgroundColor: "{colors.ink-black}"
    textColor: "{colors.paper}"
    typography: "{typography.button}"
    rounded: "{rounded.none}"
    padding: "0 16px"
    height: "44px"
  button-dark:
    backgroundColor: "{colors.ink-black}"
    textColor: "{colors.paper}"
    typography: "{typography.button}"
    rounded: "{rounded.none}"
    padding: "0 16px"
    height: "44px"
  button-dark-hover:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink-black}"
    typography: "{typography.button}"
    rounded: "{rounded.none}"
    padding: "0 16px"
    height: "44px"
  button-header-cta:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.ink-black}"
    typography: "{typography.button}"
    rounded: "{rounded.none}"
    padding: "0 14px"
    height: "38px"
  text-link:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink-black}"
    typography: "{typography.label}"
    rounded: "{rounded.none}"
    padding: "0 2px"
    height: "44px"
  swatch:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink-black}"
    rounded: "{rounded.none}"
    padding: "0px"
  plate-stage:
    backgroundColor: "{colors.primary}"
    rounded: "{rounded.none}"
    padding: "clamp(14px, 2vw, 24px)"
  inline-code:
    backgroundColor: "{colors.paper-2}"
    textColor: "{colors.ink-black}"
    rounded: "{rounded.none}"
    padding: "1px 4px"
---

# Design System: Stylus

## Overview

**Creative North Star: "The Ten-Ink Press Proof"**

Stylus is the one music client for Android, Linux and Windows, and its website is a print-shop press proof of the app's ten-theme ink system. A proof-white sheet, black ink, halftone dot screens, registration crosses and crop marks carry the page; one active ink — whichever of the app's ten themes is pressed — runs through it as flat fields, bars and trim details. The page refuses the category default of a dark streaming-app landing page with floating phone mockups and glowing gradients.

Density alternates like a press sheet: a loud masthead and proof plate, a tight ledger of radio rules, a full-dark library band, a quiet lyrics spread, the ten-swatch ink room, a two-column spec table, then a full-bleed active-ink download field. Everything visible is real: captures of the running app, the supplied geometric mark, and the ten accent values from the app's own palette. There is no illustration and no invented screenshot.

**Key Characteristics:**
- Proof-white paper (`paper`) and black ink (`ink-black`), with one active ink from the app's ten themes carried as large flat fields and trim.
- Wide, heavy Archivo display type (stretch 110–125%, weights 720–860) against 0.75rem Spline Sans Mono technical labels in uppercase.
- Zero rounded corners, 1.5px structural black borders, hairline dividers, and no shadows anywhere.
- Print furniture as components: a full-bleed ten-ink horizon bar, crop marks around screenshot plates, registration crosses, halftone dot screens on ink fields, and a marching-dash trim on the selected ink.
- Flat tonal depth: paper → black band → full-ink band, never elevation.

## Colors

**Color character:** locked press palette — neutral proof white, warm-black ink, four grey tints for rules and secondary text, and ten accent inks taken verbatim from the app's `ColorPalette.kt`. Each ink has exactly one job: the active ink.

### Primary
- **Spotify Ink** (`primary`): the default active ink and desktop default theme. Drives `.ink-mark` highlight, primary buttons, plate stages, check marks, the download band field, and the split-colour auto chip.

### Secondary (interchangeable active inks)
The remaining nine app theme inks are co-equal alternatives selected through `html[data-ink]` and exposed in the ink bar and swatch grid:
- **Crimson Ink** (`ink-crimson`), **Violet Ink** (`ink-violet`), **Sunset Ink** (`ink-sunset`), **Lime Ink** (`ink-lime`), **Midnight Ink** (`ink-midnight`), **Amber Ink** (`ink-amber`), **Ocean Ink** (`ink-ocean`), **Rose Ink** (`ink-rose`), **Graphite Ink** (`ink-graphite`). Each is also the Crimson fallback for Android's Auto (phone) theme.

### Neutral
- **Proof White** (`paper`): page sheet, dark-band text, card and swatch backgrounds. Neutral, never warm cream.
- **Proof White Shade** (`paper-2`): inline code chips and secondary fills.
- **Press Black** (`ink-black`): all body and display text, structural borders, dark library band, ink-bar trim.
- **Soft Ink** (`soft`): secondary prose, mono labels and plate captions on paper.
- **Hairline** (`line`): 1px section and list dividers on paper.
- **Dark Band Soft** (`dark-soft`): secondary prose and captions on the black band.
- **Dark Band Hairline** (`dark-line`): dividers on the black band.

### Named Rules
**The One Active Ink Rule.** Exactly one theme ink is live at a time, held in the `--ink` custom property. Re-inking swaps `html[data-ink]`; no other hue, gradient or tint is introduced anywhere on the page.

**The Black-on-Ink Rule.** Text and icons that sit on an ink field are always `ink-black`, never white and never grey. Every one of the ten inks clears 4.5:1 against `ink-black` (the lowest is Crimson at 5.3:1), so every ink is safe as a button, highlight or full-bleed field.

**The Proof-White Rule.** Paper is a neutral proof white, not a cream or beige stock. A warm ground reads as stationery, not a press sheet.

## Typography

**Display Font:** Archivo (variable, weight 100–900, width 62–125%; fallback Helvetica Neue, Arial)
**Body Font:** Archivo (same variable face; the page runs on one grotesk)
**Label/Mono Font:** Spline Sans Mono (variable, weight 400–700; fallback SFMono-Regular, Consolas)

**Character:** One wide grotesk does all the talking, tightening to -0.04em tracking at display sizes and widening to 118–125% for headlines and wordmarks; a single technical mono supplies the press-proof annotation voice. Nothing italic, nothing serif, nothing decorative.

### Hierarchy
- **Display** (`display`, `display-mobile`; Archivo 860, line-height 0.8, tracking -0.04em, stretch 125%): the hero wordmark "Stylus" only; one per page, stepping down to the mobile clamp below 760px.
- **Headline** (`headline`, `headline-band`; Archivo 800–850, line-height 0.93–0.98, stretch 118–122%): section headings with balanced wrapping; the download band runs on the larger band clamp.
- **Wordmark** (`wordmark`, `wordmark-mobile`; Archivo 820, line-height 1, stretch 118%): the header and footer "Stylus" lockup beside the logo mark.
- **Title** (`title-xl`, `title-fluid`, `title`, `title-sm`; Archivo 740–800, line-height 1–1.15, stretch 112–118%): platform names in download rows, Desktop/Android column headings, the radio ledger heading, and library fact headings.
- **Card title** (`card-title`; Archivo 760, 1.03rem): edition names, swatch names and install-column headings.
- **Offer** (`offer`; Archivo 500): the one-line hero offer beside the display wordmark.
- **Lead** (`lead`; Archivo 400, 1.01rem, line-height 1.55): section intros, lyrics copy, download intro and hero intro; held near 46–58ch.
- **Body** (`body`; Archivo 400, 17px, line-height 1.6): base reading size for plain paragraphs.
- **Body small** (`body-sm`; Archivo 400, 0.92rem, line-height 1.55): list copy, nav links, spec values, edition files and footer links.
- **Note** (`note`; Archivo 400, 0.88rem, line-height 1.6): ledger notes, install instructions, credits and secondary spans.
- **Button** (`button`, `button-sm`; Archivo 700, 0.9rem / 0.84rem, line-height 1): standard and compact button labels.
- **Compact** (`compact`; Spline Sans Mono 600, 0.8rem): underlined secondary download links and tight mobile header controls.
- **Label** (`label`; Spline Sans Mono 600, 0.75rem, tracking 0.08em, uppercase): the shared mono label group — plate captions and numbers, edition specs and sizes, ledger labels, theme status, footer headings, ink names.
- **Micro label** (`label-sm`; Spline Sans Mono 600, 0.72rem, tracking 0.07em, uppercase): swatch "In use" badge, spec-table terms and install command blocks.

### Named Rules
**The Two-Voice Rule.** Archivo carries every display and body word; Spline Sans Mono is reserved for labels, specs, captions, sizes, code and ink names. Never set prose in mono; never set a label in Archivo.

**The Scale Rule.** Every size on the page is one of the documented steps above; near-duplicate 0.8x/0.8x sizes collapse to the nearest step rather than adding a new one. Functional and content-bearing text never goes below 0.72rem (11.5px), the standard label size is 0.75rem (12px), and sizes are set in rem so browser zoom scales the proof.

## Layout

A single 1320px maximum container (`--wrap`) centred in a breakpointed gutter: 48px above 1100px, 40px to 1100px, 28px to 820px, and 20px to 560px. Sections are full-bleed bands with `96px 48px` padding, stepping to `80px 40px` at 1100px, `64px 28px` at 820px, and `52px 20px` at 560px; the download band trims its bottom padding one more step. The ink bar, the black library band and the ink download band span the full viewport width while their content stays inside the container.

- **Hero:** two-column grid (1.55fr / 0.85fr) with the display heading and one-line offer spanning the top row, the proof plate on the left and the download rail on the right. Rail stacks: intro, site-ink indicator, three platform edition rows, release meta link.
- **Section head:** split grid (1.06fr / 0.94fr) with heading left and intro paragraph right, aligned to the baseline of the heading.
- **Content grids:** features 1.25fr / 0.75fr (plate + ledger); library 1.32fr / 0.78fr with the second plate dropped down; lyrics 0.82fr / 1.18fr; desktop-vs-Android two equal columns of definition rows.
- **Download band:** four fixed tabular columns (platform, files, size, actions) of 0.55fr / 2fr / 0.5fr / auto, then a three-column install grid, then full-width notes and link row.
- **Swatch grid:** five columns on desktop, two below 760px, with the chip above a two-line info strip.
- **Breakpoints:** 1100px hides the nav and steps section gutters to 40px; 960px collapses all two-column grids to one column and restacks edition rows (platform + size, files, actions); 820px steps gutters to 28px; 760px tightens header and hero type, restacks download rows into a single column, and drops decorative crop marks and the corner registration cross; 560px steps gutters to 20px; 400px tightens header controls.

## Elevation & Depth

**Flat ink, no shadows.** The system uses no box-shadows, no glows and no blur. Depth comes from tonal inversion and border weight: proof-white sheet → press-black library band → full active-ink download field, each separated by a 1.5–2px black rule. The only state motion with a vertical dimension is the button press (1px down). Layering inside a band is done with a 1.5px frame around screenshot plates sitting on the flat ink-and-halftone plate stage.

### Named Rules
**The Flat-Ink Rule.** No shadows, no glows, no glass. If an element needs separation, invert the field or draw a 1.5px black rule.

## Shapes

Every corner is square (`rounded.none`, 0px): buttons, swatches, plates, chips, code, inputs. No pills, no circles, no rounded cards. Structural borders are 1.5px solid `ink-black`; section and list hairlines are 1px `line` (or `dark-line` on the black band); the top rule of the editions table and the footer is 2px.

Recurring print geometry carries the form language: 13px crop-mark corner brackets offset outside each plate (10px on mobile), 17px registration crosses in the gutter, a halftone dot screen built from a 1px radial dot on a 9px cell and tinted from `ink-black` at 15–17% opacity, and a marching-dash trim (1.5px black dashes, 5px on / 5px off, marching over 7s) inset inside the selected ink segment and selected swatch chip. The split Auto (phone) chip is a 48px square divided light/dark with a live ink square at its centre.

## Components

### Buttons
- **Shape:** square corners, 1.5px solid `ink-black` border, 44px minimum height, 0 16px padding; icon 1.05em with square line caps and 1.8 stroke.
- **Primary:** active ink background, `ink-black` label, Archivo 700 0.9rem. Transition background/colour 240ms on `cubic-bezier(0.16, 1, 0.3, 1)`.
- **Hover / Active:** inverts to `ink-black` background with `paper` text; active nudges down 1px.
- **Header CTA:** same primary treatment at 38px height on desktop, 0 14px padding, 0.84rem; at 760px and below it steps to 44px height, 0 12px padding, 0.8rem (9px side padding at 400px).
- **Dark:** on the ink download band — `ink-black` background with `paper` text; hover inverts to `paper` background with `ink-black` text.
- **Text link:** mono 0.8rem 600 underlined at 1px with 3px underline offset and a 44px hit height; hover thickens the underline to 2px.
- **Focus:** global 2px solid outline, 3px offset, black on paper, paper on the black band, black on the ink band (via `--focus`).

### Ink Bar (signature)
- A full-bleed control bar of ten equal segments, 24px tall (32px on mobile), implemented as real buttons with `aria-pressed`.
- Each segment shows its ink chip (`--chip`); hover darkens it 8%; the pressed segment gets an inset 4px marching-dash trim and a second, inset focus ring.
- Clicking any segment or swatch re-inks the page (CSS custom property, `aria-pressed`, ink labels, theme-color meta and saved choice in `localStorage`).

### Swatches
- **Shape:** 1.5px solid `ink-black` border, square; chip area 76–110px above a paper info strip with name (Archivo 720, 1.03rem, stretch 110%) and hex (mono 0.75rem, `soft`).
- **State:** selected swatch shows a 0.72rem "In use" badge in the info strip and an 8px-inset marching-dash trim over the chip; hover inverts the info strip to `ink-black` with `paper` text and `dark-soft` hex.

### Plates (signature)
- Screenshot figures framed by a 1.5px black border on a plate stage: active ink fill plus the halftone dot screen, padding `clamp(14px, 2vw, 24px)`, with four crop-mark brackets offset 10px outside the stage.
- The screenshot sits inside a second 1.5px `ink-black` (or `paper` on the dark band) frame; caption below in mono 0.75rem `soft` with a black "Plate 0N" number. Real captures only.

### Edition Picker & Download Rows
- Tabular rows separated by 1px hairlines under a 1.5px black top rule: platform name in wide Archivo 760, file spec in mono, size in mono `tabular-nums`, actions right-aligned. In the download band the same data becomes four fixed columns with 2px black rules.

### Ledger & Spec Lists
- Definition-style rows: 1.5px black top rule, 1px hairline dividers, mono uppercase label column (122px in the radio ledger; `minmax(128px, 0.34fr)` in the spec list) beside Archivo prose. Below 760px the ledger label stacks above its prose. Used for "How the mix stays varied" and the Desktop / Android spec tables.

### Header & Navigation
- 68px paper bar with a 1.5px black bottom rule: 38px logo mark plus Archivo 820 1.65rem wordmark (stretch 118%), nav links at 0.92rem 500 with a 2px black underline on hover, GitHub text link and the primary header CTA pushed right. Nav hides below 1100px; header controls remain.

### Focus & Hit Targets
- Ink bar segments and swatches are real `<button>` elements. Primary buttons, text links and the GitHub header link meet 44px height; the header CTA is 38px on desktop and 44px at 760px and below. Nav, footer and download-list links carry a minimum 24px target; the ink bar is 24px tall on desktop and 32px on mobile. Focus-visible is never removed; the ink bar moves its outline inside the segment so it is not clipped.

## Do's and Don'ts

### Do:
- **Do** drive every accent through `--ink` and the ten `html[data-ink]` rules; re-inking must change the whole page from one attribute.
- **Do** set `ink-black` text on every ink field and ink chip — all ten inks pass 4.5:1 against it.
- **Do** keep corners square (0px radius), structural borders at 1.5px `ink-black`, and hairlines at 1px `line`.
- **Do** keep the proof sheet a neutral proof white (`paper`), never cream.
- **Do** use the halftone dot screen and crop marks only on ink fields and screenshot plates, never as generic background decoration.
- **Do** ship only real app captures in plates, each carrying its embedded origin provenance.
- **Do** keep functional text at 0.72rem or larger (0.75rem standard label size).
- **Do** preserve focus rings, 44px primary hit targets, at least 24px on text links, `aria-pressed` on ink controls, and reduced-motion override (the marching trim stops).

### Don't:
- **Don't** add rounded corners, pills, circles, box-shadows, glows or glass.
- **Don't** use white, grey or a second accent for text on ink fields.
- **Don't** introduce any hue beyond the ten inks and the neutral ink tints; no gradient text or gradient fills.
- **Don't** revert to the dark streaming-app landing page vocabulary: floating phone mockups, glowing gradients, cards on a dark ground.
- **Don't** fake an Android phone capture, invent benchmarks, user counts or testimonials.
- **Don't** tint secondary text with warm cream or brown; use `soft` on paper and `dark-soft` on black.

### Detector advisories (intentional)

The shipped detector leaves three advisory findings, all called for by the surface brief's FORM rather than accidental decoration: `repeating-stripes-gradient` is the marching-dash trim on the pressed ink segment and selected swatch, and the two `codex-grid-background` hits are the mirrored crop-mark brackets and proof-sheet gutter tick lines drawn with gradient layers, not decorative grid fields. No undersized-text, cream-palette or cramped-padding findings remain.

### Asset provenance

All eleven shipped rasters under `docs/screenshots/` are real captures: `desktop-library.png`, `desktop-playing.png`, `desktop-playlists.png` and `desktop-search.png` from the Linux Compose Desktop build, `android-lyrics.png` from the Android test emulator in landscape (`adb exec-out screencap`), and `android-now-playing.png`, `android-quick-picks.png`, `android-albums.png`, `android-search.png`, `android-artist.png` and `android-album.png` from the Android store captures in `fastlane/metadata/android/en-US/images/phoneScreenshots/`, resized to 480x1068. The new Android PNGs carry their source path in a PNG `tEXt` chunk. `docs/assets/stylus-mark.svg` is the supplied vector mark. No generated, illustrated or retouched imagery ships.
