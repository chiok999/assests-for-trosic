// SPDX-License-Identifier: AGPL-3.0-only
package com.app.lyrics

object LrcParser {
    private val lineStamp = Regex("\\[(\\d+):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val wordStamp = Regex("<(\\d+):(\\d{2})(?:[.:](\\d{1,3}))?>")
    private val offsetTag = Regex("\\[offset:([+-]?\\d+)]", RegexOption.IGNORE_CASE)

    private fun timestamp(match: MatchResult): Long? {
        val minutes = match.groupValues[1].toLongOrNull() ?: return null
        val seconds = match.groupValues[2].toLongOrNull() ?: return null
        if (seconds !in 0L..59L || minutes > (Long.MAX_VALUE - 59999L) / 60000L) return null
        val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return minutes * 60000L + seconds * 1000L + fraction
    }

    fun parse(lrc: String): List<LyricLine> {
        val offset = offsetTag.find(lrc)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        data class Entry(val start: Long, val text: String, val words: List<Pair<Long, String>>, val terminal: Long?)
        val entries = buildList {
            lrc.lineSequence().forEach { raw ->
                val source = raw.trimStart('\uFEFF')
                val stamps = lineStamp.findAll(source).toList()
                if (stamps.isEmpty()) return@forEach
                val body = source.substring(stamps.last().range.last + 1)
                val markers = wordStamp.findAll(body).toList()
                val timed = markers.mapIndexedNotNull { index, marker ->
                    val start = timestamp(marker) ?: return@mapIndexedNotNull null
                    val stop = markers.getOrNull(index + 1)?.range?.first ?: body.length
                    start to body.substring(marker.range.last + 1, stop)
                }
                val text = wordStamp.replace(body, "")
                val firstStart = timestamp(stamps.first()) ?: return@forEach
                stamps.forEach { stamp ->
                    val start = timestamp(stamp) ?: return@forEach
                    // Repeated line stamps repeat the enhanced word timeline by the same delta.
                    val shift = start - firstStart
                    val shifted = timed.map { (t, word) -> t + shift + offset to word }
                    val terminal = shifted.lastOrNull()?.takeIf { it.second.isEmpty() }?.first
                    add(Entry((start + offset).coerceAtLeast(0L), text, shifted.filter { it.second.isNotEmpty() }, terminal))
                }
            }
        }.sortedBy { it.start }
        return entries.mapIndexed { index, entry ->
            val next = entries.drop(index + 1).firstOrNull { it.start > entry.start }?.start
            // Plain LRC has no last-line end; hold it until the owner supplies a duration.
            val end = maxOf(entry.start, entry.terminal ?: next ?: Long.MAX_VALUE)
            val words = entry.words.mapIndexed { wi, (start, text) ->
                val wordEnd = entry.words.getOrNull(wi + 1)?.first ?: end
                LyricWord(text, start.coerceAtLeast(0L), maxOf(start.coerceAtLeast(0L), wordEnd))
            }
            LyricLine(entry.start, end, entry.text, words)
        }
    }
}
