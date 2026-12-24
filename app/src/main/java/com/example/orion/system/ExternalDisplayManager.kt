package com.example.orion.system

import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.orion.model.ExternalDisplayInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExternalDisplayManager(private val context: Context) {

    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private val _externalDisplays = MutableStateFlow<List<ExternalDisplayInfo>>(emptyList())
    val externalDisplays: StateFlow<List<ExternalDisplayInfo>> = _externalDisplays.asStateFlow()

    private val _activePresentationDisplayId = MutableStateFlow<Int?>(null)
    val activePresentationDisplayId: StateFlow<Int?> = _activePresentationDisplayId.asStateFlow()

    private var activePresentation: OrionSecondaryPresentation? = null

    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshDisplays()
        override fun onDisplayRemoved(displayId: Int) {
            if (_activePresentationDisplayId.value == displayId) {
                dismissPresentation()
            }
            refreshDisplays()
        }
        override fun onDisplayChanged(displayId: Int) = refreshDisplays()
    }

    fun start() {
        displayManager?.registerDisplayListener(listener, null)
        refreshDisplays()
    }

    fun stop() {
        dismissPresentation()
        displayManager?.unregisterDisplayListener(listener)
    }

    fun refreshDisplays() {
        val presentationDisplays = displayManager
            ?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            ?.map { it.displayId }
            ?.toSet() ?: emptySet()

        val list = displayManager?.displays
            ?.filter { it.displayId != Display.DEFAULT_DISPLAY }
            ?.map { d ->
                val metrics = DisplayMetrics()
                @Suppress("DEPRECATION")
                d.getRealMetrics(metrics)
                ExternalDisplayInfo(
                    displayId = d.displayId,
                    name = d.name ?: "External Display ${d.displayId}",
                    widthPx = metrics.widthPixels,
                    heightPx = metrics.heightPixels,
                    refreshHz = d.refreshRate,
                    isPresentationSupported = d.displayId in presentationDisplays
                )
            } ?: emptyList()
        _externalDisplays.value = list
    }

    fun launchPresentation(
        hostActivityContext: Context,
        displayId: Int,
        desktopName: String,
        openWindowsCount: Int
    ): Boolean {
        val target = displayManager?.getDisplay(displayId) ?: return false
        dismissPresentation()
        return try {
            val presentation = OrionSecondaryPresentation(
                outerContext = hostActivityContext,
                display = target,
                desktopName = desktopName,
                openWindowsCount = openWindowsCount
            )
            presentation.show()
            activePresentation = presentation
            _activePresentationDisplayId.value = displayId
            true
        } catch (_: Exception) {
            false
        }
    }

    fun dismissPresentation() {
        try {
            activePresentation?.dismiss()
        } catch (_: Exception) {
        }
        activePresentation = null
        _activePresentationDisplayId.value = null
    }
}

private class OrionSecondaryPresentation(
    outerContext: Context,
    display: Display,
    private val desktopName: String,
    private val openWindowsCount: Int
) : Presentation(outerContext, display), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedStateRegistryController.performRestore(savedInstanceState)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@OrionSecondaryPresentation)
            setViewTreeSavedStateRegistryOwner(this@OrionSecondaryPresentation)
            setContent {
                SecondaryDesktopScreen(
                    desktopName = desktopName,
                    resolution = "${context.resources.displayMetrics.widthPixels} × ${context.resources.displayMetrics.heightPixels}",
                    openWindowsCount = openWindowsCount
                )
            }
        }
        setContentView(view)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStop() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onStop()
    }
}

@Composable
private fun SecondaryDesktopScreen(
    desktopName: String,
    resolution: String,
    openWindowsCount: Int
) {
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    val dateStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF060C18), Color(0xFF0D2140), Color(0xFF082233))
                )
            )
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeStr,
                fontSize = 68.sp,
                fontWeight = FontWeight.Light,
                color = Color(0xFFF0F5FF)
            )
            Text(
                text = dateStr,
                fontSize = 20.sp,
                color = Color(0xFF7DD3FC)
            )
            Spacer(Modifier.height(18.dp))
            Surface(
                color = Color(0xB80E1729),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ORION OS 12 · External Display Mode",
                        color = Color(0xFFF0F5FF),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Workspace: $desktopName  ·  $resolution  ·  $openWindowsCount open window(s)",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }
        }
        // Bottom floating dock indicator
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.55f)
                .height(48.dp),
            color = Color(0xCC0E1729),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(Modifier.size(10.dp).background(Color(0xFF22D3EE), RoundedCornerShape(5.dp)))
                Text("ORION Extended Output Active", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                Text(timeStr, color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
        }
    }
}
