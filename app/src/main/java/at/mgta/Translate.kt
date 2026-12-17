package at.mgta

import org.json.JSONObject

private const val SEP = " · "

/** Offline German texts from data/translations/de.json; same rules and lookup as tools/translations.py. */
class Translations(data: JSONObject) {
    private val strings = data.getJSONObject("strings").let { s -> s.keys().asSequence().associateWith(s::getString) }
    private val patterns = data.optJSONArray("patterns")?.objects().orEmpty()
        .map { Regex(it.getString("source")) to it.getString("de") }
    val rules = data.getJSONArray("rules").objects()

    fun de(text: String): String? = strings[text] ?: patterns.firstNotNullOfOrNull { (regex, template) ->
        regex.matchEntire(text)?.groupValues?.drop(1)?.foldIndexed(template) { i, out, g -> out.replace("{${i + 1}}", g) }
    }

    /** Adds `<field>De` next to every translated source field; originals stay untouched. */
    fun apply(entries: List<Entry>): List<Entry> = entries.map { e ->
        val rules = rules.filter { e.id.startsWith(it.getString("prefix")) }
        if (rules.isEmpty()) return@map e
        val data = JSONObject(e.payload)
        var title = e.title
        val added = mutableListOf<String>()
        for (rule in rules) {
            val field = rule.getString("field")
            when (rule.optString("mode", "text")) {
                "objectives" -> data.optJSONArray(field)?.objects()?.forEach { o ->
                    de(o.getString("text"))?.let { o.put("textDe", it); added += it }
                }
                "lines" -> data.value(field)?.let { value ->
                    val lines = value.split("\n").map { line ->
                        val label = line.substringBefore(SEP, "")
                        val text = line.substringAfter(SEP)
                        de(text)?.let { if (label.isEmpty()) it else label + SEP + it }
                    }
                    if (lines.all { it != null }) lines.joinToString("\n").let { data.put(field + "De", it); added += it }
                }
                else -> data.value(field)?.let(::de)?.let {
                    data.put(field + "De", it)
                    added += it
                    if (rule.optBoolean("title")) title = it
                }
            }
        }
        if (added.isEmpty()) e
        else e.copy(title = title, payload = data.toString(), search = e.search + " " + added.joinToString(" ").lowercase())
    }
}

/** German text where a translation exists, otherwise the original. */
fun JSONObject.de(key: String) = value(key + "De") ?: value(key)

/** Original source texts that have a German translation, for the source view. */
fun JSONObject.originals(): List<Pair<String, String>> = buildList {
    for (key in keys()) if (key.endsWith("De") && key != "groupDe") {
        val base = key.removeSuffix("De")
        value(base)?.takeIf { it != value(key) }?.let { add(base to it) }
    }
    optJSONArray("objectives")?.objects()?.forEach { o -> if (o.has("textDe")) add("objectives" to o.getString("text")) }
}
