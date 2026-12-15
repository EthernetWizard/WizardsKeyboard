# Privacy Policy — Wizards Keyboard

**Developer:** EthernetWizard (https://ethernetwizard.com)  
**Package / Bundle ID:** `com.ethernetwizard.wizardskeyboard`

Wizards Keyboard is engineered to be trustworthy by design:

1. **100% Offline Operation:** Wizards Keyboard performs all input processing locally on your device.
2. **Zero Keystroke Logging:** Typed characters, words, passwords, and terminal commands are never logged, recorded, or stored on disk.
3. **Zero Network Permissions:**
   - **Android:** Production release builds do not request `android.permission.INTERNET` or any network state permission. Cloud backup (`allowBackup`) and device data extraction are disabled.
   - **iOS / iPadOS:** The keyboard extension declares `RequestsOpenAccess = false`, so iOS enforces complete network and container isolation.
4. **Optional On-Device Voice Input (Android):**
   - Wizards Keyboard declares `android.permission.RECORD_AUDIO` strictly for the optional Wizard-mode tap-to-talk microphone button.
   - Microphone permission is never required to type, never listens in the background, and uses Android's on-device speech recognizer (`SpeechRecognizer.createOnDeviceSpeechRecognizer` on Android 12+). Audio is never saved to disk or transmitted by Wizards Keyboard.
5. **Zero Tracking or Advertising:** No analytics SDKs, advertising frameworks, telemetry endpoints, or third-party crash reporters are included.
6. **Sensitive Field Protection:** Password fields, numeric PIN fields, and `NO_SUGGESTIONS` / `NO_PERSONALIZED_LEARNING` editors suppress composition and mask landscape previews automatically.
7. **Whitelisted Settings Only:** Only appearance, layout, accessibility, and animation preferences are saved locally. The companion app's test field and landscape input preview buffer are purely transient in memory and never persisted.
