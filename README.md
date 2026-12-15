# Wizards Keyboard

**Forged in curiosity. Wired for the impossible.**  
Official system-wide mobile keyboard by [EthernetWizard](https://ethernetwizard.com) (`com.ethernetwizard.wizardskeyboard`).

![Current keyboard layouts with RGB theme](assets/previews/current-keyboard.svg)

Preview generated from the current shared layouts and RGB palette; this is a layout illustration, not a device screenshot. Regenerate with `python scripts/render_current_preview.py`.

[Architecture and checkout findings](docs/architecture-review.md) · [Visual review](docs/visual-review.md)

## Design targets

- **Three dedicated modes:**
  - **Wizard Mode:** Five-row desktop-inspired layout preserving Hacker's Keyboard landmarks (10-column adaptive portrait default + opt-in 14-unit dense grid, full 14-unit landscape, and Fn layer with `F1–F12`, navigation cluster, and numpad).
  - **Everyday Mode:** Compact 4-row mobile typing layout with generous touch targets and instant mode switching.
  - **Terminal Mode:** Built for Termux, SSH clients, and raw `TYPE_NULL` editors with one-tap `Esc`, `Tab`, `Ctrl`, `Alt`, `|`, `~`, `/`, `-`, arrows, and genuine balanced Android `KeyEvent` dispatch.
- **Signature EthernetWizard illumination:** Arcane Glow, Spell Pulse, Enchanted Border, Arcane Wake, and non-color Modifier Illumination (underline bar + lock glyph), with full reduced-motion, battery-saver, and master-off controls and zero idle draw callbacks.
- **Seven official design-token themes:** EthernetWizard, RGB, Overclock, Ember, Ghost, Obsidian, and Classic Terminal.
- **Offline input.** The v0.4.3 debug APK includes network and package-install permissions for its updater. Optional voice input can fall back to a system speech service whose offline behavior is unverified. See the [privacy review](PRIVACY.md).

## Project Structure

- `shared/` — Canonical layouts, 7 themes, semantic design tokens, and cross-platform behavioral test fixtures.
- `android/` — Native Kotlin `InputMethodService`, hardware-accelerated Canvas renderer with TalkBack virtual accessibility nodes, and Jetpack Compose companion app.
- `ios/` — Native SwiftUI companion app, UIKit `UIInputViewController` keyboard extension, XcodeGen project spec, and XCTest conformance suite (requires macOS + Xcode for compilation and simulator/device verification).
- `assets/previews/` — Current layout preview plus archived Phase 1 design boards and motion concepts.
- `docs/` — Architecture review, visual review, and iOS/macOS verification guide.

## Building Android (Reproducible)

Requires JDK 17 and Android SDK 35 (`ANDROID_HOME` configured):

```bash
cd android
./gradlew testDebugUnitTest assembleDebug bundleDebug
```

Artifacts are emitted to:
- `android/app/build/outputs/apk/debug/app-debug.apk`
- `android/app/build/outputs/bundle/debug/app-debug.aab`

## Building iOS / iPadOS (macOS Required)

See [docs/ios-macos-verification.md](docs/ios-macos-verification.md) for XcodeGen, Simulator, XCTest, and TestFlight instructions.
