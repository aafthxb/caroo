---
name: "CAROO Studio"
description: "Material 3 Expressive dark design system for CAROO — deep slate-charcoal tonal elevation, cool brushed titanium accents, Manrope typography with tabular numerals, and zero wireframe borders."
---

## Overview

CAROO is a 3D car customizer and 360° vehicle studio designed in a **Material 3 Expressive Dark** aesthetic. Layers are separated purely through Material 3 tonal surface steps—`#0F1115` (`surface`) background, `#181B21` (`surface-container-low`) cards and rows, and `#21252D` (`surface-container-high`) elevated bars, bottom sheets, and modal dialogs—with **zero 1px wireframe card borders** and **no frosted glass blur**. **Manrope** is used consistently across all headings, body text, buttons, tabs, modals, and navigation labels, with `tabular-nums` for all stats, percentages, download sizes, and version numbers.

## Colors

- **Primary (`#D4E4F7`):** Cool Brushed Titanium / Ice-Slate for primary CTA pill buttons (`#0F1115` ink), active progress fills, and active navigation icons/labels.
- **Secondary Container (`#2B394A`):** Tonal slate-blue container for the active bottom-bar pill indicator, selected filter chips, and progress bar tracks (`#D4E4F7` on-secondary-container).
- **Surface (`#0F1115`):** Deep slate-charcoal studio background (`surfaceContainerLowest`, never pure `#000000`).
- **Surface Container Low (`#181B21`):** Tonal elevation for hero cards, catalog cards, and list containers.
- **Surface Container High (`#21252D`):** Elevated tonal surface for the grounded NavigationBar, bottom sheets, and modal dialogs.
- **On-Surface (`#F1F3F5`) & Variant (`#9AA0A8`):** Crisp primary text and muted cool grey secondary metadata.

```yaml
colors:
  primary: "#D4E4F7"
  on-primary: "#0F1115"
  secondary: "#9AA0A8"
  on-secondary: "#0F1115"
  secondary-container: "#2B394A"
  on-secondary-container: "#D4E4F7"
  surface: "#0F1115"
  on-surface: "#F1F3F5"
  on-surface-variant: "#9AA0A8"
  surface-container-low: "#181B21"
  surface-container: "#181B21"
  surface-container-mid: "#1C2027"
  surface-container-high: "#21252D"
  surface-container-highest: "#2B394A"
  outline: "#2A2F38"
  outline-variant: "#21252D"
```

## Typography

- **All Roles (`Manrope`):** Single cohesive geometric sans-serif across every display title, headline, body copy, button, tab, modal, and navigation label. No monospace mixing.
- **Tabular Numerals:** Stats, percentages, counts, download sizes, and version numbers apply `font-variant-numeric: tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Manrope"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.75px
  display-lg-mobile:
    fontFamily: "Manrope"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Manrope"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 28px
    letterSpacing: -0.4px
  headline-md:
    fontFamily: "Manrope"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: -0.25px
  title-md:
    fontFamily: "Manrope"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: -0.15px
  body-md:
    fontFamily: "Manrope"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
  body-sm:
    fontFamily: "Manrope"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
  label-lg:
    fontFamily: "Manrope"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Manrope"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.1px
```

## Layout & Spacing

9:16 Android mobile viewport (`390px` base width) with `20px` horizontal margins, `16px`–`24px` vertical section rhythm, and `96px` bottom clearance for the grounded Material 3 NavigationBar.

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 20px
  2xl: 24px
  3xl: 32px
  dock-clear: 96px
```

## Elevation & Depth

Material 3 tonal elevation only—no 1px wireframe borders around cards and no frosted glass blur. Surface hierarchy steps cleanly from `#0F1115` (`surface`) to `#181B21` (`surface-container-low`) for cards and rows, and `#21252D` (`surface-container-high`) for the grounded NavigationBar, bottom sheets, and modal dialogs.

## Shapes

Material 3 Expressive geometry: `28px` (`xl`) on modal dialogs and bottom sheets, `20px` (`lg`) on hero/content cards, `16px` (`md`, `DEFAULT`) on list containers and tiles, `12px` (`sm`) on thumbnails, and full pill (`9999px`) strictly on `SearchBar`, `FilterChip`s, primary buttons, circular avatars, and the active bottom-bar indicator.

```yaml
rounded:
  none: 0px
  sm: 12px
  DEFAULT: 16px
  md: 16px
  lg: 20px
  xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Interactive controls settle in `120ms`. The grounded Material 3 NavigationBar's active `#2B394A` pill indicator uses a bouncy spring slide (`380ms cubic-bezier(0.34, 1.56, 0.64, 1)`).

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  tab-spring:
    duration: 380ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
```

## Voice & Content Strategy

- **No status dots or bullet dots** anywhere in copy or UI chrome.
- **No neon lime, cyan, or purple glows.**
- **No floating badge pills** on top of photos or card corners; status and specs appear as plain text labels.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
