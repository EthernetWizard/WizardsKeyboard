package com.ethernetwizard.wizardskeyboard.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import com.ethernetwizard.wizardskeyboard.R
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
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
    companion object {
        const val EXTRA_REQUEST_MIC = "request_mic_permission"
    }

    private val micGrantedState = mutableStateOf(false)

    private val requestMicPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGrantedState.value = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val settingsStore = SettingsStore(this)
        val assetRepo = AssetRepository(this)
        refreshMicPermissionState()
        handleMicPermissionIntent(intent)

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
                WizardsSinglePageApp(
                    settingsStore = settingsStore,
                    themes = assetRepo.themes,
                    micGranted = micGrantedState.value,
                    onOpenImeSettings = {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onShowImePicker = {
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                    },
                    onRequestMicPermission = {
                        requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleMicPermissionIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshMicPermissionState()
    }

    private fun refreshMicPermissionState() {
        micGrantedState.value = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun handleMicPermissionIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true) {
            intent.removeExtra(EXTRA_REQUEST_MIC)
            if (!micGrantedState.value) {
                requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
}

@Composable
private fun WizardsSinglePageApp(
    settingsStore: SettingsStore,
    themes: List<ThemeSpec>,
    micGranted: Boolean,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onRequestMicPermission: () -> Unit
) {
    var settings by remember { mutableStateOf(settingsStore.load()) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val testBounds = remember { mutableStateOf(Rect.Zero) }
    val testFocused = remember { mutableStateOf(false) }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    fun updateSettings(transform: (WizardsSettings) -> WizardsSettings) {
        val next = transform(settings)
        settings = next
        settingsStore.save(next)
    }

    Box(Modifier.fillMaxSize().background(EwBackplate).pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (testFocused.value && !testBounds.value.contains(down.position)) {
                focusManager.clearFocus()
            }
        }
    }) {
    Image(painterResource(R.drawable.wizard_background), contentDescription = null,
        modifier = Modifier.fillMaxSize(), alpha = 0.16f)
    // Root fits cleanly between status bar and (IME union NavigationBars).
    // Keeping WizardsHeroCard (with its live test OutlinedTextField) OUTSIDE the verticalScroll Column
    // ensures expanding dropdowns or dragging keyboard-height sliders NEVER snaps or locks scroll.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
    ) {
        // 1. Unified Hero Panel: Brand + Update Icon (↓) + Live Test Field
        Box(
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = if (imeVisible) 8.dp else 14.dp,
                bottom = 8.dp
            )
        ) {
            WizardsHeroCard(compactForIme = imeVisible, onTestBounds = { testBounds.value = it }, onTestFocus = { testFocused.value = it })
        }

        // 2. Priority-Ordered Collapsible Dropdowns (full unobstructed scroll above open keyboard)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActivationGuideDropdown(
                micGranted = micGranted,
                onOpenImeSettings = onOpenImeSettings,
                onShowImePicker = onShowImePicker,
                onRequestMicPermission = onRequestMicPermission
            )

        CollapsibleDropdownCard(
            title = "DEFAULT KEYBOARD MODE",
            badge = settings.defaultMode.displayName
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeyboardMode.entries.forEach { mode ->
                    val selected = settings.defaultMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) Color(0xFF14281A) else Color(0xFF1A1D1B))
                            .border(1.dp, if (selected) EwGreen else EwBorder, RoundedCornerShape(6.dp))
                            .clickable { updateSettings { it.copy(defaultMode = mode) } }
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
                "Swipe Spacebar left or right anytime to switch between Wizard, Everyday, and Terminal.",
                color = EwSubText,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }

        val activeThemeName = themes.firstOrNull { it.id == settings.themeId }?.name ?: "Wizard"
        var customizing by rememberSaveable { mutableStateOf(false) }
        var customTab by rememberSaveable { mutableIntStateOf(0) }
        Surface(modifier = Modifier.fillMaxWidth(), color = EwCard,
            shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, EwBorder)) {
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) {
                focusManager.clearFocus(); keyboard?.hide(); customizing = true
            }.padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("▸", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("CUSTOMIZE", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(activeThemeName, color = EwSubText, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
            }
        }
        if (customizing) {
            Dialog(onDismissRequest = { customizing = false },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                Surface(modifier = Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime)).padding(12.dp),
                    color = EwBackplate, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, EwBorder)) {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp, top = 4.dp, bottom = 0.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Customize", modifier = Modifier.weight(1f), color = EwText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { customizing = false }) { Text("Done", color = EwGreen) }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Themes & color", "Motion", "Sizing").forEachIndexed { index, label ->
                                val selected = customTab == index
                                Box(Modifier.clip(RoundedCornerShape(24.dp))
                                    .background(if (selected) EwGreen else EwCard)
                                    .selectable(selected = selected, role = Role.Tab, onClick = { customTab = index })
                                    .padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(label, color = if (selected) Color.Black else EwSubText,
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        val sectionScroll = remember(customTab) { androidx.compose.foundation.ScrollState(0) }
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(sectionScroll)
                            .padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.runtime.key(customTab) {
                            when (customTab) {
                            0 -> {
        CustomizeSection(
            title = "Themes & color",
            badge = activeThemeName.uppercase()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Official Themes (${themes.size})", color = EwSubText, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                Button(
                    onClick = {
                        val defaults = WizardsSettings()
                        updateSettings {
                            it.copy(
                                themeId = defaults.themeId,
                                customAccentHex = ""
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1E1C), contentColor = EwGreen),
                    border = BorderStroke(1.dp, EwBorder),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Reset", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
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
                            .clickable { updateSettings { it.copy(themeId = theme.id, customAccentHex = "") } }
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
            HorizontalDivider(color = EwBorder)
            Text("Custom accent & glow", color = EwText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            var hex by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }
            val valid = hex.matches(Regex("#[0-9A-Fa-f]{6}"))
            Text("Choose an accent and glow color. Enter #RRGGBB or tap a swatch.", color = EwSubText, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("#00FF41", "#00E5FF", "#A855F7", "#FF6B2B", "#FFFFFF").forEach { value ->
                    Box(Modifier.size(44.dp).background(Color(android.graphics.Color.parseColor(value)), CircleShape)
                        .clickable { hex = value })
                }
            }
            OutlinedTextField(value = hex, onValueChange = { hex = it.take(7).uppercase() },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Hex color") }, singleLine = true,
                isError = hex.isNotEmpty() && !valid,
                supportingText = { Text("Example: #00FF41") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = valid, onClick = {
                    updateSettings { it.copy(customAccentHex = hex) }
                    focusManager.clearFocus(); keyboard?.hide()
                }) { Text("Apply color") }
                Button(onClick = { updateSettings { it.copy(customAccentHex = "") } }) { Text("Use preset") }
            }
        }

                            }
                            1 -> {
        CustomizeSection(
            title = "Illumination & motion",
            badge = if (settings.effectiveAnimationsEnabled) "ON" else "OFF"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Glow, Ripple & Haptics", color = EwSubText, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                Button(
                    onClick = {
                        val defaults = WizardsSettings()
                        updateSettings {
                            it.copy(
                                animationsMasterEnabled = defaults.animationsMasterEnabled,
                                arcaneGlowEnabled = defaults.arcaneGlowEnabled,
                                spellPulseEnabled = defaults.spellPulseEnabled,
                                enchantedBorderEnabled = defaults.enchantedBorderEnabled,
                                arcaneWakeEnabled = defaults.arcaneWakeEnabled,
                                glowIntensity = defaults.glowIntensity,
                                animationSpeed = defaults.animationSpeed,
                                hapticsEnabled = defaults.hapticsEnabled,
                                reducedMotion = defaults.reducedMotion,
                                batterySaverMode = defaults.batterySaverMode
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1E1C), contentColor = EwGreen),
                    border = BorderStroke(1.dp, EwBorder),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Reset", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Animations", settings.animationsMasterEnabled) { v ->
                updateSettings { it.copy(animationsMasterEnabled = v) }
            }
                }
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Key glow", settings.arcaneGlowEnabled) { v ->
                updateSettings { it.copy(arcaneGlowEnabled = v) }
            }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Ripple", settings.spellPulseEnabled) { v ->
                updateSettings { it.copy(spellPulseEnabled = v) }
            }
                }
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Border", settings.enchantedBorderEnabled) { v ->
                updateSettings { it.copy(enchantedBorderEnabled = v) }
            }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Wake effect", settings.arcaneWakeEnabled) { v ->
                updateSettings { it.copy(arcaneWakeEnabled = v) }
            }
                }
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Haptics", settings.hapticsEnabled) { v ->
                updateSettings { it.copy(hapticsEnabled = v) }
            }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Reduce motion", settings.reducedMotion) { v ->
                updateSettings { it.copy(reducedMotion = v) }
            }
                }
                Column(Modifier.weight(1f)) {
            SettingToggleRow("Battery saver", settings.batterySaverMode) { v ->
                updateSettings { it.copy(batterySaverMode = v) }
            }
                }
            }
            SettingSliderRow("Glow Intensity", settings.glowIntensity, 0.1f..1.0f, "${(settings.glowIntensity * 100).toInt()}%") { v ->
                updateSettings { it.copy(glowIntensity = v) }
            }
            SettingSliderRow("Animation Speed", settings.animationSpeed, 0.5f..2.0f, String.format("%.1f×", settings.animationSpeed)) { v ->
                updateSettings { it.copy(animationSpeed = v) }
            }
        }

                            }
                            2 -> {
        CustomizeSection(
            title = "Geometry & sizing",
            badge = "${(settings.heightScalePortrait * 100).toInt()}%"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Height, Chin & Labels", color = EwSubText, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                Button(
                    onClick = {
                        val defaults = WizardsSettings()
                        updateSettings {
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
                    Text("Reset", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            SettingSliderRow("Portrait Height", settings.heightScalePortrait, 0.8f..1.35f, "${(settings.heightScalePortrait * 100).toInt()}%") { v ->
                updateSettings { it.copy(heightScalePortrait = v) }
            }
            SettingSliderRow("Landscape Height", settings.heightScaleLandscape, 0.8f..1.35f, "${(settings.heightScaleLandscape * 100).toInt()}%") { v ->
                updateSettings { it.copy(heightScaleLandscape = v) }
            }
            SettingSliderRow("Bottom clearance", settings.bottomChinDp, 0f..64f, "${settings.bottomChinDp.toInt()} dp") { v ->
                updateSettings { it.copy(bottomChinDp = v) }
            }
            SettingSliderRow("Corner Radius", settings.cornerRadiusDp, 2f..14f, "${settings.cornerRadiusDp.toInt()} dp") { v ->
                updateSettings { it.copy(cornerRadiusDp = v) }
            }
            SettingSliderRow("Label Size", settings.labelScale, 0.8f..1.4f, "${(settings.labelScale * 100).toInt()}%") { v ->
                updateSettings { it.copy(labelScale = v) }
            }
        }

                            }
                            }
                            }
                        }
                    }
                }
            }
        }

        PrivacyByDesignDropdown()

        Spacer(Modifier.height(24.dp))
        }
    }
    }
}

@Composable
private fun WizardsHeroCard(compactForIme: Boolean = false, onTestBounds: (Rect) -> Unit = {}, onTestFocus: (Boolean) -> Unit = {}) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    var sandboxText by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var showTokenField by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf(InAppUpdater.loadToken(context)) }

    EwCardBox(highlight = true) {
        AnimatedVisibility(visible = !compactForIme) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ETHERNETWIZARD",
                        color = EwGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "v${BuildConfig.VERSION_NAME}",
                            color = EwSubText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp
                        )
                        // Inline update check button (↓) — comfortable 42dp touch target
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (checking || availableUpdate != null) Color(0xFF142E1B) else Color(0xFF1A201C))
                                .border(1.2.dp, if (availableUpdate != null || checking) EwGreen else Color(0x8800FF41), RoundedCornerShape(9.dp))
                                .clickable(enabled = !checking && !downloading) {
                                    checking = true
                                    statusIsError = false
                                    availableUpdate = null
                                    updateStatus = "Checking for updates..."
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
                                                    updateStatus = "✓ Up to date (${result.latestTag})"
                                                }
                                                is UpdateCheckResult.UpdateAvailable -> {
                                                    statusIsError = false
                                                    availableUpdate = result
                                                    val mb = String.format("%.1f MB", result.sizeBytes / (1024f * 1024f))
                                                    updateStatus = "Update ready: ${result.latestTag} ($mb)"
                                                }
                                                is UpdateCheckResult.AuthRequired -> {
                                                    statusIsError = true
                                                    showTokenField = true
                                                    updateStatus = "Authentication required — enter a read-only GitHub token below."
                                                }
                                                is UpdateCheckResult.Error -> {
                                                    statusIsError = true
                                                    updateStatus = result.message
                                                }
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (checking) "…" else "↓",
                                color = EwGreen,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Wizards Keyboard", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Text("Forged in curiosity. Wired for the impossible.", color = EwSubText, fontSize = 12.5.sp)
                Spacer(Modifier.height(10.dp))
            }
        }

        // Inline update status / download controls (only visible after tapping ↓)
        AnimatedVisibility(visible = updateStatus != null || downloading || availableUpdate != null || showTokenField) {
            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                updateStatus?.let { msg ->
                    Text(
                        text = msg,
                        color = if (statusIsError) Color(0xFFFFB830) else EwGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp
                    )
                }
                if (downloading) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = EwGreen,
                        trackColor = Color(0xFF252B27)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text("Downloading... $progress%", color = EwGreen, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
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
                            updateStatus = "Downloading ${upd.latestTag}..."
                            val activeToken = tokenInput.trim()
                            updateExecutor.execute {
                                val res = InAppUpdater.downloadApk(context, upd.assetApiUrl, activeToken) { pct ->
                                    mainHandler.post { progress = pct }
                                }
                                mainHandler.post {
                                    downloading = false
                                    res.onSuccess { file ->
                                        val note = InAppUpdater.launchApkInstaller(context, file)
                                        updateStatus = note ?: "Installer opened for ${upd.latestTag}."
                                    }.onFailure { err ->
                                        statusIsError = true
                                        updateStatus = err.message ?: "Download failed."
                                    }
                                }
                            }
                        },
                        enabled = !downloading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EwGreen, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("DOWNLOAD & INSTALL ${upd.latestTag}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
                if (showTokenField) {
                    Spacer(Modifier.height(8.dp))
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
                }
            }
        }

        // Live test field directly below motto inside the same panel
        OutlinedTextField(
            value = sandboxText,
            onValueChange = { sandboxText = it },
            modifier = Modifier.fillMaxWidth().onFocusChanged { onTestFocus(it.isFocused) }.onGloballyPositioned { onTestBounds(it.boundsInRoot()) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); keyboard?.hide() }),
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
}

@Composable
private fun CustomizeSection(title: String, badge: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = EwText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (!badge.isNullOrEmpty()) Text(badge, color = EwGreen, fontSize = 12.sp)
        }
        Surface(color = EwCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, EwBorder)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun CollapsibleDropdownCard(
    title: String,
    badge: String? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = EwCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (expanded) Color(0x6600FF41) else EwBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (expanded) "▾" else "▸",
                        color = EwGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        color = EwGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!badge.isNullOrEmpty()) {
                    Text(
                        text = badge,
                        color = EwSubText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    HorizontalDivider(color = EwBorder)
                    Spacer(Modifier.height(10.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun ActivationGuideDropdown(
    micGranted: Boolean,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onRequestMicPermission: () -> Unit
) {
    val context = LocalContext.current
    val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    val isEnabled = imm?.enabledInputMethodList?.any { it.packageName == context.packageName } == true

    CollapsibleDropdownCard(
        title = "ACTIVATION GUIDE",
        badge = if (isEnabled) "ENABLED" else "SETUP",
        initiallyExpanded = !isEnabled
    ) {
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
        Spacer(Modifier.height(10.dp))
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
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (micGranted) {
                "3. On-device Voice Input microphone access is granted (tap Mic in Wizard mode)."
            } else {
                "3. Optional: Enable on-device Voice Input for the Wizard mode Mic key."
            },
            color = if (micGranted) EwGreen else EwText,
            fontSize = 13.sp
        )
        if (!micGranted) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onRequestMicPermission,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1E1C), contentColor = EwGreen),
                border = BorderStroke(1.dp, EwBorder),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("ALLOW ON-DEVICE VOICE INPUT", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrivacyByDesignDropdown() {
    CollapsibleDropdownCard(
        title = "PRIVACY BY DESIGN",
        badge = "OFFLINE"
    ) {
        Text(
            "• Never logs, transmits, or persists typed text, passwords, or clipboard contents.\n" +
                "• Production release builds declare zero INTERNET permission; cloud backup is disabled.\n" +
                "• Optional RECORD_AUDIO is tap-to-talk only and uses Android's on-device speech recognizer (no background listening, no audio stored or uploaded).\n" +
                "• Automatically masks landscape preview and suppresses suggestions in password fields.\n" +
                "• Zero analytics, advertising, or crash-tracking SDKs.",
            color = EwText,
            fontSize = 12.5.sp,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = EwBorder)
        Spacer(Modifier.height(8.dp))
        Text("EthernetWizard · https://ethernetwizard.com", color = EwSubText, fontSize = 11.5.sp)
        Text("Package: ${BuildConfig.APPLICATION_ID}", color = EwSubText, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "Independent native implementation inspired by Hacker's Keyboard (Klaus Weidner, Apache 2.0) and Bucky (The Bucky Authors, Apache 2.0).",
            color = EwSubText,
            fontSize = 11.sp,
            lineHeight = 16.sp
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
            .padding(vertical = 3.dp),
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
    Column(modifier = Modifier.padding(top = 2.dp)) {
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
