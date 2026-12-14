# Security Policy — Wizards Keyboard

## Security Architecture

- **Android IME isolation:** `WizardsKeyboardService` is protected by `android.permission.BIND_INPUT_METHOD` and exposes no unauthenticated IPC surfaces.
- **Permission minimization:** Merged manifests are audited during verification to confirm zero `INTERNET`, `READ_CONTACTS`, `RECORD_AUDIO`, or external storage permissions.
- **iOS sandbox enforcement:** `RequestsOpenAccess` is set to `false`. The companion application is the sole writer of a small, validated settings JSON file in the App Group container; the keyboard extension only reads configuration.
- **Transient input handling:** Modifier latches, held pointers, and composing state are cleared immediately on focus loss, editor change, and view teardown.

## Reporting a Vulnerability

Please report security or privacy concerns directly to EthernetWizard via https://ethernetwizard.com before public disclosure.
