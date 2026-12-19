---
name: "Caroo — Architectural Automotive Dark"
description: "Stark monochrome dark-mode design system for Caroo's 360° vehicle scanning and 3D customization platform, inspired by Polestar, Rivian, Gran Turismo 7, and Linear."
---

## Overview

Caroo is a 360° vehicle scanning and 3D customization platform for cars and motorcycles. Its interface embodies architectural automotive minimalism: deep obsidian surfaces, matte charcoal containers with razor-thin hairline borders, sharp 6px–8px corners, and generous negative space. The UI itself remains strictly monochrome so that each vehicle's paint finish is the sole dominant color on screen.

## Colors

A stark, high-contrast monochrome palette anchored by deep obsidian (`#07080A`), matte charcoal (`#0F1115`), and pure stark white (`#F8FAFC`) for primary actions.

- **Surface & Containers:** Deep obsidian `#07080A` forms the canvas; matte charcoal `#0F1115` and `#171A20` create subtle tonal separation without heavy drop shadows.
- **Primary Action:** Stark white `#F8FAFC` with obsidian `#07080A` text for primary calls to action and active filter states.
- **Hairline Borders:** Subtle neutral outlines (`#1F2229` and `#2D3133`) approximate `rgba(255, 255, 255, 0.08)` for crisp architectural framing.
- **Text Hierarchy:** Crisp white `#F8FAFC` for primary titles, muted slate `#919093` for secondary metadata, and `#77777A` for micro-specs.

```yaml
colors:
  surface: "#07080A"
  surface-container-low: "#0B0D11"
  surface-container: "#0F1115"
  surface-container-high: "#171A20"
  on-surface: "#F8FAFC"
  on-surface-variant: "#919093"
  on-surface-muted: "#77777A"
  primary: "#F8FAFC"
  on-primary: "#07080A"
  secondary: "#171A20"
  on-secondary: "#F8FAFC"
  outline: "#2D3133"
  outline-variant: "#1F2229"
  error: "#FF5449"
  on-error: "#07080A"
```

## Typography

Three Google Fonts establish a technical, automotive-grade hierarchy: **Space Grotesk** for bold, tight-tracked model names and headlines; **Inter** for clean UI navigation and body labels; and **JetBrains Mono** in uppercase for technical specs (such as `HATCHBACK · 6 ZONES`).

```yaml
typography:
  display-lg:
    fontFamily: "Space Grotesk"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.03em
  display-lg-mobile:
    fontFamily: "Space Grotesk"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: -0.03em
  headline-lg:
    fontFamily: "Space Grotesk"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.025em
  headline-md:
    fontFamily: "Space Grotesk"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: -0.02em
  title-md:
    fontFamily: "Space Grotesk"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: -0.015em
  body-md:
    fontFamily: "Inter"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: -0.01em
  label-lg:
    fontFamily: "Inter"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0em
  label-md:
    fontFamily: "Inter"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.01em
  mono-spec:
    fontFamily: "JetBrains Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.06em
```

## Layout & Spacing

Mobile-first single-column layout (`390px` base viewport) built on a strict 4px/8px spatial grid with `20px` horizontal page margins and generous vertical breathing room between vehicle showroom cards.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  page-margin: 20px
  section: 32px
```

## Elevation & Depth

Depth is communicated strictly through **tonal layering** and **razor-thin 1px hairline borders** (`outline-variant` `#1F2229`), never through heavy drop shadows or frosted glass blurs. The canvas (`#07080A`) steps up to matte charcoal cards (`#0F1115`) and interactive control surfaces (`#171A20`).

## Shapes

Sharp, precision-machined corners between `6px` and `8px` define all cards, buttons, and filter controls. Circular (`9999px`) radius is reserved exclusively for user profile avatars. Bubbly `16px+` card radii are strictly prohibited.

```yaml
rounded:
  sm: 4px
  DEFAULT: 6px
  md: 8px
  lg: 8px
  full: 9999px
```

## Motion & Micro-interaction

Interactions are crisp, immediate, and mechanical. Tab underlines, filter selections, and button presses respond within `120ms` with clean `ease-out` deceleration. Nothing bounces or loops decoratively.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Copy is terse, technical, and understated—like an automotive configurator spec sheet.

- **Capitalisation:** All-caps for primary navigation tabs (`CARS`, `BIKES`), brand wordmark (`CAROO`), and `JetBrains Mono` technical specs (`HATCHBACK · 6 ZONES`). Title case for model names (`Porsche 911 GT3 RS`, `Rivian R3X`).
- **Restraint:** Avoid marketing fluff, exclamation marks, or repetitive status pills. Let the vehicle photography and paint finish carry the visual weight.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Avatar** → `@components/avatar.html` — `avatar-image`, `avatar-editable`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`

## Do's and Don'ts

- **Do** keep the UI strictly monochrome so the vehicle's paint finish is the only dominant color.
- **Do** use sharp `6px–8px` corners (`rounded`, `rounded-md`) and 1px hairline borders (`border-outline-variant`).
- **Don't** use sparkle icons, neon purple/blue gradients, glassmorphism blurs, or bubbly `rounded-2xl` cards.
- **Don't** crowd cards with repetitive badges or secondary action buttons.
