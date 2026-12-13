package com.enwei.ledgerly.ui.screens

/** 更新說明拆段：以「【…】」開頭的行是段落標題，其餘非空行是條列。 */
internal fun parseNotes(notes: String): List<Pair<String, List<String>>> {
    val out = ArrayList<Pair<String, MutableList<String>>>()
    notes.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { l ->
        val h = l.trimStart('#').trim()
        if (l.startsWith("【") || l.startsWith("#")) out += h.trim('【', '】') to mutableListOf()
        else if (out.isEmpty()) { if (!l.contains("更新說明")) out += "" to mutableListOf(l) }
        else out.last().second += l.removePrefix("・").removePrefix("- ").trim()
    }
    return out.filter { it.second.isNotEmpty() || it.first.isNotBlank() }
}
