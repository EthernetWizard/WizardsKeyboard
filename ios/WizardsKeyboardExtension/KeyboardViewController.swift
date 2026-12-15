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
        settings = settingsStore.load()
        rebuildKeyboard()
    }

    override func textWillChange(_ textInput: UITextInput?) {
        super.textWillChange(textInput)
        engine.onFocusLost()
    }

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
        stackView.arrangedSubviews.forEach { $0.removeFromSuperview() }
        let layoutId: String
        switch activeMode {
        case .everyday:
            layoutId = engine.symbolsLayerActive ? "everyday_symbols" : "everyday_portrait"
        case .terminal:
            layoutId = "terminal_portrait"
        case .wizard:
            layoutId = settings.densePortraitWizard ? "wizard_14u" : "wizard_portrait_adaptive"
        }
        guard let layout = layouts[layoutId] ?? layouts.values.first else { return }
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
        stackView.addArrangedSubview(strip)

        for row in layout.rows {
            let rowStack = UIStackView()
            rowStack.axis = .horizontal
            rowStack.spacing = layout.dense ? 2 : 4
            rowStack.distribution = .fillProportionally

            for key in row.keys {
                // Honest iOS capability gating: hide hardware-only modifiers & F-keys in standard editors
                if isUnsupportedOnIOS(key) { continue }
                if key.kind == .spacer { continue }

                let btn = makeKeyButton(for: key, snapshot: snap)
                rowStack.addArrangedSubview(btn)
            }
            if !rowStack.arrangedSubviews.isEmpty {
                stackView.addArrangedSubview(rowStack)
            }
        }
    }

    private func isUnsupportedOnIOS(_ key: KeySpec) -> Bool {
        guard let code = key.code else { return false }
        let hardwareOnly: Set<String> = [
            "MOD_CTRL", "MOD_ALT", "MOD_SUPER", "KEY_ESC",
            "KEY_HOME", "KEY_END", "KEY_PGUP", "KEY_PGDN", "KEY_INSERT",
            "KEY_F1", "KEY_F2", "KEY_F3", "KEY_F4", "KEY_F5", "KEY_F6",
            "KEY_F7", "KEY_F8", "KEY_F9", "KEY_F10", "KEY_F11", "KEY_F12"
        ]
        return hardwareOnly.contains(code)
    }

    private func makeKeyButton(for key: KeySpec, snapshot: ModifierSnapshot) -> UIButton {
        let btn = UIButton(type: .system)
        let title: String
        if key.kind == .char && snapshot.shift.isActive {
            title = key.shiftLabel ?? key.label.uppercased()
        } else {
            title = key.label
        }
        btn.setTitle(title, for: .normal)
        btn.titleLabel?.font = .monospacedSystemFont(ofSize: key.kind == .char ? 16 : 12, weight: .medium)
        btn.setTitleColor(UIColor(white: 0.88, alpha: 1.0), for: .normal)
        btn.backgroundColor = key.kind == .char
            ? UIColor(white: 0.145, alpha: 1.0)
            : UIColor(white: 0.10, alpha: 1.0)
        btn.layer.cornerRadius = CGFloat(settings.cornerRadiusPt)
        btn.layer.borderWidth = 1.0
        btn.layer.borderColor = UIColor(white: 0.22, alpha: 1.0).cgColor
        btn.accessibilityLabel = key.a11y
        btn.accessibilityTraits = .keyboardKey
        btn.heightAnchor.constraint(equalToConstant: 42).isActive = true

        if key.kind == .osSwitch && needsInputModeSwitchKey {
            btn.addTarget(self, action: #selector(handleInputModeList(from:with:)), for: .allTouchEvents)
        } else {
            btn.addAction(UIAction { [weak self, weak btn] _ in
                guard let self else { return }
                let origin = btn.map { $0.convert(CGPoint(x: $0.bounds.midX, y: $0.bounds.midY), to: self.view) }
                self.handleKeyTap(key)
                if let origin { self.animateRGBRipple(from: origin) }
            }, for: .touchUpInside)
        }
        return btn
    }

    // Finite layer animations restore the existing Wizard appearance automatically.
    private func animateRGBRipple(from origin: CGPoint) {
        guard settings.themeId == "rgb", settings.effectiveAnimationsEnabled,
              settings.spellPulseEnabled, !UIAccessibility.isReduceMotionEnabled,
              !ProcessInfo.processInfo.isLowPowerModeEnabled else { return }
        view.layoutIfNeeded()
        let diagonal = max(hypot(view.bounds.width, view.bounds.height), 1)
        let duration = 0.54 / max(0.5, min(settings.animationSpeed, 2))
        for row in stackView.arrangedSubviews.dropFirst() {
            guard let row = row as? UIStackView else { continue }
            for case let button as UIButton in row.arrangedSubviews {
                let center = button.convert(CGPoint(x: button.bounds.midX, y: button.bounds.midY), to: view)
                let distance = hypot(center.x - origin.x, center.y - origin.y) / diagonal
                let base = button.layer.borderColor ?? UIColor(white: 0.22, alpha: 1).cgColor
                let animation = CAKeyframeAnimation(keyPath: "borderColor")
                animation.values = [base] + (0...5).map {
                    UIColor(hue: CGFloat($0) / 6, saturation: 0.85, brightness: 1,
                            alpha: CGFloat(max(0.1, min(settings.glowIntensity, 1)))).cgColor
                } + [base]
                animation.duration = duration * 0.5
                animation.beginTime = CACurrentMediaTime() + Double(distance) * duration * 0.5
                button.layer.add(animation, forKey: "rgbRipple")
            }
        }
    }

    @objc private func handleModeCycle() {
        activeMode = activeMode.next()
        rebuildKeyboard()
    }

    private func handleKeyTap(_ key: KeySpec) {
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
        rebuildKeyboard()
    }
}
