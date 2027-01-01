package dev.silver.burble

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CustomWordRule(
    val find: String,
    val replace: String,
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
                    val find = obj.optString("find", "").trim()
                    if (find.isEmpty()) continue
                    add(
                        CustomWordRule(
                            find = find,
                            replace = obj.optString("replace", ""),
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
            val trimmedFind = rule.find.trim()
            if (trimmedFind.isEmpty()) continue
            arr.put(
                JSONObject().apply {
                    put("find", trimmedFind)
                    put("replace", rule.replace)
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
        val idx = current.indexOfFirst { it.find.equals(rule.find.trim(), ignoreCase = true) }
        if (idx >= 0) {
            current[idx] = rule
        } else {
            current.add(rule)
        }
        saveRules(current)
    }

    fun removeRule(find: String) {
        val updated = getRules().filterNot { it.find.equals(find.trim(), ignoreCase = true) }
        saveRules(updated)
    }

    fun applyToTranscript(text: String): String {
        if (text.isBlank()) return text
        val rules = getRules().filter { it.enabled && it.find.isNotBlank() }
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
                MatcherSafeReplacement.escape(rule.replace)
            }
        }
        return output.replace(Regex("[ \\t]{2,}"), " ").trim()
    }

    private fun buildPattern(rule: CustomWordRule): String {
        val escaped = Regex.escape(rule.find.trim())
        if (!rule.wholeWord) return escaped

        val trimmed = rule.find.trim()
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

        fun applyToTranscript(context: Context, text: String): String =
            CustomWordsManager(context).applyToTranscript(text)
    }
}
