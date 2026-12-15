package com.ethernetwizard.wizardskeyboard.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import com.ethernetwizard.wizardskeyboard.engine.ModifierKey
import com.ethernetwizard.wizardskeyboard.engine.ModifierSnapshot
import com.ethernetwizard.wizardskeyboard.engine.ModifierState
import com.ethernetwizard.wizardskeyboard.model.KeyKind
import com.ethernetwizard.wizardskeyboard.model.KeySpec
import com.ethernetwizard.wizardskeyboard.model.KeyboardMode
import com.ethernetwizard.wizardskeyboard.model.LayoutSpec
import com.ethernetwizard.wizardskeyboard.model.ThemeSpec
import com.ethernetwizard.wizardskeyboard.model.WizardsSettings
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

interface KeyboardViewListener {
    fun onKeyDown(pointerId: Int, key: KeySpec)
    fun onKeyLongPress(pointerId: Int, key: KeySpec)
    fun onKeyUp(pointerId: Int, key: KeySpec)
    fun onKeyRepeat(key: KeySpec)
    fun onModeSwipe(direction: Int)
    fun onBackspaceSwipeDelete()
    fun onAccessibilityKeyActivate(key: KeySpec)
}

/**
 * Hardware-accelerated native Canvas keyboard renderer with cached geometry,
 * multitouch tracking, TalkBack virtual accessibility nodes, and zero-idle-draw
 * signature illumination effects (Arcane Glow, Spell Pulse, Enchanted Border, Arcane Wake).
 */
class KeyboardCanvasView(context: Context) : View(context) {

    data class ComputedKey(
        val index: Int,
        val spec: KeySpec,
        val visualRect: RectF,
        val hitRect: RectF,
        val cx: Float,
        val cy: Float
    )

    private data class ActivePulse(
        val cx: Float,
        val cy: Float,
        val startMs: Long
    )

    var listener: KeyboardViewListener? = null

    private var layoutSpec: LayoutSpec? = null
    private var themeSpec: ThemeSpec? = null
    private var settings: WizardsSettings = WizardsSettings()
    private var currentMode: KeyboardMode = KeyboardMode.WIZARD
    private var modifiers: ModifierSnapshot = ModifierSnapshot()
    private var isLandscape: Boolean = false
    private var activeEmojiCategory: Int = 0

    private val computedKeys = mutableListOf<ComputedKey>()
    private val previewBarRect = RectF()
    private val previewBarHeightPx: Float = dp(36f)
    private val landscapeBarPrtScSpec = KeySpec(
        id = "bar_prtsc",
        label = "PrtSc",
        kind = KeyKind.FUNCTION,
        code = "KEY_PRTSC",
        a11y = "Print Screen"
    )
    private val landscapeBarMicSpec = KeySpec(
        id = "bar_mic",
        label = "🎤",
        kind = KeyKind.ACTION,
        code = "VOICE_INPUT",
        a11y = "Voice input"
    )
    private var leftInsetPx: Int = 0
    private var rightInsetPx: Int = 0
    private var bottomInsetPx: Int = 0

    // Spacebar status banner (shown for 3 seconds after swiping Spacebar, or briefly for voice status)
    private var modeLabelUntilMs: Long = 0L
    private var spaceBannerText: String? = null
    private val clearModeLabelRunnable = Runnable {
        spaceBannerText = null
        invalidate()
    }

    // Active on-device voice dictation visual state
    private var voiceListening: Boolean = false

    // Transient in-memory landscape input preview (never persisted or logged)
    private var previewBeforeCursor: String = ""
    private var previewAfterCursor: String = ""
    private var previewSensitive: Boolean = false

    // Pointer tracking
    private val activePointers = mutableMapOf<Int, ComputedKey>()
    private val pointerStartX = mutableMapOf<Int, Float>()
    private val swipeConsumedPointers = mutableSetOf<Int>()
    private val longPressRunnables = mutableMapOf<Int, Runnable>()
    private val repeatRunnables = mutableMapOf<Int, Runnable>()
    private val mainHandler = Handler(Looper.getMainLooper())

    // Animation state (all timestamps in SystemClock.uptimeMillis; zero callbacks when idle)
    private val keyGlowStartMs = mutableMapOf<String, Long>()
    private val activePulses = mutableListOf<ActivePulse>()
    private var wakeStartMs: Long = 0L
    private var lastActivityMs: Long = 0L

    // Reusable Paints & RectF (zero allocations in onDraw)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }
    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.MONOSPACE
    }
    private val previewTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
        typeface = Typeface.MONOSPACE
        textSize = sp(14f)
    }
    private val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val iconPath = Path()
    private val scratchRect = RectF()

    private val a11yHelper = KeyboardTouchHelper(this)

    init {
        isClickable = true
        isFocusable = true
        ViewCompat.setAccessibilityDelegate(this, a11yHelper)
        // Respect Pixel Android 15+ edge-to-edge IME navigation bar & display cutout insets
        // so the keyboard lifts cleanly above the system bottom bar (back chevron / globe)
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            applySystemInsets(insets)
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun applySystemInsets(insets: WindowInsetsCompat?) {
        if (insets == null) return
        val sys = insets.getInsets(
            WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
        )
        if (sys.left != leftInsetPx || sys.right != rightInsetPx || sys.bottom != bottomInsetPx) {
            leftInsetPx = sys.left
            rightInsetPx = sys.right
            bottomInsetPx = sys.bottom
            requestLayout()
            recomputeGeometry(width, height)
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applySystemInsets(ViewCompat.getRootWindowInsets(this))
        ViewCompat.requestApplyInsets(this)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (bottomInsetPx == 0) {
            applySystemInsets(ViewCompat.getRootWindowInsets(this))
        }
    }

    fun updateState(
        layout: LayoutSpec,
        theme: ThemeSpec,
        settings: WizardsSettings,
        mode: KeyboardMode,
        modifiers: ModifierSnapshot,
        landscape: Boolean,
        emojiCategory: Int = 0
    ) {
        val layoutChanged = this.layoutSpec?.id != layout.id ||
            this.isLandscape != landscape ||
            this.settings.heightScalePortrait != settings.heightScalePortrait ||
            this.settings.heightScaleLandscape != settings.heightScaleLandscape ||
            this.settings.bottomChinDp != settings.bottomChinDp
        this.layoutSpec = layout
        this.themeSpec = theme
        this.settings = settings
        this.currentMode = mode
        this.modifiers = modifiers
        this.isLandscape = landscape
        this.activeEmojiCategory = emojiCategory

        if (layoutChanged) {
            requestLayout()
            recomputeGeometry(width, height)
            a11yHelper.invalidateRoot()
        }
        invalidate()
    }

    fun showModeNameOnSpacebar() {
        showSpacebarBanner(currentMode.displayName, 3000L)
    }

    fun showSpacebarBanner(label: String, durationMs: Long = 2500L) {
        spaceBannerText = label
        modeLabelUntilMs = SystemClock.uptimeMillis() + durationMs
        mainHandler.removeCallbacks(clearModeLabelRunnable)
        mainHandler.postDelayed(clearModeLabelRunnable, durationMs + 20L)
        invalidate()
    }

    fun setVoiceListening(listening: Boolean, partialText: String? = null) {
        voiceListening = listening
        if (listening) {
            val snippet = partialText?.trim().orEmpty()
            spaceBannerText = if (snippet.isNotEmpty()) {
                val tail = if (snippet.length > 22) "…" + snippet.takeLast(21) else snippet
                "● $tail"
            } else {
                "● LISTENING..."
            }
            modeLabelUntilMs = SystemClock.uptimeMillis() + 60_000L
            mainHandler.removeCallbacks(clearModeLabelRunnable)
        } else if (spaceBannerText?.startsWith("●") == true) {
            spaceBannerText = null
            modeLabelUntilMs = 0L
            mainHandler.removeCallbacks(clearModeLabelRunnable)
        }
        invalidate()
    }

    fun triggerArcaneWake() {
        val themeMotion = themeSpec?.defaultMotionEnabled ?: true
        if (settings.effectiveAnimationsEnabled && themeMotion && settings.arcaneWakeEnabled) {
            wakeStartMs = SystemClock.uptimeMillis()
            lastActivityMs = wakeStartMs
            invalidate()
        }
    }

    fun updateLiveInputPreview(beforeCursor: String, afterCursor: String, sensitive: Boolean) {
        previewBeforeCursor = beforeCursor
        previewAfterCursor = afterCursor
        previewSensitive = sensitive
        if (isLandscape) {
            invalidate()
        }
    }

    fun clearTransientState() {
        cancelAllTimers()
        mainHandler.removeCallbacks(clearModeLabelRunnable)
        modeLabelUntilMs = 0L
        spaceBannerText = null
        voiceListening = false
        activePointers.clear()
        keyGlowStartMs.clear()
        activePulses.clear()
        previewBeforeCursor = ""
        previewAfterCursor = ""
        previewSensitive = false
        wakeStartMs = 0L
        lastActivityMs = 0L
        invalidate()
    }

    private fun effectiveBottomClearancePx(): Float {
        if (isLandscape) {
            return bottomInsetPx.toFloat() + dp(12f)
        }
        // Pixel 10a ergonomic chin space between bottom screen edge and first row of keys
        return max(bottomInsetPx.toFloat() + dp(settings.bottomChinDp), dp(settings.bottomChinDp + 24f))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val layout = layoutSpec
        val scale = if (isLandscape) settings.heightScaleLandscape else settings.heightScalePortrait
        // Pixel 10a Everyday (5 rows w/ top numbers @ 48dp), Wizard/Terminal 5-row (46dp), compact Landscape (36dp)
        val baseRowDp = when {
            isLandscape -> 36f
            currentMode == KeyboardMode.EVERYDAY -> 48f
            currentMode == KeyboardMode.WIZARD -> 45f
            layout?.dense == true -> 46f
            else -> 48f
        }
        val compactRowDp = if (isLandscape) 30f else 34f
        val gapDp = if (isLandscape) 4f else if (layout?.dense == true) 4.5f else 6.5f
        val topHeaderPx = if (isLandscape) previewBarHeightPx + dp(4f) else dp(5f)

        var totalHeight = topHeaderPx + effectiveBottomClearancePx()
        if (layout != null) {
            for (row in layout.rows) {
                val rDp = if (row.compact) compactRowDp else baseRowDp
                totalHeight += dp(rDp * scale) + dp(gapDp)
            }
        } else {
            totalHeight += dp(240f)
        }
        setMeasuredDimension(width, totalHeight.toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recomputeGeometry(w, h)
    }

    private fun recomputeGeometry(w: Int, h: Int) {
        computedKeys.clear()
        val layout = layoutSpec ?: return
        if (w <= 0 || h <= 0) return

        val padLeft = dp(5f) + leftInsetPx
        val padRight = dp(5f) + rightInsetPx
        val padBottom = effectiveBottomClearancePx()
        val gapX = dp(if (layout.dense) 2.5f else 5f)
        val gapY = dp(if (isLandscape) 4f else if (layout.dense) 4.5f else 6.5f)

        // Optional landscape live input bar at the very top with PrtSc + Mic all the way to the right
        val bodyTop: Float
        var idx = 0
        if (isLandscape) {
            val barTop = dp(4f)
            val barBottom = previewBarHeightPx - dp(2f)
            val barGap = dp(5f)
            val micW = dp(42f)
            val prtscW = dp(54f)
            val barRight = w - padRight - dp(2f)
            val micLeft = barRight - micW
            val prtscRight = micLeft - barGap
            val prtscLeft = prtscRight - prtscW
            val previewRight = (prtscLeft - barGap).coerceAtLeast(padLeft + dp(60f))

            previewBarRect.set(padLeft + dp(2f), barTop, previewRight, barBottom)

            val prtscRect = RectF(prtscLeft, barTop, prtscRight, barBottom)
            val prtscHit = RectF(prtscLeft - barGap / 2f, 0f, prtscRight + barGap / 2f, previewBarHeightPx)
            computedKeys.add(
                ComputedKey(idx++, landscapeBarPrtScSpec, prtscRect, prtscHit, prtscRect.centerX(), prtscRect.centerY())
            )

            val micRect = RectF(micLeft, barTop, barRight, barBottom)
            val micHit = RectF(micLeft - barGap / 2f, 0f, w.toFloat(), previewBarHeightPx)
            computedKeys.add(
                ComputedKey(idx++, landscapeBarMicSpec, micRect, micHit, micRect.centerX(), micRect.centerY())
            )

            bodyTop = previewBarHeightPx + dp(4f)
        } else {
            previewBarRect.setEmpty()
            bodyTop = dp(5f)
        }

        val availH = max(1f, h - bodyTop - padBottom - (layout.rows.size - 1) * gapY)
        val rowWeights = layout.rows.map { if (it.compact) 0.72f else 1.0f }
        val totalWeight = rowWeights.sum()

        var y = bodyTop
        for ((rIdx, row) in layout.rows.withIndex()) {
            val rowH = availH * (rowWeights[rIdx] / totalWeight)
            val totalU = row.keys.sumOf { it.width.toDouble() }.toFloat().coerceAtLeast(1f)
            val availW = max(1f, w - padLeft - padRight - (row.keys.size - 1) * gapX)
            var x = padLeft

            for (spec in row.keys) {
                val keyW = availW * (spec.width / totalU)
                if (spec.kind != KeyKind.SPACER) {
                    val vRect = RectF(x, y, x + keyW, y + rowH)
                    val hRect = RectF(x - gapX / 2f, y - gapY / 2f, x + keyW + gapX / 2f, y + rowH + gapY / 2f)
                    computedKeys.add(ComputedKey(idx++, spec, vRect, hRect, vRect.centerX(), vRect.centerY()))
                }
                x += keyW + gapX
            }
            y += rowH + gapY
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val theme = themeSpec ?: return
        val c = theme.colors
        val now = SystemClock.uptimeMillis()
        val animEnabled = settings.effectiveAnimationsEnabled && theme.defaultMotionEnabled
        val speed = settings.animationSpeed.coerceIn(0.5f, 2.0f)
        val intensity = settings.glowIntensity.coerceIn(0.1f, 1.0f)

        var needsNextFrame = false

        // 1. Backplate (translucent glass in landscape so underlying screen / Moonlight stays visible)
        bgPaint.color = if (isLandscape) withAlpha(c.backplate, 58) else c.backplate
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Top border / Arcane Wake / Enchanted Border
        drawPerimeterEffects(canvas, c, now, animEnabled, speed, intensity) { needsNextFrame = true }

        // 2.5 Landscape live input preview bar at top of keyboard
        if (isLandscape && !previewBarRect.isEmpty) {
            drawLandscapeInputPreview(canvas, c)
        }

        // 3. Prune expired pulses & glows
        val pulseLifeMs = (540f / speed).toLong()
        val glowLifeMs = (260f / speed).toLong()
        activePulses.removeAll { now - it.startMs > pulseLifeMs }
        val expiredKeys = keyGlowStartMs.filterValues { now - it > glowLifeMs }.keys.toList()
        expiredKeys.forEach { keyGlowStartMs.remove(it) }

        val fullKeyboardDiag = hypot(width.toFloat(), height.toFloat()).coerceAtLeast(dp(320f))
        val ringSigma = dp(48f)

        val cornerR = dp(settings.cornerRadiusDp)
        val dense = layoutSpec?.dense == true
        val isEmojiPicker = layoutSpec?.id?.startsWith("emoji_") == true
        val isPixelPillStyle = !dense && !isEmojiPicker && (currentMode == KeyboardMode.EVERYDAY || currentMode == KeyboardMode.WIZARD)
        val primarySp = (if (dense) 12.5f else if (isPixelPillStyle) 18.0f else 15.5f) * settings.labelScale
        val fnSp = (if (dense) 9.0f else if (isPixelPillStyle) 12.0f else 11.2f) * settings.labelScale
        val subSp = (if (dense) 7.5f else 9.0f) * settings.labelScale

        // Subtle text legibility shadow in transparent landscape mode so keys stay readable over bright screens
        if (isLandscape) {
            textPaint.setShadowLayer(dp(2.0f), 0f, dp(1.0f), Color.argb(210, 0, 0, 0))
            subTextPaint.setShadowLayer(dp(1.5f), 0f, dp(1.0f), Color.argb(190, 0, 0, 0))
        } else {
            textPaint.clearShadowLayer()
            subTextPaint.clearShadowLayer()
        }

        // 5. Render each keycap
        for (ck in computedKeys) {
            val spec = ck.spec
            val isPressed = activePointers.values.any { it.spec.id == spec.id }
            val modKey = if (spec.kind == KeyKind.MODIFIER) ModifierKey.fromCode(spec.code) else null
            val modState = if (modKey != null) modifiers.stateOf(modKey) else ModifierState.OFF
            val isActiveEmojiTab = isEmojiPicker && spec.code == "EMOJI_CAT_$activeEmojiCategory"
            val isActiveMic = voiceListening && spec.code == "VOICE_INPUT"

            // Arcane Glow decay factor
            var glowFrac = 0f
            if (isPressed) {
                glowFrac = 1f
            } else if (animEnabled && settings.arcaneGlowEnabled) {
                val start = keyGlowStartMs[spec.id]
                if (start != null) {
                    val age = (now - start).toFloat()
                    glowFrac = exp(-5.5f * (age / glowLifeMs)).coerceIn(0f, 1f)
                    if (glowFrac > 0.02f) needsNextFrame = true
                }
            }

            // Full-keyboard Spell Pulse wave rippling across every key from pressed key to far edges
            var pulseFrac = 0f
            var rippleHue = 0f
            if (animEnabled && settings.spellPulseEnabled && activePulses.isNotEmpty() && !isPressed) {
                for (p in activePulses) {
                    val dist = hypot(ck.cx - p.cx, ck.cy - p.cy)
                    if (dist > dp(8f)) {
                        val ageNorm = ((now - p.startMs).toFloat() / pulseLifeMs).coerceIn(0f, 1f)
                        val waveR = fullKeyboardDiag * ageNorm
                        val ring = exp(-((dist - waveR) * (dist - waveR)) / (2f * ringSigma * ringSigma))
                        // Keep energy strong across the full width, fading out smoothly at the end
                        val decay = (1f - ageNorm * 0.72f).coerceAtLeast(0f)
                        val strength = ring * decay * intensity * 0.95f
                        if (strength > pulseFrac) {
                            pulseFrac = strength
                            // Hue travels with the wave; strongest overlapping ripple wins.
                            rippleHue = (ageNorm * 360f + dist / fullKeyboardDiag * 360f) % 360f
                        }
                        needsNextFrame = true
                    }
                }
            }

            // Only transient illumination uses RGB. At rest every token is Wizard's.
            val c = if (theme.id == "rgb" && animEnabled &&
                ((settings.spellPulseEnabled && pulseFrac > 0.04f) ||
                 (settings.arcaneGlowEnabled && glowFrac > 0.05f))) {
                val hue = if (pulseFrac > glowFrac) rippleHue else {
                    val age = now - (keyGlowStartMs[spec.id] ?: now)
                    (age.toFloat() / glowLifeMs * 360f) % 360f
                }
                val rainbow = Color.HSVToColor(floatArrayOf(hue, 0.85f, 1f))
                theme.colors.copy(
                    accent = rainbow, accentHighlight = rainbow, glow = rainbow,
                    keyPressed = blendColors(theme.colors.keyPrimary, rainbow, 0.25f)
                )
            } else theme.colors

            // Physical compression when pressed
            val compress = if (isPressed) dp(1.5f) else dp(1.5f) * glowFrac * 0.5f
            scratchRect.set(
                ck.visualRect.left + compress,
                ck.visualRect.top + compress,
                ck.visualRect.right - compress,
                ck.visualRect.bottom - compress
            )

            // Surface & border colors
            val isEnter = spec.code == "KEY_ENTER"
            val isPillKey = isPixelPillStyle && (isEnter || spec.code == "LAYER_SYMBOLS" || spec.code == "LAYER_ALPHA")
            val keyRadius = if (isPillKey) min(scratchRect.height() / 2f, dp(24f)) else cornerR
            val isFnKey = spec.kind != KeyKind.CHAR && spec.code != "KEY_SPACE"
            val baseFill = when {
                modState == ModifierState.LOCKED || isActiveMic -> c.keyLocked
                modState == ModifierState.LATCHED || modState == ModifierState.HELD || isActiveEmojiTab -> c.keyLatched
                isPressed -> c.keyPressed
                isEnter -> c.keyEnter
                isFnKey -> c.keyFunction
                else -> c.keyPrimary
            }

            val resolvedFill = if (glowFrac > 0.05f && !isPressed && modState == ModifierState.OFF) {
                blendColors(baseFill, c.keyPressed, glowFrac * 0.70f)
            } else if (pulseFrac > 0.04f && modState == ModifierState.OFF) {
                blendColors(baseFill, c.keyPressed, (pulseFrac * 0.65f).coerceAtMost(0.75f))
            } else {
                baseFill
            }
            keyFillPaint.color = if (isLandscape) {
                val keyAlpha = when {
                    isPressed || modState.isActive || isActiveMic -> 195
                    isEnter -> 155
                    else -> 118
                }
                withAlpha(resolvedFill, keyAlpha)
            } else {
                resolvedFill
            }
            canvas.drawRoundRect(scratchRect, keyRadius, keyRadius, keyFillPaint)

            // Outer glow halo when animated (pressed key, active modifier, active mic, or full-keyboard pulse crest)
            if (animEnabled && (settings.arcaneGlowEnabled || settings.spellPulseEnabled) && (glowFrac > 0.05f || pulseFrac > 0.12f || modState.isActive || isActiveMic)) {
                val rawStrength = max(glowFrac, max(pulseFrac * 0.8f, if (modState.isActive || isActiveMic) 0.55f else 0f))
                val alpha = (rawStrength * 145f * intensity).toInt().coerceIn(0, 185)
                val haloColor = if (pulseFrac > glowFrac && !modState.isActive) {
                    blendColors(c.glow, c.accentHighlight, 0.35f)
                } else {
                    c.glow
                }
                glowStrokePaint.color = withAlpha(haloColor, alpha)
                glowStrokePaint.strokeWidth = dp(if (pulseFrac > glowFrac) 2.4f else 3.0f)
                canvas.drawRoundRect(scratchRect, keyRadius, keyRadius, glowStrokePaint)
            }

            // Crisp keycap border
            keyStrokePaint.strokeWidth = if (isPressed || modState.isActive || isActiveEmojiTab || isActiveMic || pulseFrac > 0.25f) dp(1.5f) else dp(1.0f)
            val resolvedBorder = when {
                modState.isActive || isActiveEmojiTab || isActiveMic -> if (animEnabled) c.accent else c.legendPrimary
                isPressed -> if (animEnabled) c.accent else c.legendPrimary
                glowFrac > 0.05f -> blendColors(c.borderQuiet, c.accent, glowFrac)
                pulseFrac > 0.04f -> blendColors(c.borderQuiet, blendColors(c.accent, c.accentHighlight, 0.25f), pulseFrac.coerceAtMost(1f))
                isEnter -> withAlpha(c.accent, 145)
                else -> c.borderQuiet
            }
            keyStrokePaint.color = if (isLandscape && !isPressed && !modState.isActive && !isActiveMic && glowFrac <= 0.05f && pulseFrac <= 0.04f) {
                withAlpha(blendColors(resolvedBorder, c.legendSecondary, 0.22f), 175)
            } else {
                resolvedBorder
            }
            canvas.drawRoundRect(scratchRect, keyRadius, keyRadius, keyStrokePaint)

            // Non-color modifier state indicators (underline bar + geometric lock glyph)
            if (modState == ModifierState.LATCHED || modState == ModifierState.HELD) {
                val barW = scratchRect.width() * 0.48f
                val bx = scratchRect.centerX() - barW / 2f
                val by = scratchRect.bottom - dp(4.5f)
                keyFillPaint.color = if (animEnabled) c.accent else c.legendPrimary
                canvas.drawRoundRect(bx, by, bx + barW, by + dp(2.2f), dp(1f), dp(1f), keyFillPaint)
            } else if (modState == ModifierState.LOCKED) {
                val barW = scratchRect.width() * 0.68f
                val bx = scratchRect.centerX() - barW / 2f
                val by = scratchRect.bottom - dp(5f)
                keyFillPaint.color = if (animEnabled) c.accent else c.legendPrimary
                canvas.drawRoundRect(bx, by, bx + barW, by + dp(3f), dp(1.5f), dp(1.5f), keyFillPaint)
                drawLockGlyph(canvas, scratchRect.left + dp(4f), scratchRect.top + dp(4f), keyFillPaint.color)
            }

            // Secondary sub-legend (top-right)
            val sub = spec.longPressText ?: spec.shiftLabel
            if (!sub.isNullOrEmpty() && sub != spec.label.uppercase()) {
                subTextPaint.color = c.legendSecondary
                subTextPaint.textSize = sp(subSp)
                canvas.drawText(sub, scratchRect.right - dp(3.5f), scratchRect.top + dp(10.5f), subTextPaint)
            }

            // Primary legend (or crisp custom vector icon for Shift/Backspace/Enter/Emoji/Mic symbols)
            val isSpaceModeBanner = spec.code == "KEY_SPACE" && (voiceListening || now < modeLabelUntilMs) && !spaceBannerText.isNullOrEmpty()
            val dispLabel = if (isSpaceModeBanner) spaceBannerText!! else resolveDisplayLabel(spec)
            val legendColor = when {
                isPressed -> Color.WHITE
                isSpaceModeBanner -> c.accent
                modState.isActive || isActiveMic || isEnter -> c.accent
                isFnKey -> c.legendFunction
                else -> c.legendPrimary
            }
            if (!drawCustomKeyIcon(canvas, spec, dispLabel, scratchRect, legendColor, modState)) {
                val isEmojiGlyph = isEmojiPicker && (spec.kind == KeyKind.CHAR || spec.code?.startsWith("EMOJI_CAT_") == true)
                if (isEmojiGlyph) {
                    emojiPaint.textSize = sp(if (spec.code?.startsWith("EMOJI_CAT_") == true) 17f else 22f)
                    val fm = emojiPaint.fontMetrics
                    val ty = scratchRect.centerY() - (fm.ascent + fm.descent) / 2f
                    canvas.drawText(dispLabel, scratchRect.centerX(), ty, emojiPaint)
                } else {
                    val effectiveFnSp = when {
                        spec.id == "bar_prtsc" || spec.id == "prtsc" -> 10.0f * settings.labelScale
                        spec.id == "super" && !dense -> 9.5f * settings.labelScale
                        else -> fnSp
                    }
                    textPaint.textSize = sp(if (isFnKey) effectiveFnSp else primarySp)
                    textPaint.color = legendColor
                    val fm = textPaint.fontMetrics
                    val ty = scratchRect.centerY() - (fm.ascent + fm.descent) / 2f
                    canvas.drawText(dispLabel, scratchRect.centerX(), ty, textPaint)
                }
            }
        }

        // Only schedule another frame when an animation is actively running (zero idle draw!)
        if (needsNextFrame) {
            postInvalidateOnAnimation()
        }
    }

    private fun drawPerimeterEffects(
        canvas: Canvas,
        c: com.ethernetwizard.wizardskeyboard.model.ThemeColors,
        now: Long,
        animEnabled: Boolean,
        speed: Float,
        intensity: Float,
        requestNext: () -> Unit
    ) {
        val w = width.toFloat()
        if (w <= 0f) return

        // Base subtle divider line flush at the top edge
        keyStrokePaint.strokeWidth = dp(1f)
        keyStrokePaint.color = c.borderQuiet
        canvas.drawLine(0f, 0f, w, 0f, keyStrokePaint)

        if (!animEnabled) return

        // Arcane Wake sweep on open (750 ms)
        val wakeDur = (750f / speed).toLong()
        if (wakeStartMs > 0L && now - wakeStartMs < wakeDur) {
            val prog = (now - wakeStartMs).toFloat() / wakeDur
            val center = w * prog
            val halfSpan = w * 0.28f
            val alpha = ((1f - prog * 0.4f) * 230f * intensity).toInt().coerceIn(0, 255)
            glowStrokePaint.shader = LinearGradient(
                center - halfSpan, 0f, center + halfSpan, 0f,
                intArrayOf(Color.TRANSPARENT, withAlpha(c.accent, alpha), withAlpha(c.accentHighlight, alpha), Color.TRANSPARENT),
                floatArrayOf(0f, 0.35f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            glowStrokePaint.strokeWidth = dp(2.0f)
            canvas.drawLine(0f, dp(1.0f), w, dp(1.0f), glowStrokePaint)
            glowStrokePaint.shader = null
            requestNext()
            return
        }

        // Enchanted Border during active typing (settles cleanly 900 ms after last tap)
        if (settings.enchantedBorderEnabled && lastActivityMs > 0L) {
            val idleMs = now - lastActivityMs
            val settleTotal = 1200L
            if (idleMs < settleTotal) {
                val fade = if (idleMs < 700L) 1f else 1f - ((idleMs - 700L) / 500f)
                val cycle = ((now * speed) % 4500f) / 4500f
                val center = w * cycle
                val halfSpan = w * 0.32f
                val alpha = (fade * 190f * intensity).toInt().coerceIn(0, 220)
                glowStrokePaint.shader = LinearGradient(
                    center - halfSpan, 0f, center + halfSpan, 0f,
                    intArrayOf(Color.TRANSPARENT, withAlpha(c.accent, alpha), withAlpha(c.accentHighlight, alpha), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.35f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                glowStrokePaint.strokeWidth = dp(2.0f)
                canvas.drawLine(0f, dp(1.0f), w, dp(1.0f), glowStrokePaint)
                glowStrokePaint.shader = null
                requestNext()
            }
        }
    }

    private fun drawLandscapeInputPreview(canvas: Canvas, c: com.ethernetwizard.wizardskeyboard.model.ThemeColors) {
        keyFillPaint.color = withAlpha(c.keyFunction, 155)
        canvas.drawRoundRect(previewBarRect, dp(6f), dp(6f), keyFillPaint)
        keyStrokePaint.strokeWidth = dp(1f)
        keyStrokePaint.color = withAlpha(c.accent, 145)
        canvas.drawRoundRect(previewBarRect, dp(6f), dp(6f), keyStrokePaint)
        previewTextPaint.setShadowLayer(dp(1.8f), 0f, dp(1.0f), Color.argb(200, 0, 0, 0))

        val fm = previewTextPaint.fontMetrics
        val baselineY = previewBarRect.centerY() - (fm.ascent + fm.descent) / 2f
        val textLeft = previewBarRect.left + dp(10f)
        val maxTextW = (previewBarRect.width() - dp(20f)).coerceAtLeast(10f)

        if (previewSensitive) {
            previewTextPaint.color = c.legendSecondary
            val masked = if (previewBeforeCursor.isEmpty()) "Private field" else "•".repeat(min(previewBeforeCursor.length, 24))
            canvas.drawText(masked, textLeft, baselineY, previewTextPaint)
            return
        }

        // Show only the current line around the cursor
        val rawBefore = previewBeforeCursor.substringAfterLast('\n')
        val rawAfter = previewAfterCursor.substringBefore('\n')
        if (rawBefore.isEmpty() && rawAfter.isEmpty()) {
            previewTextPaint.color = c.legendSecondary
            canvas.drawText("Type here...", textLeft, baselineY, previewTextPaint)
            return
        }

        // Clip from the left if before-cursor text is wider than 78% of the preview box
        val maxBeforeW = maxTextW * 0.78f
        var before = rawBefore
        while (before.length > 1 && previewTextPaint.measureText(before) > maxBeforeW) {
            before = before.substring(1)
        }
        val beforeW = previewTextPaint.measureText(before)

        previewTextPaint.color = c.legendPrimary
        canvas.drawText(before, textLeft, baselineY, previewTextPaint)

        // Crisp phosphor cursor line
        val caretX = textLeft + beforeW + dp(1f)
        keyFillPaint.color = c.accent
        canvas.drawRect(caretX, previewBarRect.top + dp(6f), caretX + dp(2f), previewBarRect.bottom - dp(6f), keyFillPaint)

        // Text after cursor (clipped on right)
        val remainingW = (maxTextW - beforeW - dp(6f)).coerceAtLeast(0f)
        if (rawAfter.isNotEmpty() && remainingW > dp(12f)) {
            var after = rawAfter
            while (after.isNotEmpty() && previewTextPaint.measureText(after) > remainingW) {
                after = after.dropLast(1)
            }
            if (after.isNotEmpty()) {
                previewTextPaint.color = c.legendSecondary
                canvas.drawText(after, caretX + dp(4f), baselineY, previewTextPaint)
            }
        }
    }

    private fun drawCustomKeyIcon(
        canvas: Canvas,
        spec: KeySpec,
        dispLabel: String,
        rect: RectF,
        color: Int,
        modState: ModifierState
    ): Boolean {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val s = min(rect.width(), rect.height()) * 0.24f
        iconStrokePaint.color = color
        iconStrokePaint.strokeWidth = dp(1.8f)
        iconFillPaint.color = color

        return when (dispLabel) {
            "⇧" -> {
                iconPath.reset()
                iconPath.moveTo(cx, cy - s * 0.95f)
                iconPath.lineTo(cx + s * 0.95f, cy + s * 0.05f)
                iconPath.lineTo(cx + s * 0.42f, cy + s * 0.05f)
                iconPath.lineTo(cx + s * 0.42f, cy + s * 0.85f)
                iconPath.lineTo(cx - s * 0.42f, cy + s * 0.85f)
                iconPath.lineTo(cx - s * 0.42f, cy + s * 0.05f)
                iconPath.lineTo(cx - s * 0.95f, cy + s * 0.05f)
                iconPath.close()
                if (modState.isActive) {
                    canvas.drawPath(iconPath, iconFillPaint)
                } else {
                    canvas.drawPath(iconPath, iconStrokePaint)
                }
                true
            }
            "⌫" -> {
                val w = s * 1.15f
                val h = s * 0.78f
                iconPath.reset()
                iconPath.moveTo(cx - w, cy)
                iconPath.lineTo(cx - w * 0.42f, cy - h)
                iconPath.lineTo(cx + w, cy - h)
                iconPath.lineTo(cx + w, cy + h)
                iconPath.lineTo(cx - w * 0.42f, cy + h)
                iconPath.close()
                canvas.drawPath(iconPath, iconStrokePaint)
                val xOff = cx + w * 0.22f
                val xr = s * 0.36f
                canvas.drawLine(xOff - xr, cy - xr, xOff + xr, cy + xr, iconStrokePaint)
                canvas.drawLine(xOff + xr, cy - xr, xOff - xr, cy + xr, iconStrokePaint)
                true
            }
            "↵" -> {
                val w = s * 0.95f
                val h = s * 0.55f
                iconPath.reset()
                iconPath.moveTo(cx + w, cy - h)
                iconPath.lineTo(cx + w, cy + h * 0.4f)
                iconPath.lineTo(cx - w * 0.85f, cy + h * 0.4f)
                canvas.drawPath(iconPath, iconStrokePaint)
                // Arrowhead
                iconPath.reset()
                iconPath.moveTo(cx - w * 0.3f, cy - h * 0.25f)
                iconPath.lineTo(cx - w * 0.9f, cy + h * 0.4f)
                iconPath.lineTo(cx - w * 0.3f, cy + h * 1.05f)
                canvas.drawPath(iconPath, iconStrokePaint)
                true
            }
            "☺" -> {
                val r = s * 0.92f
                canvas.drawCircle(cx, cy, r, iconStrokePaint)
                canvas.drawCircle(cx - r * 0.34f, cy - r * 0.22f, dp(1.4f), iconFillPaint)
                canvas.drawCircle(cx + r * 0.34f, cy - r * 0.22f, dp(1.4f), iconFillPaint)
                canvas.drawArc(
                    cx - r * 0.46f, cy - r * 0.15f,
                    cx + r * 0.46f, cy + r * 0.52f,
                    15f, 150f, false, iconStrokePaint
                )
                true
            }
            "🎤" -> {
                val capW = s * 0.50f
                val capTop = cy - s * 0.95f
                val capBot = cy + s * 0.12f
                scratchRect.set(cx - capW, capTop, cx + capW, capBot)
                if (voiceListening) {
                    canvas.drawRoundRect(scratchRect, capW, capW, iconFillPaint)
                } else {
                    canvas.drawRoundRect(scratchRect, capW, capW, iconStrokePaint)
                }
                // Cradle U-arc
                val arcW = s * 0.88f
                canvas.drawArc(
                    cx - arcW, cy - s * 0.35f,
                    cx + arcW, cy + s * 0.52f,
                    0f, 180f, false, iconStrokePaint
                )
                // Stem & base
                canvas.drawLine(cx, cy + s * 0.52f, cx, cy + s * 0.92f, iconStrokePaint)
                canvas.drawLine(cx - s * 0.48f, cy + s * 0.92f, cx + s * 0.48f, cy + s * 0.92f, iconStrokePaint)
                true
            }
            else -> false
        }
    }

    private fun drawLockGlyph(canvas: Canvas, x: Float, y: Float, color: Int) {
        keyFillPaint.color = color
        keyStrokePaint.color = color
        keyStrokePaint.strokeWidth = dp(1.2f)
        val w = dp(6f)
        val h = dp(4.5f)
        canvas.drawRect(x, y + dp(3f), x + w, y + dp(3f) + h, keyFillPaint)
        canvas.drawArc(x + dp(1f), y, x + w - dp(1f), y + dp(5f), 180f, 180f, false, keyStrokePaint)
    }

    private fun resolveDisplayLabel(spec: KeySpec): String {
        if (spec.kind != KeyKind.CHAR) return spec.label
        val shiftOn = modifiers.shift.isActive
        val capsOn = modifiers.caps == ModifierState.LOCKED
        if (shiftOn) {
            return spec.shiftLabel ?: spec.label.uppercase()
        }
        if (capsOn && spec.label.length == 1 && spec.label[0].isLetter()) {
            return spec.label.uppercase()
        }
        return spec.label
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionIndex = event.actionIndex
        val pointerId = event.getPointerId(actionIndex)
        val x = event.getX(actionIndex)
        val y = event.getY(actionIndex)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val hit = findKeyAt(x, y) ?: return true
                activePointers[pointerId] = hit
                pointerStartX[pointerId] = x
                swipeConsumedPointers.remove(pointerId)
                recordVisualPress(hit)
                triggerHaptic()
                listener?.onKeyDown(pointerId, hit.spec)
                scheduleTimers(pointerId, hit)
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val spaceSwipeThresholdPx = dp(38f)
                val bkspSwipeStepPx = dp(18f)
                for (i in 0 until event.pointerCount) {
                    val pid = event.getPointerId(i)
                    val prev = activePointers[pid] ?: continue
                    val curX = event.getX(i)
                    val startX = pointerStartX[pid] ?: curX

                    // Spacebar swipe left/right switches between Wizard, Everyday, and Terminal modes
                    if (prev.spec.code == "KEY_SPACE") {
                        val dx = curX - startX
                        if (!swipeConsumedPointers.contains(pid) && kotlin.math.abs(dx) >= spaceSwipeThresholdPx) {
                            cancelTimersFor(pid)
                            swipeConsumedPointers.add(pid)
                            triggerHaptic()
                            val dir = if (dx > 0) 1 else -1
                            listener?.onModeSwipe(dir)
                        }
                        continue
                    }

                    // Gboard-compatible Backspace swipe-left delete
                    if (prev.spec.code == "KEY_BACKSPACE") {
                        val dx = curX - startX
                        if (dx <= -bkspSwipeStepPx) {
                            cancelTimersFor(pid)
                            swipeConsumedPointers.add(pid)
                            pointerStartX[pid] = startX - bkspSwipeStepPx
                            listener?.onBackspaceSwipeDelete()
                        }
                        continue
                    }

                    val current = findKeyAt(curX, event.getY(i))
                    if (current != null && current.spec.id != prev.spec.id && prev.spec.kind != KeyKind.MODIFIER) {
                        cancelTimersFor(pid)
                        activePointers[pid] = current
                        scheduleTimers(pid, current)
                        invalidate()
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                cancelTimersFor(pointerId)
                pointerStartX.remove(pointerId)
                val wasSwipe = swipeConsumedPointers.remove(pointerId)
                val key = activePointers.remove(pointerId)
                if (key != null && !wasSwipe) {
                    listener?.onKeyUp(pointerId, key.spec)
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                cancelAllTimers()
                activePointers.clear()
                pointerStartX.clear()
                swipeConsumedPointers.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun recordVisualPress(hit: ComputedKey) {
        val now = SystemClock.uptimeMillis()
        lastActivityMs = now
        keyGlowStartMs[hit.spec.id] = now
        // Coalesce rapid pulses to max 6 concurrent entries
        if (activePulses.size >= 6) {
            activePulses.removeAt(0)
        }
        activePulses.add(ActivePulse(hit.cx, hit.cy, now))
    }

    private fun scheduleTimers(pointerId: Int, key: ComputedKey) {
        if (key.spec.repeatable) {
            val repeatRunnable = object : Runnable {
                override fun run() {
                    if (activePointers[pointerId]?.spec?.id == key.spec.id) {
                        listener?.onKeyRepeat(key.spec)
                        mainHandler.postDelayed(this, 55L)
                    }
                }
            }
            repeatRunnables[pointerId] = repeatRunnable
            mainHandler.postDelayed(repeatRunnable, 380L)
        } else if (!key.spec.longPressText.isNullOrEmpty()) {
            val lpRunnable = Runnable {
                if (activePointers[pointerId]?.spec?.id == key.spec.id) {
                    triggerHaptic()
                    listener?.onKeyLongPress(pointerId, key.spec)
                    invalidate()
                }
            }
            longPressRunnables[pointerId] = lpRunnable
            mainHandler.postDelayed(lpRunnable, 420L)
        }
    }

    private fun cancelTimersFor(pointerId: Int) {
        longPressRunnables.remove(pointerId)?.let { mainHandler.removeCallbacks(it) }
        repeatRunnables.remove(pointerId)?.let { mainHandler.removeCallbacks(it) }
    }

    private fun cancelAllTimers() {
        longPressRunnables.values.forEach { mainHandler.removeCallbacks(it) }
        repeatRunnables.values.forEach { mainHandler.removeCallbacks(it) }
        longPressRunnables.clear()
        repeatRunnables.clear()
    }

    private fun triggerHaptic() {
        if (settings.hapticsEnabled) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun findKeyAt(x: Float, y: Float): ComputedKey? =
        computedKeys.firstOrNull { it.hitRect.contains(x, y) }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        return a11yHelper.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != VISIBLE) {
            clearTransientState()
        }
    }

    override fun onDetachedFromWindow() {
        clearTransientState()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t).toInt()
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t).toInt()
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t).toInt()
        return Color.rgb(r, g, b)
    }

    /**
     * TalkBack virtual accessibility hierarchy exposing every keycap with its
     * spoken label and live modifier state.
     */
    private inner class KeyboardTouchHelper(host: View) : ExploreByTouchHelper(host) {
        override fun getVirtualViewAt(x: Float, y: Float): Int {
            return findKeyAt(x, y)?.index ?: INVALID_ID
        }

        override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
            for (ck in computedKeys) {
                virtualViewIds.add(ck.index)
            }
        }

        override fun onPopulateNodeForVirtualView(virtualViewId: Int, node: AccessibilityNodeInfoCompat) {
            val ck = computedKeys.firstOrNull { it.index == virtualViewId }
            if (ck == null) {
                node.contentDescription = ""
                node.setBoundsInParent(Rect(0, 0, 1, 1))
                return
            }
            val modKey = if (ck.spec.kind == KeyKind.MODIFIER) ModifierKey.fromCode(ck.spec.code) else null
            val stateSuffix = if (modKey != null) {
                when (modifiers.stateOf(modKey)) {
                    ModifierState.LATCHED -> ", latched"
                    ModifierState.LOCKED -> ", locked"
                    ModifierState.HELD -> ", held"
                    ModifierState.OFF -> ""
                }
            } else ""
            node.contentDescription = ck.spec.a11y + stateSuffix
            node.className = "android.widget.Button"
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
            node.setBoundsInParent(
                Rect(
                    ck.visualRect.left.toInt(),
                    ck.visualRect.top.toInt(),
                    ck.visualRect.right.toInt(),
                    ck.visualRect.bottom.toInt()
                )
            )
        }

        override fun onPerformActionForVirtualView(
            virtualViewId: Int,
            action: Int,
            arguments: Bundle?
        ): Boolean {
            if (action == AccessibilityNodeInfoCompat.ACTION_CLICK) {
                val ck = computedKeys.firstOrNull { it.index == virtualViewId } ?: return false
                triggerHaptic()
                listener?.onAccessibilityKeyActivate(ck.spec)
                invalidateVirtualView(virtualViewId)
                return true
            }
            return false
        }
    }
}
