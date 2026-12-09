package com.orphal.oat

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import kotlin.math.abs

class OatAccessibilityService : AccessibilityService() {
    private var overlay: IslandOverlay? = null
    private var edgeBar: EdgeBarOverlay? = null
    private lateinit var camManager: CameraManager
    private lateinit var connManager: ConnectivityManager
    private var torchId: String? = null
    private val keyHandler = Handler(Looper.getMainLooper())

    private var longTriggered = false
    private var clickCount = 0

    private val longPressTask = Runnable {
        longTriggered = true
        clickCount = 0
        runActionByIndex(Prefs.actLong(this))
    }

    private val singleClickTask = Runnable {
        if (clickCount == 1) {
            runActionByIndex(Prefs.actSingle(this))
        }
        clickCount = 0
    }

    private val torchCb = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId || torchId == null) {
                OatBus.torchOn = enabled
                overlay?.render()
            }
        }
    }

    private val netCb = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            updateNet(caps)
        }

        override fun onLost(network: Network) {
            overlay?.updateNetState(0)
        }
    }

    private val sysReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    OatBus.screenOn = false
                    overlay?.onScreenStateChanged(false)
                }
                Intent.ACTION_SCREEN_ON -> {
                    OatBus.screenOn = true
                    overlay?.onScreenStateChanged(true)
                }
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                    val on = intent.getBooleanExtra("state", false)
                    overlay?.showSystemEvent(
                        if (on) "FLUGMODUS AN" else "FLUGMODUS AUS",
                        if (on) Color.parseColor("#FF9800") else Color.parseColor("#22C55E")
                    )
                    if (on) overlay?.updateNetState(3)
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    when (am.ringerMode) {
                        AudioManager.RINGER_MODE_SILENT ->
                            overlay?.showSystemEvent("STUMM", Color.parseColor("#D71921"))
                        AudioManager.RINGER_MODE_VIBRATE ->
                            overlay?.showSystemEvent("VIBRIEREN", Color.parseColor("#F59E0B"))
                        else ->
                            overlay?.showSystemEvent("TON AN", Color.parseColor("#22C55E"))
                    }
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    val ma = abs(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) / 1000)
                    val msg = if (ma > 100) "LÄDT $pct% · ${ma}mA" else "LÄDT $pct%"
                    overlay?.showSystemEvent(msg, Color.parseColor("#22C55E"))
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    overlay?.showSystemEvent("AKKU $pct%", Color.parseColor("#A1A1AA"))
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
        edgeBar = EdgeBarOverlay(this).apply { attach() }

        OatBus.onRefresh = { overlay?.render() }
        OatBus.onNotif = { overlay?.showNotification(it) }
        OatBus.onSystemEvent = { t, c -> overlay?.showSystemEvent(t, c) }
        OatBus.onSidePulse = { overlay?.showSidePulse(it) }
        OatBus.onConfigChanged = {
            overlay?.refreshLayout()
            edgeBar?.refresh()
            val caps = connManager.getNetworkCapabilities(connManager.activeNetwork)
            if (caps != null) updateNet(caps) else overlay?.updateNetState(0)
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
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, sysReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    @Suppress("DEPRECATION")
    fun vibrateTap() {
        if (!Prefs.haptics(this)) return
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            vib.vibrate(VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Throwable) {
        }
    }

    private fun updateNet(caps: NetworkCapabilities) {
        val state = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> 1
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> 2
            else -> 0
        }
        overlay?.updateNetState(state)
    }

    fun toggleTorch() {
        val id = torchId ?: return
        try {
            camManager.setTorchMode(id, !OatBus.torchOn)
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
        if (OatBus.capturingKey && event.action == KeyEvent.ACTION_DOWN) {
            OatBus.capturingKey = false
            Prefs.setKey(this, event.keyCode, event.scanCode)
            OatBus.onKeyCaptured?.invoke(event.keyCode, event.scanCode)
            vibrateTap()
            overlay?.showSidePulse("TASTE GESPEICHERT")
            return true
        }

        if (!Prefs.nothingBtn(this) || !isNothingKey(event)) return super.onKeyEvent(event)

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.repeatCount == 0) {
                longTriggered = false
                keyHandler.postDelayed(longPressTask, 430L)
            }
            return true
        }

        if (event.action == KeyEvent.ACTION_UP) {
            keyHandler.removeCallbacks(longPressTask)
            if (!longTriggered) {
                clickCount++
                if (clickCount == 1) {
                    keyHandler.postDelayed(singleClickTask, 270L)
                } else if (clickCount >= 2) {
                    keyHandler.removeCallbacks(singleClickTask)
                    clickCount = 0
                    runActionByIndex(Prefs.actDouble(this))
                }
            }
            return true
        }

        return true
    }

    fun runActionByIndex(action: Int) {
        vibrateTap()
        when (action) {
            0 -> {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                when (am.ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> {
                        am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                        overlay?.showSidePulse("VIBRIEREN")
                    }
                    AudioManager.RINGER_MODE_VIBRATE -> {
                        try {
                            am.ringerMode = AudioManager.RINGER_MODE_SILENT
                            overlay?.showSidePulse("STUMM")
                        } catch (_: SecurityException) {
                            am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                            overlay?.showSidePulse("TON AN")
                        }
                    }
                    else -> {
                        am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                        overlay?.showSidePulse("TON AN")
                    }
                }
            }
            1 -> {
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
            2 -> {
                overlay?.showSidePulse("SCREENSHOT")
                keyHandler.postDelayed({ performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) }, 160L)
            }
            3 -> {
                overlay?.showSidePulse("KAMERA")
                try {
                    val camIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(camIntent)
                } catch (_: Throwable) {
                }
            }
            4 -> {
                val next = !OatBus.torchOn
                toggleTorch()
                overlay?.showSidePulse(if (next) "LICHT AN" else "LICHT AUS")
            }
            5 -> {
                val m = OatBus.music
                if (m.playing) {
                    m.controller?.transportControls?.pause()
                    overlay?.showSidePulse("PAUSE")
                } else {
                    m.controller?.transportControls?.play()
                    overlay?.showSidePulse("PLAY")
                }
            }
            6 -> {
                OatBus.music.controller?.transportControls?.skipToNext()
                overlay?.showSidePulse("NÄCHSTER TRACK")
            }
            7 -> {
                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                overlay?.showSidePulse("BENACHRICHTIGUNGEN")
            }
            8 -> {
                performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
                overlay?.showSidePulse("QUICK SETTINGS")
            }
            9 -> {
                overlay?.showSidePulse("SPERREN")
                keyHandler.postDelayed({ performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) }, 140L)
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
        edgeBar?.detach()
        OatBus.onRefresh = null
        OatBus.onNotif = null
        OatBus.onSystemEvent = null
        OatBus.onSidePulse = null
        OatBus.onConfigChanged = null
    }
}
