package com.orphal.oat

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "oat_cfg"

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

    fun musicVisualizer(ctx: Context) = sp(ctx).getBoolean("music_vis", true)
    fun setMusicVisualizer(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("music_vis", v).apply()

    fun musicAutoExpand(ctx: Context) = sp(ctx).getBoolean("music_auto", false)
    fun setMusicAutoExpand(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("music_auto", v).apply()

    fun musicDynamicTint(ctx: Context) = sp(ctx).getBoolean("music_tint", true)
    fun setMusicDynamicTint(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("music_tint", v).apply()

    fun musicPauseHoldSec(ctx: Context) = sp(ctx).getInt("music_hold", 15)
    fun setMusicPauseHoldSec(ctx: Context, v: Int) = sp(ctx).edit().putInt("music_hold", v).apply()

    fun themePreset(ctx: Context) = sp(ctx).getInt("theme_preset", 1)
    fun setThemePreset(ctx: Context, v: Int) = sp(ctx).edit().putInt("theme_preset", v).apply()

    fun accentColor(ctx: Context) = sp(ctx).getInt("accent_color", 0xFFD71921.toInt())
    fun setAccentColor(ctx: Context, v: Int) = sp(ctx).edit().putInt("accent_color", v).apply()

    fun bubbleRadius(ctx: Context) = sp(ctx).getInt("b_radius", 24)
    fun setBubbleRadius(ctx: Context, v: Int) = sp(ctx).edit().putInt("b_radius", v).apply()

    fun bubbleOpacity(ctx: Context) = sp(ctx).getInt("b_alpha", 92)
    fun setBubbleOpacity(ctx: Context, v: Int) = sp(ctx).edit().putInt("b_alpha", v).apply()

    fun bubbleBorderDp(ctx: Context) = sp(ctx).getInt("b_border", 1)
    fun setBubbleBorderDp(ctx: Context, v: Int) = sp(ctx).edit().putInt("b_border", v).apply()

    fun notifTimeoutSec(ctx: Context) = sp(ctx).getInt("n_timeout", 4)
    fun setNotifTimeoutSec(ctx: Context, v: Int) = sp(ctx).edit().putInt("n_timeout", v).apply()

    fun notifAutoExpand(ctx: Context) = sp(ctx).getBoolean("n_auto_exp", true)
    fun setNotifAutoExpand(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("n_auto_exp", v).apply()

    fun notifShowIcon(ctx: Context) = sp(ctx).getBoolean("n_icon", true)
    fun setNotifShowIcon(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("n_icon", v).apply()

    fun notifShowPreview(ctx: Context) = sp(ctx).getBoolean("n_preview", true)
    fun setNotifShowPreview(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("n_preview", v).apply()

    fun springPreset(ctx: Context) = sp(ctx).getInt("spring_feel", 1)
    fun setSpringPreset(ctx: Context, v: Int) = sp(ctx).edit().putInt("spring_feel", v).apply()

    fun haptics(ctx: Context) = sp(ctx).getBoolean("haptics", true)
    fun setHaptics(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("haptics", v).apply()

    fun idleMode(ctx: Context) = sp(ctx).getInt("idle_mode", 0)
    fun setIdleMode(ctx: Context, v: Int) = sp(ctx).edit().putInt("idle_mode", v).apply()

    fun calibrateMode(ctx: Context) = sp(ctx).getBoolean("cal_mode", false)
    fun setCalibrateMode(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("cal_mode", v).apply()

    fun offsetY(ctx: Context) = sp(ctx).getInt("off_y", 8)
    fun setOffsetY(ctx: Context, v: Int) = sp(ctx).edit().putInt("off_y", v).apply()

    fun offsetX(ctx: Context) = sp(ctx).getInt("off_x", 0)
    fun setOffsetX(ctx: Context, v: Int) = sp(ctx).edit().putInt("off_x", v).apply()

    fun pillWidth(ctx: Context) = sp(ctx).getInt("p_w", 164)
    fun setPillWidth(ctx: Context, v: Int) = sp(ctx).edit().putInt("p_w", v).apply()

    fun pillHeight(ctx: Context) = sp(ctx).getInt("p_h", 34)
    fun setPillHeight(ctx: Context, v: Int) = sp(ctx).edit().putInt("p_h", v).apply()

    fun expandedWidth(ctx: Context) = sp(ctx).getInt("exp_w", 324)
    fun setExpandedWidth(ctx: Context, v: Int) = sp(ctx).edit().putInt("exp_w", v).apply()

    fun hideHeadsUp(ctx: Context) = sp(ctx).getBoolean("hide_hu", false)
    fun setHideHeadsUp(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("hide_hu", v).apply()

    fun hideNotifIcons(ctx: Context) = sp(ctx).getBoolean("hide_ni", false)
    fun setHideNotifIcons(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("hide_ni", v).apply()

    fun combineNet(ctx: Context) = sp(ctx).getBoolean("comb_net", false)
    fun setCombineNet(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("comb_net", v).apply()

    fun netStyle(ctx: Context) = sp(ctx).getInt("net_style", 0)
    fun setNetStyle(ctx: Context, v: Int) = sp(ctx).edit().putInt("net_style", v).apply()

    fun netOffsetX(ctx: Context) = sp(ctx).getInt("net_x", 54)
    fun setNetOffsetX(ctx: Context, v: Int) = sp(ctx).edit().putInt("net_x", v).apply()

    fun netOffsetY(ctx: Context) = sp(ctx).getInt("net_y", 11)
    fun setNetOffsetY(ctx: Context, v: Int) = sp(ctx).edit().putInt("net_y", v).apply()

    fun netTextSize(ctx: Context) = sp(ctx).getInt("net_sz", 10)
    fun setNetTextSize(ctx: Context, v: Int) = sp(ctx).edit().putInt("net_sz", v).apply()

    fun nothingBtn(ctx: Context) = sp(ctx).getBoolean("n_btn", true)
    fun setNothingBtn(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("n_btn", v).apply()

    fun keyCode(ctx: Context) = sp(ctx).getInt("n_kc", 0)
    fun scanCode(ctx: Context) = sp(ctx).getInt("n_sc", 0)
    fun setKey(ctx: Context, kc: Int, sc: Int) =
        sp(ctx).edit().putInt("n_kc", kc).putInt("n_sc", sc).apply()

    fun sideRight(ctx: Context) = sp(ctx).getBoolean("side_r", true)
    fun setSideRight(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("side_r", v).apply()

    fun sideOffsetY(ctx: Context) = sp(ctx).getInt("side_y", 40)
    fun setSideOffsetY(ctx: Context, v: Int) = sp(ctx).edit().putInt("side_y", v).apply()

    fun actSingle(ctx: Context) = sp(ctx).getInt("act_1", 0)
    fun setActSingle(ctx: Context, v: Int) = sp(ctx).edit().putInt("act_1", v).apply()

    fun actDouble(ctx: Context) = sp(ctx).getInt("act_2", 2)
    fun setActDouble(ctx: Context, v: Int) = sp(ctx).edit().putInt("act_2", v).apply()

    fun actLong(ctx: Context) = sp(ctx).getInt("act_3", 3)
    fun setActLong(ctx: Context, v: Int) = sp(ctx).edit().putInt("act_3", v).apply()

    fun edgeBarEnabled(ctx: Context) = sp(ctx).getBoolean("ebar_on", false)
    fun setEdgeBarEnabled(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("ebar_on", v).apply()

    fun edgeBarRight(ctx: Context) = sp(ctx).getBoolean("ebar_r", true)
    fun setEdgeBarRight(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("ebar_r", v).apply()

    fun edgeBarY(ctx: Context) = sp(ctx).getInt("ebar_y", 0)
    fun setEdgeBarY(ctx: Context, v: Int) = sp(ctx).edit().putInt("ebar_y", v).apply()

    fun edgeBarAlpha(ctx: Context) = sp(ctx).getInt("ebar_a", 55)
    fun setEdgeBarAlpha(ctx: Context, v: Int) = sp(ctx).edit().putInt("ebar_a", v).apply()
}
