package com.example.orion.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orion.state.OrionOsViewModel
import com.example.orion.system.CalculatorEngine
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.launch

@Composable
fun OrionCalculatorApp(vm: OrionOsViewModel) {
    val visuals = LocalOrionVisuals.current
    val scope = rememberCoroutineScope()
    val history by vm.calcHistory.collectAsState()

    var scientific by remember { mutableStateOf(true) }
    var useDegrees by remember { mutableStateOf(true) }
    var expression by remember { mutableStateOf("") }
    var displayResult by remember { mutableStateOf("0") }
    var isError by remember { mutableStateOf(false) }

    fun evaluateNow() {
        if (expression.isBlank()) return
        val res = CalculatorEngine.evaluate(expression, useDegrees)
        res.onSuccess { value ->
            val formatted = CalculatorEngine.formatResult(value)
            displayResult = formatted
            isError = false
            scope.launch { vm.repository.addCalcHistory(expression, formatted) }
            expression = formatted
        }.onFailure {
            displayResult = it.message ?: "Error"
            isError = true
        }
    }

    fun appendToken(token: String) {
        isError = false
        when (token) {
            "C" -> {
                expression = ""
                displayResult = "0"
            }
            "DEL" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
            "=" -> evaluateNow()
            else -> expression += token
        }
    }

    Row(modifier = Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.weight(1.7f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = !scientific, onClick = { scientific = false }, label = { Text("Standard") })
                FilterChip(selected = scientific, onClick = { scientific = true }, label = { Text("Scientific") })
                if (scientific) {
                    FilterChip(selected = useDegrees, onClick = { useDegrees = !useDegrees }, label = { Text(if (useDegrees) "DEG" else "RAD") })
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = visuals.chromeBar.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, visuals.windowBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                    Text(
                        text = expression.ifEmpty { " " },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 14.sp,
                        color = visuals.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = displayResult,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isError) MaterialTheme.colorScheme.error else visuals.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (scientific) {
                val sciRows = listOf(
                    listOf("sin(", "cos(", "tan(", "√(", "^"),
                    listOf("log(", "ln(", "(", ")", "π")
                )
                sciRows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { key ->
                            CalcKey(key, Modifier.weight(1f).height(38.dp), isSecondary = true) { appendToken(key) }
                        }
                    }
                }
            }

            val mainRows = listOf(
                listOf("C", "DEL", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("!", "0", ".", "=")
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                mainRows.forEach { row ->
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { key ->
                            val isAccent = key == "="
                            val isOp = key in setOf("÷", "×", "−", "+", "%", "C", "DEL")
                            CalcKey(key, Modifier.weight(1f).fillMaxHeight(), isAccent = isAccent, isSecondary = isOp) {
                                appendToken(key)
                            }
                        }
                    }
                }
            }
        }

        // Persistent history panel
        Surface(
            modifier = Modifier.weight(0.9f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp),
            color = visuals.chromeBar.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, visuals.subtleDivider)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("History", style = MaterialTheme.typography.titleSmall, color = visuals.textPrimary)
                    IconButton(onClick = { scope.launch { vm.repository.clearCalcHistory() } }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear history", tint = visuals.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                if (history.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No calculations yet", style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(history, key = { it.id }) { h ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = visuals.glassSurfaceSolid.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    expression = h.result
                                    displayResult = h.result
                                }
                            ) {
                                Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.End) {
                                    Text(h.expression, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = visuals.textSecondary, maxLines = 1)
                                    Text("= ${h.result}", fontFamily = JetBrainsMonoFamily, fontSize = 14.sp, color = visuals.highlight, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false,
    isSecondary: Boolean = false,
    onClick: () -> Unit
) {
    val visuals = LocalOrionVisuals.current
    val bg = when {
        isAccent -> visuals.accent
        isSecondary -> visuals.chromeBar
        else -> visuals.glassSurfaceSolid.copy(alpha = 0.72f)
    }
    val fg = when {
        isAccent -> Color.White
        isSecondary -> visuals.highlight
        else -> visuals.textPrimary
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, visuals.subtleDivider)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (label.length > 2) 12.sp else 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                textAlign = TextAlign.Center
            )
        }
    }
}
