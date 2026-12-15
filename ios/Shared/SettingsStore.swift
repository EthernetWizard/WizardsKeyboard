import Foundation

/// Whitelisted settings store backed by an App Group JSON file.
/// Companion app is the sole writer; the keyboard extension reads it safely
/// with RequestsOpenAccess = false. Never stores typed text or history.
public final class SettingsStore {
    public static let appGroupId = "group.com.ethernetwizard.wizardskeyboard"
    private static let fileName = "wizards_settings_v1.json"

    private let fileURL: URL?

    public init() {
        if let container = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: Self.appGroupId) {
            self.fileURL = container.appendingPathComponent(Self.fileName)
        } else {
            self.fileURL = nil
        }
    }

    public func load() -> WizardsSettings {
        guard let url = fileURL,
              let data = try? Data(contentsOf: url),
              let decoded = try? JSONDecoder().decode(WizardsSettings.self, from: data) else {
            return WizardsSettings()
        }
        var migrated = decoded
        if !["ethernetwizard", "overclock", "ghost", "classic_terminal"].contains(migrated.themeId) { migrated.themeId = "ethernetwizard" }
        return migrated
    }

    public func save(_ settings: WizardsSettings) {
        guard let url = fileURL,
              let data = try? JSONEncoder().encode(settings) else { return }
        try? data.write(to: url, options: [.atomic])
    }
}
