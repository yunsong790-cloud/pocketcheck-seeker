package com.pocketcheck_app.ui.theme

import androidx.compose.ui.graphics.Color

// v1.1.17 palette per Claude color review: near-black cool-blue base,
// single indigo brand color, cyan accent, green reserved for safety/up.
// Layering comes from surface lightness + hairline borders, no outer glow.
val MintBackground = Color(0xFF0B0D14)
val MintSurface = Color(0xFF151925)
val MintSurfaceHigh = Color(0xFF1B2030)
val MintSurfaceDim = Color(0xFF11141F) // v1.1.20: secondary cards sit darker than the verdict card
val MintBorder = Color(0xFF232838)
val MintPrimary = Color(0xFF7C7FF5)
val MintPrimaryPressed = Color(0xFF6A6DE6)
val MintOnPrimary = Color(0xFF0B0D14)
val MintPrimaryContainer = Color(0xFF1F2142)
val MintSecondary = Color(0xFF56C2D6)
val MintTextPrimary = Color(0xFFEDEEF3)
val MintTextSecondary = Color(0xFFA3A8B8)
val MintTextMuted = Color(0xFF6B7183)
val MintPositive = Color(0xFF3DD68C)
val MintPositiveContainer = Color(0xFF11291F)
val MintWarning = Color(0xFFF2B544)
val MintWarningContainer = Color(0xFF2B2312)
val MintNegative = Color(0xFFF2555A)
val MintErrorContainer = Color(0xFF2E1517)
val FocusBorder = Color(0xFF3A3F5C)
val SecondaryBorder = Color(0xFF262C3E) // v1.1.19: dimmer so primary CTA carries the weight
// v1.1.20: core verdict card is lifted with a faint diagonal gradient;
// secondary cards use MintSurfaceDim. Layering by lightness, not borders.
val MintHeroStart = Color(0xFF1E2438)
val MintHeroMid = Color(0xFF191E2E)
val MintHeroEnd = Color(0xFF141927)
val AccentBlue = Color(0xFF56C2D6)
val AccentViolet = Color(0xFF7C7FF5)
val AccentDeepViolet = Color(0xFF6A6DE6)
// v1.1.17 per-tab icon colors, all from the same palette (low-alpha
// container + linear icon): Check = indigo, Watch = amber, Wallet = cyan.
val CheckIconColor = Color(0xFF7C7FF5)
val WatchIconColor = Color(0xFFF2B544)
val WalletIconColor = Color(0xFF56C2D6)
val GlassSurface = Color(0xFF0B0D14)
val GlassBorder = Color(0xFF232838)
