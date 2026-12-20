package com.agon.app.data

import kotlin.math.roundToLong

/**
 * Parses Enhanced word-by-word LRC, standard LRC, AMLL/Apple Music TTML,
 * and plain text lyrics into AMLL LyricLine structures.
 */
object LyricParser {

    private val LINE_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val WORD_TAG_REGEX = Regex("""<(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?>([^<]*)""")
    private val META_TAG_REGEX = Regex("""^\[(ti|ar|al|by|offset|re|ve):(.*)]$""", RegexOption.IGNORE_CASE)
    private val TTML_TIME_REGEX = Regex("""(?:(\d+):)?(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?""")
    private val TTML_P_REGEX = Regex("""<p\b([^>]*)>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val TTML_SPAN_REGEX = Regex("""<span\b([^>]*)>(.*?)</span>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val TTML_ATTR_REGEX = Regex("""([\w:.-]+)\s*=\s*"([^"]*)"""")

    data class ParseResult(
        val title: String?,
        val artist: String?,
        val album: String?,
        val lines: List<LyricLine>,
        val formatLabel: String,
    )

    fun parse(rawInput: String): ParseResult {
        val text = rawInput.trim()
        if (text.isEmpty()) {
            return ParseResult(null, null, null, emptyList(), "Empty")
        }

        return when {
            text.contains("<tt", ignoreCase = true) || text.contains("<p ", ignoreCase = true) && text.contains("begin=", ignoreCase = true) -> {
                parseTtml(text)
            }
            LINE_TAG_REGEX.containsMatchIn(text) -> {
                parseLrc(text)
            }
            else -> {
                parsePlainText(text)
            }
        }
    }

    private fun parseLrc(text: String): ParseResult {
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var offsetMs = 0L
        var hasWordTags = false

        val rawEntries = mutableListOf<Pair<Long, String>>()

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val metaMatch = META_TAG_REGEX.matchEntire(line)
            if (metaMatch != null) {
                val key = metaMatch.groupValues[1].lowercase()
                val value = metaMatch.groupValues[2].trim()
                when (key) {
                    "ti" -> if (value.isNotEmpty()) title = value
                    "ar" -> if (value.isNotEmpty()) artist = value
                    "al" -> if (value.isNotEmpty()) album = value
                    "offset" -> offsetMs = value.toLongOrNull() ?: 0L
                }
                continue
            }

            val tagMatches = LINE_TAG_REGEX.findAll(line).toList()
            if (tagMatches.isEmpty()) continue

            val contentStart = tagMatches.last().range.last + 1
            val content = line.substring(contentStart).trim()
            if (content.isEmpty()) continue

            for (match in tagMatches) {
                val ts = parseTimestamp(
                    match.groupValues[1],
                    match.groupValues[2],
                    match.groupValues[3],
                ) + offsetMs
                rawEntries.add(maxOf(0L, ts) to content)
            }
        }

        rawEntries.sortBy { it.first }

        // Group same-timestamp lines so second line becomes translation/romanization
        val merged = mutableListOf<Triple<Long, String, List<String>>>()
        for ((ts, content) in rawEntries) {
            val last = merged.lastOrNull()
            if (last != null && kotlin.math.abs(last.first - ts) <= 20L) {
                merged[merged.lastIndex] = last.copy(third = last.third + content)
            } else {
                merged.add(Triple(ts, content, emptyList()))
            }
        }

        val lines = merged.mapIndexed { index, (startMs, content, extras) ->
            val nextStart = merged.getOrNull(index + 1)?.first ?: (startMs + 4200L)
            val fallbackEnd = maxOf(startMs + 800L, minOf(nextStart, startMs + 7000L))

            val isDuet = content.startsWith("[duet]", ignoreCase = true) || content.startsWith("v2:")
            val isBg = content.startsWith("[bg]", ignoreCase = true)
            val cleanContent = content
                .removePrefix("[duet]")
                .removePrefix("[DUET]")
                .removePrefix("[bg]")
                .removePrefix("[BG]")
                .removePrefix("v2:")
                .trim()

            val wordMatches = WORD_TAG_REGEX.findAll(cleanContent).toList()
            val words = if (wordMatches.isNotEmpty()) {
                hasWordTags = true
                wordMatches.mapIndexedNotNull { wIdx, wm ->
                    val wStart = maxOf(
                        startMs,
                        parseTimestamp(wm.groupValues[1], wm.groupValues[2], wm.groupValues[3]) + offsetMs,
                    )
                    val wEnd = if (wIdx + 1 < wordMatches.size) {
                        val nextWm = wordMatches[wIdx + 1]
                        maxOf(
                            wStart + 80L,
                            parseTimestamp(nextWm.groupValues[1], nextWm.groupValues[2], nextWm.groupValues[3]) + offsetMs,
                        )
                    } else {
                        maxOf(wStart + 300L, fallbackEnd)
                    }
                    val token = wm.groupValues[4]
                    if (token.isEmpty()) null else LyricWord(wStart, wEnd, token)
                }
            } else {
                splitIntoTimedWords(cleanContent, startMs, fallbackEnd)
            }

            val endMs = words.lastOrNull()?.endTime ?: fallbackEnd
            LyricLine(
                words = words,
                translatedLyric = extras.getOrNull(0) ?: "",
                romanLyric = extras.getOrNull(1) ?: "",
                startTime = startMs,
                endTime = maxOf(startMs + 400L, endMs),
                isBG = isBg,
                isDuet = isDuet,
            )
        }

        return ParseResult(
            title = title,
            artist = artist,
            album = album,
            lines = lines,
            formatLabel = if (hasWordTags) "Enhanced LRC" else "LRC",
        )
    }

    private fun parseTtml(text: String): ParseResult {
        val lines = mutableListOf<LyricLine>()

        for (pMatch in TTML_P_REGEX.findAll(text)) {
            val attrs = parseAttrs(pMatch.groupValues[1])
            val body = pMatch.groupValues[2]
            val pBegin = attrs["begin"]?.let { parseTtmlTime(it) } ?: continue
            val pEnd = attrs["end"]?.let { parseTtmlTime(it) } ?: (pBegin + 4000L)
            val agent = attrs["ttm:agent"] ?: ""
            val isDuet = agent.contains("v2", ignoreCase = true) || agent.contains("2")
            val isBgRole = attrs["ttm:role"]?.equals("x-bg", ignoreCase = true) == true

            val words = mutableListOf<LyricWord>()
            var translation = ""
            var roman = ""
            val bgWords = mutableListOf<LyricWord>()

            val spans = TTML_SPAN_REGEX.findAll(body).toList()
            if (spans.isNotEmpty()) {
                for (span in spans) {
                    val sAttrs = parseAttrs(span.groupValues[1])
                    val role = sAttrs["ttm:role"]?.lowercase() ?: ""
                    val rawSpanText = decodeEntities(stripTags(span.groupValues[2]))

                    when (role) {
                        "x-translation" -> translation = rawSpanText.trim()
                        "x-roman" -> roman = rawSpanText.trim()
                        "x-bg" -> {
                            val subSpans = TTML_SPAN_REGEX.findAll(span.groupValues[2]).toList()
                            if (subSpans.isNotEmpty()) {
                                for (sub in subSpans) {
                                    val subAttrs = parseAttrs(sub.groupValues[1])
                                    val bStart = subAttrs["begin"]?.let { parseTtmlTime(it) } ?: pBegin
                                    val bEnd = subAttrs["end"]?.let { parseTtmlTime(it) } ?: pEnd
                                    val wText = decodeEntities(stripTags(sub.groupValues[2]))
                                    if (wText.isNotEmpty()) {
                                        bgWords.add(LyricWord(bStart, maxOf(bStart + 60L, bEnd), wText))
                                    }
                                }
                            } else {
                                bgWords.addAll(splitIntoTimedWords(rawSpanText.trim(), pBegin, pEnd))
                            }
                        }
                        else -> {
                            val sBegin = sAttrs["begin"]?.let { parseTtmlTime(it) }
                            val sEnd = sAttrs["end"]?.let { parseTtmlTime(it) }
                            if (sBegin != null && sEnd != null && rawSpanText.isNotEmpty()) {
                                words.add(LyricWord(sBegin, maxOf(sBegin + 60L, sEnd), rawSpanText))
                            } else if (rawSpanText.isNotBlank()) {
                                words.addAll(splitIntoTimedWords(rawSpanText, pBegin, pEnd))
                            }
                        }
                    }
                }
            } else {
                val plain = decodeEntities(stripTags(body)).trim()
                if (plain.isNotEmpty()) {
                    words.addAll(splitIntoTimedWords(plain, pBegin, pEnd))
                }
            }

            if (words.isNotEmpty()) {
                lines.add(
                    LyricLine(
                        words = words,
                        translatedLyric = translation,
                        romanLyric = roman,
                        startTime = pBegin,
                        endTime = maxOf(pBegin + 300L, pEnd),
                        isBG = isBgRole,
                        isDuet = isDuet,
                    ),
                )
            }
            if (bgWords.isNotEmpty()) {
                lines.add(
                    LyricLine(
                        words = bgWords,
                        startTime = bgWords.first().startTime,
                        endTime = bgWords.last().endTime,
                        isBG = true,
                        isDuet = isDuet,
                    ),
                )
            }
        }

        return ParseResult(
            title = null,
            artist = null,
            album = null,
            lines = lines.sortedBy { it.startTime },
            formatLabel = "TTML",
        )
    }

    private fun parsePlainText(text: String): ParseResult {
        val rawLines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        var cursor = 2000L
        val lines = rawLines.map { line ->
            val duration = (2200L + line.length * 70L).coerceIn(2400L, 5600L)
            val end = cursor + duration
            val words = splitIntoTimedWords(line, cursor, end)
            val built = LyricLine(
                words = words,
                startTime = cursor,
                endTime = end,
            )
            cursor = end + 350L
            built
        }
        return ParseResult(null, null, null, lines, "Plain Text")
    }

    private fun splitIntoTimedWords(text: String, startMs: Long, endMs: Long): List<LyricWord> {
        val tokens = if (text.contains(' ')) {
            val parts = text.split(Regex("""\s+""")).filter { it.isNotEmpty() }
            parts.mapIndexed { idx, part -> if (idx < parts.lastIndex) "$part " else part }
        } else {
            text.map { it.toString() }
        }
        if (tokens.isEmpty()) return emptyList()
        val totalDuration = maxOf(400L, endMs - startMs)
        val totalWeight = tokens.sumOf { maxOf(1, it.trim().length) }.toFloat()
        var current = startMs.toFloat()
        return tokens.mapIndexed { idx, tok ->
            val weight = maxOf(1, tok.trim().length) / totalWeight
            val tokStart = current.roundToLong()
            current += totalDuration * weight
            val tokEnd = if (idx == tokens.lastIndex) endMs else maxOf(tokStart + 60L, current.roundToLong())
            LyricWord(tokStart, tokEnd, tok)
        }
    }

    private fun parseTimestamp(minStr: String, secStr: String, fracStr: String): Long {
        val mins = minStr.toLongOrNull() ?: 0L
        val secs = secStr.toLongOrNull() ?: 0L
        val millis = when (fracStr.length) {
            0 -> 0L
            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
            else -> fracStr.take(3).toLongOrNull() ?: 0L
        }
        return mins * 60_000L + secs * 1_000L + millis
    }

    private fun parseTtmlTime(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.endsWith("ms")) {
            return trimmed.removeSuffix("ms").toFloatOrNull()?.roundToLong()
        }
        if (trimmed.endsWith("s")) {
            return trimmed.removeSuffix("s").toFloatOrNull()?.let { (it * 1000f).roundToLong() }
        }
        val match = TTML_TIME_REGEX.matchEntire(trimmed) ?: return null
        val hours = match.groupValues[1].toLongOrNull() ?: 0L
        val mins = match.groupValues[2].toLongOrNull() ?: 0L
        val secs = match.groupValues[3].toLongOrNull() ?: 0L
        val frac = match.groupValues[4]
        val millis = when (frac.length) {
            0 -> 0L
            1 -> (frac.toLongOrNull() ?: 0L) * 100L
            2 -> (frac.toLongOrNull() ?: 0L) * 10L
            else -> frac.take(3).toLongOrNull() ?: 0L
        }
        return hours * 3_600_000L + mins * 60_000L + secs * 1_000L + millis
    }

    private fun parseAttrs(attrString: String): Map<String, String> =
        TTML_ATTR_REGEX.findAll(attrString).associate { it.groupValues[1].lowercase() to it.groupValues[2] }

    private fun stripTags(input: String): String =
        input.replace(Regex("<[^>]+>"), "")

    private fun decodeEntities(input: String): String =
        input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
}
