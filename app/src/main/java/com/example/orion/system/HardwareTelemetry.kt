package com.example.orion.system

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import androidx.core.net.toUri
import com.example.orion.model.SystemTelemetry
import java.io.File

class HardwareTelemetry(private val context: Context) {

    private val ramHistory = ArrayDeque<Float>(24)

    fun readSnapshot(): SystemTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val ramTotalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val ramAvailMb = memInfo.availMem / (1024L * 1024L)
        val ramUsedMb = (ramTotalMb - ramAvailMb).coerceAtLeast(0L)
        val isLowRam = am?.isLowRamDevice ?: false

        val rt = Runtime.getRuntime()
        val jvmUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
        val jvmMaxMb = (rt.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)

        val ramFraction = (ramUsedMb.toFloat() / ramTotalMb.toFloat()).coerceIn(0f, 1f)
        if (ramHistory.size >= 24) ramHistory.removeFirst()
        ramHistory.addLast(ramFraction)

        // Storage via StatFs on app data directory
        val (storageUsedGb, storageTotalGb) = try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.toFloat() / (1024f * 1024f * 1024f)
            val avail = stat.availableBytes.toFloat() / (1024f * 1024f * 1024f)
            (total - avail).coerceAtLeast(0f) to total.coerceAtLeast(0.1f)
        } catch (_: Exception) {
            0f to 0f
        }

        // Battery
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        // Display metrics via DisplayManager
        val dm = context.getSystemService(DisplayManager::class.java)
        val defaultDisplay = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val displayWidth: Int
        val displayHeight: Int
        val refreshHz = defaultDisplay?.refreshRate ?: 60f
        if (defaultDisplay != null) {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            defaultDisplay.getRealMetrics(metrics)
            displayWidth = metrics.widthPixels
            displayHeight = metrics.heightPixels
        } else {
            val res = context.resources.displayMetrics
            displayWidth = res.widthPixels
            displayHeight = res.heightPixels
        }

        // Network
        val (netConnected, wifiConnected, netLabel) = readNetworkState()

        // Volume
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val mediaVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val mediaMax = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15

        return SystemTelemetry(
            ramUsedMb = ramUsedMb,
            ramTotalMb = ramTotalMb,
            isLowRamDevice = isLowRam,
            jvmUsedMb = jvmUsedMb,
            jvmMaxMb = jvmMaxMb,
            storageUsedGb = storageUsedGb,
            storageTotalGb = storageTotalGb,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempTenths / 10f,
            batteryVoltageMv = voltageMv,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            cpuMaxFreqMhz = readCpuMaxFreqMhz(),
            displayWidthPx = displayWidth,
            displayHeightPx = displayHeight,
            displayRefreshHz = refreshHz,
            networkLabel = netLabel,
            isWifiConnected = wifiConnected,
            isNetworkConnected = netConnected,
            mediaVolume = mediaVol,
            mediaMaxVolume = mediaMax,
            androidVersion = Build.VERSION.RELEASE ?: "",
            sdkInt = Build.VERSION.SDK_INT,
            deviceManufacturer = Build.MANUFACTURER ?: "Android",
            deviceModel = Build.MODEL ?: "Device",
            hardwareAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
            ramHistory = ramHistory.toList()
        )
    }

    private fun readNetworkState(): Triple<Boolean, Boolean, String> {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return Triple(false, false, "Unavailable")
            val active = cm.activeNetwork ?: return Triple(false, false, "Offline")
            val caps = cm.getNetworkCapabilities(active) ?: return Triple(false, false, "Offline")
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Triple(true, true, "Wi-Fi")
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Triple(true, false, "Mobile")
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Triple(true, false, "Ethernet")
                else -> Triple(true, false, "Connected")
            }
        } catch (_: Exception) {
            Triple(false, false, "Offline")
        }
    }

    private fun readCpuMaxFreqMhz(): Int {
        return try {
            val f = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
            if (f.exists() && f.canRead()) {
                val khz = f.readText().trim().toLongOrNull() ?: 0L
                (khz / 1000L).toInt()
            } else 0
        } catch (_: Exception) {
            0
        }
    }

    fun setMediaVolume(level: Int) {
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, level.coerceIn(0, max), 0)
        } catch (_: Exception) {
            // DND or restricted policy
        }
    }

    fun isNotificationListenerEnabled(): Boolean {
        return try {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val target = ComponentName(context, OrionNotificationListenerService::class.java).flattenToString()
            flat.contains(target)
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemSettings(action: String): Boolean {
        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openAppDetails(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
