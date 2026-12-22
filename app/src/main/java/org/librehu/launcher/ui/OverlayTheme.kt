package org.librehu.launcher.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * The look of LibreHU's panels over the other apps: Material 3 Expressive in the launcher's colour, with the type
 * scale enlarged for a car screen (body 24 sp, nothing under 20 sp). The same file in every LibreHU app that has one.
 */

private fun TextStyle.at(
    size: Int,
    line: Int,
    weight: FontWeight? = fontWeight,
) = copy(fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val OverlayTypography =
    Typography().let { t ->
        Typography(
            displayLarge = t.displayLarge.at(72, 80),
            displayMedium = t.displayMedium.at(60, 68),
            displaySmall = t.displaySmall.at(52, 60),
            headlineLarge = t.headlineLarge.at(44, 52),
            headlineMedium = t.headlineMedium.at(36, 44),
            headlineSmall = t.headlineSmall.at(30, 38),
            titleLarge = t.titleLarge.at(28, 36),
            titleMedium = t.titleMedium.at(26, 32),
            titleSmall = t.titleSmall.at(24, 30),
            bodyLarge = t.bodyLarge.at(24, 32),
            bodyMedium = t.bodyMedium.at(22, 30),
            bodySmall = t.bodySmall.at(20, 28),
            labelLarge = t.labelLarge.at(22, 28),
            labelMedium = t.labelMedium.at(20, 26),
            labelSmall = t.labelSmall.at(20, 26),
            displayLargeEmphasized = t.displayLarge.at(72, 80, FontWeight.Medium),
            displayMediumEmphasized = t.displayMedium.at(60, 68, FontWeight.Medium),
            displaySmallEmphasized = t.displaySmall.at(52, 60, FontWeight.Medium),
            headlineLargeEmphasized = t.headlineLarge.at(44, 52, FontWeight.Medium),
            headlineMediumEmphasized = t.headlineMedium.at(36, 44, FontWeight.Medium),
            headlineSmallEmphasized = t.headlineSmall.at(30, 38, FontWeight.Medium),
            titleLargeEmphasized = t.titleLarge.at(28, 36, FontWeight.Medium),
            titleMediumEmphasized = t.titleMedium.at(26, 32, FontWeight.Bold),
            titleSmallEmphasized = t.titleSmall.at(24, 30, FontWeight.Bold),
            bodyLargeEmphasized = t.bodyLarge.at(24, 32, FontWeight.Medium),
            bodyMediumEmphasized = t.bodyMedium.at(22, 30, FontWeight.Medium),
            bodySmallEmphasized = t.bodySmall.at(20, 28, FontWeight.Medium),
            labelLargeEmphasized = t.labelLarge.at(22, 28, FontWeight.Bold),
            labelMediumEmphasized = t.labelMedium.at(20, 26, FontWeight.Bold),
            labelSmallEmphasized = t.labelSmall.at(20, 26, FontWeight.Bold),
        )
    }

/** Every colour role from [accent] ([accentScheme]); touch areas of 76 dp (car), components at their Material size. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OverlayTheme(
    dark: Boolean,
    accent: Color,
    content: @Composable () -> Unit,
) {
    val scheme = remember(dark, accent) { accentScheme(if (dark) darkColorScheme() else lightColorScheme(), accent, dark) }
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), typography = OverlayTypography) {
        TouchTargets(76.dp, content)
    }
}

/**
 * Touch areas of [size] around components that keep their Material size. Two settings are needed: material3 only keeps
 * the place free around a smaller component, Compose itself decides how far a touch still reaches it (48 dp by
 * default: a touch in the rest of that place was lost).
 */
@Composable
private fun TouchTargets(
    size: Dp,
    content: @Composable () -> Unit,
) {
    val base = LocalViewConfiguration.current
    val touch =
        remember(base, size) {
            object : ViewConfiguration by base {
                override val minimumTouchTargetSize = DpSize(size, size)
            }
        }
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides size,
        LocalViewConfiguration provides touch,
        content = content,
    )
}
