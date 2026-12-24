package com.example.orion.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orion.state.OrionOsViewModel
import com.example.ui.theme.JetBrainsMonoFamily

private data class TermLine(val text: String, val isPrompt: Boolean = false, val isError: Boolean = false)

@Composable
fun OrionTerminalApp(vm: OrionOsViewModel) {
    val telemetry by vm.telemetry.collectAsState()
    val profiles by vm.profiles.collectAsState()
    val settings by vm.settings.collectAsState()
    val profileName = profiles.firstOrNull { it.id == settings.activeProfileId }?.displayName ?: "orion"

    var cwd by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    val history = remember {
        mutableStateListOf(
            TermLine("ORION OS 12 Internal Command Interpreter [v1.0.5]"),
            TermLine("Authorized app-private workspace & device diagnostics (non-root shell)."),
            TermLine("Type 'help' to list available commands.")
        )
    }
    val listState = rememberLazyListState()

    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.animateScrollToItem(history.lastIndex)
    }

    fun runInput(raw: String) {
        val trimmed = raw.trim()
        val prompt = "orion:/${cwd.ifEmpty { "" }}> $trimmed"
        history.add(TermLine(prompt, isPrompt = true))
        val res = vm.terminalInterpreter.execute(trimmed, cwd, telemetry, profileName)
        if (res.clearScreen) {
            history.clear()
        } else if (res.output.isNotEmpty()) {
            history.add(TermLine(res.output, isError = res.isError))
        }
        cwd = res.newCwd
        res.openApp?.let { vm.openApp(it) }
        res.setTheme?.let { vm.setThemeQuick(it) }
        res.setPerf?.let { vm.setPerformanceProfile(it) }
        if (res.lockRequested) vm.lockSession()
        command = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("help", "ls", "sysinfo", "mem", "battery", "display", "apps", "clear")) { chip ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF162136),
                    modifier = Modifier.clickable { runInput(chip) }
                ) {
                    Text(
                        chip,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = Color(0xFF7DD3FC),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(history) { line ->
                Text(
                    text = line.text,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = when {
                        line.isError -> Color(0xFFF87171)
                        line.isPrompt -> Color(0xFF38BDF8)
                        else -> Color(0xFFDCE6F7)
                    }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "/${cwd}>",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                color = Color(0xFF22D3EE)
            )
            Spacer(Modifier.width(6.dp))
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                placeholder = { Text("Enter command...", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = Color(0xFF64748B)) },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, color = Color.White),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { runInput(command) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF22D3EE),
                    unfocusedBorderColor = Color(0xFF1E293B),
                    cursorColor = Color(0xFF22D3EE)
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = { runInput(command) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
            ) {
                Text("Run", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
