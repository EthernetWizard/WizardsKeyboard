import Foundation

public enum ModifierKey: String, CaseIterable {
    case shift = "MOD_SHIFT"
    case ctrl = "MOD_CTRL"
    case alt = "MOD_ALT"
    case superKey = "MOD_SUPER"
    case fn = "MOD_FN"
    case caps = "MOD_CAPS"
}

public enum ModifierState: String {
    case off = "OFF"
    case latched = "LATCHED"
    case locked = "LOCKED"
    case held = "HELD"

    public var isActive: Bool { self != .off }
}

public struct ModifierSnapshot: Equatable {
    public let shift: ModifierState
    public let ctrl: ModifierState
    public let alt: ModifierState
    public let superKey: ModifierState
    public let fn: ModifierState
    public let caps: ModifierState

    public var hasHardwareModifier: Bool {
        ctrl.isActive || alt.isActive || superKey.isActive
    }

    public func state(of key: ModifierKey) -> ModifierState {
        switch key {
        case .shift: return shift
        case .ctrl: return ctrl
        case .alt: return alt
        case .superKey: return superKey
        case .fn: return fn
        case .caps: return caps
        }
    }
}

public enum OutputAction: Equatable {
    case commitText(String)
    case keyEvent(key: String, ctrl: Bool, alt: Bool, shift: Bool, superKey: Bool)
    case specialKey(code: String, ctrl: Bool, alt: Bool, shift: Bool, superKey: Bool)
    case switchIme
    case cycleMode
    case switchLayer(String)
}

/// Platform-independent Swift input reducer matching Android KeyboardEngine.kt
/// and verified against shared/test-fixtures/conformance_suite.json.
public final class KeyboardEngine {
    private var latchStates: [ModifierKey: ModifierState] = [:]
    private var heldPointers: [Int: ModifierKey] = [:]
    private var chordConsumedPointers: Set<Int> = []
    private var longPressConsumedPointers: Set<Int> = []
    public private(set) var symbolsLayerActive: Bool = false

    public init() {}

    public func snapshot() -> ModifierSnapshot {
        func eff(_ mod: ModifierKey) -> ModifierState {
            if heldPointers.values.contains(mod) { return .held }
            return latchStates[mod] ?? .off
        }
        return ModifierSnapshot(
            shift: eff(.shift),
            ctrl: eff(.ctrl),
            alt: eff(.alt),
            superKey: eff(.superKey),
            fn: eff(.fn),
            caps: eff(.caps)
        )
    }

    public func onPointerDown(pointerId: Int, key: KeySpec) {
        longPressConsumedPointers.remove(pointerId)
        if key.kind == .modifier, let code = key.code, let mod = ModifierKey(rawValue: code) {
            heldPointers[pointerId] = mod
            chordConsumedPointers.remove(pointerId)
        }
    }

    public func onLongPress(pointerId: Int, key: KeySpec) -> [OutputAction] {
        guard let altText = key.longPressText else { return [] }
        longPressConsumedPointers.insert(pointerId)
        return [.commitText(altText)]
    }

    public func onPointerUp(pointerId: Int, key: KeySpec) -> [OutputAction] {
        if longPressConsumedPointers.remove(pointerId) != nil {
            return []
        }
        if key.kind == .modifier {
            let mod = heldPointers.removeValue(forKey: pointerId) ?? key.code.flatMap(ModifierKey.init(rawValue:))
            guard let modifier = mod else { return [] }
            let wasChord = chordConsumedPointers.remove(pointerId) != nil
            if !wasChord {
                cycleModifierTap(modifier)
            }
            return []
        }
        return fireActionableKey(key)
    }

    public func onTap(key: KeySpec) -> [OutputAction] {
        onPointerDown(pointerId: -1, key: key)
        return onPointerUp(pointerId: -1, key: key)
    }

    public func onFocusLost() {
        latchStates.removeAll()
        heldPointers.removeAll()
        chordConsumedPointers.removeAll()
        longPressConsumedPointers.removeAll()
        symbolsLayerActive = false
    }

    private func cycleModifierTap(_ mod: ModifierKey) {
        let current = latchStates[mod] ?? .off
        let next: ModifierState
        if mod == .caps {
            next = (current == .locked) ? .off : .locked
        } else {
            switch current {
            case .off: next = .latched
            case .latched: next = .locked
            case .locked, .held: next = .off
            }
        }
        if next == .off {
            latchStates.removeValue(forKey: mod)
        } else {
            latchStates[mod] = next
        }
    }

    private func fireActionableKey(_ key: KeySpec) -> [OutputAction] {
        let snap = snapshot()
        if !heldPointers.isEmpty {
            chordConsumedPointers.formUnion(heldPointers.keys)
        }

        var outputs: [OutputAction] = []
        switch key.kind {
        case .spacer, .modifier:
            return []
        case .osSwitch:
            outputs.append(.switchIme)
        case .modeSwitch:
            let code = key.code ?? ""
            if code == "LAYER_SYMBOLS" {
                symbolsLayerActive = true
                outputs.append(.switchLayer(code))
            } else if code == "LAYER_ALPHA" {
                symbolsLayerActive = false
                outputs.append(.switchLayer(code))
            } else {
                outputs.append(.cycleMode)
            }
        case .char:
            let base = key.text ?? key.label
            if snap.hasHardwareModifier {
                outputs.append(.keyEvent(
                    key: base,
                    ctrl: snap.ctrl.isActive,
                    alt: snap.alt.isActive,
                    shift: snap.shift.isActive,
                    superKey: snap.superKey.isActive
                ))
            } else {
                let text: String
                if snap.shift.isActive {
                    text = key.shiftText ?? key.shiftLabel ?? base.uppercased()
                } else if snap.caps == .locked, base.count == 1, base.first?.isLetter == true {
                    text = base.uppercased()
                } else {
                    text = base
                }
                outputs.append(.commitText(text))
            }
        case .action, .navigation, .function:
            outputs.append(.specialKey(
                code: key.code ?? key.id,
                ctrl: snap.ctrl.isActive,
                alt: snap.alt.isActive,
                shift: snap.shift.isActive,
                superKey: snap.superKey.isActive
            ))
        }

        for (mod, st) in latchStates where st == .latched {
            latchStates.removeValue(forKey: mod)
        }
        return outputs
    }
}
