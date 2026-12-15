# Wizards Keyboard • Phase 1 Visual Review

EthernetWizard · Prepared for Merlin · 13 December 2026  
Accompanies [architecture-review.md](architecture-review.md).  
**Review status · 14 December 2026**. These are proposed designs for Merlin’s approval. The images illustrate target behaviors and the movie shows their timing. Device measurements, privacy compliance and host compatibility require separate evidence. The existing v0.4.3 checkout differs from these concepts, particularly around Fn placement, voice input and debug networking. See the [checkout findings](architecture-review.md#current-checkout-and-release-blockers).

---

## 1. Visual Identity & Verified Design Tokens

Derived directly from the verified EthernetWizard stylesheet (`#0a0a0a`, `#1a1a1a`, `#252525`, `#333333`, `#e0e0e0`, `#9a9aa8`, `#00ff41`, `#00ffff`), engineered for readability across direct sunlight, low-light environments, and low OLED brightness:

| Semantic Token | Default Value | Role & Accessibility Notes |
| --- | --- | --- |
| `surface.backplate` | `#0a0a0a` | Keyboard chassis and OLED-friendly ground |
| `surface.key.function` | `#1a1a1a` | Modifier, navigation, and utility keys |
| `surface.key.primary` | `#252525` | Letter, digit, and punctuation keycaps |
| `border.quiet` | `#333333` | Subtle resting keycap separation |
| `border.meaningful` | `#777777` | High-contrast meaningful boundary (3.42:1 on `#252525`) |
| `legend.primary` | `#e0e0e0` | Primary glyph legends (11.61:1 on `#252525`) |
| `legend.secondary` | `#9a9aa8` | Shift / long-press sub-legends (5.52:1 on `#252525`) |
| `accent.primary` | `#00ff41` | EthernetWizard phosphor green (active state, Enter, modifiers) |
| `accent.highlight` | `#00ffff` | Restrained circuit highlight on Arcane Glow & Enchanted Border |
| `glow.max` | `rgba(0, 255, 65, 0.50)` | Maximum controlled glow halo (never washes out legends) |

---

## 2. Preview Boards

### Board 01 — Wizard Mode (Portrait Comparison)
![Wizard Mode Portrait Comparison](../assets/previews/01-wizard-mode-portrait.png)

- Compares the **recommended 10-column adaptive portrait default** (~34.5 dp key width at 360 dp phone width) side-by-side with the **opt-in 14-unit dense Hacker’s Keyboard grid** (~24.8 dp key width).
- Keeps a dedicated number row, one-tap `Esc`, `Tab`, `Ctrl`, `Alt`, `Super`, directional arrows, mode switcher (`WIZARD ▾`), and OS keyboard switch (`🌐`) immediately reachable without crowding thumb targets.

### Board 02 — Wizard Mode (Landscape 14-Unit & Fn Layer)
![Wizard Mode Landscape and Fn Layer](../assets/previews/02-wizard-mode-landscape.png)

- Preserves the full **14-unit × 5-row Hacker’s Keyboard geometry** at landscape and tablet widths (~54 dp/unit on 800 dp landscape).
- Shows the **Fn layer** (`F1–F12` 4×3 block, `Ins/Home/PgUp/Del/End/PgDn` navigation cluster, `Caps`, and numeric pad) while keeping bottom modifiers and arrows pinned in place.

### Board 03 — Everyday Mode (Portrait)
![Everyday Mode Portrait](../assets/previews/03-everyday-mode-portrait.png)

- Compact 4-row mobile layout with generous touch targets, broad spacebar, optional **offline-only lexicon suggestions**, emoji access, and instant one-tap mode switching back to Wizard or Terminal mode.
- Predictions and suggestions automatically suppress in password, OTP, URL, and terminal fields.

### Board 04 — Terminal Mode (Portrait)
![Terminal Mode Portrait](../assets/previews/04-terminal-mode-portrait.png)

- Shown in a Termux/SSH workflow with a dedicated top command strip (`Esc`, `Tab`, `Ctrl`, `Alt`, `|`, `~`, `/`, `-`, and arrows) plus bottom-row brackets and slashes.
- Strictly disables autocorrect and text composition; uses genuine Android `KeyEvent` dispatch on compatible hosts and honest capability-gated behavior on iOS.

### Board 05 — Signature Illumination System & Modifier State Language
![Illumination System and Modifiers](../assets/previews/05-illumination-and-modifiers.png)

- **Arcane Glow:** Rotating emerald-to-cyan border gradient, controlled phosphor halo, and 4% keycap compression on press.
- **Spell Pulse:** Subtle radial edge illumination across adjacent keys, coalesced during rapid bursts.
- **Enchanted Border & Arcane Wake:** Circuit-like perimeter sweep on open (0 ms input blocking) and gentle activity-driven travel that settles completely at rest.
- **Modifier Illumination:** Distinct visual + non-color geometry for **Resting**, **Latched** (1-shot underline bar), **Locked** (thick underline bar + lock glyph), and **Motion Off** (high-contrast static frame).

### Board 06 — Design-Token Theme System (7 Official Themes)
![Seven Official Themes Showcase](../assets/previews/06-themes-showcase.png)

- All seven themes (**EthernetWizard**, **Arcane**, **Overclock**, **Ember**, **Ghost**, **Obsidian**, and **Classic Terminal**) share a single declarative token schema.
- **Classic Terminal** defaults to motion off; **Obsidian** optimizes for pure OLED black; user custom overrides include live contrast validation and a one-tap high-contrast reset.

### Board 07 — Companion Settings Application
![Companion Application Screens](../assets/previews/07-companion-app.png)

- Native Jetpack Compose (Android) and SwiftUI (iOS) companion app covering guided activation, an **ephemeral (never-saved) test sandbox**, live mode/theme/height/radius controls, granular effect toggles, battery-saving/reduced-motion controls, privacy guarantee, and open-source notices.

### Board 08 — Application Icon
![Application Icon Showcase](../assets/previews/08-app-icon.png)

- Standalone 1024×1024 master asset: [`assets/previews/app-icon-1024.png`](../assets/previews/app-icon-1024.png).
- Precision dark-graphite sculpted keycap with a geometric illuminated `W` / circuit glyph and active modifier bar, illustrated across iOS rounded-square, Android circle, Android squircle, small launcher sizes, and dark/light home screens.

### Board 09 — Portrait Fn placement

![Portrait letters and function layer with matching Fn positions](../assets/previews/09-portrait-fn.png)

The compact control strip sits above five typing rows. Both layers use the same bottom row, including the globe and Fn. The one-shot underline stays visible when motion is disabled. Board 02 applies the same rule to the wide layout. These are Android concepts. On Apple platforms, show only actions supported by the document proxy or a verified host.

---

## 3. Animated Glow Demonstration (60 FPS)

- **MP4 (1280×720, 60 FPS, H.264):** [`assets/previews/wizards-keyboard-motion.mp4`](../assets/previews/wizards-keyboard-motion.mp4)
- **GIF preview (960×540, 20 FPS):** [`assets/previews/wizards-keyboard-motion.gif`](../assets/previews/wizards-keyboard-motion.gif)

![Animated Glow Preview](../assets/previews/wizards-keyboard-motion.gif)

**Choreographed sequence (8.5 seconds):**
1. **0.0–1.2 s · Arcane Wake:** Dual symmetric phosphor-green/cyan sweep around the keyboard perimeter while input remains immediately available.
2. **1.2–4.2 s · Arcane Glow + Spell Pulse + Enchanted Border:** Typing `ssh root@ew` with keycap compression, rotating border illumination, subtle neighbor-edge pulse, and traveling circuit perimeter.
3. **4.3–5.6 s · Modifier Latch & Chord:** `Ctrl` latches (green outline + underline bar), `C` fires `^C`, and `Ctrl` clears immediately.
4. **5.7–7.2 s · Modifier Lock:** Double-tapping `Shift` locks uppercase with thick underline + lock glyph, types `EW`, then clears cleanly.
5. **7.3–8.5 s · Quiescent Rest:** Perimeter illumination fades out completely to illustrate the intended idle appearance.

---

## 4. Decisions for Merlin

1. **Architecture approval:** Confirm independent native Kotlin (Android) and Swift (iOS) implementations sharing declarative layouts, themes, design tokens, and behavioral test fixtures.
2. **Portrait default:** Confirm the **10-column adaptive Wizard layout** as the default for narrow portrait phones, keeping the **14-unit dense grid** as an opt-in density setting.
3. **Visual & motion direction:** Confirm the EthernetWizard palette, restrained green/cyan edge illumination, 7-theme lineup, companion app layout, and precision keycap icon.
4. **Support floors & licensing:** Confirm initial OS floors (**Android 8 / API 26+** and **iOS/iPadOS 17+**) and preferred product license.
