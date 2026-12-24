package com.example.orion.system

import com.example.orion.model.OrionAppId
import com.example.orion.model.PerformanceProfile
import com.example.orion.model.SystemTelemetry
import com.example.orion.model.ThemePreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TerminalCommandResult(
    val output: String,
    val newCwd: String,
    val clearScreen: Boolean = false,
    val isError: Boolean = false,
    val openApp: OrionAppId? = null,
    val lockRequested: Boolean = false,
    val setTheme: ThemePreset? = null,
    val setPerf: PerformanceProfile? = null
)

class TerminalInterpreter(private val storage: WorkspaceStorage) {

    fun execute(
        rawLine: String,
        cwdRelative: String,
        telemetry: SystemTelemetry,
        profileName: String
    ): TerminalCommandResult {
        val line = rawLine.trim()
        if (line.isEmpty()) return TerminalCommandResult("", cwdRelative)

        val tokens = tokenize(line)
        val cmd = tokens.first().lowercase()
        val args = tokens.drop(1)

        return when (cmd) {
            "help", "?" -> TerminalCommandResult(
                output = """
                ORION OS 12 Internal Command Interpreter
                Scope: Authorized workspace storage & device diagnostics (non-root)

                Files:    ls [dir], cd <dir>, pwd, mkdir <name>, touch <file>,
                          cat <file>, write <file> <text>, rm <path>, cp <src> <dstDir>, mv <src> <dstDir>
                System:   sysinfo, mem, cpu, battery, display, storage, date, whoami
                Desktop:  apps, open <app>, theme <midnight|dark|light|dynamic>,
                          perf <performance|balanced|battery_saver>, lock
                Shell:    echo <text>, clear, help
                """.trimIndent(),
                newCwd = cwdRelative
            )
            "clear", "cls" -> TerminalCommandResult("", cwdRelative, clearScreen = true)
            "pwd" -> TerminalCommandResult(
                output = "/orion_workspace" + if (cwdRelative.isEmpty()) "" else "/$cwdRelative",
                newCwd = cwdRelative
            )
            "whoami" -> TerminalCommandResult(profileName, cwdRelative)
            "date" -> TerminalCommandResult(
                SimpleDateFormat("EEE, MMM d, yyyy  HH:mm:ss z", Locale.getDefault()).format(Date()),
                cwdRelative
            )
            "echo" -> TerminalCommandResult(args.joinToString(" "), cwdRelative)
            "ls", "dir" -> {
                val target = resolveRel(cwdRelative, args.firstOrNull() ?: "")
                val items = storage.listDirectory(target)
                if (items.isEmpty()) TerminalCommandResult("(empty directory)", cwdRelative)
                else TerminalCommandResult(
                    output = items.joinToString("\n") {
                        val tag = if (it.isDirectory) "[DIR]" else "     "
                        val size = if (it.isDirectory) "${it.childCount} items" else WorkspaceStorage.formatBytes(it.sizeBytes)
                        "$tag  ${it.name.padEnd(28)} $size"
                    },
                    newCwd = cwdRelative
                )
            }
            "cd" -> {
                val destArg = args.firstOrNull() ?: ""
                val resolved = if (destArg.isEmpty() || destArg == "~" || destArg == "/") ""
                else resolveRel(cwdRelative, destArg)
                val file = storage.resolveSafe(resolved)
                if (file.exists() && file.isDirectory) {
                    TerminalCommandResult("", storage.relativeOf(file))
                } else {
                    TerminalCommandResult("cd: directory not found: $destArg", cwdRelative, isError = true)
                }
            }
            "mkdir" -> {
                val name = args.firstOrNull() ?: return TerminalCommandResult("Usage: mkdir <folder>", cwdRelative, isError = true)
                val res = storage.createFolder(cwdRelative, name)
                res.fold(
                    onSuccess = { TerminalCommandResult("Created directory: ${it.relativePath}", cwdRelative) },
                    onFailure = { TerminalCommandResult("mkdir: ${it.message}", cwdRelative, isError = true) }
                )
            }
            "touch" -> {
                val name = args.firstOrNull() ?: return TerminalCommandResult("Usage: touch <filename>", cwdRelative, isError = true)
                val res = storage.createFile(cwdRelative, name, "")
                res.fold(
                    onSuccess = { TerminalCommandResult("Created file: ${it.relativePath}", cwdRelative) },
                    onFailure = { TerminalCommandResult("touch: ${it.message}", cwdRelative, isError = true) }
                )
            }
            "cat", "type" -> {
                val name = args.firstOrNull() ?: return TerminalCommandResult("Usage: cat <file>", cwdRelative, isError = true)
                val target = resolveRel(cwdRelative, name)
                storage.readText(target).fold(
                    onSuccess = { TerminalCommandResult(it.ifEmpty { "(empty file)" }, cwdRelative) },
                    onFailure = { TerminalCommandResult("cat: ${it.message}", cwdRelative, isError = true) }
                )
            }
            "write" -> {
                if (args.size < 2) return TerminalCommandResult("Usage: write <file> <text>", cwdRelative, isError = true)
                val target = resolveRel(cwdRelative, args.first())
                val body = args.drop(1).joinToString(" ")
                storage.writeText(target, body).fold(
                    onSuccess = { TerminalCommandResult("Wrote ${body.length} chars to ${it.relativePath}", cwdRelative) },
                    onFailure = { TerminalCommandResult("write: ${it.message}", cwdRelative, isError = true) }
                )
            }
            "rm", "del" -> {
                val name = args.firstOrNull() ?: return TerminalCommandResult("Usage: rm <path>", cwdRelative, isError = true)
                val target = resolveRel(cwdRelative, name)
                if (storage.delete(target)) TerminalCommandResult("Deleted: $target", cwdRelative)
                else TerminalCommandResult("rm: could not delete '$name'", cwdRelative, isError = true)
            }
            "cp" -> {
                if (args.size < 2) return TerminalCommandResult("Usage: cp <source> <destFolder>", cwdRelative, isError = true)
                val src = resolveRel(cwdRelative, args[0])
                val dst = resolveRel(cwdRelative, args[1])
                storage.copyInto(src, dst).fold(
                    onSuccess = { TerminalCommandResult("Copied to ${it.relativePath}", cwdRelative) },
                    onFailure = { TerminalCommandResult("cp: ${it.message}", cwdRelative, isError = true) }
                )
            }
            "mv" -> {
                if (args.size < 2) return TerminalCommandResult("Usage: mv <source> <destFolder>", cwdRelative, isError = true)
                val src = resolveRel(cwdRelative, args[0])
                val dst = resolveRel(cwdRelative, args[1])
                storage.moveInto(src, dst).fold(
                    onSuccess = { TerminalCommandResult("Moved to ${it.relativePath}", cwdRelative) },
                    onFailure = { TerminalCommandResult("mv: ${it.message}", cwdRelative, isError = true) }
                )
            }
            "sysinfo" -> TerminalCommandResult(
                output = """
                OS:           ORION OS 12 (Native Android Desktop Shell)
                Host:         ${telemetry.deviceManufacturer} ${telemetry.deviceModel}
                Android:      ${telemetry.androidVersion} (API ${telemetry.sdkInt})
                ABI:          ${telemetry.hardwareAbi}
                CPU Cores:    ${telemetry.cpuCores}${if (telemetry.cpuMaxFreqMhz > 0) " (${telemetry.cpuMaxFreqMhz} MHz max)" else ""}
                RAM:          ${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB
                Display:      ${telemetry.displayWidthPx}x${telemetry.displayHeightPx} @ ${"%.0f".format(telemetry.displayRefreshHz)} Hz
                Battery:      ${telemetry.batteryPercent}% ${if (telemetry.isCharging) "(Charging)" else "(Discharging)"}
                Network:      ${telemetry.networkLabel}
                """.trimIndent(),
                newCwd = cwdRelative
            )
            "mem" -> TerminalCommandResult(
                "System RAM: ${telemetry.ramUsedMb} MB used / ${telemetry.ramTotalMb} MB total  (Low-RAM flag: ${telemetry.isLowRamDevice})\n" +
                    "ORION Heap: ${telemetry.jvmUsedMb} MB used / ${telemetry.jvmMaxMb} MB max",
                cwdRelative
            )
            "cpu" -> TerminalCommandResult(
                "Logical Cores: ${telemetry.cpuCores}" +
                    if (telemetry.cpuMaxFreqMhz > 0) "\nMax Reported Freq: ${telemetry.cpuMaxFreqMhz} MHz" else "\nFreq: restricted by host OS",
                cwdRelative
            )
            "battery" -> TerminalCommandResult(
                "Level: ${telemetry.batteryPercent}%  State: ${if (telemetry.isCharging) "Charging" else "Battery"}  Temp: ${telemetry.batteryTempC}°C  Voltage: ${telemetry.batteryVoltageMv} mV",
                cwdRelative
            )
            "display" -> TerminalCommandResult(
                "Primary Display: ${telemetry.displayWidthPx} × ${telemetry.displayHeightPx} px @ ${"%.1f".format(telemetry.displayRefreshHz)} Hz",
                cwdRelative
            )
            "storage" -> TerminalCommandResult(
                "Host Storage: ${"%.1f".format(telemetry.storageUsedGb)} / ${"%.1f".format(telemetry.storageTotalGb)} GB used\n" +
                    "ORION Workspace: ${WorkspaceStorage.formatBytes(storage.totalWorkspaceSizeBytes())}",
                cwdRelative
            )
            "apps" -> TerminalCommandResult(
                OrionAppId.entries.joinToString("\n") { "${it.id.padEnd(16)} ${it.title} (v${it.latestVersion})" },
                cwdRelative
            )
            "open" -> {
                val query = args.joinToString(" ").lowercase().trim()
                val match = OrionAppId.entries.firstOrNull {
                    it.id == query || it.shortTitle.lowercase() == query || it.title.lowercase().contains(query)
                }
                if (match != null) TerminalCommandResult("Launching ${match.title}...", cwdRelative, openApp = match)
                else TerminalCommandResult("open: unknown app '$query'. Type 'apps' for list.", cwdRelative, isError = true)
            }
            "lock" -> TerminalCommandResult("Locking ORION session...", cwdRelative, lockRequested = true)
            "theme" -> {
                val t = args.firstOrNull()?.lowercase()?.let { ThemePreset.fromId(it) }
                if (t == null || args.isEmpty()) TerminalCommandResult("Usage: theme <midnight|dark|light|dynamic|custom>", cwdRelative, isError = true)
                else TerminalCommandResult("Theme switched to ${t.label}", cwdRelative, setTheme = t)
            }
            "perf" -> {
                val p = args.firstOrNull()?.lowercase()?.let { PerformanceProfile.fromId(it) }
                if (p == null || args.isEmpty()) TerminalCommandResult("Usage: perf <performance|balanced|battery_saver>", cwdRelative, isError = true)
                else TerminalCommandResult("Performance profile set to ${p.label}", cwdRelative, setPerf = p)
            }
            else -> TerminalCommandResult(
                "Command not recognized: '$cmd'. Type 'help' for supported internal commands.",
                cwdRelative,
                isError = true
            )
        }
    }

    private fun resolveRel(cwd: String, input: String): String {
        if (input.isEmpty() || input == ".") return cwd
        if (input.startsWith("/")) return input.trimStart('/').replace("..", "")
        val parts = (cwd.split("/") + input.split("/")).filter { it.isNotEmpty() && it != "." }
        val stack = ArrayDeque<String>()
        for (p in parts) {
            if (p == "..") {
                if (stack.isNotEmpty()) stack.removeLast()
            } else {
                stack.addLast(p)
            }
        }
        return stack.joinToString("/")
    }

    private fun tokenize(input: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (c in input) {
            when {
                c == '"' -> inQuotes = !inQuotes
                c.isWhitespace() && !inQuotes -> {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(c)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }
}
