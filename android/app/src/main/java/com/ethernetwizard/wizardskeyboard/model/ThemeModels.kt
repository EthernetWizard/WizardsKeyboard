package com.ethernetwizard.wizardskeyboard.model

data class ThemeColors(
    val backplate: Int,
    val keyPrimary: Int,
    val keyFunction: Int,
    val keyPressed: Int,
    val keyLatched: Int,
    val keyLocked: Int,
    val keyEnter: Int,
    val borderQuiet: Int,
    val borderMeaningful: Int,
    val legendPrimary: Int,
    val legendSecondary: Int,
    val legendFunction: Int,
    val accent: Int,
    val accentHighlight: Int,
    val glow: Int
)

data class ThemeSpec(
    val id: String,
    val name: String,
    val description: String,
    val defaultMotionEnabled: Boolean,
    val colors: ThemeColors
)

object HexColorParser {
    fun parseArgb(hex: String): Int {
        val clean = hex.trim().removePrefix("#")
        return when (clean.length) {
            6 -> (0xFF000000L or clean.toLong(16)).toInt()
            8 -> clean.toLong(16).toInt()
            else -> 0xFF00FF41.toInt()
        }
    }
}
