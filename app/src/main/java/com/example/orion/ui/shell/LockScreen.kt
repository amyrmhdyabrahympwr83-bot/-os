package com.example.orion.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orion.data.UserProfileEntity
import com.example.orion.model.SystemTelemetry
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrionLockScreen(
    wallpaperKey: String,
    wallpaperUri: String?,
    profile: UserProfileEntity?,
    telemetry: SystemTelemetry,
    onUnlock: (String?) -> Boolean
) {
    val visuals = LocalOrionVisuals.current
    val hasPin = !profile?.pinHash.isNullOrBlank()
    var now by remember { mutableStateOf(Date()) }
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    val timeStr = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val dateStr = remember(now) { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now) }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackground(
            wallpaperKey = wallpaperKey,
            wallpaperUri = wallpaperUri,
            scrimAlpha = 0.28f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x66060B16),
                            Color(0x44081224),
                            Color(0xAA050912)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: brand & real status pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionLogoMark(size = 24.dp)
                    Text(
                        text = "ORION OS 12",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFFF0F5FF),
                        letterSpacing = 1.4.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0x660B1221),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (telemetry.isNetworkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                contentDescription = telemetry.networkLabel,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(telemetry.networkLabel, style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                    Surface(
                        color = Color(0x660B1221),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Battery",
                                tint = if (telemetry.isCharging) Color(0xFF34D399) else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }

            // Center: clock + profile sign-in card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                        color = Color(0xFFF0F5FF),
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF93C5FD)
                    )
                }

                Surface(
                    modifier = Modifier
                        .widthIn(min = 248.dp, max = 300.dp)
                        .padding(start = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xB80E1729),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    shadowElevation = 18.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(visuals.accent, visuals.highlight))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "User profile",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = profile?.displayName ?: "Orion User",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = if (hasPin) "Enter local PIN to unlock" else "Ready to launch desktop",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9FB0CC)
                        )

                        Spacer(Modifier.height(12.dp))

                        if (hasPin) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(6) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx < pinInput.length) visuals.highlight
                                                else Color.White.copy(alpha = 0.22f)
                                            )
                                    )
                                }
                            }
                            AnimatedVisibility(visible = errorText != null, enter = fadeIn(), exit = fadeOut()) {
                                Text(
                                    text = errorText.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFCA5A5),
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("C", "0", "DEL")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                rows.forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        row.forEach { key ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color.White.copy(alpha = 0.10f),
                                                modifier = Modifier
                                                    .size(width = 62.dp, height = 42.dp)
                                                    .clickable {
                                                        errorText = null
                                                        when (key) {
                                                            "C" -> pinInput = ""
                                                            "DEL" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                            else -> if (pinInput.length < 6) {
                                                                pinInput += key
                                                                if (pinInput.length >= 4 && onUnlock(pinInput)) {
                                                                    pinInput = ""
                                                                }
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (key == "DEL") {
                                                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = Color.White, modifier = Modifier.size(18.dp))
                                                    } else {
                                                        Text(key, color = Color.White, style = MaterialTheme.typography.titleSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    if (!onUnlock(pinInput)) {
                                        errorText = "Incorrect PIN"
                                        pinInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = visuals.accent),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lock_unlock_button")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Unlock")
                            }
                        } else {
                            Button(
                                onClick = { onUnlock(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = visuals.accent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("lock_unlock_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sign In to Desktop")
                            }
                        }
                    }
                }
            }

            // Bottom honest disclaimer
            Text(
                text = "Local ORION session lock · Does not replace Android's system lock screen",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}
