package com.ethernetwizard.wizardskeyboard.ime

import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.ethernetwizard.wizardskeyboard.engine.OutputAction

/**
 * Dispatches neutral OutputActions to an Android InputConnection using legitimate
 * commitText and balanced KeyEvent down/up pairs.
 * Never logs or persists any typed text.
 */
class InputDispatcher {
    fun dispatch(
        ic: InputConnection?,
        action: OutputAction,
        profile: EditorProfile
    ) {
        if (ic == null) return

        when (action) {
            is OutputAction.CommitText -> {
                if (profile.isRawTypeNull && action.text.length == 1) {
                    val code = charToKeyCode(action.text[0])
                    if (code != KeyEvent.KEYCODE_UNKNOWN) {
                        val shift = action.text[0].isUpperCase()
                        sendBalancedKeyEvent(ic, code, buildMetaState(false, false, shift, false))
                        return
                    }
                }
                ic.commitText(action.text, 1)
            }

            is OutputAction.KeyEventAction -> {
                val ch = action.key.firstOrNull() ?: return
                val keyCode = charToKeyCode(ch)
                val meta = buildMetaState(action.ctrl, action.alt, action.shift, action.superKey)
                if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
                    sendBalancedKeyEvent(ic, keyCode, meta)
                } else if (!action.ctrl && !action.alt && !action.superKey) {
                    ic.commitText(action.key, 1)
                }
            }

            is OutputAction.SpecialKey -> {
                dispatchSpecialKey(ic, action, profile)
            }

            is OutputAction.SwitchIme,
            is OutputAction.CycleMode,
            is OutputAction.SwitchLayer -> Unit
        }
    }

    private fun dispatchSpecialKey(
        ic: InputConnection,
        action: OutputAction.SpecialKey,
        profile: EditorProfile
    ) {
        val meta = buildMetaState(action.ctrl, action.alt, action.shift, action.superKey)
        val hasMod = meta != 0

        if (action.code == "KEY_SPACE" && !hasMod && !profile.isRawTypeNull) {
            ic.commitText(" ", 1)
            return
        }

        if (action.code == "KEY_ENTER" && !hasMod && !profile.isTerminalHost) {
            val editorAction = profile.imeActionId
            if (editorAction != EditorInfo.IME_ACTION_NONE &&
                editorAction != EditorInfo.IME_ACTION_UNSPECIFIED &&
                editorAction != EditorInfo.IME_ACTION_NEXT
            ) {
                if (ic.performEditorAction(editorAction)) return
            }
        }

        val keyCode = specialCodeToAndroidKeyCode(action.code)
        if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
            sendBalancedKeyEvent(ic, keyCode, meta)
        }
    }

    private fun sendBalancedKeyEvent(ic: InputConnection, keyCode: Int, metaState: Int) {
        val now = SystemClock.uptimeMillis()
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        val down = KeyEvent(
            now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState,
            KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags
        )
        val up = KeyEvent(
            now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState,
            KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags
        )
        ic.sendKeyEvent(down)
        ic.sendKeyEvent(up)
    }

    private fun buildMetaState(ctrl: Boolean, alt: Boolean, shift: Boolean, superKey: Boolean): Int {
        var meta = 0
        if (ctrl) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (alt) meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        if (shift) meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        if (superKey) meta = meta or KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
        return meta
    }

    private fun specialCodeToAndroidKeyCode(code: String): Int = when (code) {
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

    private fun charToKeyCode(ch: Char): Int = when (ch.lowercaseChar()) {
        in 'a'..'z' -> KeyEvent.KEYCODE_A + (ch.lowercaseChar() - 'a')
        in '0'..'9' -> KeyEvent.KEYCODE_0 + (ch - '0')
        ' ' -> KeyEvent.KEYCODE_SPACE
        '-' -> KeyEvent.KEYCODE_MINUS
        '=' -> KeyEvent.KEYCODE_EQUALS
        '[' -> KeyEvent.KEYCODE_LEFT_BRACKET
        ']' -> KeyEvent.KEYCODE_RIGHT_BRACKET
        '\\' -> KeyEvent.KEYCODE_BACKSLASH
        ';' -> KeyEvent.KEYCODE_SEMICOLON
        '\'' -> KeyEvent.KEYCODE_APOSTROPHE
        ',' -> KeyEvent.KEYCODE_COMMA
        '.' -> KeyEvent.KEYCODE_PERIOD
        '/' -> KeyEvent.KEYCODE_SLASH
        '`' -> KeyEvent.KEYCODE_GRAVE
        else -> KeyEvent.KEYCODE_UNKNOWN
    }
}
