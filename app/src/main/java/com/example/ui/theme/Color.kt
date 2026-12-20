package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeStyle

data class FocusPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val tealPrimary: Color,
    val tealContainer: Color,
    val tealBright: Color,
    val blueSecondary: Color,
    val blueContainer: Color,
    val crimsonError: Color,
    val crimsonContainer: Color,
    val emeraldSuccess: Color,
    val emeraldContainer: Color,
    val amberWarning: Color,
    val amberContainer: Color,
    val onPrimaryAccent: Color
)

fun paletteFor(style: AppThemeStyle): FocusPalette = when (style) {
    AppThemeStyle.MIDNIGHT_COMMANDER -> FocusPalette(
        isDark = true,
        canvas = NavyCanvas,
        surface = NavySurface,
        card = NavyCard,
        cardElevated = NavyCardElevated,
        outline = NavyOutline,
        textPrimary = TextWhite,
        textSecondary = TextSlate,
        textMuted = TextMuted,
        tealPrimary = TealPrimary,
        tealContainer = TealContainer,
        tealBright = TealBright,
        blueSecondary = BlueSecondary,
        blueContainer = BlueContainer,
        crimsonError = CrimsonError,
        crimsonContainer = CrimsonContainer,
        emeraldSuccess = EmeraldSuccess,
        emeraldContainer = EmeraldContainer,
        amberWarning = AmberWarning,
        amberContainer = AmberContainer,
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.OCEAN_SLATE -> FocusPalette(
        isDark = true,
        canvas = Color(0xFF0F172A),
        surface = Color(0xFF142038),
        card = Color(0xFF1E293B),
        cardElevated = Color(0xFF26354D),
        outline = Color(0xFF334155),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF8193AB),
        tealPrimary = Color(0xFF0EA5E9),
        tealContainer = Color(0xFF0C3547),
        tealBright = Color(0xFF7DD3FC),
        blueSecondary = Color(0xFF6366F1),
        blueContainer = Color(0xFF1E2252),
        crimsonError = CrimsonError,
        crimsonContainer = CrimsonContainer,
        emeraldSuccess = EmeraldSuccess,
        emeraldContainer = EmeraldContainer,
        amberWarning = AmberWarning,
        amberContainer = AmberContainer,
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.FOREST_NIGHT -> FocusPalette(
        isDark = true,
        canvas = Color(0xFF0B1F1A),
        surface = Color(0xFF102A24),
        card = Color(0xFF173830),
        cardElevated = Color(0xFF1E463C),
        outline = Color(0xFF2B5C50),
        textPrimary = Color(0xFFF0FDF4),
        textSecondary = Color(0xFFB7D9CC),
        textMuted = Color(0xFF7CA696),
        tealPrimary = Color(0xFF10B981),
        tealContainer = Color(0xFF0D3D30),
        tealBright = Color(0xFF6EE7B7),
        blueSecondary = Color(0xFF14B8A6),
        blueContainer = Color(0xFF0F3B3A),
        crimsonError = CrimsonError,
        crimsonContainer = CrimsonContainer,
        emeraldSuccess = Color(0xFF34D399),
        emeraldContainer = Color(0xFF0D3D30),
        amberWarning = AmberWarning,
        amberContainer = AmberContainer,
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.AMOLED_NOIR -> FocusPalette(
        isDark = true,
        canvas = Color(0xFF06080D),
        surface = Color(0xFF0D111A),
        card = Color(0xFF141A26),
        cardElevated = Color(0xFF1C2434),
        outline = Color(0xFF2A3548),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFA9B7CC),
        textMuted = Color(0xFF73849E),
        tealPrimary = TealPrimary,
        tealContainer = Color(0xFF0E343C),
        tealBright = TealBright,
        blueSecondary = BlueSecondary,
        blueContainer = Color(0xFF142A4F),
        crimsonError = CrimsonError,
        crimsonContainer = CrimsonContainer,
        emeraldSuccess = EmeraldSuccess,
        emeraldContainer = EmeraldContainer,
        amberWarning = AmberWarning,
        amberContainer = AmberContainer,
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.NATURAL_DAYLIGHT -> FocusPalette(
        isDark = false,
        canvas = Color(0xFFF2F7F6),
        surface = Color(0xFFFFFFFF),
        card = Color(0xFFFFFFFF),
        cardElevated = Color(0xFFF7FBFA),
        outline = Color(0xFFD4E4E1),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        textMuted = Color(0xFF7B8CA3),
        tealPrimary = Color(0xFF0D9488),
        tealContainer = Color(0xFFCCFBF1),
        tealBright = Color(0xFF0F766E),
        blueSecondary = Color(0xFF2563EB),
        blueContainer = Color(0xFFDBEAFE),
        crimsonError = Color(0xFFDC2626),
        crimsonContainer = Color(0xFFFEE2E2),
        emeraldSuccess = Color(0xFF059669),
        emeraldContainer = Color(0xFFD1FAE5),
        amberWarning = Color(0xFFD97706),
        amberContainer = Color(0xFFFEF3C7),
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.WARM_SUNRISE -> FocusPalette(
        isDark = false,
        canvas = Color(0xFFFBF8F3),
        surface = Color(0xFFFFFFFF),
        card = Color(0xFFFFFFFF),
        cardElevated = Color(0xFFFAF4EA),
        outline = Color(0xFFE8DCCB),
        textPrimary = Color(0xFF1C1917),
        textSecondary = Color(0xFF57534E),
        textMuted = Color(0xFF8C857B),
        tealPrimary = Color(0xFFD97706),
        tealContainer = Color(0xFFFEF3C7),
        tealBright = Color(0xFFB45309),
        blueSecondary = Color(0xFFEA580C),
        blueContainer = Color(0xFFFFEDD5),
        crimsonError = Color(0xFFDC2626),
        crimsonContainer = Color(0xFFFEE2E2),
        emeraldSuccess = Color(0xFF059669),
        emeraldContainer = Color(0xFFD1FAE5),
        amberWarning = Color(0xFFB45309),
        amberContainer = Color(0xFFFEF3C7),
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.LAVENDER_BLOOM -> FocusPalette(
        isDark = false,
        canvas = Color(0xFFFAF9FF),
        surface = Color(0xFFF3EEFF),
        card = Color(0xFFFFFFFF),
        cardElevated = Color(0xFFFDFCFF),
        outline = Color(0xFFE7E0FA),
        textPrimary = Color(0xFF24252C),
        textSecondary = Color(0xFF6E6A7C),
        textMuted = Color(0xFF9C97AA),
        tealPrimary = Color(0xFF5F33E1),
        tealContainer = Color(0xFFE3DAFF),
        tealBright = Color(0xFF4C22C9),
        blueSecondary = Color(0xFF7A52F4),
        blueContainer = Color(0xFFEDE8FF),
        crimsonError = Color(0xFFDF2E6A),
        crimsonContainer = Color(0xFFFFE4F2),
        emeraldSuccess = Color(0xFF048A60),
        emeraldContainer = Color(0xFFE3F9F1),
        amberWarning = Color(0xFFD95326),
        amberContainer = Color(0xFFFFEAE2),
        onPrimaryAccent = Color.White
    )
}

// Default reference-palette aliases preserved for convenience
val NavyCanvas = Color(0xFF0D1B2A)
val NavySurface = Color(0xFF112240)
val NavyCard = Color(0xFF1B2E4B)
val NavyCardElevated = Color(0xFF22385A)
val NavyOutline = Color(0xFF2E476E)

val TextWhite = Color(0xFFF8FAFC)
val TextSlate = Color(0xFFB6C6DB)
val TextMuted = Color(0xFF7D93B0)

val TealPrimary = Color(0xFF14B8A6)
val TealContainer = Color(0xFF103E47)
val TealBright = Color(0xFF5EEAD4)

val BlueSecondary = Color(0xFF3B82F6)
val BlueContainer = Color(0xFF173561)

val CrimsonError = Color(0xFFEF4444)
val CrimsonContainer = Color(0xFF471822)

val EmeraldSuccess = Color(0xFF10B981)
val EmeraldContainer = Color(0xFF0D3D30)

val AmberWarning = Color(0xFFF59E0B)
val AmberContainer = Color(0xFF422C0A)
