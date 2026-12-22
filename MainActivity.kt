package com.example.aviatoranalysis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONArray

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("aviator_data", MODE_PRIVATE)
        val saved = mutableListOf<Double>()
        try {
            val arr = JSONArray(prefs.getString("rounds", "[]"))
            for (i in 0 until arr.length()) saved.add(arr.getDouble(i))
        } catch (_: Exception) { }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AviatorApp(initial = saved, onSave = { rounds ->
                    val arr = JSONArray()
                    rounds.forEach { arr.put(it) }
                    prefs.edit().putString("rounds", arr.toString()).apply()
                })
            }
        }
    }
}

@Composable
private fun AviatorApp(initial: List<Double>, onSave: (List<Double>) -> Unit) {
    val rounds = remember { mutableStateListOf<Double>().apply { addAll(initial) } }
    var entry by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var window by remember { mutableIntStateOf(20) }
    val sample = rounds.take(window)
    val below2 = sample.count { it < 2.0 }
    val between2and5 = sample.count { it >= 2.0 && it < 5.0 }
    val above5 = sample.count { it >= 5.0 }
    val average = if (sample.isEmpty()) 0.0 else sample.average()
    val highest = sample.maxOrNull() ?: 0.0

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp)
        ) {
            item {
                Text("AVIATOR ANALYSIS", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("Manual tracker • Version 1.1", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ingiza multiplier", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = entry, onValueChange = { entry = it; error = "" }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Mfano: 2.45") }, suffix = { Text("x") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        Button(onClick = {
                            val value = entry.trim().replace(',', '.').toDoubleOrNull()
                            if (value == null || value < 1.0 || value > 1000000.0) error = "Weka multiplier halali kuanzia 1.00x kwenda juu."
                            else { rounds.add(0, value); onSave(rounds.toList()); entry = ""; error = "" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("HIFADHI ROUND") }
                        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item {
                Text("Live analysis dashboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Chagua idadi ya rounds za hivi karibuni za kuchambua:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(20, 50, 100).forEach { n ->
                        FilterChip(selected = window == n, onClick = { window = n }, label = { Text("$n rounds") }, enabled = rounds.isNotEmpty())
                    }
                }
                Text("Data inayotumika: ${sample.size} / $window", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Average", if (sample.isEmpty()) "—" else String.format("%.2fx", average), Modifier.weight(1f))
                    StatCard("Highest", if (sample.isEmpty()) "—" else String.format("%.2fx", highest), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Chini ya 2x", below2.toString(), Modifier.weight(1f))
                    StatCard("2x–5x", between2and5.toString(), Modifier.weight(1f))
                    StatCard("5x+", above5.toString(), Modifier.weight(1f))
                }
            }
            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Graph ya multipliers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Rounds za karibuni (mpya kushoto)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (sample.isEmpty()) Text("Ingiza rounds ili kuona graph.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else MultiplierChart(values = sample.take(30).reversed())
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Muhtasari wa uchambuzi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Chini ya 2x: ${percent(below2, sample.size)} • 2x–5x: ${percent(between2and5, sample.size)} • Zaidi ya 5x: ${percent(above5, sample.size)}")
                        Text("Hizi ni frequency na average za sample uliyochagua, si uwezekano wa round inayofuata.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Historia ya rounds", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { rounds.clear(); onSave(emptyList()) }, enabled = rounds.isNotEmpty()) { Text("Futa zote") }
                }
            }
            if (rounds.isEmpty()) item { Text("Bado hakuna data. Ingiza multiplier ya kwanza hapo juu.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else itemsIndexed(rounds.take(100)) { index, value ->
                Card { Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Round ${rounds.size - index}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(String.format("%.2fx", value), fontWeight = FontWeight.Bold)
                } }
            }
            item { Text("Kumbuka: Uchambuzi huu unaelezea data ya zamani tu. Hauwezi kuthibitisha au kutabiri multiplier ya round inayofuata.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun MultiplierChart(values: List<Double>) {
    val maxValue = (values.maxOrNull() ?: 2.0).coerceAtLeast(2.0)
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val left = 8f
        val right = size.width - 8f
        val top = 8f
        val bottom = size.height - 12f
        repeat(4) { i ->
            val y = top + (bottom - top) * i / 3f
            drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = 1f)
        }
        if (values.size == 1) {
            val y = bottom - (values[0].toFloat() / maxValue.toFloat()) * (bottom - top)
            drawCircle(lineColor, radius = 5f, center = Offset((left + right) / 2f, y))
        } else {
            val points = values.mapIndexed { index, value ->
                val x = left + (right - left) * index / (values.size - 1).coerceAtLeast(1)
                val y = bottom - (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) * (bottom - top)
                Offset(x, y)
            }
            points.zipWithNext().forEach { (a, b) -> drawLine(lineColor, a, b, strokeWidth = 3f, cap = StrokeCap.Round) }
            points.forEach { drawCircle(lineColor, radius = 3.5f, center = it) }
        }
    }
}

private fun percent(count: Int, total: Int): String = if (total == 0) "0%" else "%.1f%%".format(count * 100.0 / total)

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
