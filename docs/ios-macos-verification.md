# iOS & iPadOS Build, Verification & Platform Differences

> **Verification status:** The iOS SwiftUI companion app, UIKit `UIInputViewController` keyboard extension, shared Swift input reducer, and XCTest conformance suite in `ios/` were authored on Linux and have **not** yet been compiled or executed on macOS/Xcode. Final compilation, Simulator testing, and signed device verification must be performed on macOS.

## macOS & Xcode Requirements

- **macOS:** macOS 15.6+ (Sequoia or newer)
- **Xcode:** Xcode 16+ (or current App Store submission minimum)
- The checked-in Xcode project includes an app, embedded keyboard extension, shared app scheme and hosted XCTest target.
- **Apple Developer Team:** Required for App Group provisioning (`group.com.ethernetwizard.wizardskeyboard`), physical device deployment, and TestFlight archiving.

## Building and running tests on macOS

```bash
cd ios
xcodebuild -list -project WizardsKeyboard.xcodeproj
xcodebuild -scheme WizardsKeyboardApp -showdestinations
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


## Device and distribution verification

Choose an installed iPhone simulator destination from the listing above and repeat on iPad. Install the companion, enable the extension under Settings → General → Keyboard → Keyboards and leave Full Access off. Check insertion, deletion, one-shot and locked Shift, Fn navigation, long-press alternatives, repeat cancellation, VoiceOver, the globe menu and fallback in a secure field. Change the theme, height and default mode in the companion and reopen the extension in another app. Confirm host results using synthetic text.

For a device archive, configure the same authorized development team for both targets and provision the matching App Group. Archive WizardsKeyboardApp for a generic iOS device. Inspect both signed entitlements and the embedded extension’s Info.plist. Confirm RequestsOpenAccess is false, install the authorized build, and repeat the device tests. Prepare privacy disclosures, acknowledgments, screenshots and release notes against the verified archive. TestFlight upload and App Store submission require separate authorization.

The shared JSON resources, Xcode target graph and extension embedding were inspected on Linux. Keyboard latency, signed group reads, Safari/Notes behavior, VoiceOver and the system keyboard switcher require macOS or physical-device verification. The iOS illumination currently uses native edge and opacity transitions. Full parity with the proposed traveling gradient, offline suggestions, and simultaneous held modifier input remains open.
