# Changelog

## 0.4.3 (2026-12-13)

- **Landscape Top-Bar Microphone (`🎤`) & Print Screen (`PrtSc`):** Placed a dedicated on-device microphone button all the way to the right of the horizontal `Type here...` bar (so Terminal mode and all landscape layouts have instant one-tap voice input), paired with a dedicated **`PrtSc`** key right beside it.
- **Full Print Screen (`KEYCODE_SYSRQ`) + Modifier Chord Support:** Added `PrtSc` both on the landscape top bar and on the `Fn` layer (`wizard_fn`, alongside `Shift`/`Ctrl`/`Alt`/`Super`) so plain `Print`, `Shift+Print`, `Ctrl+Print`, `Alt+Print`, and `Super+Print` screenshot shortcuts work cleanly over Moonlight → Sunshine → Omarchy.

## 0.4.2 (2026-12-13)

- **Transparent Horizontal (Landscape) Mode:** Made the keyboard truly translucent in landscape mode so you can clearly see your PC screen (Moonlight / Sunshine / Omarchy) or underlying app right behind the keys while typing sideways:
  - Transparent IME window & ancestor frames with `onComputeInsets` keeping the underlying app/stream full-screen behind the keyboard while touches above the keyboard pass through.
  - Smoked-glass translucent backplate and keycaps (~23% backplate / ~46% keycaps, intensifying on press and active modifiers/mic) with crisp keycap outlines and subtle legend drop shadows so keys remain legible over both bright and dark screens.
  - Portrait mode remains completely solid and unchanged.

## 0.4.1 (2026-12-13)

- **Fixed Speech-to-Text Input Delivery over Moonlight / Sunshine / Omarchy:**
  - Replaced zero-delay synchronous KeyEvent bursting with a paced hardware-keystroke queue (`6ms` between chord steps, `14ms` between characters) so Linux `uinput`/`evdev`'s 64-event kernel buffer never drops mid-sentence characters or doubles shifted capitals.
  - Added Unicode speech-punctuation normalization (`’`/`‘` → `'`, `“`/`”` → `"`, `—`/`–` → `-`, `…` → `...`, NBSP → space) so every dictated character maps cleanly to a physical US-QWERTY KeyEvent.
  - Fixed tapping `🎤` a second time to finish dictation cleanly (waits for final transcript with partial-text fallback instead of discarding speech on stop) and added automatic spacing between consecutive dictations.

## 0.4.0 (2026-12-13)

- **On-Device Voice Input (`🎤`) in Wizard Mode:** Added a crisp monochrome vector microphone key to the Wizard mode top bar (`Esc`, `Tab`, `Ctrl`, `Alt`, `Fn`, `◀`, `▲`, `▼`, `▶`, `🎤`) powered by Android 12+ `SpeechRecognizer.createOnDeviceSpeechRecognizer` (100% offline Pixel on-device speech recognition, tap-to-talk only, zero `INTERNET` permission in release builds). Spoken dictation streams cleanly as physical PC `KeyEvent`s into Moonlight → Sunshine → Omarchy as well as normal Android apps.
- **Reliable Horizontal (Landscape) Live Input Preview:** Added a purely transient in-memory line buffer for hosts that do not expose readable text buffers (such as Moonlight / `TYPE_NULL` fields), so typing horizontally always displays what you are typing with a live cursor before hitting `Enter` (automatically clears on `Enter`, `Esc`, modifier chords, focus loss, or hide, and stays masked in password fields).
- **Fixed Companion App Scroll Lock-Off When Keyboard Is Open:** Moved the live test box outside the scrollable dropdown list and adopted `enableEdgeToEdge()` with unified `WindowInsets.ime.union(WindowInsets.navigationBars)` so every slider in **Geometry & Sizing** (`Portrait Height`, `Landscape Height`, `Bottom Screen Chin`, `Corner Radius`, `Label Size`) and **Privacy by Design** scrolls completely into view above the open keyboard without snapping or cutting off.
- **Larger Update Button (`↓`):** Enlarged the hero panel's inline update check button to a comfortable `42dp` touch target with a clearer `↓` icon.

## 0.3.6 (2026-12-13)

- **Unified Wizards Keyboard Hero Panel:** Folded the in-app updater into a compact `↓` icon button in the top-right of the Wizards Keyboard card (removing the separate In-App Updates panel) and moved the live test box directly beneath the motto without the "Ephemeral Test Sandbox" header label.
- **Priority-Ordered Dropdowns:** Ordered all six collapsible settings sections cleanly from top to bottom by priority (`Activation Guide`, `Default Keyboard Mode`, `Themes & Effects`, `Illumination & Motion`, `Geometry & Sizing`, `Privacy by Design`).

## 0.3.5 (2026-12-13)

- **Moonlight / Sunshine / Omarchy Super Keybind Support:** Upgraded `InputDispatcher` with `KeyChordBuilder` to wrap every modified shortcut (`Super`, `Ctrl`, `Alt`, `Shift`) in real physical-keyboard modifier `KeyEvent` down/up pairs (`KEYCODE_META_LEFT` DOWN → target key DOWN → UP → `KEYCODE_META_LEFT` UP) so Moonlight Android → Sunshine → Linux/Hyprland/Omarchy reliably receives `Super+1..9`, `Super+Shift+1..9`, `Super+Space`, `Super+Enter`, `Super+W`, and all desktop chords.
- **Remote Desktop Host Detection (`EditorClassifier`):** Recognizes Moonlight (`com.limelight*`), Parsec, RustDesk, and VNC hosts so shifted US-QWERTY symbols (`!@#$%^&*()_+{}|:"<>?~`) and raw keys dispatch as physical `KeyEvent` chords without forcing mode overrides.

## 0.3.4 (2026-12-13)

- **All-Dropdown Single-Page Companion:** Bumped **Activation Guide** and **In-App Updates** right to the top under the Wizards Keyboard header, converted **Default Keyboard Mode**, **Themes & Effects**, **Illumination & Motion**, and **Geometry & Sizing** into collapsible dropdowns, and added **RESET TO DEFAULT** buttons for Themes & Effects and Illumination & Motion.

## 0.3.3 (2026-12-13)

- **Full-Keyboard Spell Pulse Ripple:** Upgraded keypress Spell Pulse so the luminous emerald-to-cyan wave ripples smoothly all the way across the entire keyboard rather than stopping after a couple of keys (still zero idle callbacks at rest).
- **Eliminated Top Black Gap:** Removed stacked `navigationBars` + `imePadding` double inset in the Companion App and explicitly disabled `candidatesView` in `WizardsKeyboardService` so there is zero black gap above the top keyboard border.
- **Single-Page Companion App:** Removed the bottom tab bar and Privacy tab, baked all Illumination & Motion controls directly into **Themes & Effects**, and turned **Activation Guide**, **In-App Updates**, and **Privacy by Design** into clean collapsible dropdowns on one unified page.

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
