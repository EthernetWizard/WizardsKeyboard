package com.ethernetwizard.wizardskeyboard.ime

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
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

    private val previewSync = Runnable { syncLandscapeInputPreview() }
    private var inputViewActive = false
    private val pacedQueue = ArrayDeque<String>()
    private var pacedDrainScheduled = false
    private val pacedDrainRunnable = object : Runnable {
        override fun run() {
            pacedDrainScheduled = false
            val item = pacedQueue.removeFirstOrNull()
            if (item == null) {
                syncLandscapeInputPreview()
                return
            }
            val ic = currentInputConnection
            if (ic == null) {
                cancelPacedVoiceStream()
                return
            }
            dispatcher.dispatch(ic, OutputAction.CommitText(item), editorProfile)
            if (pacedQueue.isNotEmpty()) {
                pacedDrainScheduled = true
                mainHandler.postDelayed(this, 24L)
            } else {
                schedulePreviewSync()
            }
        }
    }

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
        view.setBackgroundColor(Color.TRANSPARENT)
        view.listener = this
        keyboardView = view
        configureImeWindow()
        refreshView()
        return view
    }

    private var candidateStrip: android.widget.LinearLayout? = null
    private val typingLocale = java.util.Locale.ENGLISH
    private val corrections = mapOf("teh" to "the", "adn" to "and", "hte" to "the", "thier" to "their",
        "recieve" to "receive", "tommorow" to "tomorrow", "becuase" to "because", "woudl" to "would")
    private val completions = ("about after again already also always and another answer any around back because before " +
        "between both busy call can could day dinner done early email evening everyone feel fine first following " +
        "good great happy have hello help here home hope how just know later leave like looking lunch " +
        "meeting message morning need next night now okay please ready really receive see send should " +
        "some soon sorry still sure talk thank thanks that the their them then there these they thing " +
        "think this those time today together tomorrow tonight too wait want week welcome well went " +
        "were what when where which while who will with work would write year yes yesterday you your").split(" ")

    override fun onCreateCandidatesView(): View = android.widget.LinearLayout(this).also {
        candidateStrip = it
        it.setBackgroundColor(Color.rgb(26, 26, 26))
    }

    private fun proseAllowed() = inputViewActive && activeMode == KeyboardMode.EVERYDAY &&
        !editorProfile.suppressSuggestions && currentInputEditorInfo?.inputType != null

    private fun wordBeforeCursor(): String {
        if (!proseAllowed()) return ""
        val ic = currentInputConnection ?: return ""
        if (!ic.getSelectedText(0).isNullOrEmpty()) return ""
        if (ic.getTextAfterCursor(1, 0)?.firstOrNull()?.isLetter() == true) return ""
        val before = ic.getTextBeforeCursor(33, 0)?.toString().orEmpty()
        val word = before.takeLastWhile { it in 'A'..'Z' || it in 'a'..'z' }
        return word.takeIf { it.length in 2..32 && (before.length == word.length ||
            before[before.length - word.length - 1].isWhitespace()) }.orEmpty()
    }

    private fun applyWord(original: String, replacement: String): Boolean {
        val ic = currentInputConnection ?: return false
        if (wordBeforeCursor() != original) return false
        // Limit edits to hosts that expose a collapsed absolute selection.
        val state = ic.getExtractedText(android.view.inputmethod.ExtractedTextRequest().apply {
            hintMaxChars = 96
            hintMaxLines = 1
        }, 0) ?: return false
        val end = state.selectionEnd
        if (end != state.selectionStart || end < original.length ||
            state.text?.toString()?.take(end)?.takeLast(original.length) != original) return false
        val absoluteEnd = state.startOffset + end
        ic.beginBatchEdit()
        try {
            if (!ic.setComposingRegion(absoluteEnd - original.length, absoluteEnd)) return false
            return ic.commitText(replacement, 1)
        } finally {
            ic.finishComposingText()
            ic.endBatchEdit()
        }
    }

    private fun matchCase(word: String, candidate: String) = when {
        word.all { it.isUpperCase() } -> candidate.uppercase(typingLocale)
        word.first().isUpperCase() -> candidate.replaceFirstChar { it.uppercaseChar() }
        else -> candidate
    }

    private fun refreshCandidates() {
        val word = if (settings.everydaySuggestionsEnabled) wordBeforeCursor() else ""
        val prefix = word.lowercase(typingLocale)
        val words = if (prefix.isEmpty()) emptyList() else
            (listOfNotNull(corrections[prefix]) + completions.filter { it.startsWith(prefix) && it != prefix })
                .distinct().take(3)
        setCandidatesViewShown(words.isNotEmpty())
        val strip = candidateStrip ?: return
        strip.removeAllViews()
        for (candidate in words) {
            val value = matchCase(word, candidate)
            strip.addView(android.widget.Button(this).apply {
                text = value
                isAllCaps = false
                setOnClickListener { applyWord(word, value + " "); refreshCandidates() }
            }, android.widget.LinearLayout.LayoutParams(0, -2, 1f))
        }
    }


    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onComputeInsets(outInsets: Insets?) {
        super.onComputeInsets(outInsets)
        if (outInsets != null && resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            // Keep the underlying app / Moonlight full-screen behind the translucent horizontal keyboard
            // while preserving visibleTopInsets / touchableInsets so keys capture taps and above-keyboard touches pass through.
            val decorH = window?.window?.decorView?.height ?: 0
            if (decorH > 0) {
                outInsets.contentTopInsets = decorH
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun configureImeWindow() {
        val win = window?.window ?: return
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val bgColor = assetsRepo.themeById(settings.themeId).colors.backplate

        WindowCompat.setDecorFitsSystemWindows(win, true)
        if (isLandscape) {
            win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            win.decorView.setBackgroundColor(Color.TRANSPARENT)
            win.navigationBarColor = Color.TRANSPARENT
            clearImeAncestorBackgrounds(Color.TRANSPARENT)
        } else {
            win.setBackgroundDrawable(ColorDrawable(bgColor))
            win.decorView.setBackgroundColor(bgColor)
            win.navigationBarColor = bgColor
            clearImeAncestorBackgrounds(bgColor)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            win.isNavigationBarContrastEnforced = false
        }
    }

    private fun clearImeAncestorBackgrounds(color: Int) {
        var parentView = keyboardView?.parent
        while (parentView is View) {
            parentView.setBackgroundColor(color)
            parentView = parentView.parent
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        voiceController.cancel()
        cancelPacedVoiceStream()
        engine.onFocusLost()
        inputViewActive = false
        candidateStrip?.removeAllViews()
        setCandidatesViewShown(false)
        mainHandler.removeCallbacks(previewSync)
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
        inputViewActive = true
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
        refreshCandidates()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        voiceController.cancel()
        cancelPacedVoiceStream()
        engine.onFocusLost()
        inputViewActive = false
        candidateStrip?.removeAllViews()
        setCandidatesViewShown(false)
        mainHandler.removeCallbacks(previewSync)
        keyboardView?.clearTransientState()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        voiceController.cancel()
        cancelPacedVoiceStream()
        engine.onFocusLost()
        inputViewActive = false
        candidateStrip?.removeAllViews()
        setCandidatesViewShown(false)
        mainHandler.removeCallbacks(previewSync)
        keyboardView?.clearTransientState()
        super.onFinishInput()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        configureImeWindow()
        refreshView()
        syncLandscapeInputPreview()
    }

    override fun onDestroy() {
        voiceController.cancel()
        cancelPacedVoiceStream()
        settingsStore.unregisterListener(prefsListener)
        engine.onFocusLost()
        inputViewActive = false
        candidateStrip?.removeAllViews()
        setCandidatesViewShown(false)
        mainHandler.removeCallbacks(previewSync)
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

    override fun onPointersCancelled() {
        engine.cancelPointers()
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
        engine.onFocusLost()
        activeMode = if (direction >= 0) activeMode.next() else activeMode.previous()
        refreshView()
        refreshCandidates()
        keyboardView?.showModeNameOnSpacebar()
    }

    override fun onBackspaceSwipeDelete() {
        val ic = currentInputConnection ?: return
        val action = OutputAction.SpecialKey("KEY_BACKSPACE")
        dispatcher.dispatch(ic, action, editorProfile)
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
                        if (!editorProfile.isSensitivePassword) voiceController.toggle()
                    } else {
                        if (action.code == "KEY_SPACE" && !action.ctrl && !action.alt && !action.superKey &&
                            !action.shift && settings.autocorrectEnabled) {
                            val original = wordBeforeCursor()
                            corrections[original.lowercase(typingLocale)]?.let { applyWord(original, matchCase(original, it)) }
                        }
                        dispatcher.dispatch(ic, action, editorProfile)
                    }
                }
                else -> {
                    dispatcher.dispatch(ic, action, editorProfile)
                }
            }
        }
        schedulePreviewSync()
    }

    private fun commitSpokenText(spoken: String) {
        val ic = currentInputConnection ?: return
        if (!inputViewActive || editorProfile.isSensitivePassword) return
        val normalized = if (editorProfile.isRemoteDesktopHost || editorProfile.isRawTypeNull)
            KeyChordBuilder.normalizeForPhysicalTyping(spoken).trim() else spoken.trim()
        if (normalized.isEmpty()) return

        // Add a leading space when dictating right after existing text without trailing whitespace
        val prevChar = ic.getTextBeforeCursor(1, 0)?.lastOrNull()
        val needsLeadingSpace = prevChar != null && !prevChar.isWhitespace()
        val payload = if (needsLeadingSpace) " $normalized" else normalized

        if (editorProfile.isRemoteDesktopHost || editorProfile.isRawTypeNull) {
            payload.codePoints().forEachOrdered { point ->
                pacedQueue.addLast(String(Character.toChars(point)))
            }
            if (!pacedDrainScheduled && pacedQueue.isNotEmpty()) {
                pacedDrainScheduled = true
                // Brief 25ms settle after recognizer finishes before first physical Shift/key event
                mainHandler.postDelayed(pacedDrainRunnable, 25L)
            }
        } else {
            ic.commitText(payload, 1)
            schedulePreviewSync()
        }
    }

    private fun cancelPacedVoiceStream() {
        mainHandler.removeCallbacks(pacedDrainRunnable)
        pacedQueue.clear()
        pacedDrainScheduled = false
    }

    private fun schedulePreviewSync() {
        mainHandler.removeCallbacks(previewSync)
        if (inputViewActive) mainHandler.postDelayed(previewSync, 35L)
    }

    private fun syncLandscapeInputPreview() {
        val view = keyboardView ?: return
        if (!inputViewActive || voiceController.isListening) return
        if (resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) return
        if (editorProfile.suppressSuggestions) {
            view.updateLiveInputPreview("", "", true)
            return
        }
        val ic = currentInputConnection
        view.updateLiveInputPreview(ic?.getTextBeforeCursor(80, 0)?.toString().orEmpty(),
            ic?.getTextAfterCursor(20, 0)?.toString().orEmpty(), false)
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
        val wideWizard = isLandscape || settings.densePortraitWizard
        val id = when {
            snap.fn.isActive && activeMode == KeyboardMode.TERMINAL -> "terminal_fn"
            snap.fn.isActive && wideWizard -> "wizard_fn"
            snap.fn.isActive -> "wizard_portrait_fn"
            engine.symbolsLayerActive && activeMode != KeyboardMode.TERMINAL -> "everyday_symbols"
            activeMode == KeyboardMode.EVERYDAY -> "everyday_portrait"
            activeMode == KeyboardMode.TERMINAL -> "terminal_portrait"
            wideWizard -> "wizard_14u"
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
