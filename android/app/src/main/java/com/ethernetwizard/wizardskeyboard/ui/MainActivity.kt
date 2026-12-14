package com.ethernetwizard.wizardskeyboard.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ethernetwizard.wizardskeyboard.BuildConfig
import com.ethernetwizard.wizardskeyboard.data.AssetRepository
import com.ethernetwizard.wizardskeyboard.data.InAppUpdater
import com.ethernetwizard.wizardskeyboard.data.SettingsStore
import com.ethernetwizard.wizardskeyboard.data.UpdateCheckResult
import com.ethernetwizard.wizardskeyboard.model.KeyboardMode
import com.ethernetwizard.wizardskeyboard.model.ThemeSpec
import com.ethernetwizard.wizardskeyboard.model.WizardsSettings
import java.util.concurrent.Executors

private val EwBackplate = Color(0xFF0A0A0A)
private val EwCard = Color(0xFF131615)
private val EwBorder = Color(0xFF262E29)
private val EwGreen = Color(0xFF00FF41)
private val EwText = Color(0xFFE0E0E0)
private val EwSubText = Color(0xFF9A9AA8)
private val updateExecutor = Executors.newSingleThreadExecutor()
private val mainHandler = Handler(Looper.getMainLooper())

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val settingsStore = SettingsStore(this)
        val assetRepo = AssetRepository(this)

        setContent {
            val colors = darkColorScheme(
                primary = EwGreen,
                background = EwBackplate,
                surface = EwCard,
                onPrimary = Color.Black,
                onBackground = EwText,
                onSurface = EwText
            )
            MaterialTheme(colorScheme = colors) {
                WizardsCompanionApp(
                    settingsStore = settingsStore,
                    themes = assetRepo.themes,
                    onOpenImeSettings = {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onShowImePicker = {
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                    }
                )
            }
        }
    }
}

@Composable
private fun WizardsCompanionApp(
    settingsStore: SettingsStore,
    themes: List<ThemeSpec>,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var settings by remember { mutableStateOf(settingsStore.load()) }

    fun updateSettings(transform: (WizardsSettings) -> WizardsSettings) {
        val next = transform(settings)
        settings = next
        settingsStore.save(next)
    }

    val tabs = listOf("Setup", "Themes", "Effects", "Privacy")
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        containerColor = EwBackplate,
        bottomBar = {
            if (!imeVisible) {
                NavigationBar(containerColor = Color(0xFF0D100E)) {
                    tabs.forEachIndexed { idx, label ->
                        NavigationBarItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = {
                                Text(
                                    text = when (idx) {
                                        0 -> "⚡"
                                        1 -> "◈"
                                        2 -> "✦"
                                        else -> "⛨"
                                    },
                                    fontSize = 16.sp
                                )
                            },
                            label = { Text(label, fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EwGreen,
                                selectedTextColor = EwGreen,
                                unselectedIconColor = EwSubText,
                                unselectedTextColor = EwSubText,
                                indicatorColor = Color(0xFF14281A)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> SetupTab(onOpenImeSettings, onShowImePicker)
                1 -> ThemesAndSandboxTab(settings, themes, ::updateSettings)
                2 -> EffectsTab(settings, ::updateSettings)
                else -> PrivacyAndAboutTab()
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SetupTab(
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit
) {
    val context = LocalContext.current
    val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    val isEnabled = imm?.enabledInputMethodList?.any { it.packageName == context.packageName } == true

    EwCardBox(highlight = true) {
        Text("ETHERNETWIZARD", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(4.dp))
        Text("Wizards Keyboard", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Forged in curiosity. Wired for the impossible.", color = EwSubText, fontSize = 13.sp)
    }

    EwCardBox {
        Text("ACTIVATION GUIDE", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (isEnabled) "1. Wizards Keyboard is enabled in Android Settings." else "1. Enable Wizards Keyboard in Android Input Method Settings.",
            color = if (isEnabled) EwGreen else EwText,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onOpenImeSettings,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF142E1B), contentColor = EwGreen),
            border = BorderStroke(1.dp, EwGreen),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("OPEN INPUT METHOD SETTINGS", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("2. Select Wizards Keyboard as your active keyboard.", color = EwText, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onShowImePicker,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1E1C), contentColor = EwText),
            border = BorderStroke(1.dp, EwBorder),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("SWITCH KEYBOARD NOW", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
    }

    InAppUpdateCard()

    EwCardBox {
        Text("PRIVACY BY DESIGN", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "100% offline. No INTERNET permission. No keystroke logging, no analytics, no cloud sync, and no background clipboard monitoring.",
            color = EwText,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun ThemesAndSandboxTab(
    settings: WizardsSettings,
    themes: List<ThemeSpec>,
    update: ((WizardsSettings) -> WizardsSettings) -> Unit
) {
    var sandboxText by remember { mutableStateOf("") }

    EwCardBox(highlight = true) {
        Text("EPHEMERAL TEST SANDBOX (NEVER SAVED)", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = sandboxText,
            onValueChange = { sandboxText = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Tap here to test Wizards Keyboard live...", color = EwSubText, fontSize = 13.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EwGreen,
                unfocusedBorderColor = EwBorder,
                focusedTextColor = EwText,
                unfocusedTextColor = EwText,
                cursorColor = EwGreen
            ),
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp)
        )
    }

    EwCardBox {
        Text("DEFAULT KEYBOARD MODE", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyboardMode.entries.forEach { mode ->
                val selected = settings.defaultMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) Color(0xFF14281A) else Color(0xFF1A1D1B))
                        .border(1.dp, if (selected) EwGreen else EwBorder, RoundedCornerShape(6.dp))
                        .clickable { update { it.copy(defaultMode = mode) } }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.displayName,
                        color = if (selected) EwGreen else EwText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Wizard: Everyday + Super & power bar hybrid · Everyday: Pixel layout + Emoji · Terminal: Full 5-row PC",
            color = EwSubText,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
    }

    EwCardBox {
        Text("OFFICIAL THEMES (${themes.size})", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            themes.forEach { theme ->
                val selected = settings.themeId == theme.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFF14281A) else Color(0xFF181B19))
                        .border(1.dp, if (selected) EwGreen else EwBorder, RoundedCornerShape(8.dp))
                        .clickable { update { it.copy(themeId = theme.id) } }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(theme.colors.accent))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(theme.description, color = EwSubText, fontSize = 11.5.sp)
                    }
                    if (selected) {
                        Text("ACTIVE", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    EwCardBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("GEOMETRY & SIZING", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    val defaults = WizardsSettings()
                    update {
                        it.copy(
                            heightScalePortrait = defaults.heightScalePortrait,
                            heightScaleLandscape = defaults.heightScaleLandscape,
                            bottomChinDp = defaults.bottomChinDp,
                            cornerRadiusDp = defaults.cornerRadiusDp,
                            labelScale = defaults.labelScale
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1E1C), contentColor = EwGreen),
                border = BorderStroke(1.dp, EwBorder),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("RESET TO DEFAULT", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        SettingSliderRow("Portrait Height", settings.heightScalePortrait, 0.8f..1.35f, "${(settings.heightScalePortrait * 100).toInt()}%") { v ->
            update { it.copy(heightScalePortrait = v) }
        }
        SettingSliderRow("Landscape Height", settings.heightScaleLandscape, 0.8f..1.35f, "${(settings.heightScaleLandscape * 100).toInt()}%") { v ->
            update { it.copy(heightScaleLandscape = v) }
        }
        SettingSliderRow("Bottom Screen Chin (Pixel Lift)", settings.bottomChinDp, 0f..64f, "${settings.bottomChinDp.toInt()} dp") { v ->
            update { it.copy(bottomChinDp = v) }
        }
        SettingSliderRow("Corner Radius", settings.cornerRadiusDp, 2f..14f, "${settings.cornerRadiusDp.toInt()} dp") { v ->
            update { it.copy(cornerRadiusDp = v) }
        }
        SettingSliderRow("Label Size", settings.labelScale, 0.8f..1.4f, "${(settings.labelScale * 100).toInt()}%") { v ->
            update { it.copy(labelScale = v) }
        }
    }
}

@Composable
private fun EffectsTab(
    settings: WizardsSettings,
    update: ((WizardsSettings) -> WizardsSettings) -> Unit
) {
    EwCardBox {
        Text("ILLUMINATION & MOTION", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        SettingToggleRow("Enable Animations (Master)", settings.animationsMasterEnabled) { v ->
            update { it.copy(animationsMasterEnabled = v) }
        }
        SettingToggleRow("Arcane Glow (Keypress)", settings.arcaneGlowEnabled) { v ->
            update { it.copy(arcaneGlowEnabled = v) }
        }
        SettingToggleRow("Spell Pulse (Neighbor Edge)", settings.spellPulseEnabled) { v ->
            update { it.copy(spellPulseEnabled = v) }
        }
        SettingToggleRow("Enchanted Border", settings.enchantedBorderEnabled) { v ->
            update { it.copy(enchantedBorderEnabled = v) }
        }
        SettingToggleRow("Arcane Wake on Open", settings.arcaneWakeEnabled) { v ->
            update { it.copy(arcaneWakeEnabled = v) }
        }
        SettingToggleRow("Keypress Haptics", settings.hapticsEnabled) { v ->
            update { it.copy(hapticsEnabled = v) }
        }
        SettingToggleRow("Reduced Motion", settings.reducedMotion) { v ->
            update { it.copy(reducedMotion = v) }
        }
        SettingToggleRow("Battery-Saving Mode", settings.batterySaverMode) { v ->
            update { it.copy(batterySaverMode = v) }
        }
    }

    EwCardBox {
        Text("INTENSITY & SPEED", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        SettingSliderRow("Glow Intensity", settings.glowIntensity, 0.1f..1.0f, "${(settings.glowIntensity * 100).toInt()}%") { v ->
            update { it.copy(glowIntensity = v) }
        }
        SettingSliderRow("Animation Speed", settings.animationSpeed, 0.5f..2.0f, String.format("%.1f×", settings.animationSpeed)) { v ->
            update { it.copy(animationSpeed = v) }
        }
    }
}

@Composable
private fun InAppUpdateCard() {
    val context = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("Installed: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})") }
    var statusIsError by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var showTokenField by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf(InAppUpdater.loadToken(context)) }

    EwCardBox {
        Text("IN-APP UPDATES", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            text = statusText,
            color = if (statusIsError) Color(0xFFFFB830) else EwText,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )

        if (downloading) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = EwGreen,
                trackColor = Color(0xFF252B27)
            )
            Spacer(Modifier.height(4.dp))
            Text("Downloading APK... $progress%", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (checking || downloading) return@Button
                    checking = true
                    statusIsError = false
                    availableUpdate = null
                    statusText = "Checking EthernetWizard/WizardsKeyboard..."
                    val activeToken = tokenInput.trim()
                    if (activeToken.isNotEmpty()) {
                        InAppUpdater.saveToken(context, activeToken)
                    }
                    updateExecutor.execute {
                        val result = InAppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME, activeToken)
                        mainHandler.post {
                            checking = false
                            when (result) {
                                is UpdateCheckResult.UpToDate -> {
                                    statusIsError = false
                                    statusText = "✓ Up to date (${result.latestTag})"
                                }
                                is UpdateCheckResult.UpdateAvailable -> {
                                    statusIsError = false
                                    availableUpdate = result
                                    val mb = String.format("%.1f MB", result.sizeBytes / (1024f * 1024f))
                                    statusText = "New release ready: ${result.latestTag} ($mb)"
                                }
                                is UpdateCheckResult.AuthRequired -> {
                                    statusIsError = true
                                    showTokenField = true
                                    statusText = "GitHub authentication required — enter a read-only token below."
                                }
                                is UpdateCheckResult.Error -> {
                                    statusIsError = true
                                    statusText = result.message
                                }
                            }
                        }
                    }
                },
                enabled = !checking && !downloading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF142E1B), contentColor = EwGreen),
                border = BorderStroke(1.dp, EwGreen),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    if (checking) "CHECKING..." else "CHECK FOR UPDATES",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val upd = availableUpdate
        if (upd != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (downloading) return@Button
                    downloading = true
                    progress = 0
                    statusIsError = false
                    statusText = "Downloading ${upd.latestTag}..."
                    val activeToken = tokenInput.trim()
                    updateExecutor.execute {
                        val res = InAppUpdater.downloadApk(context, upd.assetApiUrl, activeToken) { pct ->
                            mainHandler.post { progress = pct }
                        }
                        mainHandler.post {
                            downloading = false
                            res.onSuccess { file ->
                                val note = InAppUpdater.launchApkInstaller(context, file)
                                statusText = note ?: "Installer opened for ${upd.latestTag}."
                            }.onFailure { err ->
                                statusIsError = true
                                statusText = err.message ?: "Download failed."
                            }
                        }
                    }
                },
                enabled = !downloading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = EwGreen, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "DOWNLOAD & INSTALL ${upd.latestTag}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showTokenField) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = tokenInput,
                onValueChange = {
                    tokenInput = it
                    InAppUpdater.saveToken(context, it)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                placeholder = { Text("GitHub read-only token (stored locally only)", color = EwSubText, fontSize = 11.5.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EwGreen,
                    unfocusedBorderColor = EwBorder,
                    focusedTextColor = EwText,
                    unfocusedTextColor = EwText,
                    cursorColor = EwGreen
                ),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Stored privately on this device only (allowBackup=false). Never uploaded or logged.",
                color = EwSubText,
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun PrivacyAndAboutTab() {
    EwCardBox(highlight = true) {
        Text("PRIVACY COMMITMENT", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "• Operates 100% offline with zero INTERNET permission.\n" +
                "• Never logs, transmits, or persists typed text or passwords.\n" +
                "• Automatically suppresses composition in password & terminal fields.\n" +
                "• Contains zero analytics, advertising, or crash-tracking SDKs.\n" +
                "• Cloud backup and device extraction are explicitly disabled.",
            color = EwText,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }

    EwCardBox {
        Text("ABOUT ETHERNETWIZARD", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Product: Wizards Keyboard", color = EwText, fontSize = 13.sp)
        Text("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = EwSubText, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        Text("Package: ${BuildConfig.APPLICATION_ID}", color = EwSubText, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        Text("Developer: EthernetWizard · https://ethernetwizard.com", color = EwSubText, fontSize = 12.sp)
    }

    EwCardBox {
        Text("OPEN-SOURCE ACKNOWLEDGMENTS", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Wizards Keyboard is an independent native implementation inspired by the five-row layout landmarks of Hacker's Keyboard (Klaus Weidner, Apache 2.0) and modern Android IME engineering practices from Bucky (The Bucky Authors, Apache 2.0).",
            color = EwSubText,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun EwCardBox(highlight: Boolean = false, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = EwCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (highlight) Color(0x6600FF41) else EwBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = EwText, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = EwGreen,
                uncheckedThumbColor = EwSubText,
                uncheckedTrackColor = Color(0xFF222624)
            )
        )
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = EwText, fontSize = 13.sp)
            Text(valueText, color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = EwGreen,
                activeTrackColor = EwGreen,
                inactiveTrackColor = Color(0xFF252B27)
            )
        )
    }
}
