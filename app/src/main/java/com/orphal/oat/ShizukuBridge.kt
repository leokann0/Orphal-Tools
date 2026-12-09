package com.orphal.oat

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

object ShizukuBridge {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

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

    fun hasSecureSettings(ctx: Context): Boolean =
        ctx.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun request() {
        try {
            if (isRunning()) Shizuku.requestPermission(1001)
        } catch (_: Throwable) {
        }
    }

    private fun execSync(command: String): Boolean {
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
            try {
                proc.inputStream.readBytes()
                proc.errorStream.readBytes()
            } catch (_: Throwable) {
            }
            proc.waitFor() == 0
        } catch (_: Throwable) {
            false
        }
    }

    fun grantSecureSettingsAsync(ctx: Context, onDone: ((Boolean) -> Unit)? = null) {
        val appCtx = ctx.applicationContext
        worker.execute {
            val ok = execSync("pm grant ${appCtx.packageName} android.permission.WRITE_SECURE_SETTINGS")
            main.post { onDone?.invoke(ok) }
        }
    }

    fun setEssentialSpaceDisabledAsync(disable: Boolean, onDone: ((Boolean) -> Unit)? = null) {
        worker.execute {
            val cmd = if (disable) {
                "pm disable-user --user 0 com.nothing.ntessentialspace; pm disable-user --user 0 com.nothing.ntessentialrecorder"
            } else {
                "pm enable com.nothing.ntessentialspace; pm enable com.nothing.ntessentialrecorder"
            }
            val ok = execSync(cmd)
            main.post { onDone?.invoke(ok) }
        }
    }

    private fun putGlobalInt(ctx: Context, key: String, value: Int) {
        try {
            if (Settings.Global.putInt(ctx.contentResolver, key, value)) return
        } catch (_: Throwable) {
        }
        execSync("settings put global $key $value")
    }

    private fun putSecureInt(ctx: Context, key: String, value: Int) {
        try {
            if (Settings.Secure.putInt(ctx.contentResolver, key, value)) return
        } catch (_: Throwable) {
        }
        execSync("settings put secure $key $value")
    }

    private fun putSecureString(ctx: Context, key: String, value: String) {
        try {
            if (Settings.Secure.putString(ctx.contentResolver, key, value)) return
        } catch (_: Throwable) {
        }
        execSync("settings put secure $key "$value"")
    }

    fun applyTweaksAsync(ctx: Context, onDone: (() -> Unit)? = null) {
        val appCtx = ctx.applicationContext
        val hideHu = Prefs.hideHeadsUp(appCtx)
        val hideNi = Prefs.hideNotifIcons(appCtx)
        val combNet = Prefs.combineNet(appCtx)

        worker.execute {
            putGlobalInt(appCtx, "heads_up_notifications_enabled", if (hideHu) 0 else 1)

            val showIcons = if (hideNi) 0 else 1
            putSecureInt(appCtx, "status_bar_show_notification_icon", showIcons)
            execSync("settings put system status_bar_show_notification_icon $showIcons")

            val currentRaw = try {
                Settings.Secure.getString(appCtx.contentResolver, "icon_blacklist") ?: ""
            } catch (_: Throwable) {
                ""
            }
            val items = currentRaw
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            if (combNet) {
                items.add("wifi")
                items.add("mobile")
            } else {
                items.remove("wifi")
                items.remove("mobile")
            }

            if (hideNi) {
                items.add("notification")
            } else {
                items.remove("notification")
            }

            putSecureString(appCtx, "icon_blacklist", items.joinToString(","))
            main.post { onDone?.invoke() }
        }
    }
}
