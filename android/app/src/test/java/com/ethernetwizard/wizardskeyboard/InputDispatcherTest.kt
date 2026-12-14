package com.ethernetwizard.wizardskeyboard

import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import com.ethernetwizard.wizardskeyboard.ime.EditorClassifier
import com.ethernetwizard.wizardskeyboard.ime.KeyChordBuilder
import com.ethernetwizard.wizardskeyboard.ime.KeyChordStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputDispatcherTest {

    @Test
    fun superPlusOneEmitsFullHardwareMetaKeySequenceForMoonlightAndOmarchy() {
        val metaMask = KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
        val steps = KeyChordBuilder.buildChord(
            keyCode = KeyEvent.KEYCODE_1,
            superKey = true
        )
        assertEquals(
            listOf(
                KeyChordStep(isDown = true, keyCode = KeyEvent.KEYCODE_META_LEFT, metaState = metaMask),
                KeyChordStep(isDown = true, keyCode = KeyEvent.KEYCODE_1, metaState = metaMask),
                KeyChordStep(isDown = false, keyCode = KeyEvent.KEYCODE_1, metaState = metaMask),
                KeyChordStep(isDown = false, keyCode = KeyEvent.KEYCODE_META_LEFT, metaState = 0)
            ),
            steps
        )
    }

    @Test
    fun superPlusShiftPlusTwoEmitsOrderedModifierPressAndReverseRelease() {
        val metaMask = KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
        val shiftMask = KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        val bothMask = metaMask or shiftMask

        val steps = KeyChordBuilder.buildChord(
            keyCode = KeyEvent.KEYCODE_2,
            shift = true,
            superKey = true
        )
        assertEquals(
            listOf(
                KeyChordStep(isDown = true, keyCode = KeyEvent.KEYCODE_META_LEFT, metaState = metaMask),
                KeyChordStep(isDown = true, keyCode = KeyEvent.KEYCODE_SHIFT_LEFT, metaState = bothMask),
                KeyChordStep(isDown = true, keyCode = KeyEvent.KEYCODE_2, metaState = bothMask),
                KeyChordStep(isDown = false, keyCode = KeyEvent.KEYCODE_2, metaState = bothMask),
                KeyChordStep(isDown = false, keyCode = KeyEvent.KEYCODE_SHIFT_LEFT, metaState = metaMask),
                KeyChordStep(isDown = false, keyCode = KeyEvent.KEYCODE_META_LEFT, metaState = 0)
            ),
            steps
        )
    }

    @Test
    fun superPlusSpaceAndSuperPlusEnterMapToExactKeycodes() {
        val spaceSteps = KeyChordBuilder.buildChord(
            keyCode = KeyChordBuilder.specialCodeToAndroidKeyCode("KEY_SPACE"),
            superKey = true
        )
        assertEquals(KeyEvent.KEYCODE_META_LEFT, spaceSteps.first().keyCode)
        assertEquals(KeyEvent.KEYCODE_SPACE, spaceSteps[1].keyCode)
        assertEquals(KeyEvent.KEYCODE_META_LEFT, spaceSteps.last().keyCode)
        assertFalse(spaceSteps.last().isDown)

        val enterSteps = KeyChordBuilder.buildChord(
            keyCode = KeyChordBuilder.specialCodeToAndroidKeyCode("KEY_ENTER"),
            superKey = true
        )
        assertEquals(KeyEvent.KEYCODE_ENTER, enterSteps[1].keyCode)
    }

    @Test
    fun shiftedSymbolsMapToPhysicalUsQwertyBaseKeysForRemoteDesktop() {
        assertEquals(KeyEvent.KEYCODE_1 to true, KeyChordBuilder.charToPhysicalKey('!'))
        assertEquals(KeyEvent.KEYCODE_LEFT_BRACKET to true, KeyChordBuilder.charToPhysicalKey('{'))
        assertEquals(KeyEvent.KEYCODE_GRAVE to true, KeyChordBuilder.charToPhysicalKey('~'))
        assertEquals(KeyEvent.KEYCODE_A to true, KeyChordBuilder.charToPhysicalKey('A'))
        assertEquals(KeyEvent.KEYCODE_A to false, KeyChordBuilder.charToPhysicalKey('a'))
    }

    @Test
    fun classifiesMoonlightAndroidAsRemoteDesktopHost() {
        val moonlight = EditorClassifier.classifyRaw(
            InputType.TYPE_NULL,
            EditorInfo.IME_ACTION_NONE,
            "com.limelight"
        )
        assertTrue(moonlight.isRemoteDesktopHost)
        assertTrue(moonlight.isRawTypeNull)
        assertTrue(moonlight.suppressSuggestions)
        assertFalse(moonlight.isTerminalHost)
    }

    @Test
    fun normalizesTypographicSpeechPunctuationToPhysicalAsciiKeys() {
        val raw = "The input isn\u2019t \u201Cworking\u201D \u2014 speech\u2026\u00A0ok"
        val normalized = KeyChordBuilder.normalizeForPhysicalTyping(raw)
        assertEquals("The input isn't \"working\" - speech... ok", normalized)
        for (ch in normalized) {
            assertTrue("Expected physical key mapping for '$ch'", KeyChordBuilder.charToPhysicalKey(ch) != null)
        }
    }

    @Test
    fun printScreenMapsToSysRqAndSupportsModifierChords() {
        val code = KeyChordBuilder.specialCodeToAndroidKeyCode("KEY_PRTSC")
        assertEquals(KeyEvent.KEYCODE_SYSRQ, code)

        val shiftPrint = KeyChordBuilder.buildChord(keyCode = code, shift = true)
        assertEquals(KeyEvent.KEYCODE_SHIFT_LEFT, shiftPrint.first().keyCode)
        assertEquals(KeyEvent.KEYCODE_SYSRQ, shiftPrint[1].keyCode)
        assertEquals(KeyEvent.KEYCODE_SHIFT_LEFT, shiftPrint.last().keyCode)
        assertFalse(shiftPrint.last().isDown)
    }
}
