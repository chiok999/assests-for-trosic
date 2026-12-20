// SPDX-License-Identifier: AGPL-3.0-only
// Added/modified 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

/** NetEase YRC: [lineStart,lineDuration](absoluteWordStart,wordDuration,flags)text. */
object YrcParser {
    private val linePattern = Regex("""^\[(\d+),(\d+)](.*)$""")
    private val wordPattern = Regex("""\((\d+),(\d+),[^)]*\)""")
    fun parse(source: String): List<LyricLine> = source.lineSequence().mapNotNull { raw ->
        val match = linePattern.matchEntire(raw.trimStart('\uFEFF')) ?: return@mapNotNull null
        val start = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
        val duration = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
        require(start <= Long.MAX_VALUE - duration) { "YRC timestamp overflow" }
        val end = start + duration
        val body = match.groupValues[3]
        val marks = wordPattern.findAll(body).toList()
        val words = marks.mapIndexed { index, stamp ->
            val ws = requireNotNull(stamp.groupValues[1].toLongOrNull())
            val wd = requireNotNull(stamp.groupValues[2].toLongOrNull())
            require(ws <= Long.MAX_VALUE - wd && ws >= start && ws + wd <= end) { "YRC word outside line" }
            LyricWord(body.substring(stamp.range.last + 1, marks.getOrNull(index + 1)?.range?.first ?: body.length), ws, ws + wd)
        }
        LyricLine(start, end, if (marks.isEmpty()) body else words.joinToString("") { it.text }, words)
    }.toList().sortedBy { it.startMs }
}
