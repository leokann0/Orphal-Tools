package com.orphal.oat

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val actions = arrayOf(
        "Ton / Vibrieren / Stumm",
        "Stumm / Ton",
        "Screenshot (animiert)",
        "Kamera öffnen",
        "Taschenlampe",
        "Musik Play / Pause",
        "Nächster Song",
        "Benachrichtigungen",
        "Schnelleinstellungen",
        "Bildschirm sperren",
        "Aus"
    )

    private val themeNames = arrayOf("OLED", "Glass", "Nothing", "Neon")
    private val springNames = arrayOf("Snappy", "Bouncy", "Smooth")
    private val idleNames = arrayOf("Unsichtbar", "Cutout-Punkt")
    private val netStyles = arrayOf("Minimal Pill", "Nur Text", "Dot Matrix")
    private val accentPalette = intArrayOf(
        0xFFD71921.toInt(),
        0xFFFFFFFF.toInt(),
        0xFF38BDF8.toInt(),
        0xFF22C55E.toInt(),
        0xFFA855F7.toInt(),
        0xFFF59E0B.toInt(),
        0xFF06B6D4.toInt(),
        0xFFF43F5E.toInt()
    )

    private var currentTab = 0
    private var contentScroll: ScrollView? = null
    private var contentHolder: LinearLayout? = null
    private var tabButtons = mutableListOf<TextView>()

    private var accBadge: TextView? = null
    private var notifBadge: TextView? = null
    private var shizukuBadge: TextView? = null
    private var shizukuActionTv: TextView? = null
    private var keyInfoTv: TextView? = null
    private var essentialStatusTv: TextView? = null
    private var testCycle = 0

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, res ->
        if (res == PackageManager.PERMISSION_GRANTED) {
            ShizukuBridge.grantSecureSettingsAsync(this) {
                ShizukuBridge.applyTweaksAsync(this) { updateStatuses() }
            }
        }
        updateStatuses()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#060608")
        window.navigationBarColor = Color.parseColor("#0A0A0D")
        Shizuku.addRequestPermissionResultListener(shizukuListener)

        OatBus.onKeyCaptured = { kc, sc ->
            runOnUiThread {
                keyInfoTv?.text = "Erkannt: KeyCode $kc · ScanCode $sc"
            }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060608"))
        }

        root.addView(buildHeader())

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
        }
        val holder = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }
        scroll.addView(holder)
        contentScroll = scroll
        contentHolder = holder
        root.addView(scroll)

        root.addView(buildBottomBar())

        setContentView(root)
        renderTab(0)
        updateStatuses()
    }

    override fun onResume() {
        super.onResume()
        updateStatuses()
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuListener)
        OatBus.onKeyCaptured = null
    }

    private fun buildHeader(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(38), dp(18), dp(12))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(this@MainActivity).apply {
                    text = "ORPHAL ANDROID TOOLS"
                    setTextColor(Color.WHITE)
                    textSize = 18f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                })
                addView(TextView(this@MainActivity).apply {
                    text = "OAT · v1.0.0 · NOTHING EDITION"
                    setTextColor(Color.parseColor("#7A7A85"))
                    textSize = 10f
                    typeface = Typeface.MONOSPACE
                })
            })
            addView(TextView(this@MainActivity).apply {
                text = "● LIVE"
                setTextColor(Color.parseColor("#D71921"))
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                setPadding(dp(10), dp(5), dp(10), dp(5))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12).toFloat()
                    setColor(Color.parseColor("#18181D"))
                    setStroke(dp(1), Color.parseColor("#2A2A32"))
                }
            })
        }

    private fun buildBottomBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0B0B0F"))
            setPadding(dp(10), dp(10), dp(10), dp(14))
        }
        val names = arrayOf("HOME", "DESIGN", "NOTHING", "SYSTEM")
        tabButtons.clear()
        names.forEachIndexed { idx, name ->
            val btn = TextView(this).apply {
                text = name
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(10), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                }
                setOnClickListener { renderTab(idx) }
            }
            tabButtons.add(btn)
            bar.addView(btn)
        }
        return bar
    }

    private fun styleTabs() {
        val accent = Prefs.accentColor(this)
        tabButtons.forEachIndexed { idx, tv ->
            val selected = idx == currentTab
            tv.setTextColor(if (selected) Color.WHITE else Color.parseColor("#70707B"))
            tv.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(if (selected) Color.parseColor("#1C1C22") else Color.TRANSPARENT)
                if (selected) setStroke(dp(1), accent)
            }
        }
    }

    private fun renderTab(tab: Int) {
        currentTab = tab
        styleTabs()
        val holder = contentHolder ?: return
        holder.removeAllViews()
        when (tab) {
            0 -> buildHomeTab(holder)
            1 -> buildDesignTab(holder)
            2 -> buildNothingTab(holder)
            3 -> buildSystemTab(holder)
        }
        contentScroll?.scrollTo(0, 0)
        updateStatuses()
    }

    private fun buildHomeTab(parent: LinearLayout) {
        val statusCard = card("SYSTEM-STATUS")
        val badgeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
        }
        accBadge = statusChip("BEDIENUNGSHILFE") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        notifBadge = statusChip("NOTIFICATIONS") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        shizukuBadge = statusChip("SHIZUKU", true) {
            triggerShizuku()
        }
        badgeRow.addView(accBadge)
        badgeRow.addView(notifBadge)
        badgeRow.addView(shizukuBadge)
        statusCard.addView(badgeRow)

        statusCard.addView(toggleRow("OAT Dynamic Island aktiv", Prefs.enabled(this)) {
            Prefs.setEnabled(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        parent.addView(statusCard)

        val quickCard = card("LIVE-VORSCHAU & TEST")
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(gridAction("Test-Nachricht") {
            OatBus.onNotif?.invoke(
                NotifState(
                    appName = "WhatsApp",
                    title = "OAT Vorschau",
                    text = "So sieht deine Custom-Bubble aus.",
                    icon = null,
                    intent = null
                )
            )
        })
        row1.addView(gridAction("Test-System") {
            testCycle = (testCycle + 1) % 3
            when (testCycle) {
                0 -> OatBus.onSystemEvent?.invoke("FLUGMODUS AN", Color.parseColor("#FF9800"))
                1 -> OatBus.onSystemEvent?.invoke("STUMM", Color.parseColor("#D71921"))
                else -> OatBus.onSystemEvent?.invoke("LÄDT 84% · 2800mA", Color.parseColor("#22C55E"))
            }
        })
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(gridAction("Seiten-Animation") {
            OatBus.onSidePulse?.invoke("KAMERA")
        })
        row2.addView(gridAction("Kalibrieren An/Aus") {
            val next = !Prefs.calibrateMode(this)
            Prefs.setCalibrateMode(this, next)
            OatBus.onConfigChanged?.invoke()
        })
        quickCard.addView(row1)
        quickCard.addView(row2)
        parent.addView(quickCard)

        val modCard = card("DYNAMIC ISLAND MODULE")
        modCard.addView(toggleRow("Bildschirmaufnahme (Timer)", Prefs.showScreenRecord(this)) {
            Prefs.setShowScreenRecord(this, it)
            OatBus.onRefresh?.invoke()
        })
        modCard.addView(toggleRow("Taschenlampe in Bubble", Prefs.showTorch(this)) {
            Prefs.setShowTorch(this, it)
            OatBus.onRefresh?.invoke()
        })
        modCard.addView(toggleRow("Musik-Player in Bubble", Prefs.showMusic(this)) {
            Prefs.setShowMusic(this, it)
            OatBus.onRefresh?.invoke()
        })
        modCard.addView(toggleRow("Benachrichtigungen in Bubble", Prefs.showNotif(this)) {
            Prefs.setShowNotif(this, it)
        })
        modCard.addView(toggleRow("Flugmodus / Ton / Akku", Prefs.showSystem(this)) {
            Prefs.setShowSystem(this, it)
        })
        modCard.addView(toggleRow("OAT Edge Bar (Seiten-Dock)", Prefs.edgeBarEnabled(this)) {
            Prefs.setEdgeBarEnabled(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        parent.addView(modCard)
    }

    private fun buildDesignTab(parent: LinearLayout) {
        val styleCard = card("BUBBLE DESIGN STUDIO")
        styleCard.addView(chipSelector("Design-Preset", themeNames, Prefs.themePreset(this)) {
            Prefs.setThemePreset(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        styleCard.addView(colorSwatchRow("Akzentfarbe"))
        styleCard.addView(sliderRow("Ecken-Radius (dp)", Prefs.bubbleRadius(this), 10, 36) {
            Prefs.setBubbleRadius(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        styleCard.addView(sliderRow("Deckkraft (%)", Prefs.bubbleOpacity(this), 60, 100) {
            Prefs.setBubbleOpacity(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        styleCard.addView(sliderRow("Rahmen-Dicke (dp)", Prefs.bubbleBorderDp(this), 0, 3) {
            Prefs.setBubbleBorderDp(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        styleCard.addView(chipSelector("Animations-Gefühl", springNames, Prefs.springPreset(this)) {
            Prefs.setSpringPreset(this, it)
        })
        styleCard.addView(toggleRow("Haptisches Feedback", Prefs.haptics(this)) {
            Prefs.setHaptics(this, it)
        })
        parent.addView(styleCard)

        val notifCard = card("NACHRICHTEN-BUBBLE")
        notifCard.addView(toggleRow("Automatisch groß aufklappen", Prefs.notifAutoExpand(this)) {
            Prefs.setNotifAutoExpand(this, it)
        })
        notifCard.addView(toggleRow("App-Icon anzeigen", Prefs.notifShowIcon(this)) {
            Prefs.setNotifShowIcon(this, it)
        })
        notifCard.addView(toggleRow("Nachrichtentext anzeigen", Prefs.notifShowPreview(this)) {
            Prefs.setNotifShowPreview(this, it)
        })
        notifCard.addView(sliderRow("Anzeigedauer (Sek.)", Prefs.notifTimeoutSec(this), 2, 10) {
            Prefs.setNotifTimeoutSec(this, it)
        })
        parent.addView(notifCard)

        val musicCard = card("MUSIK-PLAYER")
        musicCard.addView(toggleRow("Interpret anzeigen", Prefs.musicArtist(this)) {
            Prefs.setMusicArtist(this, it)
            OatBus.onRefresh?.invoke()
        })
        musicCard.addView(toggleRow("Live-Equalizer Animation", Prefs.musicVisualizer(this)) {
            Prefs.setMusicVisualizer(this, it)
            OatBus.onRefresh?.invoke()
        })
        musicCard.addView(toggleRow("Cover-Farbe als Glow nutzen", Prefs.musicDynamicTint(this)) {
            Prefs.setMusicDynamicTint(this, it)
            OatBus.onRefresh?.invoke()
        })
        musicCard.addView(toggleRow("Bei Songwechsel kurz aufklappen", Prefs.musicAutoExpand(this)) {
            Prefs.setMusicAutoExpand(this, it)
        })
        musicCard.addView(sliderRow("Bei Pause sichtbar bleiben (Sek.)", Prefs.musicPauseHoldSec(this), 0, 45) {
            Prefs.setMusicPauseHoldSec(this, it)
        })
        parent.addView(musicCard)

        val fitCard = card("KAMERA-AUSRICHTUNG")
        fitCard.addView(toggleRow("Kalibrier-Modus (Rot leuchten)", Prefs.calibrateMode(this)) {
            Prefs.setCalibrateMode(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        fitCard.addView(chipSelector("Ruhezustand", idleNames, Prefs.idleMode(this)) {
            Prefs.setIdleMode(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        fitCard.addView(sliderRow("Position Y", Prefs.offsetY(this), 0, 50) {
            Prefs.setOffsetY(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        fitCard.addView(sliderRow("Position X", Prefs.offsetX(this) + 60, 0, 120, -60) {
            Prefs.setOffsetX(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        fitCard.addView(sliderRow("Kompakt-Breite", Prefs.pillWidth(this), 110, 260) {
            Prefs.setPillWidth(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        fitCard.addView(sliderRow("Kompakt-Höhe", Prefs.pillHeight(this), 26, 52) {
            Prefs.setPillHeight(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        fitCard.addView(sliderRow("Aufgeklappt-Breite", Prefs.expandedWidth(this), 260, 360) {
            Prefs.setExpandedWidth(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        parent.addView(fitCard)
    }

    private fun buildNothingTab(parent: LinearLayout) {
        val btnCard = card("NOTHING ESSENTIAL KEY")
        btnCard.addView(toggleRow("Button-Remapper aktiv", Prefs.nothingBtn(this)) {
            Prefs.setNothingBtn(this, it)
        })
        keyInfoTv = TextView(this).apply {
            val kc = Prefs.keyCode(this@MainActivity)
            val sc = Prefs.scanCode(this@MainActivity)
            text = if (kc == 0 && sc == 0) "Taste: Standard (Essential Key)" else "Erkannt: KeyCode $kc · ScanCode $sc"
            setTextColor(Color.parseColor("#8F8F9C"))
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setPadding(0, dp(4), 0, dp(8))
        }
        btnCard.addView(keyInfoTv)
        btnCard.addView(fullBtn("Nothing Taste jetzt erkennen") {
            OatBus.capturingKey = true
            keyInfoTv?.text = "Drücke jetzt einmal die Nothing Taste..."
        })
        btnCard.addView(cycleRow("1x Drücken", actions, Prefs.actSingle(this)) {
            Prefs.setActSingle(this, it)
        })
        btnCard.addView(cycleRow("2x Drücken", actions, Prefs.actDouble(this)) {
            Prefs.setActDouble(this, it)
        })
        btnCard.addView(cycleRow("Lang Drücken", actions, Prefs.actLong(this)) {
            Prefs.setActLong(this, it)
        })
        btnCard.addView(chipSelector("Seiten-Animation", arrayOf("Rechts", "Links"), if (Prefs.sideRight(this)) 0 else 1) {
            Prefs.setSideRight(this, it == 0)
            OatBus.onSidePulse?.invoke("SEITE")
        })
        btnCard.addView(sliderRow("Animation Höhe (Y)", Prefs.sideOffsetY(this) + 150, 0, 300, -150) {
            Prefs.setSideOffsetY(this, it)
        })
        parent.addView(btnCard)

        val esCard = card("NOTHING ESSENTIAL SPACE (SHIZUKU)")
        essentialStatusTv = TextView(this).apply {
            text = "Schaltet Nothing Essential Space stumm, damit deine Taste exklusiv für OAT reagiert."
            setTextColor(Color.parseColor("#8F8F9C"))
            textSize = 12f
            setPadding(0, 0, 0, dp(10))
        }
        esCard.addView(essentialStatusTv)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(gridAction("Deaktivieren") {
            ShizukuBridge.setEssentialSpaceDisabledAsync(true) { ok ->
                essentialStatusTv?.text = if (ok) "Essential Space deaktiviert." else "Shizuku Berechtigung fehlt."
            }
        })
        row.addView(gridAction("Wiederherstellen") {
            ShizukuBridge.setEssentialSpaceDisabledAsync(false) { ok ->
                essentialStatusTv?.text = if (ok) "Original Essential Space wieder aktiv." else "Shizuku Berechtigung fehlt."
            }
        })
        esCard.addView(row)
        parent.addView(esCard)

        val barCard = card("OAT EDGE BAR (SCHNELLSTART)")
        barCard.addView(toggleRow("Edge Bar aktivieren", Prefs.edgeBarEnabled(this)) {
            Prefs.setEdgeBarEnabled(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        barCard.addView(chipSelector("Bildschirmseite", arrayOf("Rechts", "Links"), if (Prefs.edgeBarRight(this)) 0 else 1) {
            Prefs.setEdgeBarRight(this, it == 0)
            OatBus.onConfigChanged?.invoke()
        })
        barCard.addView(sliderRow("Vertikale Position", Prefs.edgeBarY(this) + 200, 0, 400, -200) {
            Prefs.setEdgeBarY(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        barCard.addView(sliderRow("Griff-Sichtbarkeit (%)", Prefs.edgeBarAlpha(this), 15, 100) {
            Prefs.setEdgeBarAlpha(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        parent.addView(barCard)
    }

    private fun buildSystemTab(parent: LinearLayout) {
        val shCard = card("SHIZUKU ENGINE")
        shizukuActionTv = fullBtn("Shizuku verbinden") { triggerShizuku() }
        shCard.addView(shizukuActionTv)
        shCard.addView(toggleRow("Heads-up-Benachrichtigungen aus", Prefs.hideHeadsUp(this)) {
            Prefs.setHideHeadsUp(this, it)
            ShizukuBridge.applyTweaksAsync(this)
        })
        shCard.addView(toggleRow("Statusleisten-Benachrichtigungs-Icons aus", Prefs.hideNotifIcons(this)) {
            Prefs.setHideNotifIcons(this, it)
            ShizukuBridge.applyTweaksAsync(this)
        })
        shCard.addView(toggleRow("WLAN & Mobil zu OAT-Badge kombinieren", Prefs.combineNet(this)) {
            Prefs.setCombineNet(this, it)
            ShizukuBridge.applyTweaksAsync(this)
            OatBus.onConfigChanged?.invoke()
        })
        parent.addView(shCard)

        val netCard = card("KOMBINIERTES NETZ-BADGE")
        netCard.addView(chipSelector("Badge-Stil", netStyles, Prefs.netStyle(this)) {
            Prefs.setNetStyle(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        netCard.addView(sliderRow("Abstand Rechts (X)", Prefs.netOffsetX(this), 0, 160) {
            Prefs.setNetOffsetX(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        netCard.addView(sliderRow("Abstand Oben (Y)", Prefs.netOffsetY(this), 0, 40) {
            Prefs.setNetOffsetY(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        netCard.addView(sliderRow("Schriftgröße", Prefs.netTextSize(this), 8, 14) {
            Prefs.setNetTextSize(this, it)
            OatBus.onConfigChanged?.invoke()
        })
        parent.addView(netCard)

        val maintCard = card("ANDROID EINRICHTUNG & AKKU")
        maintCard.addView(fullBtn("App-Info (Eingeschränkte Einstellungen)") {
            val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(i)
        })
        maintCard.addView(fullBtn("Akku-Optimierung (Nicht eingeschränkt)") {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Throwable) {
                val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(i)
            }
        })
        parent.addView(maintCard)
    }

    private fun triggerShizuku() {
        if (ShizukuBridge.hasPermission()) {
            ShizukuBridge.grantSecureSettingsAsync(this) {
                ShizukuBridge.applyTweaksAsync(this) { updateStatuses() }
            }
        } else {
            ShizukuBridge.request()
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        return enabled.contains(packageName)
    }

    private fun isNotificationAccessEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: ""
        return enabled.contains(packageName)
    }

    private fun updateStatuses() {
        setChipState(accBadge, "BEDIENUNG", isAccessibilityEnabled())
        setChipState(notifBadge, "NOTIFS", isNotificationAccessEnabled())
        val shOk = ShizukuBridge.hasPermission()
        setChipState(shizukuBadge, "SHIZUKU", shOk)

        shizukuActionTv?.text = when {
            shOk && ShizukuBridge.hasSecureSettings(this) -> "Shizuku: Aktiv · Tweaks jetzt anwenden"
            shOk -> "Shizuku: Verbunden · Berechtigung setzen"
            ShizukuBridge.isRunning() -> "Shizuku: Zugriff erlauben"
            else -> "Shizuku: Dienst nicht gestartet"
        }
    }

    private fun setChipState(tv: TextView?, name: String, active: Boolean) {
        if (tv == null) return
        tv.text = if (active) "● $name" else "○ $name"
        tv.setTextColor(if (active) Color.parseColor("#22C55E") else Color.parseColor("#FF5252"))
        tv.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(Color.parseColor("#16161B"))
            setStroke(dp(1), if (active) Color.parseColor("#3322C55E") else Color.parseColor("#33FF5252"))
        }
    }

    private fun statusChip(label: String, last: Boolean = false, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(9), dp(6), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = if (last) 0 else dp(6)
            }
            setOnClickListener { onClick() }
        }

    private fun card(title: String): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#101014"))
                setStroke(dp(1), Color.parseColor("#22222A"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
            }
            addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Prefs.accentColor(this@MainActivity))
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                setPadding(0, 0, 0, dp(10))
            })
        }

    private fun fullBtn(label: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#1B1B22"))
                setStroke(dp(1), Color.parseColor("#2C2C36"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
            setOnClickListener { onClick() }
        }

    private fun gridAction(label: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(12))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#1A1A21"))
                setStroke(dp(1), Color.parseColor("#2A2A34"))
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(3), dp(3), dp(3), dp(5))
            }
            setOnClickListener { onClick() }
        }

    private fun toggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(7), 0, dp(7))
            addView(TextView(this@MainActivity).apply {
                text = label
                setTextColor(Color.parseColor("#EDEDFA"))
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(Switch(this@MainActivity).apply {
                isChecked = checked
                thumbTintList = ColorStateList.valueOf(Color.WHITE)
                trackTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf(-android.R.attr.state_checked)),
                    intArrayOf(Prefs.accentColor(this@MainActivity), Color.parseColor("#2A2A34"))
                )
                setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
            })
        }

    private fun chipSelector(label: String, options: Array<String>, selected: Int, onPick: (Int) -> Unit): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(8))
        }
        box.addView(TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#B5B5C2"))
            textSize = 12f
            setPadding(0, 0, 0, dp(6))
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val views = mutableListOf<TextView>()
        val accent = Prefs.accentColor(this)

        fun refreshChips(activeIdx: Int) {
            views.forEachIndexed { i, tv ->
                val on = i == activeIdx
                tv.setTextColor(if (on) Color.WHITE else Color.parseColor("#8A8A96"))
                tv.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(11).toFloat()
                    setColor(if (on) Color.parseColor("#23232C") else Color.parseColor("#141419"))
                    setStroke(dp(1), if (on) accent else Color.parseColor("#24242E"))
                }
            }
        }

        options.forEachIndexed { idx, opt ->
            val tv = TextView(this).apply {
                text = opt
                textSize = 10f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (idx == options.lastIndex) 0 else dp(5)
                }
                setOnClickListener {
                    refreshChips(idx)
                    onPick(idx)
                }
            }
            views.add(tv)
            row.addView(tv)
        }
        refreshChips(selected.coerceIn(0, options.lastIndex))
        box.addView(row)
        return box
    }

    private fun colorSwatchRow(label: String): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(10))
        }
        box.addView(TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#B5B5C2"))
            textSize = 12f
            setPadding(0, 0, 0, dp(8))
        })
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val current = Prefs.accentColor(this)
        accentPalette.forEach { col ->
            val swatch = FrameLayout(this).apply {
                val sz = dp(28)
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                    marginEnd = dp(6)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(col)
                    if (col == current) setStroke(dp(2), Color.WHITE)
                }
                setOnClickListener {
                    Prefs.setAccentColor(this@MainActivity, col)
                    OatBus.onConfigChanged?.invoke()
                    renderTab(currentTab)
                }
            }
            row.addView(swatch)
        }
        box.addView(row)
        return box
    }

    private fun cycleRow(label: String, options: Array<String>, selected: Int, onChange: (Int) -> Unit): LinearLayout {
        var idx = selected.coerceIn(0, options.lastIndex)
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
            addView(TextView(this@MainActivity).apply {
                text = label
                setTextColor(Color.parseColor("#EDEDFA"))
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            val pill = TextView(this@MainActivity).apply {
                text = options[idx]
                setTextColor(Color.WHITE)
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12).toFloat()
                    setColor(Color.parseColor("#1D1D25"))
                    setStroke(dp(1), Color.parseColor("#323240"))
                }
                setOnClickListener {
                    idx = (idx + 1) % options.size
                    text = options[idx]
                    onChange(idx)
                }
            }
            addView(pill)
        }
    }

    private fun sliderRow(
        label: String,
        current: Int,
        min: Int,
        max: Int,
        displayOffset: Int = 0,
        onChange: (Int) -> Unit
    ): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(5), 0, dp(6))
            val top = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            val lbl = TextView(this@MainActivity).apply {
                text = label
                setTextColor(Color.parseColor("#B5B5C2"))
                textSize = 12f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val valTv = TextView(this@MainActivity).apply {
                text = "${current + displayOffset}"
                setTextColor(Color.WHITE)
                textSize = 11f
                typeface = Typeface.MONOSPACE
            }
            top.addView(lbl)
            top.addView(valTv)

            val sb = SeekBar(this@MainActivity).apply {
                this.max = max - min
                progress = (current - min).coerceIn(0, max - min)
                progressTintList = ColorStateList.valueOf(Prefs.accentColor(this@MainActivity))
                thumbTintList = ColorStateList.valueOf(Color.WHITE)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, p: Int, fromUser: Boolean) {
                        val v = p + min + displayOffset
                        valTv.text = "$v"
                        if (fromUser) onChange(v)
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            }
            addView(top)
            addView(sb)
        }
}
