package com.orphal.oat

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.PathInterpolator
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import kotlin.math.sin

class EqualizerView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private var phase = 0f
    private var anim: ValueAnimator? = null

    fun setBarColor(color: Int) {
        paint.color = color
        invalidate()
    }

    fun setActive(active: Boolean) {
        if (active) {
            if (anim == null) {
                anim = ValueAnimator.ofFloat(0f, 6.2831855f).apply {
                    duration = 900L
                    repeatCount = ValueAnimator.INFINITE
                    addUpdateListener {
                        phase = it.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            }
        } else {
            anim?.cancel()
            anim = null
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val bars = 4
        val gap = w * 0.12f
        val barW = (w - gap * (bars - 1)) / bars
        val r = barW * 0.5f
        for (i in 0 until bars) {
            val factor = if (anim != null) {
                0.28f + 0.68f * ((sin(phase + i * 1.45f) + 1f) * 0.5f)
            } else {
                0.25f
            }
            val barH = (h * factor).coerceAtLeast(barW)
            val left = i * (barW + gap)
            val top = (h - barH) * 0.5f
            canvas.drawRoundRect(left, top, left + barW, top + barH, r, r, paint)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        setActive(false)
    }
}

class IslandOverlay(private val service: OatAccessibilityService) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val interp = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    private var pillRoot: FrameLayout? = null
    private var pillParams: WindowManager.LayoutParams? = null
    private var compactRow: LinearLayout? = null
    private var expandedBox: LinearLayout? = null

    private var dotView: View? = null
    private var iconView: ImageView? = null
    private var titleView: TextView? = null
    private var chronoView: Chronometer? = null
    private var eqView: EqualizerView? = null

    private var expTopRow: LinearLayout? = null
    private var expIcon: ImageView? = null
    private var expAppLabel: TextView? = null
    private var expTitle: TextView? = null
    private var expSub: TextView? = null
    private var expProgress: ProgressBar? = null
    private var expBtnRow: LinearLayout? = null

    private var netBadge: TextView? = null
    private var netParams: WindowManager.LayoutParams? = null

    private var sidePill: TextView? = null
    private var sideParams: WindowManager.LayoutParams? = null

    private var sizeAnimator: ValueAnimator? = null
    private var expanded = false
    private var activeNotif: NotifState? = null
    private var activeSysText: String? = null
    private var activeSysColor: Int = Color.WHITE
    private var lastTrackKey = ""
    private var currentNetState = 0

    private val clearNotifTask = Runnable {
        activeNotif = null
        collapse()
        render()
    }

    private val clearSysTask = Runnable {
        activeSysText = null
        render()
    }

    private val pauseHoldExpireTask = Runnable {
        render()
    }

    private val hideSideTask = Runnable {
        val v = sidePill ?: return@Runnable
        val off = if (Prefs.sideRight(service)) dp(180).toFloat() else -dp(180).toFloat()
        SpringAnimation(v, DynamicAnimation.TRANSLATION_X, off).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM
            spring.dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
            addEndListener { _, _, _, _ -> v.visibility = View.GONE }
            start()
        }
    }

    private fun dp(v: Int): Int = (v * service.resources.displayMetrics.density).toInt()

    private fun springParams(): Pair<Float, Float> = when (Prefs.springPreset(service)) {
        0 -> SpringForce.STIFFNESS_HIGH to SpringForce.DAMPING_RATIO_LOW_BOUNCY
        2 -> SpringForce.STIFFNESS_LOW to SpringForce.DAMPING_RATIO_NO_BOUNCY
        else -> SpringForce.STIFFNESS_MEDIUM to SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
    }

    private fun pillBackground(accentOverride: Int? = null, calibrate: Boolean = false): GradientDrawable {
        val radius = dp(Prefs.bubbleRadius(service)).toFloat()
        val alphaPct = Prefs.bubbleOpacity(service).coerceIn(60, 100)
        val alphaByte = (alphaPct * 255) / 100
        val borderPx = dp(Prefs.bubbleBorderDp(service))
        val preset = Prefs.themePreset(service)
        val accent = accentOverride ?: Prefs.accentColor(service)

        if (calibrate) {
            return GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(Color.argb(235, 215, 25, 33))
                setStroke(dp(2), Color.WHITE)
            }
        }

        val baseFill = when (preset) {
            0 -> Color.argb(alphaByte, 4, 4, 6)
            1 -> Color.argb((alphaByte * 0.86f).toInt().coerceIn(135, 245), 22, 23, 28)
            2 -> Color.argb(alphaByte, 11, 11, 13)
            else -> Color.argb(alphaByte, 12, 13, 19)
        }

        val strokeCol = when (preset) {
            0 -> Color.argb(65, 255, 255, 255)
            1 -> Color.argb(95, 255, 255, 255)
            2 -> Color.argb(200, Color.red(accent), Color.green(accent), Color.blue(accent))
            else -> accent
        }

        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(baseFill)
            if (borderPx > 0) setStroke(borderPx, strokeCol)
        }
    }

    fun attach() {
        createPill()
        createNetBadge()
        createSidePill()
        render()
    }

    fun detach() {
        mainHandler.removeCallbacksAndMessages(null)
        sizeAnimator?.cancel()
        eqView?.setActive(false)
        removeSafe(pillRoot)
        removeSafe(netBadge)
        removeSafe(sidePill)
        pillRoot = null
        netBadge = null
        sidePill = null
    }

    fun onScreenStateChanged(on: Boolean) {
        mainHandler.post {
            if (!on) {
                eqView?.setActive(false)
                chronoView?.stop()
            } else {
                render()
            }
        }
    }

    private fun removeSafe(v: View?) {
        if (v != null && v.isAttachedToWindow) {
            try {
                wm.removeViewImmediate(v)
            } catch (_: Throwable) {
            }
        }
    }

    private fun createPill() {
        val root = FrameLayout(service).apply {
            background = pillBackground()
            clipChildren = true
            clipToPadding = true
            visibility = View.GONE
            setOnClickListener {
                service.vibrateTap()
                val n = activeNotif
                if (n != null && expanded) {
                    activeNotif = null
                    mainHandler.removeCallbacks(clearNotifTask)
                    collapse()
                    render()
                    try {
                        n.intent?.send()
                    } catch (_: Throwable) {
                    }
                } else {
                    if (expanded) collapse() else expand()
                }
            }
            setOnLongClickListener {
                service.vibrateTap()
                if (activeNotif != null) {
                    activeNotif = null
                    mainHandler.removeCallbacks(clearNotifTask)
                    collapse()
                    render()
                    true
                } else {
                    false
                }
            }
        }

        val cRow = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(12), 0)
        }

        val dot = View(service).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Prefs.accentColor(service))
            }
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                marginEnd = dp(8)
            }
        }

        val icon = ImageView(service).apply {
            visibility = View.GONE
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply {
                marginEnd = dp(8)
            }
        }

        val title = TextView(service).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.MONOSPACE
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val chrono = Chronometer(service).apply {
            setTextColor(Color.parseColor("#FF4D54"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            visibility = View.GONE
        }

        val eq = EqualizerView(service).apply {
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(dp(16), dp(14)).apply {
                marginStart = dp(6)
            }
        }

        cRow.addView(dot)
        cRow.addView(icon)
        cRow.addView(title)
        cRow.addView(chrono)
        cRow.addView(eq)

        val eBox = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            visibility = View.GONE
        }

        val topRow = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val eIcon = ImageView(service).apply {
            visibility = View.GONE
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginEnd = dp(10)
            }
        }

        val textCol = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val eApp = TextView(service).apply {
            setTextColor(Prefs.accentColor(service))
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val eTitle = TextView(service).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val eSub = TextView(service).apply {
            setTextColor(Color.parseColor("#B5B5BD"))
            textSize = 12f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }

        textCol.addView(eApp)
        textCol.addView(eTitle)
        textCol.addView(eSub)

        topRow.addView(eIcon)
        topRow.addView(textCol)

        val progress = ProgressBar(service, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(3)
            ).apply {
                topMargin = dp(8)
            }
        }

        val eBtns = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }

        eBox.addView(topRow)
        eBox.addView(progress)
        eBox.addView(eBtns)

        root.addView(
            cRow,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        root.addView(
            eBox,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        val params = WindowManager.LayoutParams(
            dp(Prefs.pillWidth(service)),
            dp(Prefs.pillHeight(service)),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dp(Prefs.offsetX(service))
            y = dp(Prefs.offsetY(service))
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        wm.addView(root, params)
        pillRoot = root
        pillParams = params
        compactRow = cRow
        expandedBox = eBox
        dotView = dot
        iconView = icon
        titleView = title
        chronoView = chrono
        eqView = eq
        expTopRow = topRow
        expIcon = eIcon
        expAppLabel = eApp
        expTitle = eTitle
        expSub = eSub
        expProgress = progress
        expBtnRow = eBtns
    }

    private fun createNetBadge() {
        val badge = TextView(service).apply {
            setTextColor(Color.WHITE)
            textSize = Prefs.netTextSize(service).toFloat()
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(dp(7), dp(2), dp(7), dp(2))
            visibility = View.GONE
        }

        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(Prefs.netOffsetX(service))
            y = dp(Prefs.netOffsetY(service))
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        wm.addView(badge, params)
        netBadge = badge
        netParams = params
        styleNetBadge()
    }

    private fun styleNetBadge() {
        val b = netBadge ?: return
        b.textSize = Prefs.netTextSize(service).toFloat()
        val style = Prefs.netStyle(service)
        b.background = if (style == 1) {
            null
        } else {
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#CC121216"))
                setStroke(dp(1), Color.parseColor("#38FFFFFF"))
            }
        }
    }

    private fun createSidePill() {
        val sp = TextView(service).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(dp(16), dp(10), dp(18), dp(10))
            background = pillBackground(Prefs.accentColor(service))
            translationX = dp(180).toFloat()
            visibility = View.GONE
        }

        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or if (Prefs.sideRight(service)) Gravity.END else Gravity.START
            x = dp(10)
            y = dp(Prefs.sideOffsetY(service))
        }

        wm.addView(sp, params)
        sidePill = sp
        sideParams = params
    }

    fun updateNetState(state: Int) {
        currentNetState = state
        mainHandler.post {
            val b = netBadge ?: return@post
            if (!Prefs.combineNet(service)) {
                b.visibility = View.GONE
                return@post
            }
            val style = Prefs.netStyle(service)
            b.text = when (state) {
                1 -> when (style) {
                    1 -> "W"
                    2 -> "◈ WIFI"
                    else -> "● W"
                }
                2 -> when (style) {
                    1 -> "5G"
                    2 -> "◈ 5G"
                    else -> "● 5G"
                }
                3 -> "✈"
                else -> when (style) {
                    1 -> "--"
                    2 -> "◇ OFF"
                    else -> "○ --"
                }
            }
            styleNetBadge()
            b.visibility = View.VISIBLE
        }
    }

    fun showSidePulse(label: String) {
        mainHandler.post {
            val v = sidePill ?: return@post
            val p = sideParams ?: return@post
            mainHandler.removeCallbacks(hideSideTask)
            p.gravity = Gravity.CENTER_VERTICAL or if (Prefs.sideRight(service)) Gravity.END else Gravity.START
            p.y = dp(Prefs.sideOffsetY(service))
            if (v.isAttachedToWindow) wm.updateViewLayout(v, p)

            v.background = pillBackground(Prefs.accentColor(service))
            v.text = label
            v.visibility = View.VISIBLE
            val startX = if (Prefs.sideRight(service)) dp(180).toFloat() else -dp(180).toFloat()
            v.translationX = startX
            val (stiff, damp) = springParams()
            SpringAnimation(v, DynamicAnimation.TRANSLATION_X, 0f).apply {
                spring.stiffness = stiff
                spring.dampingRatio = damp
                start()
            }
            mainHandler.postDelayed(hideSideTask, 1250L)
        }
    }

    fun showNotification(n: NotifState) {
        if (!Prefs.enabled(service) || !Prefs.showNotif(service)) return
        mainHandler.post {
            activeNotif = n
            mainHandler.removeCallbacks(clearNotifTask)
            if (Prefs.notifAutoExpand(service)) {
                expand()
            } else {
                collapse()
            }
            render()
            bouncePill()
            val timeoutMs = Prefs.notifTimeoutSec(service).coerceIn(2, 10) * 1000L
            mainHandler.postDelayed(clearNotifTask, timeoutMs)
        }
    }

    fun showSystemEvent(text: String, color: Int) {
        if (!Prefs.enabled(service) || !Prefs.showSystem(service)) return
        mainHandler.post {
            activeSysText = text
            activeSysColor = color
            mainHandler.removeCallbacks(clearSysTask)
            if (expanded && activeNotif == null) collapse()
            render()
            bouncePill()
            mainHandler.postDelayed(clearSysTask, 2400L)
        }
    }

    fun refreshLayout() {
        mainHandler.post {
            val root = pillRoot
            val p = pillParams
            if (root != null && p != null) {
                p.x = dp(Prefs.offsetX(service))
                p.y = dp(Prefs.offsetY(service))
                if (!expanded) {
                    p.width = dp(Prefs.pillWidth(service))
                    p.height = dp(Prefs.pillHeight(service))
                } else {
                    p.width = dp(Prefs.expandedWidth(service))
                }
                if (root.isAttachedToWindow) {
                    try {
                        wm.updateViewLayout(root, p)
                    } catch (_: Throwable) {
                    }
                }
            }

            val nb = netBadge
            val np = netParams
            if (nb != null && np != null) {
                np.x = dp(Prefs.netOffsetX(service))
                np.y = dp(Prefs.netOffsetY(service))
                styleNetBadge()
                if (nb.isAttachedToWindow) {
                    try {
                        wm.updateViewLayout(nb, np)
                    } catch (_: Throwable) {
                    }
                }
            }
            updateNetState(currentNetState)
            render()
        }
    }

    private fun bouncePill() {
        val root = pillRoot ?: return
        root.scaleX = 0.88f
        root.scaleY = 0.88f
        val (stiff, damp) = springParams()
        SpringAnimation(root, DynamicAnimation.SCALE_X, 1f).apply {
            spring.stiffness = stiff
            spring.dampingRatio = damp
            start()
        }
        SpringAnimation(root, DynamicAnimation.SCALE_Y, 1f).apply {
            spring.stiffness = stiff
            spring.dampingRatio = damp
            start()
        }
    }

    private fun animateSize(targetW: Int, targetH: Int) {
        val root = pillRoot ?: return
        val p = pillParams ?: return
        val startW = p.width
        val startH = p.height
        if (startW == targetW && startH == targetH) return
        sizeAnimator?.cancel()
        sizeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 250L
            interpolator = interp
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                p.width = (startW + (targetW - startW) * f).toInt()
                p.height = (startH + (targetH - startH) * f).toInt()
                if (root.isAttachedToWindow) {
                    try {
                        wm.updateViewLayout(root, p)
                    } catch (_: Throwable) {
                    }
                }
            }
            start()
        }
    }

    private fun expand() {
        expanded = true
        compactRow?.visibility = View.GONE
        expandedBox?.visibility = View.VISIBLE
        val h = if (activeNotif != null) dp(122) else dp(132)
        animateSize(dp(Prefs.expandedWidth(service)), h)
        bouncePill()
        renderExpandedContent()
    }

    private fun collapse() {
        expanded = false
        expandedBox?.visibility = View.GONE
        compactRow?.visibility = View.VISIBLE
        animateSize(dp(Prefs.pillWidth(service)), dp(Prefs.pillHeight(service)))
    }

    private fun contrastText(bg: Int): Int {
        val lum = Color.red(bg) * 0.299 + Color.green(bg) * 0.587 + Color.blue(bg) * 0.114
        return if (lum > 180.0) Color.BLACK else Color.WHITE
    }

    private fun makeMiniBtn(label: String, highlighted: Boolean = false, action: () -> Unit): TextView =
        TextView(service).apply {
            val accent = Prefs.accentColor(service)
            text = label
            setTextColor(if (highlighted) contrastText(accent) else Color.WHITE)
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(15), dp(7), dp(15), dp(7))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(if (highlighted) accent else Color.parseColor("#26262C"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(5)
                marginEnd = dp(5)
            }
            setOnClickListener {
                service.vibrateTap()
                action()
            }
        }

    private fun renderExpandedContent() {
        val row = expBtnRow ?: return
        row.removeAllViews()
        expProgress?.visibility = View.GONE
        expIcon?.visibility = View.GONE
        expAppLabel?.setTextColor(Prefs.accentColor(service))

        val n = activeNotif
        if (n != null) {
            expAppLabel?.text = n.appName.uppercase()
            expTitle?.text = n.title
            expSub?.text = if (Prefs.notifShowPreview(service)) n.text else "Neue Nachricht"
            if (Prefs.notifShowIcon(service) && n.icon != null) {
                expIcon?.visibility = View.VISIBLE
                expIcon?.setImageBitmap(n.icon)
            }
            row.addView(makeMiniBtn("ÖFFNEN", true) {
                activeNotif = null
                mainHandler.removeCallbacks(clearNotifTask)
                collapse()
                render()
                try {
                    n.intent?.send()
                } catch (_: Throwable) {
                }
            })
            row.addView(makeMiniBtn("SCHLIEßEN") {
                activeNotif = null
                mainHandler.removeCallbacks(clearNotifTask)
                collapse()
                render()
            })
            return
        }

        if (OatBus.torchOn && Prefs.showTorch(service)) {
            expAppLabel?.text = "OAT LIVE"
            expTitle?.text = "TASCHENLAMPE"
            expSub?.text = "Aktiviert"
            row.addView(makeMiniBtn("AUSSCHALTEN", true) {
                service.toggleTorch()
                collapse()
            })
            row.addView(makeMiniBtn("OK") { collapse() })
            return
        }

        val m = OatBus.music
        if (isMusicVisible(m)) {
            expAppLabel?.text = if (m.playing) "WIEDERGABE" else "PAUSIERT"
            expTitle?.text = m.title
            expSub?.text = if (Prefs.musicArtist(service)) m.artist else ""
            if (m.art != null) {
                expIcon?.visibility = View.VISIBLE
                expIcon?.setImageBitmap(m.art)
            }
            if (m.durationMs > 0L) {
                val pct = ((m.positionMs * 1000L) / m.durationMs).toInt().coerceIn(0, 1000)
                expProgress?.progress = pct
                expProgress?.visibility = View.VISIBLE
            }
            row.addView(makeMiniBtn("<<") { m.controller?.transportControls?.skipToPrevious() })
            row.addView(makeMiniBtn(if (m.playing) "||" else ">", true) {
                if (m.playing) m.controller?.transportControls?.pause()
                else m.controller?.transportControls?.play()
            })
            row.addView(makeMiniBtn(">>") { m.controller?.transportControls?.skipToNext() })
            return
        }

        if (OatBus.recording && Prefs.showScreenRecord(service)) {
            expAppLabel?.text = "OAT LIVE"
            expTitle?.text = "BILDSCHIRMAUFNAHME"
            expSub?.text = "Aufnahme aktiv"
            row.addView(makeMiniBtn("OK") { collapse() })
            return
        }

        collapse()
    }

    private fun isMusicVisible(m: MusicState): Boolean {
        if (!Prefs.showMusic(service) || m.title.isEmpty()) return false
        if (m.playing) return true
        val holdMs = Prefs.musicPauseHoldSec(service) * 1000L
        if (holdMs <= 0L || m.lastPausedAt <= 0L) return false
        val elapsed = SystemClock.elapsedRealtime() - m.lastPausedAt
        if (elapsed < holdMs) {
            mainHandler.removeCallbacks(pauseHoldExpireTask)
            mainHandler.postDelayed(pauseHoldExpireTask, (holdMs - elapsed) + 80L)
            return true
        }
        return false
    }

    fun render() {
        mainHandler.post {
            val root = pillRoot ?: return@post
            if (!Prefs.enabled(service)) {
                eqView?.setActive(false)
                chronoView?.stop()
                root.visibility = View.GONE
                return@post
            }

            if (Prefs.calibrateMode(service)) {
                eqView?.setActive(false)
                chronoView?.stop()
                chronoView?.visibility = View.GONE
                iconView?.visibility = View.GONE
                dotView?.visibility = View.GONE
                expanded = false
                expandedBox?.visibility = View.GONE
                compactRow?.visibility = View.VISIBLE
                titleView?.text = "CALIBRATE"
                titleView?.gravity = Gravity.CENTER
                root.background = pillBackground(calibrate = true)
                root.visibility = View.VISIBLE
                animateSize(dp(Prefs.pillWidth(service)), dp(Prefs.pillHeight(service)))
                return@post
            }

            titleView?.gravity = Gravity.START or Gravity.CENTER_VERTICAL

            val m = OatBus.music
            val trackKey = "${m.title}|${m.artist}"
            if (m.playing && m.title.isNotEmpty() && trackKey != lastTrackKey) {
                lastTrackKey = trackKey
                if (Prefs.musicAutoExpand(service) && Prefs.showMusic(service) && activeNotif == null) {
                    expand()
                    mainHandler.postDelayed({ if (activeNotif == null) collapse() }, 2400L)
                }
            }

            val showRec = OatBus.recording && Prefs.showScreenRecord(service)
            val showTorch = OatBus.torchOn && Prefs.showTorch(service)
            val showMusic = isMusicVisible(m)
            val showSys = activeSysText != null && Prefs.showSystem(service)
            val showNotif = activeNotif != null && Prefs.showNotif(service)

            if (!showRec && !showTorch && !showMusic && !showSys && !showNotif) {
                chronoView?.stop()
                eqView?.setActive(false)
                expanded = false
                expandedBox?.visibility = View.GONE
                compactRow?.visibility = View.VISIBLE

                if (Prefs.idleMode(service) == 1) {
                    dotView?.visibility = View.VISIBLE
                    setDotColor(Prefs.accentColor(service))
                    iconView?.visibility = View.GONE
                    chronoView?.visibility = View.GONE
                    eqView?.visibility = View.GONE
                    titleView?.text = ""
                    root.background = pillBackground()
                    root.visibility = View.VISIBLE
                    animateSize(dp(38), dp(24))
                } else {
                    root.visibility = View.GONE
                }
                return@post
            }

            val dynamicAccent = if (showMusic && Prefs.musicDynamicTint(service)) m.accent else null
            root.background = pillBackground(dynamicAccent)
            root.visibility = View.VISIBLE

            if (expanded) {
                eqView?.setActive(false)
                renderExpandedContent()
                return@post
            }

            chronoView?.stop()
            chronoView?.visibility = View.GONE
            iconView?.visibility = View.GONE
            eqView?.visibility = View.GONE
            eqView?.setActive(false)
            dotView?.visibility = View.VISIBLE

            when {
                showSys -> {
                    setDotColor(activeSysColor)
                    titleView?.text = activeSysText
                }
                showNotif -> {
                    val n = activeNotif!!
                    if (Prefs.notifShowIcon(service) && n.icon != null) {
                        dotView?.visibility = View.GONE
                        iconView?.visibility = View.VISIBLE
                        iconView?.setImageBitmap(n.icon)
                    } else {
                        setDotColor(Prefs.accentColor(service))
                    }
                    titleView?.text = if (Prefs.notifShowPreview(service) && n.text.isNotEmpty()) {
                        "${n.title}: ${n.text}"
                    } else {
                        n.title
                    }
                }
                showRec -> {
                    setDotColor(Color.parseColor("#D71921"))
                    titleView?.text = "REC"
                    chronoView?.visibility = View.VISIBLE
                    chronoView?.base = SystemClock.elapsedRealtime() -
                        (System.currentTimeMillis() - OatBus.recordingStart).coerceAtLeast(0L)
                    if (OatBus.screenOn) chronoView?.start()
                }
                showTorch -> {
                    setDotColor(Color.parseColor("#FFD54F"))
                    titleView?.text = "LICHT AN"
                }
                showMusic -> {
                    if (m.art != null) {
                        dotView?.visibility = View.GONE
                        iconView?.visibility = View.VISIBLE
                        iconView?.setImageBitmap(m.art)
                    } else {
                        setDotColor(m.accent)
                    }
                    titleView?.text = m.title
                    if (Prefs.musicVisualizer(service)) {
                        eqView?.visibility = View.VISIBLE
                        eqView?.setBarColor(if (Prefs.musicDynamicTint(service)) m.accent else Prefs.accentColor(service))
                        eqView?.setActive(m.playing && OatBus.screenOn)
                    }
                }
            }

            animateSize(dp(Prefs.pillWidth(service)), dp(Prefs.pillHeight(service)))
        }
    }

    private fun setDotColor(c: Int) {
        (dotView?.background as? GradientDrawable)?.setColor(c)
    }
}
