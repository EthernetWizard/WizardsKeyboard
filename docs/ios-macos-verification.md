# iOS & iPadOS Build, Verification & Platform Differences

> **Verification status:** The iOS SwiftUI companion app, UIKit `UIInputViewController` keyboard extension, shared Swift input reducer, and XCTest conformance suite in `ios/` were authored on Linux and have **not** yet been compiled or executed on macOS/Xcode. Final compilation, Simulator testing, and signed device verification must be performed on macOS.

## macOS & Xcode Requirements

- **macOS:** macOS 15.6+ (Sequoia or newer)
- **Xcode:** Xcode 16+ (or current App Store submission minimum)
- **XcodeGen:** `brew install xcodegen`
- **Apple Developer Team:** Required for App Group provisioning (`group.com.ethernetwizard.wizardskeyboard`), physical device deployment, and TestFlight archiving.

## Generating the Xcode Project & Running Tests on macOS

```bash
cd ios
xcodegen generate
xcodebuild test \
  -project WizardsKeyboard.xcodeproj \
  -scheme WizardsKeyboardApp \
  -destination 'platform=iOS Simulator,name=iPhone 16'
```

## Documented Android vs iOS Platform Differences

| Capability | Android (`InputMethodService`) | iOS / iPadOS (`UIInputViewController`) |
| --- | --- | --- |
| `Ctrl`, `Alt`, `Super`, `F1–F12`, `Esc`, `Home/End`, `PgUp/PgDn` | Dispatched as genuine balanced `KeyEvent` down/up pairs with meta state to compatible hosts (Termux, SSH, `TYPE_NULL`). | Apple's `UITextDocumentProxy` provides no general hardware key-event API. Hardware-only keys are honestly hidden in standard iOS editors rather than faked. |
| Password & PIN fields | Wizards Keyboard remains available while automatically suppressing suggestions/composition. | iOS automatically substitutes the system keyboard in `isSecureTextEntry` fields and phone pads. |
| Network isolation | Zero `INTERNET` permission in `AndroidManifest.xml`. | `RequestsOpenAccess = false` in extension `Info.plist`; iOS blocks all network access. |
| Keyboard switching | OS-mediated `switchToNextInputMethod` / picker via `🌐`. | System `handleInputModeList(from:with:)` when `needsInputModeSwitchKey` is true, or `advanceToNextInputMode()`. |
| Caret navigation | Full D-pad left/right/up/down key events. | Relative character offset via `adjustTextPosition(byCharacterOffset:)`. |
