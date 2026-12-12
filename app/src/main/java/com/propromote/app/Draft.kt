package com.propromote.app

import org.json.JSONArray
import org.json.JSONObject

internal data class Draft(
    val input: String = "", val parts: List<String> = emptyList(),
    val selected: Set<Int> = emptySet(), val instruction: String = "",
    val id: String? = null, val version: Int = 0,
    val result: Boolean = false,
    val tokens: Int? = null
) {
    fun json(): String = JSONObject().put("input",input).put("parts",JSONArray(parts))
        .put("selected",JSONArray(selected.toList())).put("instruction",instruction)
        .put("id",id).put("version",version)
        .put("result",result)
        .put("tokens",tokens).toString()

    companion object {
        fun read(raw: String): Draft {
            val o = JSONObject(raw)
            fun ints(key: String): List<Int> {
                val a = o.getJSONArray(key)
                return List(a.length()) { a.getInt(it) }
            }
            val parts = decode(o.getJSONArray("parts").toString())
            val length = parts.fullText().length
            val version = o.getInt("version")
            val result = o.getBoolean("result")
            return Draft(o.getString("input"),parts,ints("selected").filter { it in 0 until length }.toSet(),
                o.getString("instruction"),o.opt("id") as? String,version,result,
                o.opt("tokens") as? Int)
        }
    }
}

internal fun Draft.excerpt(): String {
    val source = parts.fullText()
    if (selected.isEmpty()) return source
    return buildString {
        var last = -1
        source.forEachIndexed { i, ch ->
            if (i in selected) {
                if (last >= 0 && last + 1 < i) append('\n')
                append(ch)
                last = i
            }
        }
    }.trim()
}

// Clean only the selection copy. Input and history retain the original Markdown.
internal fun cleanMarkdownTables(input: String): String {
    if ('|' !in input) return input
    val lines = input.lines()
    val output = mutableListOf<String>()
    val divider = Regex(":?-+:?")
    val pipe = Regex("""(?<!\\)\|""")
    fun cells(line: String): List<String>? {
        val text = line.trim()
        if (!pipe.containsMatchIn(text)) return null
        val fields = pipe.split(text).map { it.trim().replace("\\|", "|") }
        return fields.drop(if (fields.first().isEmpty()) 1 else 0)
            .dropLast(if (fields.last().isEmpty()) 1 else 0).ifEmpty { null }
    }
    fun List<String>.plain() = filter { it.isNotEmpty() }.joinToString(" ")
    var fence: String? = null
    var changed = false
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val text = line.trim()
        val marker = fence
        if (marker != null || text.startsWith("~~~") || text.startsWith("```")) {
            if (marker == null) fence = text.takeWhile { it == text.first() }
            else if (text.startsWith(marker) && text.all { it == marker.first() }) fence = null
            output.add(line)
            i++
            continue
        }
        val header = cells(line)
        val rule = if (header == null) null else lines.getOrNull(i + 1)?.let { cells(it) }
        val table = header != null && rule != null && header.size == rule.size &&
            rule.all { divider.matches(it) }
        if (header != null && (table || (text.startsWith('|') && text.endsWith('|') && header.size >= 2))) {
            changed = true
            if (!header.all { divider.matches(it) }) output.add(header.plain())
            i += if (table) 2 else 1
            if (table) {
                while (i < lines.size && !lines[i].trimStart().startsWith("```") &&
                    !lines[i].trimStart().startsWith("~~~")) {
                    val row = cells(lines[i]) ?: break
                    if (!row.all { divider.matches(it) }) output.add(row.plain())
                    i++
                }
            }
        } else {
            output.add(line)
            i++
        }
    }
    return if (changed) output.joinToString("\n").ifBlank { input } else input
}
