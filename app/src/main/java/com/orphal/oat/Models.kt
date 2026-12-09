package com.orphal.oat

import android.app.PendingIntent
import android.graphics.Bitmap
import android.media.session.MediaController

data class MusicState(
    val title: String = "",
    val artist: String = "",
    val playing: Boolean = false,
    val art: Bitmap? = null,
    val accent: Int = 0xFF1DB954.toInt(),
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val lastPausedAt: Long = 0L,
    val controller: MediaController? = null
)

data class NotifState(
    val appName: String,
    val title: String,
    val text: String,
    val icon: Bitmap?,
    val intent: PendingIntent?
)

object OatBus {
    @Volatile var music: MusicState = MusicState()
    @Volatile var recording: Boolean = false
    @Volatile var recordingStart: Long = 0L
    @Volatile var torchOn: Boolean = false
    @Volatile var capturingKey: Boolean = false
    @Volatile var screenOn: Boolean = true

    var onRefresh: (() -> Unit)? = null
    var onNotif: ((NotifState) -> Unit)? = null
    var onSystemEvent: ((String, Int) -> Unit)? = null
    var onSidePulse: ((String) -> Unit)? = null
    var onKeyCaptured: ((Int, Int) -> Unit)? = null
    var onConfigChanged: (() -> Unit)? = null
}
