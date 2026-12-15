---
name: "WorshipHim Music — Liquid Glass Design System"
description: "Dual-theme Material 3 Expressive and Liquid Glass design system for WorshipHim Music, a pure Gospel & Contemporary Christian Music (CCM) streaming app."
---

## Overview

WorshipHim Music is a pure Gospel and Contemporary Christian Music (CCM) streaming experience. The design system blends **Material 3 Expressive** tactile warmth with **Liquid Glass** refraction: deep obsidian `#0B0D12` canvases in Dark Mode (`#181C28` frosted glass surfaces with specular top-edge highlights, `#CABEFF` violet-lavender primary, `#FABC45` warm gold secondary, `#7C5CFF` ambient glow) and crisp frosted alabaster `#F7F8FA` surfaces in Light Mode (`#FFFFFF` 80% translucent glass surfaces, `#4F46E5` indigo primary, `#B45309` warm amber secondary). Every surface feels reverent, luminous, and fluid—designed for both active worship discovery and distraction-free devotion.

## Colors

The palette pairs **Luminous Violet** (`primary`) with **Warm Sanctuary Gold** (`secondary`) over deep obsidian neutrals (`#0B0D12`) in Dark Mode and soft alabaster (`#F7F8FA`) with deep slate (`#0F172A`) typography in Light Mode. Glass surfaces use translucent container tokens with subtle specular hairlines rather than heavy opaque borders.

- **Primary (Luminous Violet / Indigo):** Anchors active Gospel & CCM genre pills ("For You", "Contemporary", "Gospel & Choir", "Anthems", "Hymns", "Acoustic", "Soaking"), play FABs, and expressive audio controls. Zero language filter chips or language badges are used anywhere in the UI.
- **Secondary (Warm Gold / Amber):** Highlights featured worship spotlights, verified ministries, and bit-perfect audio badges.
- **Surfaces:** `#0B0D12` obsidian ground in Dark Mode; `#F7F8FA` alabaster ground in Light Mode, with stepped container tokens for glass layers.

```yaml
colors:
  accent-gold: "#FABC45"
  accent-violet: "#7C5CFF"
  light:
    primary: "#4F46E5"
    on-primary: "#FFFFFF"
    primary-container: "#E0E7FF"
    on-primary-container: "#1E1B4B"
    secondary: "#B45309"
    on-secondary: "#FFFFFF"
    secondary-container: "#FEF3C7"
    on-secondary-container: "#78350F"
    tertiary: "#7C3AED"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#EDE9FE"
    on-tertiary-container: "#3B0764"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F7F8FA"
    on-background: "#0F172A"
    surface: "#F7F8FA"
    surface-dim: "#E2E8F0"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F1F5F9"
    surface-container: "#E8ECF2"
    surface-container-high: "#E2E8F0"
    surface-container-highest: "#CBD5E1"
    on-surface: "#0F172A"
    surface-variant: "#E2E8F0"
    on-surface-variant: "#475569"
    outline: "#64748B"
    outline-variant: "#CBD5E1"
    inverse-surface: "#0F172A"
    inverse-on-surface: "#F8FAFC"
    inverse-primary: "#CABEFF"
    shadow: "#0F172A"
    scrim: "#0F172A"
  dark:
    primary: "#CABEFF"
    on-primary: "#240075"
    primary-container: "#7C5CFF"
    on-primary-container: "#0C0C0C"
    secondary: "#FABC45"
    on-secondary: "#3D2600"
    secondary-container: "#7D5800"
    on-secondary-container: "#FFDEA9"
    tertiary: "#FFB780"
    on-tertiary: "#4E2600"
    tertiary-container: "#B35E00"
    on-tertiary-container: "#FFFFFF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#0B0D12"
    on-background: "#F1F5F9"
    surface: "#0B0D12"
    surface-dim: "#0B0D12"
    surface-bright: "#262B38"
    surface-container-lowest: "#07090D"
    surface-container-low: "#12151E"
    surface-container: "#181C28"
    surface-container-high: "#222736"
    surface-container-highest: "#2C3244"
    on-surface: "#F1F5F9"
    surface-variant: "#282D3D"
    on-surface-variant: "#B8C0D4"
    outline: "#8892AA"
    outline-variant: "#333A4D"
    inverse-surface: "#F1F5F9"
    inverse-on-surface: "#0F172A"
    inverse-primary: "#4F46E5"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

**Spline Sans** leads display and section headlines with expressive geometric proportions, paired with **Plus Jakarta Sans** for crisp UI titles, track metadata, and lyric lines. **Red Hat Mono** handles audio bit-rate specs (`48kHz`, `320 kbps`) and timestamps (`03:42`) with `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Spline Sans"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 46px
    letterSpacing: -0.75px
  display-lg-mobile:
    fontFamily: "Spline Sans"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Spline Sans"
    fontSize: 34px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.5px
  headline-lg-mobile:
    fontFamily: "Spline Sans"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Spline Sans"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Spline Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Red Hat Mono"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.3px
```

## Layout & Spacing

Mobile-first `390px` viewport using a fluid single-column vertical flow with `16px` horizontal page margins, `12px` gutters for 2-column Bento discovery grids, and horizontal snap-scrolling carousels for worship albums. A strict `4px` / `8px` spacing scale keeps sticky glass headers (`z-30`), floating mini-players (`z-40`), and 3-tab bottom navigation bars (`z-50`) cleanly layered with matching bottom scroll clearance.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 28px
  page-margin: 16px
```

## Elevation & Depth

Depth is achieved through **Liquid Glass refraction**: semi-transparent frosted surfaces (`backdrop-blur-xl` / `backdrop-blur-2xl`) paired with 1px specular top/edge highlights (`border-white/15` in Dark Mode; `border-white/70` + soft slate ambient shadow in Light Mode). Background album-artwork blurs sit behind content layers to create real-time chromatic warmth without muddying foreground text contrast.

## Shapes

Generous, expressive Material 3 radii: `rounded-full` (`9999px`) for language filter pills, audio quality badges, play FABs, and mini-player capsules; `rounded-xl` (`24px`) and `rounded-lg` (`16px`) for spotlight cards, album covers, and Bento discovery tiles; and `rounded-md` (`12px`) for inner nested thumbnails.

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 24px
  2xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Inspired by spring-physics micro-interactions: tactile scale compression (`active:scale-95`) on play buttons and language pills, smooth morphing transitions on active filter chips and play/pause states, and fluid wave progress motion on the audio seekbar. Respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and color.

```yaml
motion:
  state-change:
    duration: 140ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0.8, 0.2, 1)
  spring-tap:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Reverent, welcoming, and globally inclusive. Use title case for song titles, ministry names, and section headers; sentence case for search prompts and lyric translations. Every song card displays its native language code (`TL`, `EN`, `ES`, `KO`, `PT`, `SW`, `FR`) alongside artist/ministry attribution so listeners can discover global praise effortlessly.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
