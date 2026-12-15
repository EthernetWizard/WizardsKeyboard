package com.ethernetwizard.wizardskeyboard

import com.ethernetwizard.wizardskeyboard.data.SharedJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LayoutAndThemeValidationTest {

    private fun sharedFile(relPath: String): File {
        val candidates = listOf(
            File("../shared/$relPath"),
            File("../../shared/$relPath"),
            File("shared/$relPath")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun allSixLayoutsParseWithRequiredLandmarks() {
        val layouts = SharedJsonParser.parseLayouts(sharedFile("layouts/layouts.json").readText())
        val requiredIds = setOf(
            "wizard_portrait_adaptive",
            "wizard_14u",
            "wizard_fn",
            "everyday_portrait",
            "everyday_symbols",
            "terminal_portrait"
        )
        assertEquals(requiredIds, layouts.keys)

        // Verify F1-F12 exist on Fn layer
        val fnKeys = layouts["wizard_fn"]!!.keysById
        for (i in 1..12) {
            assertTrue("Missing F$i on wizard_fn", fnKeys.containsKey("f$i"))
        }
        assertTrue(fnKeys.containsKey("home"))
        assertTrue(fnKeys.containsKey("end"))
        assertTrue(fnKeys.containsKey("pgup"))
        assertTrue(fnKeys.containsKey("pgdn"))
        assertTrue(fnKeys.containsKey("ins"))
        assertTrue(fnKeys.containsKey("del"))
        assertTrue(fnKeys.containsKey("caps"))
        assertTrue(fnKeys.containsKey("prtsc"))
        assertEquals("KEY_PRTSC", fnKeys["prtsc"]!!.code)

        // Verify standard PC left column on wizard_14u: grave -> tab -> caps -> lshift -> ctrl
        val pcRows = layouts["wizard_14u"]!!.rows
        assertEquals("grave", pcRows[0].keys.first().id)
        assertEquals("tab", pcRows[1].keys.first().id)
        assertEquals("caps", pcRows[2].keys.first().id)
        assertEquals("lshift", pcRows[3].keys.first().id)
        assertEquals("ctrl", pcRows[4].keys.first().id)

        // Verify Wizard Hybrid mirrors Everyday bottom row with Super in the Emoji slot (index 2)
        val everydayBottom = layouts["everyday_portrait"]!!.rows.last().keys
        val wizardBottom = layouts["wizard_portrait_adaptive"]!!.rows.last().keys
        assertEquals("emoji", everydayBottom[2].id)
        assertEquals("super", wizardBottom[2].id)
        assertEquals(everydayBottom.size, wizardBottom.size)

        // Verify Wizard compact top row includes on-device Voice Input Mic key
        val wizardTopRow = layouts["wizard_portrait_adaptive"]!!.rows.first().keys
        assertEquals("mic", wizardTopRow.last().id)
        assertEquals("VOICE_INPUT", wizardTopRow.last().code)
    }

    @Test
    fun emojiCatalogProvidesAllCategoriesAndBuildsValidLayouts() {
        val cats = com.ethernetwizard.wizardskeyboard.data.EmojiCatalog.categories
        assertEquals(6, cats.size)
        for (i in cats.indices) {
            val layout = com.ethernetwizard.wizardskeyboard.data.EmojiCatalog.buildEmojiLayout(i)
            assertTrue(layout.rows.size >= 5)
            assertTrue(layout.keysById.containsKey("emoji_abc"))
            assertTrue(layout.keysById.containsKey("emoji_bksp"))
        }
    }

    @Test
    fun allSevenOfficialThemesParseCleanly() {
        val themes = SharedJsonParser.parseThemes(sharedFile("themes/themes.json").readText())
        assertEquals(7, themes.size)
        val ids = themes.map { it.id }.toSet()
        assertEquals(
            setOf("ethernetwizard", "rgb", "overclock", "ember", "ghost", "obsidian", "classic_terminal"),
            ids
        )
        assertEquals(themes.first { it.id == "ethernetwizard" }.colors,
            themes.first { it.id == "rgb" }.colors)
        val classic = themes.first { it.id == "classic_terminal" }
        assertEquals(false, classic.defaultMotionEnabled)
    }
}
