package jp.hisanet.astargazer.util

import android.content.Context

/**
 * 最適化されたマニュアルフォーカス位置 (LENS_FOCUS_DISTANCE Diopter) の保存・管理を行うシングルトン
 */
object FocusSettingsManager {
    private const val PREF_NAME = "astargazer_focus_settings"
    private const val KEY_FOCUS_DISTANCE = "manual_focus_distance"

    /** 最適フォーカス位置 (Diopter) の保存 */
    fun save(context: Context, focusDistance: Float) {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        pref.edit().putFloat(KEY_FOCUS_DISTANCE, focusDistance).apply()
    }

    /** 保存済みフォーカス位置の取得 (未設定の場合は null) */
    fun load(context: Context): Float? {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return if (pref.contains(KEY_FOCUS_DISTANCE)) {
            pref.getFloat(KEY_FOCUS_DISTANCE, 0.0f)
        } else {
            null
        }
    }

    /** フォーカス位置リセット (未設定状態に戻す) */
    fun reset(context: Context) {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        pref.edit().remove(KEY_FOCUS_DISTANCE).apply()
    }
}
