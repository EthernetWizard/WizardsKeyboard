package com.ethernetwizard.wizardskeyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.ethernetwizard.wizardskeyboard.ime.EditorClassifier
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorClassifierTest {

    @Test
    fun classifiesPasswordFieldsAsSensitive() {
        val textPwd = EditorClassifier.classifyRaw(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            EditorInfo.IME_ACTION_DONE,
            "com.example.bank"
        )
        assertTrue(textPwd.isSensitivePassword)
        assertTrue(textPwd.suppressSuggestions)

        val numPwd = EditorClassifier.classifyRaw(
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
            EditorInfo.IME_ACTION_DONE,
            "com.example.pin"
        )
        assertTrue(numPwd.isSensitivePassword)
        assertTrue(numPwd.suppressSuggestions)
    }

    @Test
    fun classifiesTermuxAndTypeNullAsTerminalHosts() {
        val termux = EditorClassifier.classifyRaw(
            InputType.TYPE_NULL,
            EditorInfo.IME_ACTION_NONE,
            "com.termux"
        )
        assertTrue(termux.isTerminalHost)
        assertTrue(termux.isRawTypeNull)
        assertTrue(termux.suppressSuggestions)
        assertFalse(termux.isSensitivePassword)
    }

    @Test
    fun classifiesOrdinaryTextEditorNormally() {
        val prose = EditorClassifier.classifyRaw(
            InputType.TYPE_CLASS_TEXT,
            EditorInfo.IME_ACTION_SEND,
            "org.thoughtcrime.securesms"
        )
        assertFalse(prose.isSensitivePassword)
        assertFalse(prose.isTerminalHost)
        assertFalse(prose.suppressSuggestions)
    }
}
