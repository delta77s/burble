package dev.silver.burble

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CustomWordRule(
    val heard: String,
    val replacement: String,
    val wholeWord: Boolean = true,
    val ignoreCase: Boolean = true,
    val enabled: Boolean = true
)

class CustomWordsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getRules(): List<CustomWordRule> {
        val raw = prefs.getString(KEY_RULES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val heard = obj.optString("heard", obj.optString("find", "")).trim()
                    if (heard.isEmpty()) continue
                    add(
                        CustomWordRule(
                            heard = heard,
                            replacement = obj.optString("replacement", obj.optString("replace", "")),
                            wholeWord = obj.optBoolean("wholeWord", true),
                            ignoreCase = obj.optBoolean("ignoreCase", true),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveRules(rules: List<CustomWordRule>) {
        val arr = JSONArray()
        for (rule in rules) {
            val trimmedHeard = rule.heard.trim()
            if (trimmedHeard.isEmpty()) continue
            arr.put(
                JSONObject().apply {
                    put("heard", trimmedHeard)
                    put("replacement", rule.replacement)
                    put("wholeWord", rule.wholeWord)
                    put("ignoreCase", rule.ignoreCase)
                    put("enabled", rule.enabled)
                }
            )
        }
        prefs.edit().putString(KEY_RULES_JSON, arr.toString()).apply()
    }

    fun addOrUpdateRule(rule: CustomWordRule) {
        val current = getRules().toMutableList()
        val idx = current.indexOfFirst { it.heard.equals(rule.heard.trim(), ignoreCase = true) }
        if (idx >= 0) {
            current[idx] = rule
        } else {
            current.add(rule)
        }
        saveRules(current)
    }

    fun addOrUpdateRule(heard: String, replacement: String) {
        addOrUpdateRule(CustomWordRule(heard = heard, replacement = replacement))
    }

    fun removeRule(heard: String) {
        val updated = getRules().filterNot { it.heard.equals(heard.trim(), ignoreCase = true) }
        saveRules(updated)
    }

    fun applyToTranscript(text: String): String {
        if (text.isBlank()) return text
        val rules = getRules().filter { it.enabled && it.heard.isNotBlank() }
        if (rules.isEmpty()) return text

        var output = text
        for (rule in rules) {
            val pattern = buildPattern(rule)
            val options = mutableSetOf<RegexOption>()
            if (rule.ignoreCase) {
                options.add(RegexOption.IGNORE_CASE)
            }
            val regex = Regex(pattern, options)
            output = regex.replace(output) {
                MatcherSafeReplacement.escape(rule.replacement)
            }
        }
        return output.replace(Regex("[ \\t]{2,}"), " ").trim()
    }

    private fun buildPattern(rule: CustomWordRule): String {
        val escaped = Regex.escape(rule.heard.trim())
        if (!rule.wholeWord) return escaped

        val trimmed = rule.heard.trim()
        val startsWord = trimmed.firstOrNull()?.let { it.isLetterOrDigit() } == true
        val endsWord = trimmed.lastOrNull()?.let { it.isLetterOrDigit() } == true

        val prefix = if (startsWord) "(?<![\\p{L}\\p{N}_])" else ""
        val suffix = if (endsWord) "(?![\\p{L}\\p{N}_])" else ""
        return "$prefix$escaped$suffix"
    }

    private object MatcherSafeReplacement {
        fun escape(replacement: String): String =
            replacement.replace("\\", "\\\\").replace("$", "\\$")
    }

    companion object {
        private const val PREFS_NAME = "burble_custom_words"
        private const val KEY_RULES_JSON = "rules_json"

        fun getRules(context: Context): List<CustomWordRule> =
            CustomWordsManager(context).getRules()

        fun addOrUpdateRule(context: Context, rule: CustomWordRule) =
            CustomWordsManager(context).addOrUpdateRule(rule)

        fun addOrUpdateRule(context: Context, heard: String, replacement: String) =
            CustomWordsManager(context).addOrUpdateRule(heard, replacement)

        fun removeRule(context: Context, heard: String) =
            CustomWordsManager(context).removeRule(heard)

        fun applyToTranscript(context: Context, text: String): String =
            CustomWordsManager(context).applyToTranscript(text)
    }
}
