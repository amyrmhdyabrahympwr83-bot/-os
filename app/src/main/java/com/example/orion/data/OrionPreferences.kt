package com.example.orion.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.orion.model.OrientationPolicy
import com.example.orion.model.OrionSettingsState
import com.example.orion.model.PerformanceProfile
import com.example.orion.model.PointerStyle
import com.example.orion.model.TaskbarAlignment
import com.example.orion.model.TaskbarSize
import com.example.orion.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.orionDataStore by preferencesDataStore(name = "orion_os_settings")

class OrionPreferences(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent")
        val CUSTOM_SECONDARY = longPreferencesKey("custom_secondary")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius")
        val WINDOW_BORDER = booleanPreferencesKey("window_border")
        val PERF_PROFILE = stringPreferencesKey("perf_profile")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ENABLE_GLASS_TINT = booleanPreferencesKey("enable_glass_tint")
        val TASKBAR_ALIGN = stringPreferencesKey("taskbar_align")
        val TASKBAR_SIZE = stringPreferencesKey("taskbar_size")
        val TASKBAR_OPACITY = floatPreferencesKey("taskbar_opacity")
        val TASKBAR_AUTO_HIDE = booleanPreferencesKey("taskbar_auto_hide")
        val SHOW_WIDGETS = booleanPreferencesKey("show_widgets")
        val SHOW_ICONS = booleanPreferencesKey("show_icons")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val GRID_SNAP = booleanPreferencesKey("grid_snap")
        val ORIENTATION = stringPreferencesKey("orientation")
        val LOCK_ON_LAUNCH = booleanPreferencesKey("lock_on_launch")
        val POINTER_STYLE = stringPreferencesKey("pointer_style")
        val POINTER_SCALE = floatPreferencesKey("pointer_scale")
        val MOUSE_HOVER_FX = booleanPreferencesKey("mouse_hover_fx")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val NOTIF_PREVIEWS = booleanPreferencesKey("notif_previews")
        val NOTIF_LISTENER_OPT_IN = booleanPreferencesKey("notif_listener_opt_in")
        val DND_ENABLED = booleanPreferencesKey("dnd_enabled")
        val TELEMETRY_POLL = booleanPreferencesKey("telemetry_poll")
        val APP_BRIGHTNESS = floatPreferencesKey("app_brightness")
        val SOUND_FX = booleanPreferencesKey("sound_fx")
        val ACTIVE_DESKTOP = longPreferencesKey("active_desktop")
        val ACTIVE_PROFILE = longPreferencesKey("active_profile")
    }

    val settingsFlow: Flow<OrionSettingsState> = context.orionDataStore.data.map { p ->
        OrionSettingsState(
            themePreset = ThemePreset.fromId(p[Keys.THEME_PRESET] ?: ThemePreset.MIDNIGHT.id),
            customAccentArgb = p[Keys.CUSTOM_ACCENT] ?: 0xFF3B82F6,
            customSecondaryArgb = p[Keys.CUSTOM_SECONDARY] ?: 0xFF22D3EE,
            glassOpacity = (p[Keys.GLASS_OPACITY] ?: 0.78f).coerceIn(0.45f, 1.0f),
            cornerRadiusDp = (p[Keys.CORNER_RADIUS] ?: 16f).coerceIn(4f, 28f),
            windowBorderEnabled = p[Keys.WINDOW_BORDER] ?: true,
            performanceProfile = PerformanceProfile.fromId(p[Keys.PERF_PROFILE] ?: PerformanceProfile.BALANCED.id),
            reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
            enableGlassTint = p[Keys.ENABLE_GLASS_TINT] ?: true,
            taskbarAlignment = TaskbarAlignment.fromId(p[Keys.TASKBAR_ALIGN] ?: TaskbarAlignment.CENTER.id),
            taskbarSize = TaskbarSize.fromId(p[Keys.TASKBAR_SIZE] ?: TaskbarSize.STANDARD.id),
            taskbarOpacity = (p[Keys.TASKBAR_OPACITY] ?: 0.80f).coerceIn(0.45f, 1.0f),
            taskbarAutoHide = p[Keys.TASKBAR_AUTO_HIDE] ?: false,
            showDesktopWidgets = p[Keys.SHOW_WIDGETS] ?: true,
            showDesktopIcons = p[Keys.SHOW_ICONS] ?: true,
            iconScale = (p[Keys.ICON_SCALE] ?: 1.0f).coerceIn(0.8f, 1.25f),
            desktopGridSnap = p[Keys.GRID_SNAP] ?: true,
            orientationPolicy = OrientationPolicy.fromId(p[Keys.ORIENTATION] ?: OrientationPolicy.LANDSCAPE_DEFAULT.id),
            lockOnLaunch = p[Keys.LOCK_ON_LAUNCH] ?: true,
            pointerStyle = PointerStyle.fromId(p[Keys.POINTER_STYLE] ?: PointerStyle.FLUENT_CYAN.id),
            pointerScale = (p[Keys.POINTER_SCALE] ?: 1.0f).coerceIn(0.75f, 1.6f),
            enableMouseHoverFx = p[Keys.MOUSE_HOVER_FX] ?: true,
            highContrastBorders = p[Keys.HIGH_CONTRAST] ?: false,
            fontScaleMultiplier = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            languageCode = p[Keys.LANGUAGE_CODE] ?: "en",
            notificationsEnabled = p[Keys.NOTIF_ENABLED] ?: true,
            showNotificationPreviews = p[Keys.NOTIF_PREVIEWS] ?: true,
            systemNotifListenerOptIn = p[Keys.NOTIF_LISTENER_OPT_IN] ?: false,
            dndEnabled = p[Keys.DND_ENABLED] ?: false,
            telemetryPollingEnabled = p[Keys.TELEMETRY_POLL] ?: true,
            appBrightness = (p[Keys.APP_BRIGHTNESS] ?: 1.0f).coerceIn(0.25f, 1.0f),
            soundEffectsEnabled = p[Keys.SOUND_FX] ?: true,
            activeDesktopId = p[Keys.ACTIVE_DESKTOP] ?: 1L,
            activeProfileId = p[Keys.ACTIVE_PROFILE] ?: 1L
        )
    }

    suspend fun update(transform: (OrionSettingsState) -> OrionSettingsState) {
        context.orionDataStore.edit { p ->
            val current = OrionSettingsState(
                themePreset = ThemePreset.fromId(p[Keys.THEME_PRESET] ?: ThemePreset.MIDNIGHT.id),
                customAccentArgb = p[Keys.CUSTOM_ACCENT] ?: 0xFF3B82F6,
                customSecondaryArgb = p[Keys.CUSTOM_SECONDARY] ?: 0xFF22D3EE,
                glassOpacity = p[Keys.GLASS_OPACITY] ?: 0.78f,
                cornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 16f,
                windowBorderEnabled = p[Keys.WINDOW_BORDER] ?: true,
                performanceProfile = PerformanceProfile.fromId(p[Keys.PERF_PROFILE] ?: PerformanceProfile.BALANCED.id),
                reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
                enableGlassTint = p[Keys.ENABLE_GLASS_TINT] ?: true,
                taskbarAlignment = TaskbarAlignment.fromId(p[Keys.TASKBAR_ALIGN] ?: TaskbarAlignment.CENTER.id),
                taskbarSize = TaskbarSize.fromId(p[Keys.TASKBAR_SIZE] ?: TaskbarSize.STANDARD.id),
                taskbarOpacity = p[Keys.TASKBAR_OPACITY] ?: 0.80f,
                taskbarAutoHide = p[Keys.TASKBAR_AUTO_HIDE] ?: false,
                showDesktopWidgets = p[Keys.SHOW_WIDGETS] ?: true,
                showDesktopIcons = p[Keys.SHOW_ICONS] ?: true,
                iconScale = p[Keys.ICON_SCALE] ?: 1.0f,
                desktopGridSnap = p[Keys.GRID_SNAP] ?: true,
                orientationPolicy = OrientationPolicy.fromId(p[Keys.ORIENTATION] ?: OrientationPolicy.LANDSCAPE_DEFAULT.id),
                lockOnLaunch = p[Keys.LOCK_ON_LAUNCH] ?: true,
                pointerStyle = PointerStyle.fromId(p[Keys.POINTER_STYLE] ?: PointerStyle.FLUENT_CYAN.id),
                pointerScale = p[Keys.POINTER_SCALE] ?: 1.0f,
                enableMouseHoverFx = p[Keys.MOUSE_HOVER_FX] ?: true,
                highContrastBorders = p[Keys.HIGH_CONTRAST] ?: false,
                fontScaleMultiplier = p[Keys.FONT_SCALE] ?: 1.0f,
                languageCode = p[Keys.LANGUAGE_CODE] ?: "en",
                notificationsEnabled = p[Keys.NOTIF_ENABLED] ?: true,
                showNotificationPreviews = p[Keys.NOTIF_PREVIEWS] ?: true,
                systemNotifListenerOptIn = p[Keys.NOTIF_LISTENER_OPT_IN] ?: false,
                dndEnabled = p[Keys.DND_ENABLED] ?: false,
                telemetryPollingEnabled = p[Keys.TELEMETRY_POLL] ?: true,
                appBrightness = p[Keys.APP_BRIGHTNESS] ?: 1.0f,
                soundEffectsEnabled = p[Keys.SOUND_FX] ?: true,
                activeDesktopId = p[Keys.ACTIVE_DESKTOP] ?: 1L,
                activeProfileId = p[Keys.ACTIVE_PROFILE] ?: 1L
            )
            val next = transform(current)
            p[Keys.THEME_PRESET] = next.themePreset.id
            p[Keys.CUSTOM_ACCENT] = next.customAccentArgb
            p[Keys.CUSTOM_SECONDARY] = next.customSecondaryArgb
            p[Keys.GLASS_OPACITY] = next.glassOpacity.coerceIn(0.45f, 1.0f)
            p[Keys.CORNER_RADIUS] = next.cornerRadiusDp.coerceIn(4f, 28f)
            p[Keys.WINDOW_BORDER] = next.windowBorderEnabled
            p[Keys.PERF_PROFILE] = next.performanceProfile.id
            p[Keys.REDUCE_MOTION] = next.reduceMotion
            p[Keys.ENABLE_GLASS_TINT] = next.enableGlassTint
            p[Keys.TASKBAR_ALIGN] = next.taskbarAlignment.id
            p[Keys.TASKBAR_SIZE] = next.taskbarSize.id
            p[Keys.TASKBAR_OPACITY] = next.taskbarOpacity.coerceIn(0.45f, 1.0f)
            p[Keys.TASKBAR_AUTO_HIDE] = next.taskbarAutoHide
            p[Keys.SHOW_WIDGETS] = next.showDesktopWidgets
            p[Keys.SHOW_ICONS] = next.showDesktopIcons
            p[Keys.ICON_SCALE] = next.iconScale.coerceIn(0.8f, 1.25f)
            p[Keys.GRID_SNAP] = next.desktopGridSnap
            p[Keys.ORIENTATION] = next.orientationPolicy.id
            p[Keys.LOCK_ON_LAUNCH] = next.lockOnLaunch
            p[Keys.POINTER_STYLE] = next.pointerStyle.id
            p[Keys.POINTER_SCALE] = next.pointerScale.coerceIn(0.75f, 1.6f)
            p[Keys.MOUSE_HOVER_FX] = next.enableMouseHoverFx
            p[Keys.HIGH_CONTRAST] = next.highContrastBorders
            p[Keys.FONT_SCALE] = next.fontScaleMultiplier.coerceIn(0.85f, 1.25f)
            p[Keys.LANGUAGE_CODE] = next.languageCode
            p[Keys.NOTIF_ENABLED] = next.notificationsEnabled
            p[Keys.NOTIF_PREVIEWS] = next.showNotificationPreviews
            p[Keys.NOTIF_LISTENER_OPT_IN] = next.systemNotifListenerOptIn
            p[Keys.DND_ENABLED] = next.dndEnabled
            p[Keys.TELEMETRY_POLL] = next.telemetryPollingEnabled
            p[Keys.APP_BRIGHTNESS] = next.appBrightness.coerceIn(0.25f, 1.0f)
            p[Keys.SOUND_FX] = next.soundEffectsEnabled
            p[Keys.ACTIVE_DESKTOP] = next.activeDesktopId
            p[Keys.ACTIVE_PROFILE] = next.activeProfileId
        }
    }
}
