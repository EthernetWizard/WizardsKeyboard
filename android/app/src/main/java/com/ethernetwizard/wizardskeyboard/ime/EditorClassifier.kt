package com.ethernetwizard.wizardskeyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo

data class EditorProfile(
    val isSensitivePassword: Boolean,
    val suppressSuggestions: Boolean,
    val isTerminalHost: Boolean,
    val isRemoteDesktopHost: Boolean,
    val isRawTypeNull: Boolean,
    val imeActionId: Int
)

object EditorClassifier {
    private val KNOWN_TERMINAL_PACKAGES = setOf(
        "com.termux",
        "com.sonelli.juicessh",
        "org.connectbot",
        "com.server.auditor.ssh.client",
        "com.offsec.nethunter"
    )

    private val KNOWN_REMOTE_DESKTOP_PREFIXES = listOf(
        "com.limelight",          // Moonlight Android, Moonlight Noir, Artemis
        "com.iiordanov.bVNC",     // bVNC
        "com.realvnc.viewer",     // RealVNC
        "com.carriez.flutter_hbb",// RustDesk
        "tv.parsec",              // Parsec
        "com.microsoft.rdc"       // Microsoft Remote Desktop
    )

    fun classify(info: EditorInfo?): EditorProfile {
        if (info == null) {
            return EditorProfile(
                isSensitivePassword = false,
                suppressSuggestions = true,
                isTerminalHost = false,
                isRemoteDesktopHost = false,
                isRawTypeNull = true,
                imeActionId = EditorInfo.IME_ACTION_NONE
            )
        }
        return classifyRaw(
            inputType = info.inputType,
            imeOptions = info.imeOptions,
            packageName = info.packageName
        )
    }

    fun classifyRaw(inputType: Int, imeOptions: Int, packageName: String?): EditorProfile {
        val typeClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        val isRawTypeNull = inputType == InputType.TYPE_NULL
        val isTextPassword = typeClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            )
        val isNumberPassword = typeClass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        val isSensitive = isTextPassword || isNumberPassword

        val isUriOrEmail = typeClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_URI ||
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            )

        val noSuggestionsFlag = (flags and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        val noLearningFlag = (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        val isRemoteDesktopHost = packageName != null && KNOWN_REMOTE_DESKTOP_PREFIXES.any { packageName.startsWith(it) }
        val isTerminalHost = (packageName != null && packageName in KNOWN_TERMINAL_PACKAGES) ||
            (isRawTypeNull && !isRemoteDesktopHost)

        return EditorProfile(
            isSensitivePassword = isSensitive,
            suppressSuggestions = typeClass != InputType.TYPE_CLASS_TEXT || isSensitive || isUriOrEmail || noSuggestionsFlag || noLearningFlag || isTerminalHost || isRemoteDesktopHost,
            isTerminalHost = isTerminalHost,
            isRemoteDesktopHost = isRemoteDesktopHost,
            isRawTypeNull = isRawTypeNull,
            imeActionId = imeOptions and EditorInfo.IME_MASK_ACTION
        )
    }
}
