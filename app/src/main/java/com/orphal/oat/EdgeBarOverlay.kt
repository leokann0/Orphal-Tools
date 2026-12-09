package com.orphal.oat

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

class EdgeBarOverlay(private val service: OatAccessibilityService) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var handleView: View? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var dockView: LinearLayout? = null
    private var dockParams: WindowManager.LayoutParams? = null
    private var open = false

    private val autoCloseTask = Runnable { closeDock() }

    private fun dp(v: Int): Int = (v * service.resources.displayMetrics.density).toInt()

    fun attach() {
        createHandle()
        createDock()
        refresh()
    }

    fun detach() {
        mainHandler.removeCallbacksAndMessages(null)
        removeSafe(handleView)
        removeSafe(dockView)
        handleView = null
        dockView = null
    }

    private fun removeSafe(v: View?) {
        if (v != null && v.isAttachedToWindow) {
            try {
                wm.removeViewImmediate(v)
            } catch (_: Throwable) {
            }
        }
    }

    private fun createHandle() {
        val h = View(service).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(Color.WHITE)
            }
            setOnClickListener {
                service.vibrateTap()
                if (open) closeDock() else openDock()
            }
        }

        val params = WindowManager.LayoutParams(
            dp(6),
            dp(68),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or if (Prefs.edgeBarRight(service)) Gravity.END else Gravity.START
            x = dp(2)
            y = dp(Prefs.edgeBarY(service))
        }

        wm.addView(h, params)
        handleView = h
        handleParams = params
    }

    private fun createDock() {
        val dock = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#E8101014"))
                setStroke(dp(1), Color.parseColor("#3AFFFFFF"))
            }
            visibility = View.GONE
        }

        dock.addView(dockBtn("LICHT") { service.runActionByIndex(4) })
        dock.addView(dockBtn("TON") { service.runActionByIndex(0) })
        dock.addView(dockBtn("SHOT") { service.runActionByIndex(2) })
        dock.addView(dockBtn("KAM") { service.runActionByIndex(3) })
        dock.addView(dockBtn("LOCK") { service.runActionByIndex(9) })
        dock.addView(dockBtn("X") { closeDock() })

        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or if (Prefs.edgeBarRight(service)) Gravity.END else Gravity.START
            x = dp(12)
            y = dp(Prefs.edgeBarY(service))
        }

        wm.addView(dock, params)
        dockView = dock
        dockParams = params
    }

    private fun dockBtn(label: String, onClick: () -> Unit): TextView =
        TextView(service).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#24242A"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(54), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(3)
                bottomMargin = dp(3)
            }
            setOnClickListener {
                service.vibrateTap()
                closeDock()
                onClick()
            }
        }

    private fun openDock() {
        val d = dockView ?: return
        open = true
        mainHandler.removeCallbacks(autoCloseTask)
        val startX = if (Prefs.edgeBarRight(service)) dp(90).toFloat() else -dp(90).toFloat()
        d.translationX = startX
        d.visibility = View.VISIBLE
        SpringAnimation(d, DynamicAnimation.TRANSLATION_X, 0f).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            start()
        }
        mainHandler.postDelayed(autoCloseTask, 4500L)
    }

    private fun closeDock() {
        val d = dockView ?: return
        if (!open) return
        open = false
        mainHandler.removeCallbacks(autoCloseTask)
        val endX = if (Prefs.edgeBarRight(service)) dp(90).toFloat() else -dp(90).toFloat()
        SpringAnimation(d, DynamicAnimation.TRANSLATION_X, endX).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM
            spring.dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
            addEndListener { _, _, _, _ -> d.visibility = View.GONE }
            start()
        }
    }

    fun refresh() {
        mainHandler.post {
            val h = handleView ?: return@post
            val hp = handleParams ?: return@post
            val d = dockView ?: return@post
            val dpParams = dockParams ?: return@post

            if (!Prefs.edgeBarEnabled(service) || !Prefs.enabled(service)) {
                h.visibility = View.GONE
                d.visibility = View.GONE
                open = false
                return@post
            }

            val grav = Gravity.CENTER_VERTICAL or if (Prefs.edgeBarRight(service)) Gravity.END else Gravity.START
            hp.gravity = grav
            hp.y = dp(Prefs.edgeBarY(service))
            h.alpha = (Prefs.edgeBarAlpha(service).coerceIn(15, 100)) / 100f
            h.visibility = View.VISIBLE
            if (h.isAttachedToWindow) wm.updateViewLayout(h, hp)

            dpParams.gravity = grav
            dpParams.y = dp(Prefs.edgeBarY(service))
            if (d.isAttachedToWindow) wm.updateViewLayout(d, dpParams)
        }
    }
}
