package com.agon.app.ui.theme

import androidx.compose.ui.graphics.Color

// Exact AMLL (amll-dev/applemusic-like-lyrics) colors
val AmllLyricWhite = Color(0xFFFFFFFF)
val AmllControlThumbBg = Color(0x2DFFFFFF)       // #ffffff2d
val AmllHoverBg = Color(0x1AFFFFFF)              // #fff1
val AmllActiveBg = Color(0x05FFFFFF)             // #ffffff05

// Isolation renderer exact default 4-corner colors (packages/core/src/bg-render/isolation/index.ts)
// [[0.09, 0.09, 0.11], [0.13, 0.13, 0.16], [0.07, 0.07, 0.09], [0.11, 0.11, 0.13]]
val AmllIsolationDefault0 = Color(0xFF17171C)
val AmllIsolationDefault1 = Color(0xFF212129)
val AmllIsolationDefault2 = Color(0xFF121217)
val AmllIsolationDefault3 = Color(0xFF1C1C21)

// Titanium renderer exact default 4-corner colors (packages/core/src/bg-render/titanium/index.ts)
// [[0.13, 0.13, 0.15], [0.10, 0.10, 0.12], [0.17, 0.17, 0.19], [0.11, 0.11, 0.13]]
val AmllTitaniumDefault0 = Color(0xFF212126)
val AmllTitaniumDefault1 = Color(0xFF1A1A1F)
val AmllTitaniumDefault2 = Color(0xFF2B2B30)
val AmllTitaniumDefault3 = Color(0xFF1C1C21)

// AMLL UI dark surface tokens (packages/playground/core/src/assets/index.tailwind.css)
val AmllBackgroundDark = Color(0xFF0A0A0A)       // oklch(0.145 0 0) approx rendered dark
val AmllCardDark = Color(0xFF1A1A1E)             // frosted sheet surface
val AmllCardElevated = Color(0xFF26262C)
val AmllPrimary = Color(0xFFE03E42)              // oklch(0.582 0.193 26.976) Apple Music coral-red accent
val AmllPrimaryForeground = Color(0xFFFFF5F5)
val AmllSecondary = Color(0xFF282832)
val AmllForeground = Color(0xFFFAFAFA)
val AmllMutedForeground = Color(0xFFA3A3AD)
val AmllBorderSubtle = Color(0x1AFFFFFF)         // 10% white border
val AmllInputSubtle = Color(0x26FFFFFF)          // 15% white input
