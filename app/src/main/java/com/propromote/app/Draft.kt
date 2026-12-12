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
