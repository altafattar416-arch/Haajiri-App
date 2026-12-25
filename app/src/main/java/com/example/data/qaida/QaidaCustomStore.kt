package com.example.data.qaida

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Isolated local storage for the teacher's custom typed Qaida cards.
 * Uses its own SharedPreferences file so it NEVER touches student, attendance, fee, or cloud data.
 */
object QaidaCustomStore {
    private const val PREFS_NAME = "haajiri_qaida_custom_cards_v1"
    private const val KEY_CARDS = "cards_json"
    private const val KEY_LAST_TAKHTI = "last_takhti_number"
    private const val KEY_HIDE_HINTS = "hide_hints_enabled"

    fun loadLastTakhti(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_LAST_TAKHTI, -1)

    fun saveLastTakhti(context: Context, takhtiNumber: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_TAKHTI, takhtiNumber)
            .apply()
    }

    fun loadHideHints(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HIDE_HINTS, false)

    fun saveHideHints(context: Context, hide: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HIDE_HINTS, hide)
            .apply()
    }

    fun load(context: Context): List<QaidaCardItem> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CARDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val partsArr = obj.optJSONArray("parts")
                val parts = if (partsArr != null) {
                    List(partsArr.length()) { p -> partsArr.getString(p) }
                } else {
                    emptyList()
                }
                QaidaCardItem(
                    id = obj.optString("id", "custom_$i"),
                    arabic = obj.optString("arabic", ""),
                    soundRoman = obj.optString("soundRoman", "Custom"),
                    groupTag = "Custom",
                    ruleLabel = obj.optString("ruleLabel", "Ustad Board"),
                    parts = parts,
                    hijje = obj.optString("hijje", ""),
                    ijra = obj.optString("ijra", ""),
                    colorTone = i % 6
                )
            }.filter { it.arabic.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun saveAll(context: Context, cards: List<QaidaCardItem>) {
        val arr = JSONArray()
        cards.forEach { card ->
            val partsArr = JSONArray()
            card.parts.forEach { partsArr.put(it) }
            arr.put(
                JSONObject().apply {
                    put("id", card.id)
                    put("arabic", card.arabic)
                    put("soundRoman", card.soundRoman)
                    put("ruleLabel", card.ruleLabel)
                    put("parts", partsArr)
                    put("hijje", card.hijje)
                    put("ijra", card.ijra)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CARDS, arr.toString())
            .apply()
    }
}
