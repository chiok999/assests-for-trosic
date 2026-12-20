// SPDX-License-Identifier: AGPL-3.0-only
package com.app.lyrics

object CoreChecks {
    @JvmStatic fun main(args: Array<String>) { run(); println("PASS: core timing, parser, overlap, interlude and background-vocal checks") }
    fun run() {
        fun eq(expected: Any?, actual: Any?) { check(expected == actual) { "Expected $expected, got $actual" } }
        val sample = PlaybackSnapshot(1000, 500, true)
        eq(1250L, PlaybackClock.position(sample, 750))
        eq(1000L, PlaybackClock.position(sample.copy(playing = false), 750))
        eq(1000L, PlaybackClock.position(sample.copy(buffering = true), 750))
        eq(1500L, PlaybackClock.position(sample.copy(speed = 2.0), 750))
        eq(1200L, PlaybackClock.position(sample.copy(durationMs = 1200), 750))
        eq(1000L, PlaybackClock.position(sample, 400))
        eq(50L, PlaybackClock.position(sample.copy(positionMs = 50, sampledAtRealtimeMs = 750, discontinuityId = 1), 750))
        val yrc = YrcParser.parse("[1000,1000](1000,400,0)Hello (1400,600,0)world").single()
        eq("Hello world", yrc.text); eq(2000L, yrc.words.last().endMs)
        check(runCatching { YrcParser.parse("[1000,100](1200,100,0)bad") }.isFailure)
        val lrc = LrcParser.parse("[offset:-100]\n[00:01.00][00:03.00]<00:01.00>Hello<00:01.50> there<00:02.00>")
        eq(listOf(900L, 2900L), lrc.map { it.startMs }); eq(3400L, lrc.last().words.last().startMs)
        val ttml = TtmlParser.parse("""<tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"><body begin="1s"><div><p begin="1s" dur="2s"><span begin="0s" dur="1s">Hello </span><span begin="1s" dur="1s">world</span><span ttm:role="x-translation">Bonjour</span><span ttm:role="x-roman">bon-zhoor</span><span ttm:role="x-bg" begin="1s" dur="1s"><span>oh</span></span></p></div></body></tt>""").single()
        eq(listOf(2000L, 3000L), ttml.words.map { it.startMs })
        eq(listOf("Hello world", "Bonjour", "bon-zhoor", "oh"), listOf(ttml.text, ttml.translation, ttml.romanization, ttml.backgroundVocals.single().text))
        check(runCatching { TtmlParser.parse("<!DOCTYPE tt [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><tt>&x;</tt>") }.isFailure)
        check(runCatching { TtmlParser.parse("<tt><body timeContainer='seq'><p>unsupported</p></body></tt>") }.isFailure)
        val lines = listOf(LyricLine(0, 1000, "A"), LyricLine(9000, 10000, "B"))
        eq(1, LyricTimeline(lines).focus(5000).interlude?.let { 1 })
        val backing = LyricLine(0, 1000, "Lead", backgroundVocals = listOf(LyricLine(500, 8500, "Backing")))
        eq(null, LyricTimeline(listOf(backing, LyricLine(9000, 10000, "Next"))).focus(5000).interlude)
        eq(false, LyricTimeline(listOf(backing)).focus(5000).ended)
        eq(setOf(0, 1), LyricTimeline(listOf(LyricLine(0, 2000, "A"), LyricLine(1000, 3000, "B"))).focus(1200).highlighted)
    }
}
