// SPDX-License-Identifier: AGPL-3.0-only
// Added/modified 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource

/** Parallel timed containers/p/span, clock/offset/frame/tick times, inline lyric roles.
 * Sequential containers and non-media time bases fail explicitly. Not a full TTML engine. */
object TtmlParser {
    private data class Range(val start: Long, val end: Long)
    private data class Rates(val frame: Double, val tick: Double)
    private fun Element.attr(local: String): String {
        for (i in 0 until attributes.length) {
            val a = attributes.item(i)
            if ((a.localName ?: a.nodeName.substringAfter(':')) == local) return a.nodeValue
        }
        return ""
    }
    private fun Element.tag() = localName ?: tagName.substringAfter(':')
    private fun role(e: Element) = e.attr("role").lowercase()
    private fun children(e: Element): List<Element> = (0 until e.childNodes.length)
        .map { e.childNodes.item(it) }.filterIsInstance<Element>()
    private fun time(value: String, rates: Rates): Long {
        val v = value.trim(); val parts = v.split(':')
        val seconds = if (parts.size in 3..4) {
            val hours = parts[0].toDouble(); val minutes = parts[1].toDouble(); val secs = parts[2].toDouble()
            require(hours >= 0 && minutes >= 0 && minutes < 60 && secs >= 0 && secs < 60)
            hours * 3600 + minutes * 60 + secs + if (parts.size == 4) {
                require(!parts[3].contains('.')) { "Subframe clocks unsupported" }
                parts[3].toDouble() / rates.frame
            } else 0.0
        } else {
            val m = Regex("""^(\d+(?:\.\d+)?)(h|m|s|ms|f|t)$""").matchEntire(v) ?: error("Unsupported TTML time: $v")
            m.groupValues[1].toDouble() * when (m.groupValues[2]) {
                "h" -> 3600.0; "m" -> 60.0; "ms" -> 0.001; "f" -> 1.0 / rates.frame; "t" -> 1.0 / rates.tick; else -> 1.0
            }
        }
        require(seconds.isFinite() && seconds >= 0 && seconds * 1000 < Long.MAX_VALUE.toDouble())
        return kotlin.math.round(seconds * 1000).toLong()
    }
    private fun plus(a: Long, b: Long): Long { require(a <= Long.MAX_VALUE - b); return a + b }
    private fun range(e: Element, parent: Range, rates: Rates): Range {
        require(e.attr("timeContainer") != "seq") { "Sequential TTML unsupported" }
        val start = plus(parent.start, e.attr("begin").takeIf { it.isNotEmpty() }?.let { time(it, rates) } ?: 0L)
        var end = parent.end
        e.attr("end").takeIf { it.isNotEmpty() }?.let { end = minOf(end, plus(parent.start, time(it, rates))) }
        e.attr("dur").takeIf { it.isNotEmpty() }?.let { end = minOf(end, plus(start, time(it, rates))) }
        require(end >= start) { "TTML end precedes begin" }
        return Range(start, end)
    }
    fun parse(xml: String): List<LyricLine> {
        require(xml.length <= 4_000_000) { "TTML too large" }
        require(!Regex("""<!\s*(DOCTYPE|ENTITY)""", RegexOption.IGNORE_CASE).containsMatchIn(xml)) { "DTD/entities forbidden" }
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true; isExpandEntityReferences = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val builder = factory.newDocumentBuilder()
        builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
        val root = builder.parse(InputSource(StringReader(xml))).documentElement
        require(root.tag() == "tt")
        require(root.attr("timeBase") in setOf("", "media")) { "Only media time base supported" }
        val mul = root.attr("frameRateMultiplier").ifEmpty { "1 1" }.trim().split(Regex("""\s+"""))
        require(mul.size == 2)
        val frame = root.attr("frameRate").ifEmpty { "30" }.toDouble() * mul[0].toDouble() / mul[1].toDouble()
        val tick = root.attr("tickRate").takeIf { it.isNotEmpty() }?.toDouble()
            ?: if (root.attr("frameRate").isNotEmpty()) frame * root.attr("subFrameRate").ifEmpty { "1" }.toDouble() else 1.0
        require(frame.isFinite() && tick.isFinite() && frame > 0 && tick > 0)
        val rates = Rates(frame, tick)
        fun line(element: Element, bounds: Range, nesting: Int = 0): LyricLine {
            require(nesting <= 64) { "TTML nesting limit" }
            val text = StringBuilder(); val words = mutableListOf<LyricWord>()
            val translations = mutableListOf<String>(); val romans = mutableListOf<String>()
            val backgrounds = mutableListOf<LyricLine>()
            fun plain(e: Element, depth: Int = 0): String = buildString {
                require(depth <= 64) { "TTML nesting limit" }
                for (i in 0 until e.childNodes.length) {
                    val n = e.childNodes.item(i)
                    if (n is Element) { if (n.tag() == "br") append('\n') else append(plain(n, depth + 1)) }
                    else if (n.nodeType == Node.TEXT_NODE || n.nodeType == Node.CDATA_SECTION_NODE) append(n.nodeValue)
                }
            }
            fun visit(e: Element, b: Range, depth: Int) {
                require(depth <= 64) { "TTML nesting limit" }
                for (i in 0 until e.childNodes.length) {
                    val n = e.childNodes.item(i)
                    if (n is Element) {
                        val nb = range(n, b, rates)
                        when (role(n)) {
                            "x-translation" -> translations.add(plain(n))
                            "x-roman", "x-romanization" -> romans.add(plain(n))
                            "x-bg", "x-background" -> backgrounds.add(line(n, nb, nesting + 1))
                            else -> if (n.tag() == "br") text.append('\n') else visit(n, nb, depth + 1)
                        }
                    } else if (n.nodeType == Node.TEXT_NODE || n.nodeType == Node.CDATA_SECTION_NODE) {
                        val value = n.nodeValue; text.append(value)
                        if (e !== element && value.isNotBlank()) words.add(LyricWord(value, b.start, b.end))
                    }
                }
            }
            visit(element, bounds, 0)
            return LyricLine(bounds.start, bounds.end, text.toString(), words,
                translations.takeIf { it.isNotEmpty() }?.joinToString("\n"),
                romans.takeIf { it.isNotEmpty() }?.joinToString("\n"), backgrounds)
        }
        val result = mutableListOf<LyricLine>()
        fun walk(e: Element, parent: Range, depth: Int) {
            require(depth <= 64) { "TTML nesting limit" }
            val b = range(e, parent, rates)
            if (e.tag() == "p") result.add(line(e, b))
            else children(e).filter { it.tag() != "head" }.forEach { walk(it, b, depth + 1) }
        }
        walk(root, Range(0, Long.MAX_VALUE), 0)
        return result.sortedBy { it.startMs }
    }
}
