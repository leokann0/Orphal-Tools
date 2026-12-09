package com.orphal.oat

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class OatNotificationService : NotificationListenerService() {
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
            val comp = ComponentName(this, OatNotificationService::class.java)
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

    private fun sampleAccent(bmp: Bitmap?): Int {
        if (bmp == null || bmp.width <= 0 || bmp.height <= 0) return 0xFF1DB954.toInt()
        return try {
            val sx = (bmp.width * 0.5f).toInt().coerceIn(0, bmp.width - 1)
            val sy = (bmp.height * 0.5f).toInt().coerceIn(0, bmp.height - 1)
            val c = bmp.getPixel(sx, sy)
            val hsv = FloatArray(3)
            Color.colorToHSV(c, hsv)
            if (hsv[1] < 0.25f) hsv[1] = 0.45f
            if (hsv[2] < 0.55f) hsv[2] = 0.78f
            Color.HSVToColor(hsv)
        } catch (_: Throwable) {
            0xFF1DB954.toInt()
        }
    }

    private fun pushMedia(ctrl: MediaController?) {
        if (ctrl == null) {
            OatBus.music = MusicState()
            OatBus.onRefresh?.invoke()
            return
        }
        val meta = ctrl.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val pb = ctrl.playbackState
        val playing = pb?.state == PlaybackState.STATE_PLAYING
        val pos = pb?.position ?: 0L
        val prev = OatBus.music
        val pausedAt = when {
            playing -> 0L
            prev.playing && !playing -> SystemClock.elapsedRealtime()
            else -> prev.lastPausedAt
        }
        OatBus.music = MusicState(
            title = title,
            artist = artist,
            playing = playing,
            art = art,
            accent = sampleAccent(art),
            durationMs = duration,
            positionMs = pos,
            lastPausedAt = pausedAt,
            controller = ctrl
        )
        OatBus.onRefresh?.invoke()
    }

    private fun drawableToBitmap(d: Drawable?): Bitmap? {
        if (d == null) return null
        return try {
            val size = (28 * resources.displayMetrics.density).toInt().coerceAtLeast(32)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, size, size)
            d.draw(canvas)
            bmp
        } catch (_: Throwable) {
            null
        }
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
            if (!OatBus.recording) {
                OatBus.recording = true
                OatBus.recordingStart = System.currentTimeMillis()
                OatBus.onRefresh?.invoke()
            }
            return
        }

        if (sbn.isOngoing) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        if (title.isBlank() && text.isBlank()) return

        val appLabel = try {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: Throwable) {
            sbn.packageName.substringAfterLast(".")
        }

        val iconBmp = try {
            val appIcon = packageManager.getApplicationIcon(sbn.packageName)
            drawableToBitmap(appIcon)
        } catch (_: Throwable) {
            try {
                drawableToBitmap(sbn.notification.smallIcon?.loadDrawable(this))
            } catch (_: Throwable) {
                null
            }
        }

        OatBus.onNotif?.invoke(
            NotifState(
                appName = appLabel,
                title = title,
                text = text,
                icon = iconBmp,
                intent = sbn.notification.contentIntent
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (isScreenRecordNotif(sbn)) {
            OatBus.recording = false
            OatBus.onRefresh?.invoke()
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
