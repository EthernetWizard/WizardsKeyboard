package com.ethernetwizard.wizardskeyboard.ime

import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.ethernetwizard.wizardskeyboard.engine.OutputAction

/**
 * Pure data representation of an individual KeyEvent in an ordered chord sequence.
 * Tested directly on JVM without requiring Android runtime mocks.
 */
data class KeyChordStep(
    val isDown: Boolean,
    val keyCode: Int,
    val metaState: Int
)

/**
 * Translates logical characters & modifier chords into exact physical-keyboard
 * KeyEvent sequences (modifier DOWN -> key DOWN -> key UP -> modifier UP).
 *
 * Wrapping chords with real modifier KEYCODE_*_LEFT down/up events ensures
 * remote-desktop clients like Moonlight Android -> Sunshine -> Linux/Omarchy/Hyprland
 * inject genuine EV_KEY KEY_LEFTMETA / KEY_LEFTCTRL / KEY_LEFTALT / KEY_LEFTSHIFT
 * events into uinput so Super+1..9, Super+Space, Super+Enter, Super+Shift+1, etc. work reliably.
 */
object KeyChordBuilder {

    fun buildChord(
        keyCode: Int,
        ctrl: Boolean = false,
        alt: Boolean = false,
        shift: Boolean = false,
        superKey: Boolean = false
    ): List<KeyChordStep> {
        val steps = mutableListOf<KeyChordStep>()
        val activeMods = mutableListOf<Pair<Int, Int>>()

        if (superKey) activeMods.add(KeyEvent.KEYCODE_META_LEFT to (KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON))
        if (ctrl) activeMods.add(KeyEvent.KEYCODE_CTRL_LEFT to (KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON))
        if (alt) activeMods.add(KeyEvent.KEYCODE_ALT_LEFT to (KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON))
        if (shift) activeMods.add(KeyEvent.KEYCODE_SHIFT_LEFT to (KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON))

        var runningMeta = 0
        for ((modKeyCode, modMask) in activeMods) {
            runningMeta = runningMeta or modMask
            steps.add(KeyChordStep(isDown = true, keyCode = modKeyCode, metaState = runningMeta))
        }

        steps.add(KeyChordStep(isDown = true, keyCode = keyCode, metaState = runningMeta))
        steps.add(KeyChordStep(isDown = false, keyCode = keyCode, metaState = runningMeta))

        for ((modKeyCode, modMask) in activeMods.asReversed()) {
            runningMeta = runningMeta and modMask.inv()
            steps.add(KeyChordStep(isDown = false, keyCode = modKeyCode, metaState = runningMeta))
        }

        return steps
    }

    /**
     * Normalizes typographic Unicode punctuation produced by speech recognizers
     * (smart quotes, apostrophes, dashes, ellipsis, non-breaking spaces) into
     * clean US-QWERTY ASCII so every character maps to a physical KeyEvent.
     */
    fun normalizeForPhysicalTyping(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                '\u2018', '\u2019', '\u02BC', '\u2032' -> sb.append('\'')
                '\u201C', '\u201D', '\u2033' -> sb.append('"')
                '\u2013', '\u2014', '\u2212' -> sb.append('-')
                '\u2026' -> sb.append("...")
                '\u00A0', '\u2009', '\u202F' -> sb.append(' ')
                '\r' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Maps any US-QWERTY character (including shifted symbols and uppercase letters)
     * to its physical base KeyEvent keycode + whether Shift is required.
     */
    fun charToPhysicalKey(ch: Char): Pair<Int, Boolean>? = when (ch) {
        in 'a'..'z' -> (KeyEvent.KEYCODE_A + (ch - 'a')) to false
        in 'A'..'Z' -> (KeyEvent.KEYCODE_A + (ch - 'A')) to true
        in '0'..'9' -> (KeyEvent.KEYCODE_0 + (ch - '0')) to false
        ' ' -> KeyEvent.KEYCODE_SPACE to false
        '\n' -> KeyEvent.KEYCODE_ENTER to false
        '\t' -> KeyEvent.KEYCODE_TAB to false
        '`' -> KeyEvent.KEYCODE_GRAVE to false
        '~' -> KeyEvent.KEYCODE_GRAVE to true
        '!' -> KeyEvent.KEYCODE_1 to true
        '@' -> KeyEvent.KEYCODE_2 to true
        '#' -> KeyEvent.KEYCODE_3 to true
        '$' -> KeyEvent.KEYCODE_4 to true
        '%' -> KeyEvent.KEYCODE_5 to true
        '^' -> KeyEvent.KEYCODE_6 to true
        '&' -> KeyEvent.KEYCODE_7 to true
        '*' -> KeyEvent.KEYCODE_8 to true
        '(' -> KeyEvent.KEYCODE_9 to true
        ')' -> KeyEvent.KEYCODE_0 to true
        '-' -> KeyEvent.KEYCODE_MINUS to false
        '_' -> KeyEvent.KEYCODE_MINUS to true
        '=' -> KeyEvent.KEYCODE_EQUALS to false
        '+' -> KeyEvent.KEYCODE_EQUALS to true
        '[' -> KeyEvent.KEYCODE_LEFT_BRACKET to false
        '{' -> KeyEvent.KEYCODE_LEFT_BRACKET to true
        ']' -> KeyEvent.KEYCODE_RIGHT_BRACKET to false
        '}' -> KeyEvent.KEYCODE_RIGHT_BRACKET to true
        '\\' -> KeyEvent.KEYCODE_BACKSLASH to false
        '|' -> KeyEvent.KEYCODE_BACKSLASH to true
        ';' -> KeyEvent.KEYCODE_SEMICOLON to false
        ':' -> KeyEvent.KEYCODE_SEMICOLON to true
        '\'' -> KeyEvent.KEYCODE_APOSTROPHE to false
        '"' -> KeyEvent.KEYCODE_APOSTROPHE to true
        ',' -> KeyEvent.KEYCODE_COMMA to false
        '<' -> KeyEvent.KEYCODE_COMMA to true
        '.' -> KeyEvent.KEYCODE_PERIOD to false
        '>' -> KeyEvent.KEYCODE_PERIOD to true
        '/' -> KeyEvent.KEYCODE_SLASH to false
        '?' -> KeyEvent.KEYCODE_SLASH to true
        else -> null
    }

    fun specialCodeToAndroidKeyCode(code: String): Int = when (code) {
        "KEY_ESC" -> KeyEvent.KEYCODE_ESCAPE
        "KEY_TAB" -> KeyEvent.KEYCODE_TAB
        "KEY_BACKSPACE" -> KeyEvent.KEYCODE_DEL
        "KEY_DELETE" -> KeyEvent.KEYCODE_FORWARD_DEL
        "KEY_ENTER" -> KeyEvent.KEYCODE_ENTER
        "KEY_SPACE" -> KeyEvent.KEYCODE_SPACE
        "KEY_LEFT" -> KeyEvent.KEYCODE_DPAD_LEFT
        "KEY_RIGHT" -> KeyEvent.KEYCODE_DPAD_RIGHT
        "KEY_UP" -> KeyEvent.KEYCODE_DPAD_UP
        "KEY_DOWN" -> KeyEvent.KEYCODE_DPAD_DOWN
        "KEY_HOME" -> KeyEvent.KEYCODE_MOVE_HOME
        "KEY_END" -> KeyEvent.KEYCODE_MOVE_END
        "KEY_PGUP" -> KeyEvent.KEYCODE_PAGE_UP
        "KEY_PGDN" -> KeyEvent.KEYCODE_PAGE_DOWN
        "KEY_INSERT" -> KeyEvent.KEYCODE_INSERT
        "KEY_PRTSC" -> KeyEvent.KEYCODE_SYSRQ
        "KEY_F1" -> KeyEvent.KEYCODE_F1
        "KEY_F2" -> KeyEvent.KEYCODE_F2
        "KEY_F3" -> KeyEvent.KEYCODE_F3
        "KEY_F4" -> KeyEvent.KEYCODE_F4
        "KEY_F5" -> KeyEvent.KEYCODE_F5
        "KEY_F6" -> KeyEvent.KEYCODE_F6
        "KEY_F7" -> KeyEvent.KEYCODE_F7
        "KEY_F8" -> KeyEvent.KEYCODE_F8
        "KEY_F9" -> KeyEvent.KEYCODE_F9
        "KEY_F10" -> KeyEvent.KEYCODE_F10
        "KEY_F11" -> KeyEvent.KEYCODE_F11
        "KEY_F12" -> KeyEvent.KEYCODE_F12
        else -> KeyEvent.KEYCODE_UNKNOWN
    }
}

/**
 * Dispatches neutral OutputActions to an Android InputConnection using legitimate
 * commitText and balanced physical-keyboard KeyEvent chord sequences.
 * Never logs or persists any typed text.
 */
class InputDispatcher {
    fun dispatch(
        ic: InputConnection?,
        action: OutputAction,
        profile: EditorProfile
    ) {
        if (ic == null) return
        val preferRawKeyEvents = profile.isRemoteDesktopHost || profile.isRawTypeNull

        when (action) {
            is OutputAction.CommitText -> {
                if (preferRawKeyEvents && action.text.length == 1) {
                    val mapped = KeyChordBuilder.charToPhysicalKey(action.text[0])
                    if (mapped != null) {
                        val (keyCode, needsShift) = mapped
                        sendChord(ic, KeyChordBuilder.buildChord(keyCode = keyCode, shift = needsShift))
                        return
                    }
                }
                ic.commitText(action.text, 1)
            }

            is OutputAction.KeyEventAction -> {
                val ch = action.key.firstOrNull() ?: return
                val mapped = KeyChordBuilder.charToPhysicalKey(ch)
                if (mapped != null) {
                    val (keyCode, charNeedsShift) = mapped
                    val steps = KeyChordBuilder.buildChord(
                        keyCode = keyCode,
                        ctrl = action.ctrl,
                        alt = action.alt,
                        shift = action.shift || charNeedsShift,
                        superKey = action.superKey
                    )
                    sendChord(ic, steps)
                } else if (!action.ctrl && !action.alt && !action.superKey) {
                    ic.commitText(action.key, 1)
                }
            }

            is OutputAction.SpecialKey -> {
                dispatchSpecialKey(ic, action, profile, preferRawKeyEvents)
            }

            is OutputAction.SwitchIme,
            is OutputAction.CycleMode,
            is OutputAction.SwitchLayer -> Unit
        }
    }

    private fun dispatchSpecialKey(
        ic: InputConnection,
        action: OutputAction.SpecialKey,
        profile: EditorProfile,
        preferRawKeyEvents: Boolean
    ) {
        val hasMod = action.ctrl || action.alt || action.shift || action.superKey

        if (action.code == "KEY_SPACE" && !hasMod && !preferRawKeyEvents) {
            ic.commitText(" ", 1)
            return
        }

        if (action.code == "KEY_ENTER" && !hasMod && !profile.isTerminalHost && !preferRawKeyEvents) {
            val editorAction = profile.imeActionId
            if (editorAction != EditorInfo.IME_ACTION_NONE &&
                editorAction != EditorInfo.IME_ACTION_UNSPECIFIED &&
                editorAction != EditorInfo.IME_ACTION_NEXT
            ) {
                if (ic.performEditorAction(editorAction)) return
            }
        }

        val keyCode = KeyChordBuilder.specialCodeToAndroidKeyCode(action.code)
        if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
            val steps = KeyChordBuilder.buildChord(
                keyCode = keyCode,
                ctrl = action.ctrl,
                alt = action.alt,
                shift = action.shift,
                superKey = action.superKey
            )
            sendChord(ic, steps)
        }
    }

    fun sendSingleStep(ic: InputConnection, step: KeyChordStep) {
        val now = SystemClock.uptimeMillis()
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        val action = if (step.isDown) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
        val event = KeyEvent(
            now,
            now,
            action,
            step.keyCode,
            0,
            step.metaState,
            KeyCharacterMap.VIRTUAL_KEYBOARD,
            0,
            flags
        )
        ic.sendKeyEvent(event)
    }

    private fun sendChord(ic: InputConnection, steps: List<KeyChordStep>) {
        val baseTime = SystemClock.uptimeMillis()
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        for ((idx, step) in steps.withIndex()) {
            val action = if (step.isDown) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
            val event = KeyEvent(
                baseTime,
                baseTime + idx,
                action,
                step.keyCode,
                0,
                step.metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                flags
            )
            ic.sendKeyEvent(event)
        }
    }
}
