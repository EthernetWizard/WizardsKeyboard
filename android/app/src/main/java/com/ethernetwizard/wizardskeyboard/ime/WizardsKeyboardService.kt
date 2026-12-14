package com.ethernetwizard.wizardskeyboard.ime

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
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
 * Offline-only, zero keystroke logging, supports Moonlight/Sunshine/Omarchy hardware chords
 * and on-device Pixel voice dictation.
 */
class WizardsKeyboardService : InputMethodService(), KeyboardViewListener {

    private lateinit var assetsRepo: AssetRepository
    private lateinit var settingsStore: SettingsStore
    private lateinit var voiceController: VoiceInputController
    private val engine = KeyboardEngine()
    private val dispatcher = InputDispatcher()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var keyboardView: KeyboardCanvasView? = null
    private var settings: WizardsSettings = WizardsSettings()
    private var activeMode: KeyboardMode = KeyboardMode.WIZARD
    private var editorProfile: EditorProfile = EditorClassifier.classify(null)

    // Transient in-memory horizontal preview buffer for hosts without readable text buffers (Moonlight/TYPE_NULL)
    // Never persisted or logged; cleared on Enter, Esc, focus loss, hide, or password fields.
    private val localBefore = StringBuilder()
    private val localAfter = StringBuilder()
    private var hostSupportsReadableText: Boolean = false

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

        voiceController = VoiceInputController(
            context = this,
            onListeningChanged = { listening ->
                keyboardView?.setVoiceListening(listening)
                if (listening) {
                    keyboardView?.updateLiveInputPreview("Listening...", "", false)
                } else {
                    syncLandscapeInputPreview()
                }
            },
            onPartialText = { partial ->
                keyboardView?.setVoiceListening(true, partial)
                keyboardView?.updateLiveInputPreview(partial, "", false)
            },
            onFinalText = { spoken ->
                commitSpokenText(spoken)
            },
            onError = { msg ->
                keyboardView?.showSpacebarBanner(msg, 2200L)
                syncLandscapeInputPreview()
            },
            onNeedPermission = {
                keyboardView?.showSpacebarBanner("ALLOW MIC IN APP", 2500L)
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(MainActivity.EXTRA_REQUEST_MIC, true)
                }
                startActivity(intent)
            }
        )
    }

    override fun onCreateInputView(): View {
        setCandidatesViewShown(false)
        val view = KeyboardCanvasView(this)
        view.listener = this
        keyboardView = view
        configureImeWindow()
        refreshView()
        return view
    }

    override fun onCreateCandidatesView(): View? = null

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
        voiceController.stop()
        engine.onFocusLost()
        clearLocalPreviewBuffer()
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
        voiceController.stop()
        engine.onFocusLost()
        clearLocalPreviewBuffer()
        keyboardView?.clearTransientState()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        voiceController.stop()
        engine.onFocusLost()
        clearLocalPreviewBuffer()
        keyboardView?.clearTransientState()
        super.onFinishInput()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshView()
        syncLandscapeInputPreview()
    }

    override fun onDestroy() {
        voiceController.stop()
        settingsStore.unregisterListener(prefsListener)
        engine.onFocusLost()
        clearLocalPreviewBuffer()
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

    override fun onModeSwipe(direction: Int) {
        engine.clearSymbolsLayer()
        activeMode = if (direction >= 0) activeMode.next() else activeMode.previous()
        refreshView()
        keyboardView?.showModeNameOnSpacebar()
    }

    override fun onBackspaceSwipeDelete() {
        val ic = currentInputConnection ?: return
        val action = OutputAction.SpecialKey("KEY_BACKSPACE")
        dispatcher.dispatch(ic, action, editorProfile)
        updateLocalPreviewForAction(action)
        schedulePreviewSync()
    }

    private fun handleActions(actions: List<OutputAction>) {
        val ic = currentInputConnection
        for (action in actions) {
            when (action) {
                is OutputAction.SwitchIme -> switchToNextKeyboard()
                is OutputAction.CycleMode -> {
                    activeMode = activeMode.next()
                }
                is OutputAction.SwitchLayer -> Unit
                is OutputAction.SpecialKey -> {
                    if (action.code == "VOICE_INPUT") {
                        voiceController.toggle()
                    } else {
                        dispatcher.dispatch(ic, action, editorProfile)
                        updateLocalPreviewForAction(action)
                    }
                }
                else -> {
                    dispatcher.dispatch(ic, action, editorProfile)
                    updateLocalPreviewForAction(action)
                }
            }
        }
        schedulePreviewSync()
    }

    private fun commitSpokenText(spoken: String) {
        val ic = currentInputConnection ?: return
        val trimmed = spoken.trim()
        if (trimmed.isEmpty()) return

        if (editorProfile.isRemoteDesktopHost || editorProfile.isRawTypeNull) {
            // Stream character-by-character as genuine physical KeyEvents for Moonlight/Sunshine/Omarchy
            for (ch in trimmed) {
                val action = OutputAction.CommitText(ch.toString())
                dispatcher.dispatch(ic, action, editorProfile)
                updateLocalPreviewForAction(action)
            }
        } else {
            ic.commitText(trimmed, 1)
            updateLocalPreviewForAction(OutputAction.CommitText(trimmed))
        }
        schedulePreviewSync()
    }

    private fun updateLocalPreviewForAction(action: OutputAction) {
        if (editorProfile.isSensitivePassword) {
            clearLocalPreviewBuffer()
            return
        }
        when (action) {
            is OutputAction.CommitText -> {
                localBefore.append(action.text)
                if (localBefore.length > 160) {
                    localBefore.delete(0, localBefore.length - 160)
                }
            }
            is OutputAction.KeyEventAction -> {
                if (action.ctrl || action.superKey || action.alt) {
                    clearLocalPreviewBuffer()
                } else {
                    localBefore.append(action.key)
                }
            }
            is OutputAction.SpecialKey -> {
                val hasMod = action.ctrl || action.alt || action.superKey
                when (action.code) {
                    "KEY_SPACE" -> if (!hasMod) localBefore.append(' ') else clearLocalPreviewBuffer()
                    "KEY_BACKSPACE" -> if (localBefore.isNotEmpty()) localBefore.deleteCharAt(localBefore.length - 1)
                    "KEY_DELETE" -> if (localAfter.isNotEmpty()) localAfter.deleteCharAt(0)
                    "KEY_LEFT" -> if (!hasMod && localBefore.isNotEmpty()) {
                        val c = localBefore[localBefore.length - 1]
                        localBefore.deleteCharAt(localBefore.length - 1)
                        localAfter.insert(0, c)
                    }
                    "KEY_RIGHT" -> if (!hasMod && localAfter.isNotEmpty()) {
                        val c = localAfter[0]
                        localAfter.deleteCharAt(0)
                        localBefore.append(c)
                    }
                    "KEY_ENTER", "KEY_ESC" -> clearLocalPreviewBuffer()
                }
            }
            else -> Unit
        }
    }

    private fun clearLocalPreviewBuffer() {
        localBefore.setLength(0)
        localAfter.setLength(0)
        hostSupportsReadableText = false
    }

    private fun schedulePreviewSync() {
        syncLandscapeInputPreview()
        mainHandler.postDelayed({ syncLandscapeInputPreview() }, 35L)
    }

    private fun syncLandscapeInputPreview() {
        val view = keyboardView ?: return
        if (voiceController.isListening) return
        if (resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) return
        if (editorProfile.isSensitivePassword) {
            view.updateLiveInputPreview("", "", true)
            return
        }

        if (editorProfile.isRemoteDesktopHost || editorProfile.isRawTypeNull) {
            view.updateLiveInputPreview(localBefore.toString(), localAfter.toString(), false)
            return
        }

        val ic = currentInputConnection
        val hostBefore = ic?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val hostAfter = ic?.getTextAfterCursor(20, 0)?.toString().orEmpty()
        if (hostBefore.isNotEmpty() || hostAfter.isNotEmpty()) {
            hostSupportsReadableText = true
            view.updateLiveInputPreview(hostBefore, hostAfter, false)
        } else if (hostSupportsReadableText) {
            localBefore.setLength(0)
            localAfter.setLength(0)
            view.updateLiveInputPreview("", "", false)
        } else {
            view.updateLiveInputPreview(localBefore.toString(), localAfter.toString(), false)
        }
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
            engine.symbolsLayerActive && activeMode != KeyboardMode.TERMINAL -> "everyday_symbols"
            activeMode == KeyboardMode.EVERYDAY -> "everyday_portrait"
            activeMode == KeyboardMode.TERMINAL -> "wizard_14u"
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
