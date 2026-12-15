import SwiftUI

@main
struct WizardsKeyboardApp: App {
    var body: some Scene {
        WindowGroup {
            CompanionRootView()
                .preferredColorScheme(.dark)
        }
    }
}

struct CompanionRootView: View {
    private let store = SettingsStore()
    @State private var settings: WizardsSettings = SettingsStore().load()
    @State private var sandboxText: String = ""

    private let ewGreen = Color(red: 0.0, green: 1.0, blue: 0.255)
    private let ewBackplate = Color(red: 0.04, green: 0.04, blue: 0.04)

    var body: some View {
        TabView {
            setupTab
                .tabItem { Label("Setup", systemImage: "bolt.fill") }

            appearanceTab
                .tabItem { Label("Themes", systemImage: "paintpalette.fill") }

            effectsTab
                .tabItem { Label("Effects", systemImage: "sparkles") }

            privacyTab
                .tabItem { Label("Privacy", systemImage: "lock.shield.fill") }
        }
        .tint(ewGreen)
        .onChange(of: settings) { _, updated in
            store.save(updated)
        }
    }

    private var setupTab: some View {
        NavigationStack {
            List {
                Section {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("ETHERNETWIZARD")
                            .font(.caption.monospaced().bold())
                            .foregroundStyle(ewGreen)
                        Text("Wizards Keyboard")
                            .font(.title2.bold())
                        Text("Forged in curiosity. Wired for the impossible.")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                    .padding(.vertical, 6)
                }

                Section("Activation Guide") {
                    Label("1. Open Settings → General → Keyboard → Keyboards", systemImage: "gear")
                    Label("2. Tap Add New Keyboard → Wizards Keyboard", systemImage: "plus.circle")
                    Label("3. Leave Allow Full Access OFF (not required)", systemImage: "checkmark.shield")
                    Label("4. Tap the Globe key in any app to switch", systemImage: "globe")
                }

                Section("iOS Platform Notes") {
                    Text("iOS automatically switches to the system keyboard in password fields and phone pads. Hardware-only shortcuts (Ctrl/Alt/Meta/F1–F12) are not exposed by Apple's UITextDocumentProxy API and are cleanly hidden in standard editors rather than simulated.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Wizards Keyboard")
        }
    }

    private var appearanceTab: some View {
        NavigationStack {
            Form {
                Section("Ephemeral Test Sandbox (Never Saved)") {
                    TextField("Tap here to test Wizards Keyboard...", text: $sandboxText)
                        .font(.body.monospaced())
                        .autocorrectionDisabled()
                }

                Section("Default Mode") {
                    Picker("Mode", selection: $settings.defaultMode) {
                        ForEach(KeyboardMode.allCases, id: \.self) { mode in
                            Text(mode.rawValue).tag(mode)
                        }
                    }
                    .pickerStyle(.segmented)
                    Toggle("Dense 14-Unit Portrait Grid", isOn: $settings.densePortraitWizard)
                }

                Section("Theme Preset") {
                    Picker("Theme", selection: $settings.themeId) {
                        Text("EthernetWizard (Default)").tag("ethernetwizard")
                        Text("Arcane").tag("arcane")
                        Text("Overclock").tag("overclock")
                        Text("Ember").tag("ember")
                        Text("Ghost").tag("ghost")
                        Text("Obsidian").tag("obsidian")
                        Text("Classic Terminal").tag("classic_terminal")
                    }
                }

                Section("Geometry") {
                    VStack(alignment: .leading) {
                        Text("Portrait Height: \(Int(settings.heightScalePortrait * 100))%")
                        Slider(value: $settings.heightScalePortrait, in: 0.8...1.35)
                    }
                    VStack(alignment: .leading) {
                        Text("Corner Radius: \(Int(settings.cornerRadiusPt)) pt")
                        Slider(value: $settings.cornerRadiusPt, in: 2...14)
                    }
                }
            }
            .navigationTitle("Themes & Layout")
        }
    }

    private var effectsTab: some View {
        NavigationStack {
            Form {
                Section("Illumination") {
                    Toggle("Enable Animations (Master)", isOn: $settings.animationsMasterEnabled)
                    Toggle("Arcane Glow (Keypress)", isOn: $settings.arcaneGlowEnabled)
                    Toggle("Spell Pulse (Neighbor Edge)", isOn: $settings.spellPulseEnabled)
                    Toggle("Enchanted Border", isOn: $settings.enchantedBorderEnabled)
                    Toggle("Arcane Wake on Open", isOn: $settings.arcaneWakeEnabled)
                    Toggle("Reduced Motion", isOn: $settings.reducedMotion)
                    Toggle("Battery-Saving Mode", isOn: $settings.batterySaverMode)
                }

                Section("Tuning") {
                    VStack(alignment: .leading) {
                        Text("Glow Intensity: \(Int(settings.glowIntensity * 100))%")
                        Slider(value: $settings.glowIntensity, in: 0.1...1.0)
                    }
                    VStack(alignment: .leading) {
                        Text(String(format: "Animation Speed: %.1f×", settings.animationSpeed))
                        Slider(value: $settings.animationSpeed, in: 0.5...2.0)
                    }
                }
            }
            .navigationTitle("Effects & Motion")
        }
    }

    private var privacyTab: some View {
        NavigationStack {
            List {
                Section("Privacy Guarantee") {
                    Text("• RequestsOpenAccess is FALSE — iOS blocks all network access from the keyboard extension.\n• Zero keystroke logging, analytics, or clipboard monitoring.\n• Whitelisted appearance settings only.")
                        .font(.footnote)
                }
                Section("About EthernetWizard") {
                    LabeledContent("Product", value: "Wizards Keyboard")
                    LabeledContent("Website", value: "https://ethernetwizard.com")
                    LabeledContent("Bundle ID", value: "com.ethernetwizard.wizardskeyboard")
                }
                Section("Open-Source Acknowledgments") {
                    Text("Inspired by Hacker's Keyboard (Klaus Weidner, Apache 2.0) and Bucky (The Bucky Authors, Apache 2.0). Independent native Swift implementation.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Privacy & About")
        }
    }
}
