package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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
            // Rich layered iOS-style ambient light mesh behind Liquid Glass surfaces
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbOasisGreen, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.14f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.12f, size.height * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbSkyMist, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.22f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.88f, size.height * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbMintDew, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.56f),
                    radius = size.width * 0.74f
                ),
                radius = size.width * 0.74f,
                center = Offset(size.width * 0.85f, size.height * 0.56f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbWarmAmber, Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.86f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.22f, size.height * 0.86f)
            )
        }
        content()
    }
}

/**
 * Authentic iPhone iOS 26/27 Liquid Glass surface:
 * translucent refractive body, multi-stop specular perimeter rim, inner top meniscus gloss,
 * and soft colored ambient shadow.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    containerColor: Color = LocalHabitColors.current.glassFill,
    accentBorderColor: Color? = null,
    elevation: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val midEdge = (accentBorderColor ?: GlassBorderSubtle).copy(alpha = 0.45f)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            GlassSpecHighlight,
            midEdge,
            GlassSpecBottom,
            midEdge.copy(alpha = 0.28f),
            GlassSpecHighlight.copy(alpha = 0.90f)
        )
    )
    val border = BorderStroke(1.4.dp, rimBrush)

    val glassContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to GlassSheenTop,
                        0.18f to GlassSheenMid,
                        0.65f to Color.Transparent,
                        1.00f to Color.White.copy(alpha = 0.22f)
                    )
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
            content = glassContent
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            shadowElevation = elevation,
            border = border,
            content = glassContent
        )
    }
}

/**
 * Tactile iOS 26/27 Liquid Glass pill button with spring press-scale bounce
 * and crisp specular rim.
 */
@Composable
fun LiquidGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = GlassActiveThumb,
    accentBorderColor: Color? = null,
    elevation: Dp = 6.dp,
    shape: Shape = RoundedCornerShape(50),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 500f
        ),
        label = "glassPressScale"
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            GlassSpecHighlight,
            (accentBorderColor ?: GlassBorderSubtle).copy(alpha = 0.5f),
            GlassSpecBottom
        )
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = containerColor,
        shadowElevation = elevation,
        border = BorderStroke(1.2.dp, rimBrush),
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.Transparent
                    )
                )
            ),
            content = content
        )
    }
}
