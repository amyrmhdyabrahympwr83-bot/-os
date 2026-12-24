package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.orion.model.OrientationPolicy
import com.example.orion.model.OrionAppId
import com.example.orion.state.OrionOsViewModel
import com.example.orion.ui.apps.OrionBrowserApp
import com.example.orion.ui.apps.OrionCalculatorApp
import com.example.orion.ui.apps.OrionCalendarApp
import com.example.orion.ui.apps.OrionFileExplorerApp
import com.example.orion.ui.apps.OrionMediaPlayerApp
import com.example.orion.ui.apps.OrionNotesApp
import com.example.orion.ui.apps.OrionPhotosApp
import com.example.orion.ui.apps.OrionSettingsApp
import com.example.orion.ui.apps.OrionStoreApp
import com.example.orion.ui.apps.OrionTaskManagerApp
import com.example.orion.ui.apps.OrionTerminalApp
import com.example.orion.ui.apps.OrionTextEditorApp
import com.example.orion.ui.shell.OrionDesktopShell
import com.example.ui.theme.OrionOsTheme

class MainActivity : ComponentActivity() {

    private val orionVm: OrionOsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveChrome()

        setContent {
            val settings by orionVm.settings.collectAsState()
            val startOpen by orionVm.startMenuOpen.collectAsState()
            val taskViewOpen by orionVm.taskViewOpen.collectAsState()
            val controlOpen by orionVm.controlCenterOpen.collectAsState()
            val notifOpen by orionVm.notificationCenterOpen.collectAsState()
            val runOpen by orionVm.runDialogOpen.collectAsState()
            val contextMenu by orionVm.contextMenu.collectAsState()
            val activeWindowId by orionVm.activeWindowId.collectAsState()

            LaunchedEffect(settings.orientationPolicy) {
                requestedOrientation = when (settings.orientationPolicy) {
                    OrientationPolicy.LANDSCAPE_DEFAULT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationPolicy.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    OrientationPolicy.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                }
            }

            BackHandler(
                enabled = startOpen || taskViewOpen || controlOpen || notifOpen || runOpen || contextMenu != null || activeWindowId != null
            ) {
                when {
                    contextMenu != null -> orionVm.dismissContextMenu()
                    runOpen -> orionVm.dismissRunDialog()
                    startOpen || taskViewOpen || controlOpen || notifOpen -> orionVm.closeAllOverlays()
                    activeWindowId != null -> orionVm.minimizeWindow(activeWindowId!!)
                }
            }

            OrionOsTheme(settings = settings) {
                OrionDesktopShell(vm = orionVm) { window ->
                    when (window.appId) {
                        OrionAppId.FILE_EXPLORER -> OrionFileExplorerApp(orionVm, window.payloadRef)
                        OrionAppId.BROWSER -> OrionBrowserApp(orionVm, window.payloadRef)
                        OrionAppId.NOTES -> OrionNotesApp(orionVm, window.payloadRef?.toLongOrNull())
                        OrionAppId.TEXT_EDITOR -> OrionTextEditorApp(orionVm, window.payloadRef)
                        OrionAppId.CALCULATOR -> OrionCalculatorApp(orionVm)
                        OrionAppId.PHOTOS -> OrionPhotosApp(orionVm, window.payloadRef)
                        OrionAppId.MEDIA_PLAYER -> OrionMediaPlayerApp(orionVm, window.payloadRef)
                        OrionAppId.CALENDAR -> OrionCalendarApp(orionVm)
                        OrionAppId.TERMINAL -> OrionTerminalApp(orionVm)
                        OrionAppId.TASK_MANAGER -> OrionTaskManagerApp(orionVm)
                        OrionAppId.STORE -> OrionStoreApp(orionVm)
                        OrionAppId.SETTINGS -> OrionSettingsApp(orionVm, window.payloadRef)
                    }
                }
            }
        }
    }

    private fun configureImmersiveChrome() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val isMeta = event.isMetaPressed
            val isAlt = event.isAltPressed
            val isCtrl = event.isCtrlPressed
            val isShift = event.isShiftPressed

            val combo: String? = when {
                isMeta && event.keyCode == KeyEvent.KEYCODE_E -> "WIN+E"
                isMeta && event.keyCode == KeyEvent.KEYCODE_D -> "WIN+D"
                isMeta && event.keyCode == KeyEvent.KEYCODE_R -> "WIN+R"
                isMeta && event.keyCode == KeyEvent.KEYCODE_L -> "WIN+L"
                isMeta && event.keyCode == KeyEvent.KEYCODE_S -> "WIN+S"
                isCtrl && isShift && event.keyCode == KeyEvent.KEYCODE_ESCAPE -> "CTRL+SHIFT+ESC"
                isAlt && event.keyCode == KeyEvent.KEYCODE_F4 -> "ALT+F4"
                isAlt && event.keyCode == KeyEvent.KEYCODE_TAB -> "ALT+TAB"
                event.keyCode == KeyEvent.KEYCODE_ESCAPE && !isCtrl && !isAlt -> {
                    if (orionVm.contextMenu.value != null || orionVm.startMenuOpen.value ||
                        orionVm.taskViewOpen.value || orionVm.controlCenterOpen.value ||
                        orionVm.notificationCenterOpen.value || orionVm.runDialogOpen.value
                    ) {
                        orionVm.dismissRunDialog()
                        orionVm.closeAllOverlays()
                        return true
                    }
                    null
                }
                else -> null
            }

            if (combo != null && !orionVm.isLocked.value && orionVm.handleGlobalShortcut(combo)) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
