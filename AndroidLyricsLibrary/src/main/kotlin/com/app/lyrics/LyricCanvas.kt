// SPDX-License-Identifier: AGPL-3.0-only
// Modified 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

private data class TextPiece(val from: Int, val to: Int, val word: LyricWord?)
private data class WordFragment(val left: Float, val right: Float, val top: Float, val bottom: Float, val consumed: Float)
private data class PaintedPiece(val word: LyricWord?, val fragments: List<WordFragment>, val width: Float)
private val floatEasing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

private fun pieces(line: LyricLine): List<TextPiece> = buildList {
    var cursor = 0
    for (word in line.words) {
        if (word.text.isEmpty()) continue
        val found = line.text.indexOf(word.text, cursor)
        if (found < 0) continue
        if (found > cursor) add(TextPiece(cursor, found, null))
        add(TextPiece(found, found + word.text.length, word))
        cursor = found + word.text.length
    }
    if (cursor < line.text.length) add(TextPiece(cursor, line.text.length, null))
}

private fun geometry(piece: TextPiece, layout: TextLayoutResult): PaintedPiece {
    var consumed = 0f
    val fragments = buildList {
        for (row in 0 until layout.lineCount) {
            val start = max(piece.from, layout.getLineStart(row))
            val end = min(piece.to, layout.getLineEnd(row, visibleEnd = true))
            if (end <= start) continue
            // Character bounds preserve shaped text and work for right-to-left lyrics too.
            val bounds = (start until end).map { layout.getBoundingBox(it) }
            val left = bounds.minOf { it.left }
            val right = bounds.maxOf { it.right }
            add(WordFragment(left, right, layout.getLineTop(row), layout.getLineBottom(row), consumed))
            consumed += right - left
        }
    }
    return PaintedPiece(piece.word, fragments, consumed)
}

@Composable
private fun PrimaryLyricCanvas(line: LyricLine, position: State<Long>, activation: State<Float>, modifier: Modifier = Modifier, style: LyricsStyle) {
    val measurer = rememberTextMeasurer()
    val mainStyle = remember(style) { TextStyle(fontSize = style.fontSize, lineHeight = style.lineHeight, fontWeight = style.fontWeight, fontFamily = style.fontFamily, textAlign = style.textAlign) }
    val subStyle = remember(style) { TextStyle(fontSize = style.secondaryFontSize, lineHeight = style.secondaryLineHeight, fontFamily = style.fontFamily, textAlign = style.textAlign) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = constraints.maxWidth.coerceAtLeast(1)
        val main = remember(line.text, width, measurer, mainStyle) {
            measurer.measure(line.text, mainStyle, constraints = Constraints(minWidth = width, maxWidth = width))
        }
        val secondaryText = listOfNotNull(
            line.translation?.takeIf { style.showTranslation && it.isNotEmpty() },
            line.romanization?.takeIf { style.showRomanization && it.isNotEmpty() },
        ).joinToString("\n")
        val sub = remember(secondaryText, width, measurer, subStyle) {
            secondaryText.takeIf { it.isNotEmpty() }?.let {
                measurer.measure(it, subStyle, constraints = Constraints(minWidth = width, maxWidth = width))
            }
        }
        val painted = remember(line, main) { pieces(line).map { geometry(it, main) } }
        val density = androidx.compose.ui.platform.LocalDensity.current
        val gap = if (sub == null) 0 else with(density) { 9.6.dp.roundToPx() }
        val height = with(density) { (main.size.height + gap + (sub?.size?.height ?: 0)).toDp() }
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val now = position.value
            val active = activation.value
            if (line.words.isNotEmpty()) painted.forEach { piece ->
                val word = piece.word
                val duration = if (word == null) 1.0 else (word.endMs - word.startMs).toDouble().coerceAtLeast(1.0)
                val progress = if (word == null) 0.0 else (now - word.startMs).toDouble() / duration
                val floatProgress = if (word == null) 0f else
                    ((now - word.startMs).toDouble() / maxOf(1000.0, duration)).toFloat().coerceIn(0f, 1f)
                val lift = -style.fontSize.toPx() * 0.05f * floatEasing.transform(floatProgress) * active
                val dark = 0.2f + 0.2f * active
                val bright = 0.2f + 0.8f * active
                piece.fragments.forEach { fragment ->
                    val fade = (fragment.bottom - fragment.top) * 0.5f
                    val edge = (progress * piece.width - fragment.consumed).toFloat()
                    clipRect(fragment.left, fragment.top + lift, fragment.right, fragment.bottom + lift) {
                        if (word == null || active <= 0f) {
                            drawText(main, Color.White.copy(alpha = if (word == null) dark else 0.2f), topLeft = Offset(0f, lift))
                        } else {
                            val brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = bright), Color.White.copy(alpha = dark)),
                                Offset(fragment.left + edge - fade / 2f, 0f),
                                Offset(fragment.left + edge + fade / 2f, 0f),
                            )
                            drawText(main, brush = brush, topLeft = Offset(0f, lift))
                        }
                    }
                }
            }
            if (line.words.isEmpty()) drawText(main, Color.White.copy(alpha = 0.2f + 0.8f * active))
            sub?.let { drawText(it, Color.White.copy(alpha = 0.3f), topLeft = Offset(0f, main.size.height + gap.toFloat())) }
        }
    }
}

@Composable
internal fun LyricCanvas(
    line: LyricLine, position: State<Long>, activation: State<Float>,
    modifier: Modifier = Modifier, style: LyricsStyle = LyricsStyle(),
) {
    Column(modifier) {
        PrimaryLyricCanvas(line, position, activation, style = style)
        if (style.showBackgroundVocals) line.backgroundVocals.forEach { backing ->
            val backingActivation = remember(backing, position) {
                derivedStateOf { if (position.value >= backing.startMs && position.value < backing.endMs) 1f else 0f }
            }
            LyricCanvas(backing, position, backingActivation, Modifier.padding(top = 8.dp),
                style.copy(fontSize = style.backgroundFontSize, lineHeight = style.backgroundFontSize * 1.2f))
        }
    }
}
