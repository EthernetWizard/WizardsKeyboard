# Wizards Keyboard privacy review · Draft

**Developer:** EthernetWizard (https://ethernetwizard.com)  
**Package / Bundle ID:** `com.ethernetwizard.wizardskeyboard`

The following review covers the v0.4.3 checkout. Release verification remains open.

1. **Keyboard input.** The intended design processes key actions locally. Typed text and sensitive input must stay out of logs, analytics, backups and persistent storage.
2. **Android debug builds.** The inspected debug APK requests INTERNET and REQUEST_INSTALL_PACKAGES for the development updater, plus RECORD_AUDIO for voice input. The main manifest omits the first two permissions. Verify the merged release manifest and packaged distribution separately.
3. **iOS and iPadOS.** The extension declares RequestsOpenAccess false. Apple restricts networking and permits read-only access to properly provisioned shared containers.
4. **Android voice input.** The microphone feature requests offline recognition. If an on-device recognizer is unavailable, the current implementation can invoke the default recognition service. That service may process audio remotely. The offline-only requirement remains open.

The remaining items are design requirements pending independent verification.

5. **Zero Tracking or Advertising:** No analytics SDKs, advertising frameworks, telemetry endpoints, or third-party crash reporters are included.
6. **Sensitive Field Protection:** Password fields, numeric PIN fields, and `NO_SUGGESTIONS` / `NO_PERSONALIZED_LEARNING` editors suppress composition and mask landscape previews automatically.
7. **Whitelisted Settings Only:** Only appearance, layout, accessibility, and animation preferences are saved locally. The companion app's test field and landscape input preview buffer are purely transient in memory and never persisted.
