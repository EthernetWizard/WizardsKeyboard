package com.ethernetwizard.wizardskeyboard.data

import android.content.Context
import com.ethernetwizard.wizardskeyboard.model.HexColorParser
import com.ethernetwizard.wizardskeyboard.model.KeyKind
import com.ethernetwizard.wizardskeyboard.model.KeyRowSpec
import com.ethernetwizard.wizardskeyboard.model.KeySpec
import com.ethernetwizard.wizardskeyboard.model.KeyboardMode
import com.ethernetwizard.wizardskeyboard.model.LayoutSpec
import com.ethernetwizard.wizardskeyboard.model.ThemeColors
import com.ethernetwizard.wizardskeyboard.model.ThemeSpec
import org.json.JSONObject

object SharedJsonParser {
    fun parseLayouts(jsonText: String): Map<String, LayoutSpec> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("layouts")
        val result = LinkedHashMap<String, LayoutSpec>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val rowsArr = obj.getJSONArray("rows")
            val rows = mutableListOf<KeyRowSpec>()
            for (r in 0 until rowsArr.length()) {
                val rObj = rowsArr.getJSONObject(r)
                val compact = rObj.optBoolean("compact", false)
                val keysArr = rObj.getJSONArray("keys")
                val keys = mutableListOf<KeySpec>()
                for (k in 0 until keysArr.length()) {
                    val kObj = keysArr.getJSONObject(k)
                    keys.add(
                        KeySpec(
                            id = kObj.getString("id"),
                            label = kObj.optString("label", ""),
                            kind = KeyKind.fromString(kObj.optString("kind")),
                            text = if (kObj.has("text")) kObj.getString("text") else null,
                            shiftLabel = if (kObj.has("shiftLabel")) kObj.getString("shiftLabel") else null,
                            shiftText = if (kObj.has("shiftText")) kObj.getString("shiftText") else null,
                            longPressText = if (kObj.has("longPressText")) kObj.getString("longPressText") else null,
                            code = if (kObj.has("code")) kObj.getString("code") else null,
                            width = kObj.optDouble("width", 1.0).toFloat(),
                            repeatable = kObj.optBoolean("repeatable", false),
                            a11y = kObj.optString("a11y", kObj.optString("label", ""))
                        )
                    )
                }
                rows.add(KeyRowSpec(compact = compact, keys = keys))
            }
            val layout = LayoutSpec(
                id = obj.getString("id"),
                name = obj.getString("name"),
                mode = KeyboardMode.fromString(obj.optString("mode")),
                dense = obj.optBoolean("dense", false),
                rows = rows
            )
            result[layout.id] = layout
        }
        return result
    }

    fun parseThemes(jsonText: String): List<ThemeSpec> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("themes")
        val result = mutableListOf<ThemeSpec>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val c = obj.getJSONObject("colors")
            result.add(
                ThemeSpec(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    description = obj.optString("description", ""),
                    defaultMotionEnabled = obj.optBoolean("defaultMotionEnabled", true),
                    colors = ThemeColors(
                        backplate = HexColorParser.parseArgb(c.getString("backplate")),
                        keyPrimary = HexColorParser.parseArgb(c.getString("keyPrimary")),
                        keyFunction = HexColorParser.parseArgb(c.getString("keyFunction")),
                        keyPressed = HexColorParser.parseArgb(c.getString("keyPressed")),
                        keyLatched = HexColorParser.parseArgb(c.getString("keyLatched")),
                        keyLocked = HexColorParser.parseArgb(c.getString("keyLocked")),
                        keyEnter = HexColorParser.parseArgb(c.getString("keyEnter")),
                        borderQuiet = HexColorParser.parseArgb(c.getString("borderQuiet")),
                        borderMeaningful = HexColorParser.parseArgb(c.getString("borderMeaningful")),
                        legendPrimary = HexColorParser.parseArgb(c.getString("legendPrimary")),
                        legendSecondary = HexColorParser.parseArgb(c.getString("legendSecondary")),
                        legendFunction = HexColorParser.parseArgb(c.getString("legendFunction")),
                        accent = HexColorParser.parseArgb(c.getString("accent")),
                        accentHighlight = HexColorParser.parseArgb(c.getString("accentHighlight")),
                        glow = HexColorParser.parseArgb(c.getString("glow"))
                    )
                )
            )
        }
        return result
    }
}

class AssetRepository(private val context: Context) {
    val layouts: Map<String, LayoutSpec> by lazy {
        val text = context.assets.open("layouts/layouts.json").bufferedReader().use { it.readText() }
        SharedJsonParser.parseLayouts(text)
    }

    val themes: List<ThemeSpec> by lazy {
        val text = context.assets.open("themes/themes.json").bufferedReader().use { it.readText() }
        SharedJsonParser.parseThemes(text)
    }

    fun themeById(id: String): ThemeSpec =
        themes.firstOrNull { it.id == (if (id == "arcane") "rgb" else id) } ?: themes.first()
}
