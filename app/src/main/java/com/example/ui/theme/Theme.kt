package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class HabitSemanticColors(
    val good: Color,
    val goodDeep: Color,
    val goodContainer: Color,
    val goodGlass: Color,
    val onGoodContainer: Color,
    val trackGreen: Color,
    val bad: Color,
    val badContainer: Color,
    val badGlass: Color,
    val onBadContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val glassFill: Color,
    val glassBorder: Color
)

val LocalHabitColors = staticCompositionLocalOf {
    HabitSemanticColors(
        good = OasisGreen,
        goodDeep = OasisGreenDeep,
        goodContainer = OasisGreenLight,
        goodGlass = OasisGreenGlass,
        onGoodContainer = OasisOnGreenContainer,
        trackGreen = OasisTrackGreen,
        bad = CrimsonBad,
        badContainer = CrimsonBadLight,
        badGlass = CrimsonGlassTint,
        onBadContainer = CrimsonOnContainer,
        amber = AmberHighlight,
        amberContainer = AmberContainerLight,
        glassFill = GlassWhiteFill,
        glassBorder = GlassBorderSubtle
    )
}

private val OasisLiquidGlassColorScheme = lightColorScheme(
    primary = OasisGreen,
    onPrimary = PureWhite,
    primaryContainer = OasisGreenLight,
    onPrimaryContainer = OasisOnGreenContainer,
    secondary = OasisGreen,
    onSecondary = PureWhite,
    secondaryContainer = OasisPillSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = AmberHighlight,
    onTertiary = PureWhite,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    error = CrimsonBad,
    onError = PureWhite,
    errorContainer = CrimsonBadLight,
    onErrorContainer = CrimsonOnContainer,
    background = OasisCanvasTop,
    onBackground = InkPrimary,
    surface = GlassWhiteStrong,
    onSurface = InkPrimary,
    surfaceVariant = OasisPillSurface,
    onSurfaceVariant = InkSecondary,
    outline = GlassBorderSubtle
)

val HabitPulseShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun HabitPulseTheme(
    content: @Composable () -> Unit
) {
    val semanticColors = HabitSemanticColors(
        good = OasisGreen,
        goodDeep = OasisGreenDeep,
        goodContainer = OasisGreenLight,
        goodGlass = OasisGreenGlass,
        onGoodContainer = OasisOnGreenContainer,
        trackGreen = OasisTrackGreen,
        bad = CrimsonBad,
        badContainer = CrimsonBadLight,
        badGlass = CrimsonGlassTint,
        onBadContainer = CrimsonOnContainer,
        amber = AmberHighlight,
        amberContainer = AmberContainerLight,
        glassFill = GlassWhiteFill,
        glassBorder = GlassBorderSubtle
    )

    CompositionLocalProvider(LocalHabitColors provides semanticColors) {
        MaterialTheme(
            colorScheme = OasisLiquidGlassColorScheme,
            typography = HabitPulseTypography,
            shapes = HabitPulseShapes,
            content = content
        )
    }
}

@Composable
fun WhiteGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(OasisCanvasTop, OasisCanvasMid, OasisCanvasBottom)
                )
            )
            // Soft Oasis light-green and warm dew orbs behind liquid glass surfaces
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbOasisGreen, Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.16f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.14f, size.height * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbMintDew, Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.44f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width * 0.90f, size.height * 0.44f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbWarmAmber, Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.82f),
                    radius = size.width * 0.52f
                ),
                radius = size.width * 0.52f,
                center = Offset(size.width * 0.25f, size.height * 0.82f)
            )
        }
        content()
    }
}

/**
 * Liquid-glass card with translucent frosted fill, specular top-left border highlight,
 * and subtle vertical glass gloss sheen.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    containerColor: Color = LocalHabitColors.current.glassFill,
    accentBorderColor: Color? = null,
    elevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            GlassSpecHighlight,
            (accentBorderColor ?: GlassBorderSubtle).copy(alpha = 0.55f),
            GlassSpecHighlight.copy(alpha = 0.82f)
        )
    )
    val border = BorderStroke(1.3.dp, borderBrush)

    val sheenContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(GlassSheenTop, Color.Transparent, Color.Transparent)
                )
            )
        ) {
            content()
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            shadowElevation = elevation,
            border = border,
            content = sheenContent
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            shadowElevation = elevation,
            border = border,
            content = sheenContent
        )
    }
}
