import Foundation

public enum KeyboardMode: String, Codable, CaseIterable {
    case wizard = "WIZARD"
    case everyday = "EVERYDAY"
    case terminal = "TERMINAL"

    public func next() -> KeyboardMode {
        switch self {
        case .wizard: return .everyday
        case .everyday: return .terminal
        case .terminal: return .wizard
        }
    }
}

public enum KeyKind: String, Codable {
    case char = "CHAR"
    case modifier = "MODIFIER"
    case action = "ACTION"
    case navigation = "NAVIGATION"
    case function = "FUNCTION"
    case modeSwitch = "MODE_SWITCH"
    case osSwitch = "OS_SWITCH"
    case spacer = "SPACER"
}

public struct KeySpec: Codable, Equatable {
    public let id: String
    public let label: String
    public let kind: KeyKind
    public let text: String?
    public let shiftLabel: String?
    public let shiftText: String?
    public let longPressText: String?
    public let code: String?
    public let width: Double
    public let repeatable: Bool
    public let a11y: String
}

public struct KeyRowSpec: Codable {
    public let compact: Bool?
    public let keys: [KeySpec]
}

public struct LayoutSpec: Codable {
    public let id: String
    public let name: String
    public let mode: KeyboardMode
    public let dense: Bool
    public let rows: [KeyRowSpec]

    public var keysById: [String: KeySpec] {
        Dictionary(uniqueKeysWithValues: rows.flatMap { $0.keys }.map { ($0.id, $0) })
    }
}

public struct LayoutsBundle: Codable {
    public let schemaVersion: Int
    public let layouts: [LayoutSpec]
}

public struct ThemeColorsHex: Codable {
    public let backplate: String
    public let keyPrimary: String
    public let keyFunction: String
    public let keyPressed: String
    public let keyLatched: String
    public let keyLocked: String
    public let keyEnter: String
    public let borderQuiet: String
    public let borderMeaningful: String
    public let legendPrimary: String
    public let legendSecondary: String
    public let legendFunction: String
    public let accent: String
    public let accentHighlight: String
    public let glow: String
}

public struct ThemeSpec: Codable, Identifiable {
    public let id: String
    public let name: String
    public let description: String
    public let defaultMotionEnabled: Bool
    public let colors: ThemeColorsHex
}

public struct ThemesBundle: Codable {
    public let schemaVersion: Int
    public let defaultThemeId: String
    public let themes: [ThemeSpec]
}

public struct WizardsSettings: Codable, Equatable {
    public var defaultMode: KeyboardMode = .wizard
    public var densePortraitWizard: Bool = false
    public var themeId: String = "ethernetwizard"
    public var heightScalePortrait: Double = 1.0
    public var heightScaleLandscape: Double = 1.0
    public var cornerRadiusPt: Double = 6.0
    public var labelScale: Double = 1.0
    public var animationsMasterEnabled: Bool = true
    public var arcaneGlowEnabled: Bool = true
    public var spellPulseEnabled: Bool = true
    public var enchantedBorderEnabled: Bool = true
    public var arcaneWakeEnabled: Bool = true
    public var glowIntensity: Double = 0.75
    public var animationSpeed: Double = 1.0
    public var reducedMotion: Bool = false
    public var batterySaverMode: Bool = false

    public var effectiveAnimationsEnabled: Bool {
        animationsMasterEnabled && !reducedMotion && !batterySaverMode
    }
}
