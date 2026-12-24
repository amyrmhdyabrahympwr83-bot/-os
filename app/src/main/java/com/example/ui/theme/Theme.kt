package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.orion.model.OrionSettingsState
import com.example.orion.model.PerformanceProfile
import com.example.orion.model.ThemePreset

@Immutable
data class OrionVisualTokens(
    val isLight: Boolean,
    val accent: Color,
    val highlight: Color,
    val glassSurface: Color,
    val glassSurfaceSolid: Color,
    val chromeBar: Color,
    val windowBorder: Color,
    val activeWindowBorder: Color,
    val taskbarSurface: Color,
    val subtleDivider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cornerRadius: Dp,
    val showBorder: Boolean,
    val enableHoverFx: Boolean,
    val reduceMotion: Boolean,
    val performanceProfile: PerformanceProfile
)

val LocalOrionVisuals = staticCompositionLocalOf {
    OrionVisualTokens(
        isLight = false,
        accent = OrionElectricBlue,
        highlight = OrionCyanHighlight,
        glassSurface = OrionMidnightSurface.copy(alpha = 0.80f),
        glassSurfaceSolid = OrionMidnightSurface,
        chromeBar = OrionGraphiteChrome,
        windowBorder = OrionSlateBorder,
        activeWindowBorder = OrionCyanHighlight.copy(alpha = 0.65f),
        taskbarSurface = OrionMidnightSurface.copy(alpha = 0.82f),
        subtleDivider = Color.White.copy(alpha = 0.10f),
        textPrimary = OrionSoftWhite,
        textSecondary = OrionMutedText,
        cornerRadius = 16.dp,
        showBorder = true,
        enableHoverFx = true,
        reduceMotion = false,
        performanceProfile = PerformanceProfile.BALANCED
    )
}

@Composable
fun OrionOsTheme(
    settings: OrionSettingsState = OrionSettingsState(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseIsLight = settings.themePreset == ThemePreset.LIGHT
    val effectiveAlpha = when {
        settings.performanceProfile == PerformanceProfile.BATTERY_SAVER || !settings.enableGlassTint -> 0.98f
        else -> settings.glassOpacity.coerceIn(0.45f, 1.0f)
    }
    val effectiveTaskbarAlpha = when {
        settings.performanceProfile == PerformanceProfile.BATTERY_SAVER || !settings.enableGlassTint -> 0.98f
        else -> settings.taskbarOpacity.coerceIn(0.45f, 1.0f)
    }

    val customPrimary = Color(settings.customAccentArgb.toInt())
    val customSecondary = Color(settings.customSecondaryArgb.toInt())

    val colorScheme = when (settings.themePreset) {
        ThemePreset.MIDNIGHT -> darkColorScheme(
            primary = OrionElectricBlue,
            onPrimary = Color.White,
            secondary = OrionCyanHighlight,
            onSecondary = OrionDeepNavy,
            tertiary = OrionEmerald,
            background = OrionDeepNavy,
            onBackground = OrionSoftWhite,
            surface = OrionMidnightSurface,
            onSurface = OrionSoftWhite,
            surfaceVariant = OrionGraphiteChrome,
            onSurfaceVariant = OrionMutedText,
            outline = OrionSlateBorder,
            error = OrionCrimson
        )
        ThemePreset.DARK -> darkColorScheme(
            primary = OrionElectricBlue,
            onPrimary = Color.White,
            secondary = OrionCyanHighlight,
            onSecondary = DarkCanvas,
            tertiary = OrionEmerald,
            background = DarkCanvas,
            onBackground = Color(0xFFEFF4FF),
            surface = DarkSurface,
            onSurface = Color(0xFFEFF4FF),
            surfaceVariant = DarkChrome,
            onSurfaceVariant = Color(0xFF9AA8BF),
            outline = DarkBorder,
            error = OrionCrimson
        )
        ThemePreset.LIGHT -> androidx.compose.material3.lightColorScheme(
            primary = Color(0xFF2563EB),
            onPrimary = Color.White,
            secondary = Color(0xFF0891B2),
            onSecondary = Color.White,
            tertiary = Color(0xFF059669),
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = LightChrome,
            onSurfaceVariant = LightMutedInk,
            outline = LightBorder,
            error = OrionCrimson
        )
        ThemePreset.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(context)
            else darkColorScheme(
                primary = OrionElectricBlue,
                secondary = OrionCyanHighlight,
                background = OrionDeepNavy,
                surface = OrionMidnightSurface,
                onSurface = OrionSoftWhite,
                surfaceVariant = OrionGraphiteChrome,
                onSurfaceVariant = OrionMutedText
            )
        }
        ThemePreset.CUSTOM -> darkColorScheme(
            primary = customPrimary,
            onPrimary = Color.White,
            secondary = customSecondary,
            onSecondary = OrionDeepNavy,
            background = OrionDeepNavy,
            onBackground = OrionSoftWhite,
            surface = OrionMidnightSurface,
            onSurface = OrionSoftWhite,
            surfaceVariant = OrionGraphiteChrome,
            onSurfaceVariant = OrionMutedText,
            outline = customPrimary.copy(alpha = 0.45f),
            error = OrionCrimson
        )
    }

    val visuals = OrionVisualTokens(
        isLight = baseIsLight,
        accent = colorScheme.primary,
        highlight = colorScheme.secondary,
        glassSurface = colorScheme.surface.copy(alpha = effectiveAlpha),
        glassSurfaceSolid = colorScheme.surface,
        chromeBar = colorScheme.surfaceVariant.copy(alpha = (effectiveAlpha + 0.12f).coerceAtMost(1f)),
        windowBorder = if (settings.highContrastBorders) {
            colorScheme.onSurface.copy(alpha = 0.55f)
        } else {
            colorScheme.outline.copy(alpha = 0.65f)
        },
        activeWindowBorder = colorScheme.secondary.copy(alpha = if (settings.highContrastBorders) 0.95f else 0.72f),
        taskbarSurface = colorScheme.surface.copy(alpha = effectiveTaskbarAlpha),
        subtleDivider = if (baseIsLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f),
        textPrimary = colorScheme.onSurface,
        textSecondary = colorScheme.onSurfaceVariant,
        cornerRadius = settings.cornerRadiusDp.dp,
        showBorder = settings.windowBorderEnabled,
        enableHoverFx = settings.enableMouseHoverFx && settings.performanceProfile != PerformanceProfile.BATTERY_SAVER,
        reduceMotion = settings.reduceMotion || settings.performanceProfile == PerformanceProfile.BATTERY_SAVER,
        performanceProfile = settings.performanceProfile
    )

    val shapes = Shapes(
        small = RoundedCornerShape((settings.cornerRadiusDp * 0.5f).dp),
        medium = RoundedCornerShape((settings.cornerRadiusDp * 0.75f).dp),
        large = RoundedCornerShape(settings.cornerRadiusDp.dp)
    )

    val baseDensity = LocalDensity.current
    val customDensity = Density(
        density = baseDensity.density,
        fontScale = (baseDensity.fontScale * settings.fontScaleMultiplier).coerceIn(0.8f, 1.45f)
    )

    CompositionLocalProvider(
        LocalOrionVisuals provides visuals,
        LocalDensity provides customDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}
