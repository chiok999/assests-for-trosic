// SPDX-License-Identifier: AGPL-3.0-only
// Added/modified 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LyricsStyle(
    val fontSize: TextUnit = 32.sp,
    val lineHeight: TextUnit = 38.4.sp,
    val fontFamily: FontFamily = FontFamily.Default,
    val fontWeight: FontWeight = FontWeight.Bold,
    val textAlign: TextAlign = TextAlign.Start,
    val secondaryFontSize: TextUnit = 16.sp,
    val secondaryLineHeight: TextUnit = 24.sp,
    val backgroundFontSize: TextUnit = 22.sp,
    val horizontalPadding: Dp = 32.dp,
    val verticalPadding: Dp = 12.8.dp,
    val showTranslation: Boolean = true,
    val showRomanization: Boolean = true,
    val showBackgroundVocals: Boolean = true,
    val drawBackground: Boolean = true,
)
