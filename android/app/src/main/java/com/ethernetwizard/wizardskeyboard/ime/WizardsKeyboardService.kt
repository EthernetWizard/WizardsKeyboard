package com.ethernetwizard.wizardskeyboard.ime

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.WindowCompat
import com.ethernetwizard.wizardskeyboard.data.AssetRepository
import com.ethernetwizard.wizardskeyboard.data.EmojiCatalog
import com.ethernetwizard.wizardskeyboard.data.SettingsStore
import com.ethernetwizard.wizardskeyboard.engine.KeyboardEngine
import com.ethernetwizard.wizardskeyboard.engine.OutputAction
import com.ethernetwizard.wizardskeyboard.model.KeySpec
import com.ethernetwizard.wizardskeyboard.model.KeyboardMode
import com.ethernetwizard.wizardskeyboard.model.LayoutSpec
import com.ethernetwizard.wizardskeyboard.model.WizardsSettings
import com.ethernetwizard.wizardskeyboard.ui.MainActivity

/**
 * Wizards Keyboard — Genuine system-wide Android InputMethodService.
 * Offline-only, zero INTERNET permission, zero keystroke logging.
 */
class WizardsKeyboardService : InputMethodService(), KeyboardViewListener {

    private lateinit var assetsRepo: AssetRepository
    private lateinit var settingsStore: SettingsStore
    private val engine = KeyboardEngine()
    private val dispatcher = InputDispatcher()

    private var keyboardView: KeyboardCanvasView? = null
    private var settings: WizardsSettings = WizardsSettings()
    private var activeMode: KeyboardMode = KeyboardMode.WIZARD
    private var editorProfile: EditorProfile = EditorClassifier.classify(null)

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        settings = settingsStore.load()
        refreshView()
    }

    override fun onCreate() {
        super.onCreate()
        assetsRepo = AssetRepository(this)
        settingsStore = SettingsStore(this)
        settings = settingsStore.load()
        activeMode = settings.defaultMode
        settingsStore.registerListener(prefsListener)
    }

    override fun onCreateInputView(): View {
        val view = KeyboardCanvasView(this)
        view.listener = this
        keyboardView = view
        configureImeWindow()
        refreshView()
        return view
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    @Suppress("DEPRECATION")
    private fun configureImeWindow() {
        val win = window?.window ?: return
        WindowCompat.setDecorFitsSystemWindows(win, true)
        val bgColor = assetsRepo.themeById(settings.themeId).colors.backplate
        win.navigationBarColor = bgColor
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            win.isNavigationBarContrastEnforced = false
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        engine.onFocusLost()
        settings = settingsStore.load()
        editorProfile = EditorClassifier.classify(attribute)
        activeMode = if (editorProfile.isTerminalHost) {
            KeyboardMode.TERMINAL
        } else {
            settings.defaultMode
        }
        refreshView()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        configureImeWindow()
        refreshView()
        syncLandscapeInputPreview()
        keyboardView?.triggerArcaneWake()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        syncLandscapeInputPreview()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        engine.onFocusLost()
        keyboardView?.clearTransientState()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        engine.onFocusLost()
        keyboardView?.clearTransientState()
        super.onFinishInput()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshView()
        syncLandscapeInputPreview()
    }

    override fun onDestroy() {
        settingsStore.unregisterListener(prefsListener)
        engine.onFocusLost()
        keyboardView?.clearTransientState()
        super.onDestroy()
    }

    override fun onKeyDown(pointerId: Int, key: KeySpec) {
        engine.onPointerDown(pointerId, key)
        refreshView()
    }

    override fun onKeyLongPress(pointerId: Int, key: KeySpec) {
        val actions = engine.onLongPress(pointerId, key)
        handleActions(actions)
        refreshView()
    }

    override fun onKeyUp(pointerId: Int, key: KeySpec) {
        val actions = engine.onPointerUp(pointerId, key)
        handleActions(actions)
        refreshView()
    }

    override fun onKeyRepeat(key: KeySpec) {
        val actions = engine.onKeyRepeat(key)
        handleActions(actions)
    }

    override fun onAccessibilityKeyActivate(key: KeySpec) {
        val actions = engine.onTap(key)
        handleActions(actions)
        refreshView()
    }

    override fun onModeChipClicked() {
        engine.clearSymbolsLayer()
        activeMode = activeMode.next()
        refreshView()
    }

    override fun onEscChipClicked() {
        val ic = currentInputConnection ?: return
        dispatcher.dispatch(ic, OutputAction.SpecialKey("KEY_ESC"), editorProfile)
        syncLandscapeInputPreview()
    }

    override fun onCursorSwipe(deltaSteps: Int) {
        val code = if (deltaSteps > 0) "KEY_RIGHT" else "KEY_LEFT"
        val count = kotlin.math.abs(deltaSteps)
        val ic = currentInputConnection ?: return
        repeat(count) {
            dispatcher.dispatch(ic, OutputAction.SpecialKey(code), editorProfile)
        }
        syncLandscapeInputPreview()
    }

    override fun onBackspaceSwipeDelete() {
        val ic = currentInputConnection ?: return
        dispatcher.dispatch(ic, OutputAction.SpecialKey("KEY_BACKSPACE"), editorProfile)
        syncLandscapeInputPreview()
    }

    override fun onSettingsClicked() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun handleActions(actions: List<OutputAction>) {
        val ic = currentInputConnection
        for (action in actions) {
            when (action) {
                is OutputAction.SwitchIme -> switchToNextKeyboard()
                is OutputAction.CycleMode -> {
                    activeMode = activeMode.next()
                }
                is OutputAction.SwitchLayer -> {
                    // Layer state updated in KeyboardEngine; refreshView() renders the new layer
                }
                else -> dispatcher.dispatch(ic, action, editorProfile)
            }
        }
        syncLandscapeInputPreview()
    }

    private fun syncLandscapeInputPreview() {
        val view = keyboardView ?: return
        if (resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) return
        val ic = currentInputConnection
        val before = ic?.getTextBeforeCursor(80, 0)?.toString() ?: ""
        val after = ic?.getTextAfterCursor(20, 0)?.toString() ?: ""
        view.updateLiveInputPreview(before, after, editorProfile.isSensitivePassword)
    }

    private fun switchToNextKeyboard() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (!switchToNextInputMethod(false)) {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }
        } else {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }
    }

    private fun resolveActiveLayout(isLandscape: Boolean): LayoutSpec {
        val snap = engine.snapshot()
        if (engine.emojiLayerActive) {
            return EmojiCatalog.buildEmojiLayout(engine.emojiCategoryIndex)
        }
        val id = when {
            snap.fn.isActive -> "wizard_fn"
            activeMode == KeyboardMode.EVERYDAY && engine.symbolsLayerActive -> "everyday_symbols"
            activeMode == KeyboardMode.EVERYDAY -> "everyday_portrait"
            activeMode == KeyboardMode.TERMINAL -> {
                if (isLandscape || settings.densePortraitWizard) "wizard_14u" else "terminal_portrait"
            }
            isLandscape || settings.densePortraitWizard -> "wizard_14u"
            else -> "wizard_portrait_adaptive"
        }
        return assetsRepo.layouts[id] ?: assetsRepo.layouts.values.first()
    }

    private fun refreshView() {
        val view = keyboardView ?: return
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val layout = resolveActiveLayout(isLandscape)
        val theme = assetsRepo.themeById(settings.themeId)
        view.updateState(
            layout = layout,
            theme = theme,
            settings = settings,
            mode = activeMode,
            modifiers = engine.snapshot(),
            landscape = isLandscape,
            emojiCategory = engine.emojiCategoryIndex
        )
    }
}
