package com.iptv.tester

object M3uParser {

    fun parse(text: String): List<Channel> {
        val lines = text.lines()
        val result = mutableListOf<Channel>()
        var currentName = ""
        var currentGroup = ""
        var id = 0

        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) continue

            when {
                line.startsWith("#EXTINF:") -> {
                    val commaIdx = line.lastIndexOf(',')
                    currentName = if (commaIdx >= 0) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        "Unknown"
                    }
                    val attrs = if (commaIdx >= 0) line.substring(8, commaIdx) else line.substring(8)
                    val groupMatch = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE)
                        .find(attrs)
                    currentGroup = groupMatch?.groupValues?.getOrNull(1) ?: ""
                }
                line.startsWith("#EXTGRP:") -> {
                    currentGroup = line.removePrefix("#EXTGRP:").trim()
                }
                !line.startsWith("#") && currentName.isNotEmpty() -> {
                    result.add(
                        Channel(
                            id = id++,
                            name = currentName,
                            group = currentGroup,
                            url = line
                        )
                    )
                    currentName = ""
                    currentGroup = ""
                }
            }
        }
        return result
    }

    fun toM3u(channels: List<Channel>): String {
        val sb = StringBuilder("#EXTM3U\n")
        for (ch in channels) {
            val groupAttr = if (ch.group.isNotBlank()) {
                " group-title=\"${ch.group}\""
            } else ""
            sb.append("#EXTINF:-1$groupAttr,${ch.name}\n")
            sb.append("${ch.url}\n")
        }
        return sb.toString()
    }
}
