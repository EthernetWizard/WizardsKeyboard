# Changelog

## 0.3.2 (2026-12-13)

- **Clean Frameless Top Edge:** Completely removed the top toolbar strip (profile badge, gear icon, Terminal `Esc` chip, and the thin black layer above the glowing top border) so keys begin flush right under the top border.
- **Spacebar Swipe Profile Switcher:** Swipe the **Space** bar left or right to switch smoothly between **Wizard**, **Everyday**, and **Terminal**. Upon switching, the Spacebar displays the active profile name in phosphor green for 3 seconds before returning to `Space`.

## 0.3.1 (2026-12-13)

- **New Wizard Hybrid Mode:** Wizard mode now combines the comfortable Everyday layout (dedicated top `1–0` number row, `?123`, `,`, `Space`, `.`, pill `↵`) with **`Super` in the Emoji slot**, a compact top power bar (`Esc`, `Tab`, `Ctrl`, `Alt`, `Fn`, `◀ ▲ ▼ ▶`), programming long-press symbols, and full `Fn` layer access — making all three modes (`Wizard` Hybrid, `Everyday` Pixel + Emoji, and `Terminal` 5-Row PC) genuinely distinct.

## 0.3.0 (2026-12-13)

Initial public release of **Wizards Keyboard** by EthernetWizard.

- **Wizard & Terminal Modes:** Standard physical PC left-column arrangement (`Esc` above `` `~ `` → `Tab` → `Caps` → `Shift` → `Ctrl`) across a crisp 5-row full PC layout with `Fn` layer (`F1–F12`, navigation cluster, numpad), sticky/locked/held multitouch modifiers, and genuine balanced Android `KeyEvent` dispatch for Termux & SSH.
- **Everyday Mode:** Clean mobile layout with dedicated top `1–0` number row, custom monochrome vector key icons, and a built-in 100% offline multi-category Emoji Picker (`144` emojis across 6 categories).
- **Signature EthernetWizard Illumination:** Arcane Glow, Spell Pulse, Enchanted Border, Arcane Wake, and non-color modifier indicators across 7 official design-token themes (`EthernetWizard`, `Arcane`, `Overclock`, `Ember`, `Ghost`, `Obsidian`, `Classic Terminal`), with zero idle rendering callbacks.
- **Horizontal Live Input Preview:** Shows live text and cursor at the top of the keyboard in landscape mode (automatically masked in password fields).
- **Companion App & Privacy:** Native Jetpack Compose companion app (Android) and SwiftUI/UIKit source (iOS/iPadOS) with zero `INTERNET` permission in production release manifests (`RequestsOpenAccess = false` on iOS).
