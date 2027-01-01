package dev.silver.burble

import android.content.Context
import org.json.JSONObject

data class WordRule(val heard: String, val replacement: String)

object CustomWordsManager {
    private const val PREFS_NAME = "burble_custom_words"
    private const val KEY_RULES = "rules_json"

    fun getRules(context: Context): List<WordRule> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = JSONObject(prefs.getString(KEY_RULES, "{}") ?: "{}")
        return json.keys().asSequence()
            .map { WordRule(it, json.optString(it, "")) }
            .filter { it.heard.isNotBlank() && it.replacement.isNotBlank() }
            .sortedBy { it.heard.lowercase() }
            .toList()
    }

    fun addOrUpdateRule(context: Context, heard: String, replacement: String) {
        val h = heard.trim().lowercase()
        val r = replacement.trim()
        if (h.isEmpty() || r.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = JSONObject(prefs.getString(KEY_RULES, "{}") ?: "{}")
        json.put(h, r)
        prefs.edit().putString(KEY_RULES, json.toString()).apply()
    }

    fun removeRule(context: Context, heard: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = JSONObject(prefs.getString(KEY_RULES, "{}") ?: "{}")
        json.remove(heard.lowercase())
        prefs.edit().putString(KEY_RULES, json.toString()).apply()
    }

    fun applyToTranscript(context: Context, transcript: String): String {
        val rules = getRules(context)
        if (rules.isEmpty() || transcript.isBlank()) return transcript
        var output = transcript
        for (rule in rules) {
            val regex = Regex("""\b${Regex.escape(rule.heard)}\b""", RegexOption.IGNORE_CASE)
            output = regex.replace(output, rule.replacement)
        }
        return output
    }
}
