# Privacy Policy — Wizards Keyboard

**Developer:** EthernetWizard (https://ethernetwizard.com)  
**Package / Bundle ID:** `com.ethernetwizard.wizardskeyboard`

Wizards Keyboard is engineered to be trustworthy by design:

1. **100% Offline Operation:** Wizards Keyboard performs all input processing locally on your device.
2. **Zero Keystroke Logging:** Typed characters, words, passwords, and terminal commands are never logged, recorded, or stored on disk.
3. **Zero Network Permissions:**
   - **Android:** The application does not request `android.permission.INTERNET` or any network state permission. Cloud backup (`allowBackup`) and device data extraction are disabled.
   - **iOS / iPadOS:** The keyboard extension declares `RequestsOpenAccess = false`, so iOS enforces complete network and container isolation.
4. **Zero Tracking or Advertising:** No analytics SDKs, advertising frameworks, telemetry endpoints, or third-party crash reporters are included.
5. **Sensitive Field Protection:** Password fields, numeric PIN fields, and `NO_SUGGESTIONS` / `NO_PERSONALIZED_LEARNING` editors suppress composition and suggestions automatically.
6. **Whitelisted Settings Only:** Only appearance, layout, accessibility, and animation preferences are saved locally. The companion app's test sandbox is ephemeral and never persisted.
