import UIKit

/// Native UIKit custom keyboard extension for iOS & iPadOS.
/// Operates with RequestsOpenAccess = false. Uses only public UITextDocumentProxy APIs
/// and never simulates unsupported hardware modifier shortcuts.
final class KeyboardViewController: UIInputViewController {

    private let engine = KeyboardEngine()
    private let settingsStore = SettingsStore()
    private var settings: WizardsSettings = WizardsSettings()
    private var layouts: [String: LayoutSpec] = [:]
    private var themes: [ThemeSpec] = []
    private var activeMode: KeyboardMode = .wizard

    private var emojiPage = false
    private var repeatTimer: Timer?
    private var wide = false
    private var activeTheme: ThemeSpec? { themes.first { $0.id == settings.themeId } ?? themes.first }
    private var motion: Bool {
        settings.effectiveAnimationsEnabled && !UIAccessibility.isReduceMotionEnabled && activeTheme?.defaultMotionEnabled == true
    }

    private lazy var stackView: UIStackView = {
        let sv = UIStackView()
        sv.axis = .vertical
        sv.spacing = 5
        sv.translatesAutoresizingMaskIntoConstraints = false
        return sv
    }()

    override func viewDidLoad() {
        super.viewDidLoad()
        loadSharedResources()
        settings = settingsStore.load()
        activeMode = settings.defaultMode

        view.backgroundColor = UIColor(red: 0.04, green: 0.04, blue: 0.04, alpha: 1.0)
        view.addSubview(stackView)
        NSLayoutConstraint.activate([
            stackView.leadingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.leadingAnchor, constant: 4),
            stackView.trailingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.trailingAnchor, constant: -4),
            stackView.topAnchor.constraint(equalTo: view.topAnchor, constant: 6),
            stackView.bottomAnchor.constraint(equalTo: view.safeAreaLayoutGuide.bottomAnchor, constant: -6)
        ])
        rebuildKeyboard()
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        documentID = textDocumentProxy.documentIdentifier
        let previousMode = settings.defaultMode
        settings = settingsStore.load()
        if settings.defaultMode != previousMode { activeMode = settings.defaultMode }
        rebuildKeyboard()
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        if settings.arcaneWakeEnabled { illuminatePerimeter() }
    }

    private func illuminatePerimeter() {
        guard motion else { return }
        let layer = stackView.layer
        let pulse = CABasicAnimation(keyPath: "borderColor")
        pulse.fromValue = Self.color(activeTheme?.colors.accent ?? "#00FF41")
            .withAlphaComponent(CGFloat(settings.glowIntensity)).cgColor
        pulse.toValue = UIColor.clear.cgColor
        pulse.duration = 0.32 / max(0.5, settings.animationSpeed)
        layer.borderWidth = 1
        layer.borderColor = UIColor.clear.cgColor
        layer.add(pulse, forKey: "perimeter")
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        repeatTimer?.invalidate()
        engine.onFocusLost()
        emojiPage = false
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        let nextWide = view.bounds.width >= 600
        if wide != nextWide { wide = nextWide; rebuildKeyboard() }
    }

    override func textDidChange(_ textInput: UITextInput?) {
        super.textDidChange(textInput)
        if documentID != textDocumentProxy.documentIdentifier {
            documentID = textDocumentProxy.documentIdentifier
            engine.onFocusLost()
            emojiPage = false
            rebuildKeyboard()
        }
    }

    private var documentID: UUID?

    private func loadSharedResources() {
        if let url = Bundle.main.url(forResource: "layouts", withExtension: "json"),
           let data = try? Data(contentsOf: url),
           let bundle = try? JSONDecoder().decode(LayoutsBundle.self, from: data) {
            layouts = Dictionary(uniqueKeysWithValues: bundle.layouts.map { ($0.id, $0) })
        }
        if let url = Bundle.main.url(forResource: "themes", withExtension: "json"),
           let data = try? Data(contentsOf: url),
           let bundle = try? JSONDecoder().decode(ThemesBundle.self, from: data) {
            themes = bundle.themes
        }
    }

    private func rebuildKeyboard() {
        repeatTimer?.invalidate()
        view.backgroundColor = Self.color(activeTheme?.colors.backplate ?? "#0A0A0A")
        stackView.arrangedSubviews.forEach { $0.removeFromSuperview() }
        let layoutId: String
        let base: String
        switch activeMode {
        case .everyday: base = "everyday_portrait"
        case .terminal: base = "terminal_portrait"
        case .wizard: base = wide || settings.densePortraitWizard ? "wizard_14u" : "wizard_portrait_adaptive"
        }
        if engine.snapshot().fn.isActive {
            switch base {
            case "wizard_portrait_adaptive": layoutId = "wizard_portrait_fn"
            case "terminal_portrait": layoutId = "terminal_fn"
            default: layoutId = "wizard_fn"
            }
        } else {
            layoutId = engine.symbolsLayerActive ? "everyday_symbols" : base
        }
        guard let layout = layouts[layoutId] else { return }
        let snap = engine.snapshot()

        // Top mode bar
        let strip = UIStackView()
        strip.axis = .horizontal
        strip.spacing = 8
        let modeBtn = UIButton(type: .system)
        modeBtn.setTitle("\(activeMode.rawValue) ▾", for: .normal)
        modeBtn.titleLabel?.font = .monospacedSystemFont(ofSize: 11, weight: .bold)
        modeBtn.setTitleColor(UIColor(red: 0, green: 1, blue: 0.255, alpha: 1), for: .normal)
        modeBtn.addTarget(self, action: #selector(handleModeCycle), for: .touchUpInside)
        strip.addArrangedSubview(modeBtn)
        strip.addArrangedSubview(UIView())
        if needsInputModeSwitchKey {
            let globe = UIButton(type: .system)
            globe.setImage(UIImage(systemName: "globe"), for: .normal)
            globe.accessibilityLabel = "Next keyboard"
            globe.addTarget(self, action: #selector(handleInputModeList(from:with:)), for: .allTouchEvents)
            strip.addArrangedSubview(globe)
        }
        stackView.addArrangedSubview(strip)
        if emojiPage {
            for symbols in ["😀 😃 😄 🙂 😍 🥰", "👍 🎉 ❤️ 👏 🔥 ✨", "🙏 😂 😎 😢 💚 ✅"] {
                let row = UIStackView()
                row.distribution = .fillEqually
                for symbol in symbols.split(separator: " ").map(String.init) {
                    let button = UIButton(type: .system)
                    button.setTitle(symbol, for: .normal)
                    button.addAction(UIAction { [weak self] _ in self?.textDocumentProxy.insertText(symbol) }, for: .touchUpInside)
                    row.addArrangedSubview(button)
                }
                stackView.addArrangedSubview(row)
            }
            let abc = UIButton(type: .system)
            abc.setTitle("ABC", for: .normal)
            abc.addAction(UIAction { [weak self] _ in self?.emojiPage = false; self?.rebuildKeyboard() }, for: .touchUpInside)
            stackView.addArrangedSubview(abc)
            return
        }

        for row in layout.rows {
            let rowStack = UIStackView()
            rowStack.axis = .horizontal
            rowStack.spacing = layout.dense ? 2 : 4
            rowStack.distribution = .fill
            var firstKey: (UIButton, Double)?

            for (keyIndex, key) in row.keys.enumerated() {
                // Honest iOS capability gating: hide hardware-only modifiers & F-keys in standard editors
                if isUnsupportedOnIOS(key) { continue }
                if key.kind == .spacer { continue }

                let btn = makeKeyButton(for: key, snapshot: snap)
                if activeTheme?.id == "rgb" {
                    btn.layer.borderColor = UIColor(hue: CGFloat(keyIndex) / CGFloat(max(row.keys.count - 1, 1)) * 0.8333, saturation: 0.8, brightness: 1, alpha: 0.65).cgColor
                }
                rowStack.addArrangedSubview(btn)
                if let (first, weight) = firstKey {
                    btn.widthAnchor.constraint(equalTo: first.widthAnchor, multiplier: CGFloat(key.width / weight)).isActive = true
                } else { firstKey = (btn, key.width) }
            }
            if !rowStack.arrangedSubviews.isEmpty {
                stackView.addArrangedSubview(rowStack)
            }
        }
    }

    private func isUnsupportedOnIOS(_ key: KeySpec) -> Bool {
        if key.kind == .char { return false }
        switch key.code {
        case "MOD_SHIFT", "MOD_CAPS", "MOD_FN", "KEY_SPACE", "KEY_BACKSPACE", "KEY_TAB",
             "KEY_ENTER", "KEY_LEFT", "KEY_RIGHT", "LAYER_ALPHA", "LAYER_SYMBOLS", "LAYER_EMOJI":
            return false
        default: return true
        }
    }

    private static func color(_ hex: String) -> UIColor {
        let n = UInt32(hex.dropFirst(), radix: 16) ?? 0
        return UIColor(red: CGFloat((n >> 16) & 255)/255,
                       green: CGFloat((n >> 8) & 255)/255, blue: CGFloat(n & 255)/255, alpha: 1)
    }

    private func makeKeyButton(for key: KeySpec, snapshot: ModifierSnapshot) -> UIButton {
        let btn = UIButton(type: .system)
        let title: String
        if key.kind == .char && (snapshot.shift.isActive || (snapshot.caps.isActive && key.text?.first?.isLetter == true)) {
            title = key.shiftLabel ?? key.label.uppercased()
        } else {
            title = key.label
        }
        let state = key.code.flatMap(ModifierKey.init(rawValue:)).map { snapshot.state(of: $0) } ?? .off
        btn.setTitle(title + (state == .locked ? " ▣" : state.isActive ? " •" : ""), for: .normal)
        btn.titleLabel?.font = .monospacedSystemFont(ofSize: CGFloat(key.kind == .char ? 16 : 12) * CGFloat(settings.labelScale), weight: .medium)
        btn.titleLabel?.adjustsFontSizeToFitWidth = true
        let c = activeTheme?.colors
        btn.setTitleColor(Self.color(c?.legendPrimary ?? "#E0E0E0"), for: .normal)
        btn.backgroundColor = Self.color(state.isActive ? (c?.keyLatched ?? "#14281A") :
            (key.kind == .char ? c?.keyPrimary ?? "#252525" : c?.keyFunction ?? "#1A1A1A"))
        btn.layer.cornerRadius = CGFloat(settings.cornerRadiusPt)
        btn.layer.borderWidth = 1
        btn.layer.borderColor = Self.color(state.isActive ? c?.accent ?? "#00FF41" : c?.borderQuiet ?? "#333333").cgColor
        btn.accessibilityLabel = key.a11y
        btn.accessibilityTraits = .keyboardKey
        btn.accessibilityValue = state.isActive ? state.rawValue.lowercased() : nil
        let height = CGFloat(wide ? settings.heightScaleLandscape : settings.heightScalePortrait) * (wide ? 34 : 42)
        let heightConstraint = btn.heightAnchor.constraint(equalToConstant: height)
        heightConstraint.priority = .defaultHigh
        heightConstraint.isActive = true
        btn.addAction(UIAction { [weak self, weak btn] _ in
            guard let self, let btn, self.motion else { return }
            let duration = 0.18 / max(0.5, self.settings.animationSpeed)
            if self.settings.enchantedBorderEnabled { self.illuminatePerimeter() }
            if self.settings.arcaneGlowEnabled {
                let edge = CABasicAnimation(keyPath: "borderColor")
                edge.fromValue = Self.color(c?.accent ?? "#00FF41").cgColor
                edge.toValue = btn.layer.borderColor
                edge.duration = duration
                btn.layer.add(edge, forKey: "press")
            }
            if self.settings.spellPulseEnabled, let neighbors = btn.superview?.subviews,
               let index = neighbors.firstIndex(of: btn) {
                for i in [index - 1, index + 1] where neighbors.indices.contains(i) {
                    let pulse = CABasicAnimation(keyPath: "opacity")
                    pulse.fromValue = 1 - 0.22 * self.settings.glowIntensity
                    pulse.toValue = 1
                    pulse.duration = duration
                    neighbors[i].layer.add(pulse, forKey: "neighbor")
                }
            }
        }, for: .touchDown)
        btn.addAction(UIAction { [weak self] _ in self?.handleKeyTap(key) }, for: .touchUpInside)
        if key.longPressText != nil || key.repeatable {
            let gesture = KeyHold(target: self, action: #selector(hold(_:)))
            gesture.key = key
            btn.addGestureRecognizer(gesture)
            if let alt = key.longPressText {
                btn.accessibilityCustomActions = [UIAccessibilityCustomAction(name: "Insert " + alt) { [weak self] _ in
                    self?.textDocumentProxy.insertText(alt)
                    return true
                }]
            }
        }
        return btn
    }

    private final class KeyHold: UILongPressGestureRecognizer { var key: KeySpec? }

    @objc private func hold(_ gesture: UILongPressGestureRecognizer) {
        guard let key = (gesture as? KeyHold)?.key else { return }
        if gesture.state == .began {
            if let alt = key.longPressText {
                textDocumentProxy.insertText(alt)
            } else if key.repeatable {
                handleKeyTap(key)
                repeatTimer?.invalidate()
                repeatTimer = Timer.scheduledTimer(withTimeInterval: 0.08, repeats: true) { [weak self] _ in
                    self?.handleKeyTap(key)
                }
            }
        } else if [.ended, .failed, .cancelled].contains(gesture.state) {
            repeatTimer?.invalidate()
        }
    }

    @objc private func handleModeCycle() {
        engine.onFocusLost()
        emojiPage = false
        activeMode = activeMode.next()
        rebuildKeyboard()
    }

    private func handleKeyTap(_ key: KeySpec) {
        if key.code == "LAYER_EMOJI" {
            emojiPage = true
            rebuildKeyboard()
            return
        }
        let before = engine.snapshot()
        let symbols = engine.symbolsLayerActive
        let actions = engine.onTap(key: key)
        for action in actions {
            switch action {
            case .commitText(let text):
                textDocumentProxy.insertText(text)
            case .specialKey(let code, _, _, _, _):
                switch code {
                case "KEY_BACKSPACE": textDocumentProxy.deleteBackward()
                case "KEY_SPACE": textDocumentProxy.insertText(" ")
                case "KEY_ENTER": textDocumentProxy.insertText("\n")
                case "KEY_TAB": textDocumentProxy.insertText("\t")
                case "KEY_LEFT": textDocumentProxy.adjustTextPosition(byCharacterOffset: -1)
                case "KEY_RIGHT": textDocumentProxy.adjustTextPosition(byCharacterOffset: 1)
                default: break
                }
            case .switchIme:
                advanceToNextInputMode()
            case .cycleMode:
                activeMode = activeMode.next()
            case .switchLayer, .keyEvent:
                break
            }
        }
        if before != engine.snapshot() || symbols != engine.symbolsLayerActive {
            rebuildKeyboard()
        }
    }
}
