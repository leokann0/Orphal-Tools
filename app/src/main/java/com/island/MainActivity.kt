package com.island

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.animation.PathInterpolator
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import rikka.shizuku.Shizuku

object Prefs {
    private const val NAME = "island_cfg"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun enabled(ctx: Context) = sp(ctx).getBoolean("enabled", true)
    fun setEnabled(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("enabled", v).apply()

    fun showScreenRecord(ctx: Context) = sp(ctx).getBoolean("rec", true)
    fun setShowScreenRecord(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("rec", v).apply()

    fun showTorch(ctx: Context) = sp(ctx).getBoolean("torch", true)
    fun setShowTorch(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("torch", v).apply()

    fun showMusic(ctx: Context) = sp(ctx).getBoolean("music", true)
    fun setShowMusic(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("music", v).apply()

    fun showNotif(ctx: Context) = sp(ctx).getBoolean("notif", true)
    fun setShowNotif(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("notif", v).apply()

    fun showSystem(ctx: Context) = sp(ctx).getBoolean("sys", true)
    fun setShowSystem(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("sys", v).apply()

    fun musicArtist(ctx: Context) = sp(ctx).getBoolean("music_artist", true)
    fun setMusicArtist(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("music_artist", v).apply()

    fun musicAutoExpand(ctx: Context) = sp(ctx).getBoolean("music_auto", false)
    fun setMusicAutoExpand(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("music_auto", v).apply()

    fun hideHeadsUp(ctx: Context) = sp(ctx).getBoolean("hide_hu", false)
    fun setHideHeadsUp(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("hide_hu", v).apply()

    fun hideNotifIcons(ctx: Context) = sp(ctx).getBoolean("hide_ni", false)
    fun setHideNotifIcons(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("hide_ni", v).apply()

    fun combineNet(ctx: Context) = sp(ctx).getBoolean("comb_net", false)
    fun setCombineNet(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("comb_net", v).apply()

    fun nothingBtn(ctx: Context) = sp(ctx).getBoolean("n_btn", true)
    fun setNothingBtn(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("n_btn", v).apply()

    fun keyCode(ctx: Context) = sp(ctx).getInt("n_kc", 0)
    fun scanCode(ctx: Context) = sp(ctx).getInt("n_sc", 0)
    fun setKey(ctx: Context, kc: Int, sc: Int) =
        sp(ctx).edit().putInt("n_kc", kc).putInt("n_sc", sc).apply()

    fun actSingle(ctx: Context) = sp(ctx).getInt("act_1", 0)
    fun setActSingle(ctx: Context, v: Int) = sp(ctx).edit().putInt("act_1", v).apply()

    fun actDouble(ctx: Context) = sp(ctx).getInt("act_2", 1)
    fun setActDouble(ctx: Context, v: Int) = sp(ctx).edit().putInt("act_2", v).apply()

    fun actLong(ctx: Context) = sp(ctx).getInt("act_3", 2)
    fun setActLong(ctx: Context, v: Int) = sp(ctx).edit().putInt("act_3", v).apply()

    fun offsetY(ctx: Context) = sp(ctx).getInt("off_y", 8)
    fun setOffsetY(ctx: Context, v: Int) = sp(ctx).edit().putInt("off_y", v).apply()

    fun offsetX(ctx: Context) = sp(ctx).getInt("off_x", 0)
    fun setOffsetX(ctx: Context, v: Int) = sp(ctx).edit().putInt("off_x", v).apply()

    fun pillWidth(ctx: Context) = sp(ctx).getInt("p_w", 156)
    fun setPillWidth(ctx: Context, v: Int) = sp(ctx).edit().putInt("p_w", v).apply()

    fun pillHeight(ctx: Context) = sp(ctx).getInt("p_h", 34)
    fun setPillHeight(ctx: Context, v: Int) = sp(ctx).edit().putInt("p_h", v).apply()
}

object ShizukuBridge {
    fun isRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun hasPermission(): Boolean = try {
        isRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun request() {
        try {
            if (isRunning()) Shizuku.requestPermission(1001)
        } catch (_: Throwable) {
        }
    }

    fun exec(command: String): Boolean {
        if (!hasPermission()) return false
        return try {
            val m = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            m.isAccessible = true
            val proc = m.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            proc.waitFor() == 0
        } catch (_: Throwable) {
            false
        }
    }

    fun grantSecureSettings(ctx: Context): Boolean =
        exec("pm grant ${ctx.packageName} android.permission.WRITE_SECURE_SETTINGS")

    private fun putGlobalInt(ctx: Context, key: String, value: Int) {
        try {
            if (Settings.Global.putInt(ctx.contentResolver, key, value)) return
        } catch (_: Throwable) {
        }
        exec("settings put global $key $value")
    }

    private fun putSecureString(ctx: Context, key: String, value: String) {
        try {
            if (Settings.Secure.putString(ctx.contentResolver, key, value)) return
        } catch (_: Throwable) {
        }
        exec("settings put secure $key \"$value\"")
    }

    private fun putSecureInt(ctx: Context, key: String, value: Int) {
        try {
            if (Settings.Secure.putInt(ctx.contentResolver, key, value)) return
        } catch (_: Throwable) {
        }
        exec("settings put secure $key $value")
    }

    fun applyTweaks(ctx: Context) {
        putGlobalInt(ctx, "heads_up_notifications_enabled", if (Prefs.hideHeadsUp(ctx)) 0 else 1)

        val showIcons = if (Prefs.hideNotifIcons(ctx)) 0 else 1
        putSecureInt(ctx, "status_bar_show_notification_icon", showIcons)
        exec("settings put system status_bar_show_notification_icon $showIcons")

        val currentRaw = try {
            Settings.Secure.getString(ctx.contentResolver, "icon_blacklist") ?: ""
        } catch (_: Throwable) {
            ""
        }
        val items = currentRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        if (Prefs.combineNet(ctx)) {
            items.add("wifi")
            items.add("mobile")
        } else {
            items.remove("wifi")
            items.remove("mobile")
        }
        if (Prefs.hideNotifIcons(ctx)) {
            items.add("notification")
        } else {
            items.remove("notification")
        }
        putSecureString(ctx, "icon_blacklist", items.joinToString(","))
    }
}

data class MusicState(
    val title: String = "",
    val artist: String = "",
    val playing: Boolean = false,
    val art: Bitmap? = null,
    val controller: MediaController? = null
)

data class NotifState(
    val title: String,
    val text: String,
    val intent: PendingIntent?
)

object IslandBus {
    @Volatile var music: MusicState = MusicState()
    @Volatile var recording: Boolean = false
    @Volatile var recordingStart: Long = 0L
    @Volatile var torchOn: Boolean = false
    @Volatile var capturingKey: Boolean = false

    var onRefresh: (() -> Unit)? = null
    var onNotif: ((NotifState) -> Unit)? = null
    var onSystemToast: ((String, Int) -> Unit)? = null
    var onSidePulse: ((String) -> Unit)? = null
    var onKeyCaptured: ((Int, Int) -> Unit)? = null
    var onConfigChanged: (() -> Unit)? = null
}

class IslandOverlay(private val service: IslandAccessibilityService) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val interp = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    private var pillRoot: FrameLayout? = null
    private var pillParams: WindowManager.LayoutParams? = null
    private var compactRow: LinearLayout? = null
    private var expandedBox: LinearLayout? = null

    private var dotView: View? = null
    private var albumView: ImageView? = null
    private var titleView: TextView? = null
    private var chronoView: Chronometer? = null

    private var expTitle: TextView? = null
    private var expSub: TextView? = null
    private var expBtnRow: LinearLayout? = null

    private var netBadge: TextView? = null
    private var netParams: WindowManager.LayoutParams? = null

    private var sidePill: TextView? = null
    private var sideParams: WindowManager.LayoutParams? = null

    private var expanded = false
    private var activeNotif: NotifState? = null
    private var activeSysText: String? = null
    private var activeSysColor: Int = Color.WHITE
    private var lastTrackKey = ""

    private val clearNotifTask = Runnable {
        activeNotif = null
        collapse()
        render()
    }

    private val clearSysTask = Runnable {
        activeSysText = null
        render()
    }

    private val hideSideTask = Runnable {
        val v = sidePill ?: return@Runnable
        SpringAnimation(v, DynamicAnimation.TRANSLATION_X, dp(160).toFloat()).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM
            spring.dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
            addEndListener { _, _, _, _ -> v.visibility = View.GONE }
            start()
        }
    }

    private fun dp(v: Int): Int = (v * service.resources.displayMetrics.density).toInt()

    private fun pillBg(radiusDp: Int, strokeColor: Int = Color.parseColor("#2A2A2A")): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.parseColor("#FA080808"))
            setStroke(dp(1), strokeColor)
        }

    fun attach() {
        createPill()
        createNetBadge()
        createSidePill()
        render()
    }

    fun detach() {
        mainHandler.removeCallbacksAndMessages(null)
        removeSafe(pillRoot)
        removeSafe(netBadge)
        removeSafe(sidePill)
        pillRoot = null
        netBadge = null
        sidePill = null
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
            background = pillBg(24)
            clipChildren = true
            clipToPadding = true
            visibility = View.GONE
            setOnClickListener {
                if (activeNotif != null) {
                    val pi = activeNotif?.intent
                    activeNotif = null
                    collapse()
                    render()
                    try {
                        pi?.send()
                    } catch (_: Throwable) {
                    }
                } else {
                    if (expanded) collapse() else expand()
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
                setColor(Color.parseColor("#D71921"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                marginEnd = dp(8)
            }
        }

        val album = ImageView(service).apply {
            visibility = View.GONE
            scaleType = ImageView.ScaleType.CENTER_CROP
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

        cRow.addView(dot)
        cRow.addView(album)
        cRow.addView(title)
        cRow.addView(chrono)

        val eBox = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            visibility = View.GONE
        }

        val eTitle = TextView(service).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val eSub = TextView(service).apply {
            setTextColor(Color.parseColor("#AAAAAA"))
            textSize = 12f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }

        val eBtns = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }

        eBox.addView(eTitle)
        eBox.addView(eSub)
        eBox.addView(eBtns)

        root.addView(cRow, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(eBox, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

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
        albumView = album
        titleView = title
        chronoView = chrono
        expTitle = eTitle
        expSub = eSub
        expBtnRow = eBtns
    }

    private fun createNetBadge() {
        val badge = TextView(service).apply {
            setTextColor(Color.WHITE)
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setPadding(dp(7), dp(2), dp(7), dp(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#CC141414"))
                setStroke(dp(1), Color.parseColor("#33FFFFFF"))
            }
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
            x = dp(52)
            y = dp(12)
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        wm.addView(badge, params)
        netBadge = badge
        netParams = params
    }

    private fun createSidePill() {
        val sp = TextView(service).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(dp(16), dp(10), dp(18), dp(10))
            background = pillBg(20, Color.parseColor("#D71921"))
            translationX = dp(160).toFloat()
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
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            x = dp(10)
            y = dp(40)
        }

        wm.addView(sp, params)
        sidePill = sp
        sideParams = params
    }

    fun updateNetLabel(label: String) {
        mainHandler.post {
            val b = netBadge ?: return@post
            if (Prefs.combineNet(service)) {
                b.text = label
                b.visibility = View.VISIBLE
            } else {
                b.visibility = View.GONE
            }
        }
    }

    fun showSidePulse(label: String) {
        mainHandler.post {
            val v = sidePill ?: return@post
            mainHandler.removeCallbacks(hideSideTask)
            v.text = label
            v.visibility = View.VISIBLE
            v.translationX = dp(160).toFloat()
            SpringAnimation(v, DynamicAnimation.TRANSLATION_X, 0f).apply {
                spring.stiffness = SpringForce.STIFFNESS_LOW
                spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
                start()
            }
            mainHandler.postDelayed(hideSideTask, 1200L)
        }
    }

    fun showNotification(n: NotifState) {
        if (!Prefs.enabled(service) || !Prefs.showNotif(service)) return
        mainHandler.post {
            activeNotif = n
            mainHandler.removeCallbacks(clearNotifTask)
            expand()
            render()
            mainHandler.postDelayed(clearNotifTask, 4200L)
        }
    }

    fun showSystemEvent(text: String, color: Int) {
        if (!Prefs.enabled(service) || !Prefs.showSystem(service)) return
        mainHandler.post {
            activeSysText = text
            activeSysColor = color
            mainHandler.removeCallbacks(clearSysTask)
            render()
            bouncePill()
            mainHandler.postDelayed(clearSysTask, 2400L)
        }
    }

    fun refreshLayout() {
        mainHandler.post {
            val root = pillRoot ?: return@post
            val p = pillParams ?: return@post
            p.x = dp(Prefs.offsetX(service))
            p.y = dp(Prefs.offsetY(service))
            if (!expanded) {
                p.width = dp(Prefs.pillWidth(service))
                p.height = dp(Prefs.pillHeight(service))
            }
            if (root.isAttachedToWindow) wm.updateViewLayout(root, p)
            render()
        }
    }

    private fun bouncePill() {
        val root = pillRoot ?: return
        root.scaleX = 0.88f
        root.scaleY = 0.88f
        SpringAnimation(root, DynamicAnimation.SCALE_X, 1f).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            start()
        }
        SpringAnimation(root, DynamicAnimation.SCALE_Y, 1f).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            start()
        }
    }

    private fun animateSize(targetW: Int, targetH: Int) {
        val root = pillRoot ?: return
        val p = pillParams ?: return
        val startW = p.width
        val startH = p.height
        if (startW == targetW && startH == targetH) return
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260L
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
        animateSize(dp(308), dp(112))
        bouncePill()
        renderExpandedContent()
    }

    private fun collapse() {
        expanded = false
        expandedBox?.visibility = View.GONE
        compactRow?.visibility = View.VISIBLE
        animateSize(dp(Prefs.pillWidth(service)), dp(Prefs.pillHeight(service)))
    }

    private fun makeMiniBtn(label: String, action: () -> Unit): TextView =
        TextView(service).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(6), dp(16), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#242424"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(6)
                marginEnd = dp(6)
            }
            setOnClickListener { action() }
        }

    private fun renderExpandedContent() {
        val row = expBtnRow ?: return
        row.removeAllViews()

        val n = activeNotif
        if (n != null) {
            expTitle?.text = n.title
            expSub?.text = n.text
            row.addView(makeMiniBtn("Öffnen") {
                activeNotif = null
                collapse()
                render()
                try {
                    n.intent?.send()
                } catch (_: Throwable) {
                }
            })
            row.addView(makeMiniBtn("Schließen") {
                activeNotif = null
                collapse()
                render()
            })
            return
        }

        if (IslandBus.torchOn && Prefs.showTorch(service)) {
            expTitle?.text = "TASCHENLAMPE"
            expSub?.text = "Aktiv"
            row.addView(makeMiniBtn("Ausschalten") {
                service.toggleTorch()
                collapse()
            })
            return
        }

        val m = IslandBus.music
        if (m.title.isNotEmpty() && Prefs.showMusic(service)) {
            expTitle?.text = m.title
            expSub?.text = if (Prefs.musicArtist(service)) m.artist else ""
            row.addView(makeMiniBtn("<<") { m.controller?.transportControls?.skipToPrevious() })
            row.addView(makeMiniBtn(if (m.playing) "||" else ">") {
                if (m.playing) m.controller?.transportControls?.pause()
                else m.controller?.transportControls?.play()
            })
            row.addView(makeMiniBtn(">>") { m.controller?.transportControls?.skipToNext() })
            return
        }

        if (IslandBus.recording && Prefs.showScreenRecord(service)) {
            expTitle?.text = "BILDSCHIRMAUFNAHME"
            expSub?.text = "Läuft im Hintergrund"
            row.addView(makeMiniBtn("OK") { collapse() })
            return
        }

        collapse()
    }

    fun render() {
        mainHandler.post {
            val root = pillRoot ?: return@post
            if (!Prefs.enabled(service)) {
                root.visibility = View.GONE
                return@post
            }

            val m = IslandBus.music
            val trackKey = "${m.title}|${m.artist}"
            if (m.playing && m.title.isNotEmpty() && trackKey != lastTrackKey) {
                lastTrackKey = trackKey
                if (Prefs.musicAutoExpand(service) && Prefs.showMusic(service)) {
                    expand()
                    mainHandler.postDelayed({ if (activeNotif == null) collapse() }, 2500L)
                }
            }

            val showRec = IslandBus.recording && Prefs.showScreenRecord(service)
            val showTorch = IslandBus.torchOn && Prefs.showTorch(service)
            val showMusic = m.playing && m.title.isNotEmpty() && Prefs.showMusic(service)
            val showSys = activeSysText != null && Prefs.showSystem(service)
            val showNotif = activeNotif != null && Prefs.showNotif(service)

            if (!showRec && !showTorch && !showMusic && !showSys && !showNotif) {
                chronoView?.stop()
                root.visibility = View.GONE
                expanded = false
                return@post
            }

            root.visibility = View.VISIBLE
            if (expanded) {
                renderExpandedContent()
                return@post
            }

            chronoView?.stop()
            chronoView?.visibility = View.GONE
            albumView?.visibility = View.GONE
            dotView?.visibility = View.VISIBLE

            when {
                showSys -> {
                    setDotColor(activeSysColor)
                    titleView?.text = activeSysText
                }
                showRec -> {
                    setDotColor(Color.parseColor("#D71921"))
                    titleView?.text = "REC"
                    chronoView?.visibility = View.VISIBLE
                    chronoView?.base = SystemClock.elapsedRealtime() -
                        (System.currentTimeMillis() - IslandBus.recordingStart).coerceAtLeast(0L)
                    chronoView?.start()
                }
                showTorch -> {
                    setDotColor(Color.parseColor("#FFD54F"))
                    titleView?.text = "LICHT"
                }
                showMusic -> {
                    if (m.art != null) {
                        dotView?.visibility = View.GONE
                        albumView?.visibility = View.VISIBLE
                        albumView?.setImageBitmap(m.art)
                    } else {
                        setDotColor(Color.parseColor("#1DB954"))
                    }
                    titleView?.text = m.title
                }
            }

            animateSize(dp(Prefs.pillWidth(service)), dp(Prefs.pillHeight(service)))
        }
    }

    private fun setDotColor(c: Int) {
        (dotView?.background as? GradientDrawable)?.setColor(c)
    }
}

class IslandAccessibilityService : AccessibilityService() {
    private var overlay: IslandOverlay? = null
    private lateinit var camManager: CameraManager
    private lateinit var connManager: ConnectivityManager
    private var torchId: String? = null
    private val keyHandler = Handler(Looper.getMainLooper())

    private var keyDownTime = 0L
    private var longTriggered = false
    private var clickCount = 0

    private val longPressTask = Runnable {
        longTriggered = true
        clickCount = 0
        runButtonAction(Prefs.actLong(this))
    }

    private val singleClickTask = Runnable {
        if (clickCount == 1) {
            runButtonAction(Prefs.actSingle(this))
        }
        clickCount = 0
    }

    private val torchCb = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId || torchId == null) {
                IslandBus.torchOn = enabled
                overlay?.render()
            }
        }
    }

    private val netCb = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            updateNet(caps)
        }

        override fun onLost(network: Network) {
            overlay?.updateNetLabel("○ --")
        }
    }

    private val sysReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                    val on = intent.getBooleanExtra("state", false)
                    overlay?.showSystemEvent(
                        if (on) "FLUGMODUS AN" else "FLUGMODUS AUS",
                        if (on) Color.parseColor("#FF9800") else Color.parseColor("#4CAF50")
                    )
                    if (on) overlay?.updateNetLabel("✈")
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    when (am.ringerMode) {
                        AudioManager.RINGER_MODE_SILENT ->
                            overlay?.showSystemEvent("STUMM", Color.parseColor("#D71921"))
                        AudioManager.RINGER_MODE_VIBRATE ->
                            overlay?.showSystemEvent("VIBRIEREN", Color.parseColor("#FFB300"))
                        else ->
                            overlay?.showSystemEvent("TON AN", Color.parseColor("#4CAF50"))
                    }
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    overlay?.showSystemEvent("LÄDT $pct%", Color.parseColor("#4CAF50"))
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    overlay?.showSystemEvent("AKKU", Color.parseColor("#BBBBBB"))
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        camManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        connManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        torchId = try {
            camManager.cameraIdList.firstOrNull { id ->
                camManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Throwable) {
            null
        }

        overlay = IslandOverlay(this).apply { attach() }

        IslandBus.onRefresh = { overlay?.render() }
        IslandBus.onNotif = { overlay?.showNotification(it) }
        IslandBus.onSystemToast = { t, c -> overlay?.showSystemEvent(t, c) }
        IslandBus.onSidePulse = { overlay?.showSidePulse(it) }
        IslandBus.onConfigChanged = {
            overlay?.refreshLayout()
            val caps = connManager.getNetworkCapabilities(connManager.activeNetwork)
            if (caps != null) updateNet(caps) else overlay?.updateNetLabel("○ --")
        }

        try {
            camManager.registerTorchCallback(torchCb, Handler(Looper.getMainLooper()))
        } catch (_: Throwable) {
        }

        try {
            connManager.registerDefaultNetworkCallback(netCb)
            val caps = connManager.getNetworkCapabilities(connManager.activeNetwork)
            if (caps != null) updateNet(caps)
        } catch (_: Throwable) {
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, sysReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    private fun updateNet(caps: NetworkCapabilities) {
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "● W"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "● 5G"
            else -> "○ --"
        }
        overlay?.updateNetLabel(label)
    }

    fun toggleTorch() {
        val id = torchId ?: return
        try {
            camManager.setTorchMode(id, !IslandBus.torchOn)
        } catch (_: Throwable) {
        }
    }

    private fun isNothingKey(event: KeyEvent): Boolean {
        val savedKc = Prefs.keyCode(this)
        val savedSc = Prefs.scanCode(this)
        if (savedKc != 0 || savedSc != 0) {
            return (savedSc != 0 && event.scanCode == savedSc) ||
                (savedKc != 0 && event.keyCode == savedKc)
        }
        return event.scanCode == 249 || event.scanCode == 766 || event.keyCode == KeyEvent.KEYCODE_F1
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (IslandBus.capturingKey && event.action == KeyEvent.ACTION_DOWN) {
            IslandBus.capturingKey = false
            Prefs.setKey(this, event.keyCode, event.scanCode)
            IslandBus.onKeyCaptured?.invoke(event.keyCode, event.scanCode)
            overlay?.showSidePulse("TASTE GESPEICHERT")
            return true
        }

        if (!Prefs.nothingBtn(this) || !isNothingKey(event)) return super.onKeyEvent(event)

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.repeatCount == 0) {
                keyDownTime = SystemClock.uptimeMillis()
                longTriggered = false
                keyHandler.postDelayed(longPressTask, 450L)
            }
            return true
        }

        if (event.action == KeyEvent.ACTION_UP) {
            keyHandler.removeCallbacks(longPressTask)
            if (!longTriggered) {
                clickCount++
                if (clickCount == 1) {
                    keyHandler.postDelayed(singleClickTask, 280L)
                } else if (clickCount >= 2) {
                    keyHandler.removeCallbacks(singleClickTask)
                    clickCount = 0
                    runButtonAction(Prefs.actDouble(this))
                }
            }
            return true
        }

        return true
    }

    private fun runButtonAction(action: Int) {
        when (action) {
            0 -> {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                    try {
                        am.ringerMode = AudioManager.RINGER_MODE_SILENT
                    } catch (_: SecurityException) {
                        am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                    }
                    overlay?.showSidePulse("STUMM")
                } else {
                    am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    overlay?.showSidePulse("TON AN")
                }
            }
            1 -> {
                overlay?.showSidePulse("SCREENSHOT")
                keyHandler.postDelayed({ performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) }, 160L)
            }
            2 -> {
                overlay?.showSidePulse("KAMERA")
                try {
                    val camIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(camIntent)
                } catch (_: Throwable) {
                }
            }
            3 -> {
                toggleTorch()
                overlay?.showSidePulse(if (!IslandBus.torchOn) "LICHT AN" else "LICHT AUS")
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(sysReceiver)
        } catch (_: Throwable) {
        }
        try {
            camManager.unregisterTorchCallback(torchCb)
        } catch (_: Throwable) {
        }
        try {
            connManager.unregisterNetworkCallback(netCb)
        } catch (_: Throwable) {
        }
        overlay?.detach()
        IslandBus.onRefresh = null
        IslandBus.onNotif = null
        IslandBus.onSystemToast = null
        IslandBus.onSidePulse = null
        IslandBus.onConfigChanged = null
    }
}

class IslandNotificationService : NotificationListenerService() {
    private var msm: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val mediaCb = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMedia(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMedia(activeController)
        }
    }

    private val sessionsCb = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindController(controllers?.firstOrNull())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val comp = ComponentName(this, IslandNotificationService::class.java)
            msm?.addOnActiveSessionsChangedListener(sessionsCb, comp, mainHandler)
            bindController(msm?.getActiveSessions(comp)?.firstOrNull())
        } catch (_: Throwable) {
        }
    }

    private fun bindController(ctrl: MediaController?) {
        activeController?.unregisterCallback(mediaCb)
        activeController = ctrl
        ctrl?.registerCallback(mediaCb, mainHandler)
        pushMedia(ctrl)
    }

    private fun pushMedia(ctrl: MediaController?) {
        if (ctrl == null) {
            IslandBus.music = MusicState()
            IslandBus.onRefresh?.invoke()
            return
        }
        val meta = ctrl.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        IslandBus.music = MusicState(title, artist, playing, art, ctrl)
        IslandBus.onRefresh?.invoke()
    }

    private fun isScreenRecordNotif(sbn: StatusBarNotification): Boolean {
        val pkg = sbn.packageName.lowercase()
        val extras = sbn.notification.extras
        val t = (extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "").lowercase()
        val txt = (extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: "").lowercase()
        val combined = "$pkg $t $txt"
        return sbn.isOngoing && (
            combined.contains("screenrecord") ||
                combined.contains("screen record") ||
                combined.contains("bildschirmaufnahme") ||
                combined.contains("bildschirm wird aufgenommen")
            )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        if (isScreenRecordNotif(sbn)) {
            if (!IslandBus.recording) {
                IslandBus.recording = true
                IslandBus.recordingStart = System.currentTimeMillis()
                IslandBus.onRefresh?.invoke()
            }
            return
        }

        if (sbn.isOngoing) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        if (title.isBlank() && text.isBlank()) return

        IslandBus.onNotif?.invoke(NotifState(title, text, sbn.notification.contentIntent))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (isScreenRecordNotif(sbn)) {
            IslandBus.recording = false
            IslandBus.onRefresh?.invoke()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        activeController?.unregisterCallback(mediaCb)
        try {
            msm?.removeOnActiveSessionsChangedListener(sessionsCb)
        } catch (_: Throwable) {
        }
    }
}

class MainActivity : Activity() {
    private var shizukuBtn: Button? = null
    private var keyInfo: TextView? = null
    private val actions = arrayOf("Stumm / Ton", "Screenshot", "Kamera", "Taschenlampe", "Aus")

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, res ->
        if (res == PackageManager.PERMISSION_GRANTED) {
            ShizukuBridge.grantSecureSettings(this)
            ShizukuBridge.applyTweaks(this)
        }
        updateShizukuButton()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(shizukuListener)

        IslandBus.onKeyCaptured = { kc, sc ->
            runOnUiThread {
                keyInfo?.text = "Taste: KeyCode $kc / ScanCode $sc"
            }
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(42), dp(16), dp(36))
        }

        root.addView(TextView(this).apply {
            text = "NOTHING ISLAND"
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(0, 0, 0, dp(16))
        })

        val permCard = card("SYSTEM & BERECHTIGUNGEN")
        permCard.addView(actionBtn("Bedienungshilfe (Island & Button)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        permCard.addView(actionBtn("Benachrichtigungszugriff (Musik & Apps)") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        shizukuBtn = actionBtn("Shizuku verbinden") {
            if (ShizukuBridge.hasPermission()) {
                ShizukuBridge.grantSecureSettings(this)
                ShizukuBridge.applyTweaks(this)
                updateShizukuButton()
            } else {
                ShizukuBridge.request()
            }
        }
        permCard.addView(shizukuBtn)
        root.addView(permCard)

        val modCard = card("DYNAMIC ISLAND MODULE")
        modCard.addView(toggleRow("Dynamic Island aktiv", Prefs.enabled(this)) {
            Prefs.setEnabled(this, it)
            IslandBus.onConfigChanged?.invoke()
        })
        modCard.addView(toggleRow("Bildschirmaufnahme in Bubble", Prefs.showScreenRecord(this)) {
            Prefs.setShowScreenRecord(this, it)
            IslandBus.onRefresh?.invoke()
        })
        modCard.addView(toggleRow("Taschenlampe in Bubble", Prefs.showTorch(this)) {
            Prefs.setShowTorch(this, it)
            IslandBus.onRefresh?.invoke()
        })
        modCard.addView(toggleRow("Musik-Player in Bubble", Prefs.showMusic(this)) {
            Prefs.setShowMusic(this, it)
            IslandBus.onRefresh?.invoke()
        })
        modCard.addView(toggleRow("Benachrichtigungen in Bubble", Prefs.showNotif(this)) {
            Prefs.setShowNotif(this, it)
        })
        modCard.addView(toggleRow("Flugzeugmodus / Ton / Akku", Prefs.showSystem(this)) {
            Prefs.setShowSystem(this, it)
        })
        root.addView(modCard)

        val musicCard = card("MUSIK-PLAYER")
        musicCard.addView(toggleRow("Interpret im Player anzeigen", Prefs.musicArtist(this)) {
            Prefs.setMusicArtist(this, it)
            IslandBus.onRefresh?.invoke()
        })
        musicCard.addView(toggleRow("Bei Titelwechsel kurz aufklappen", Prefs.musicAutoExpand(this)) {
            Prefs.setMusicAutoExpand(this, it)
        })
        root.addView(musicCard)

        val sysCard = card("1-KLICK STATUSLEISTE & HEADS-UP")
        sysCard.addView(toggleRow("Heads-up-Benachrichtigungen aus", Prefs.hideHeadsUp(this)) {
            Prefs.setHideHeadsUp(this, it)
            ShizukuBridge.applyTweaks(this)
        })
        sysCard.addView(toggleRow("Benachrichtigungs-Icons ausblenden", Prefs.hideNotifIcons(this)) {
            Prefs.setHideNotifIcons(this, it)
            ShizukuBridge.applyTweaks(this)
        })
        sysCard.addView(toggleRow("WLAN & Mobil kombinieren", Prefs.combineNet(this)) {
            Prefs.setCombineNet(this, it)
            ShizukuBridge.applyTweaks(this)
            IslandBus.onConfigChanged?.invoke()
        })
        root.addView(sysCard)

        val btnCard = card("NOTHING BUTTON")
        btnCard.addView(toggleRow("Button-Remapper aktiv", Prefs.nothingBtn(this)) {
            Prefs.setNothingBtn(this, it)
        })
        keyInfo = TextView(this).apply {
            val kc = Prefs.keyCode(this@MainActivity)
            val sc = Prefs.scanCode(this@MainActivity)
            text = if (kc == 0 && sc == 0) "Taste: Standard (Essential Key)" else "Taste: KeyCode $kc / ScanCode $sc"
            setTextColor(Color.parseColor("#999999"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setPadding(0, dp(4), 0, dp(8))
        }
        btnCard.addView(keyInfo)
        btnCard.addView(actionBtn("Nothing Taste jetzt erkennen") {
            IslandBus.capturingKey = true
            keyInfo?.text = "Drücke jetzt einmal die Nothing Taste..."
        })
        btnCard.addView(spinnerRow("1x Drücken", Prefs.actSingle(this)) { Prefs.setActSingle(this, it) })
        btnCard.addView(spinnerRow("2x Drücken", Prefs.actDouble(this)) { Prefs.setActDouble(this, it) })
        btnCard.addView(spinnerRow("Lang Drücken", Prefs.actLong(this)) { Prefs.setActLong(this, it) })
        btnCard.addView(actionBtn("Seiten-Animation testen") {
            IslandBus.onSidePulse?.invoke("KAMERA")
            IslandBus.onSystemToast?.invoke("FLUGMODUS AN", Color.parseColor("#FF9800"))
        })
        root.addView(btnCard)

        val posCard = card("KAMERA-AUSRICHTUNG")
        posCard.addView(sliderRow("Position Y", Prefs.offsetY(this), 0, 40) {
            Prefs.setOffsetY(this, it)
            IslandBus.onConfigChanged?.invoke()
        })
        posCard.addView(sliderRow("Position X", Prefs.offsetX(this) + 40, 0, 80) {
            Prefs.setOffsetX(this, it - 40)
            IslandBus.onConfigChanged?.invoke()
        })
        posCard.addView(sliderRow("Breite", Prefs.pillWidth(this), 100, 260) {
            Prefs.setPillWidth(this, it)
            IslandBus.onConfigChanged?.invoke()
        })
        posCard.addView(sliderRow("Höhe", Prefs.pillHeight(this), 24, 52) {
            Prefs.setPillHeight(this, it)
            IslandBus.onConfigChanged?.invoke()
        })
        root.addView(posCard)

        scroll.addView(root)
        setContentView(scroll)
        updateShizukuButton()
    }

    override fun onResume() {
        super.onResume()
        updateShizukuButton()
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuListener)
        IslandBus.onKeyCaptured = null
    }

    private fun updateShizukuButton() {
        shizukuBtn?.text = when {
            ShizukuBridge.hasPermission() -> "Shizuku: Aktiv (Tweaks synchronisieren)"
            ShizukuBridge.isRunning() -> "Shizuku: Berechtigung erlauben"
            else -> "Shizuku: Nicht gestartet"
        }
    }

    private fun card(title: String): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#111111"))
                setStroke(dp(1), Color.parseColor("#242424"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
            }
            addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.parseColor("#D71921"))
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                setPadding(0, 0, 0, dp(10))
            })
        }

    private fun actionBtn(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.MONOSPACE
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#1E1E1E"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(44)
            ).apply {
                bottomMargin = dp(8)
            }
            setOnClickListener { onClick() }
        }

    private fun toggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
            addView(TextView(this@MainActivity).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(Switch(this@MainActivity).apply {
                isChecked = checked
                setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
            })
        }

    private fun spinnerRow(label: String, selected: Int, onSelect: (Int) -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
            addView(TextView(this@MainActivity).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(Spinner(this@MainActivity).apply {
                adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, actions)
                setSelection(selected.coerceIn(0, actions.lastIndex))
                onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                        onSelect(pos)
                    }
                    override fun onNothingSelected(p: AdapterView<*>?) {}
                }
            })
        }

    private fun sliderRow(label: String, current: Int, min: Int, max: Int, onChange: (Int) -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(6))
            val tv = TextView(this@MainActivity).apply {
                text = "$label: $current"
                setTextColor(Color.parseColor("#CCCCCC"))
                textSize = 12f
                typeface = Typeface.MONOSPACE
            }
            val sb = SeekBar(this@MainActivity).apply {
                this.max = max - min
                progress = (current - min).coerceIn(0, max - min)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, p: Int, fromUser: Boolean) {
                        val v = p + min
                        tv.text = "$label: $v"
                        if (fromUser) onChange(v)
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            }
            addView(tv)
            addView(sb)
        }
}
