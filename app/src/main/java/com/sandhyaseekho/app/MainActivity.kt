package com.sandhyaseekho.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.random.Random

enum class Operation(val label: String, val symbol: String) {
    ADD("Addition", "+"), SUBTRACT("Subtraction", "−"), MULTIPLY("Multiplication", "×")
}
data class Problem(val left: Int, val right: Int, val operation: Operation) {
    val answer: Int get() = when (operation) {
        Operation.ADD -> left + right
        Operation.SUBTRACT -> left - right
        Operation.MULTIPLY -> left * right
    }
    fun explanation() = when (operation) {
        Operation.ADD -> "Add the numbers: $left + $right = $answer."
        Operation.SUBTRACT -> "Subtract: $left − $right = $answer."
        Operation.MULTIPLY -> "Multiply: $left × $right = $answer."
    }
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SandhyaSeekhoApp() }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandhyaSeekhoApp() {
    var operation by remember { mutableStateOf(Operation.ADD) }
    var difficulty by remember { mutableStateOf("Easy") }
    var problem by remember { mutableStateOf(makeProblem(operation, difficulty)) }
    var answerText by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var showExplanation by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var attempted by remember { mutableIntStateOf(0) }

    fun nextQuestion() {
        problem = makeProblem(operation, difficulty)
        answerText = ""; feedback = ""; showExplanation = false
    }
    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF5B4BDB))) {
        Scaffold(topBar = { TopAppBar(title = {
            Column {
                Text("Sandhya Seekho", fontWeight = FontWeight.Bold)
                Text("Learn maths, one question at a time", style = MaterialTheme.typography.labelMedium)
            }
        }) }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Your progress")
                            Text("$score correct", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Questions tried")
                            Text("$attempted", style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
                Text("Choose a topic", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Operation.values().forEach { item ->
                        FilterChip(selected = operation == item, onClick = {
                            operation = item; nextQuestion()
                        }, label = { Text(item.label) })
                    }
                }
                Text("Difficulty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Easy", "Medium", "Hard").forEachIndexed { index, level ->
                        SegmentedButton(selected = difficulty == level, onClick = {
                            difficulty = level; nextQuestion()
                        }, shape = SegmentedButtonDefaults.itemShape(index, 3)) { Text(level) }
                    }
                }
                Card {
                    Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Solve this", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        Text("${problem.left} ${problem.operation.symbol} ${problem.right} = ?",
                            style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(value = answerText, onValueChange = {
                            answerText = it.filter { c -> c.isDigit() || c == '-' }.take(8)
                        }, label = { Text("Your answer") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            val entered = answerText.toIntOrNull()
                            if (entered == null) feedback = "Enter a number first."
                            else {
                                attempted++
                                if (entered == problem.answer) { score++; feedback = "Correct! Great work." }
                                else feedback = "Not quite. See the explanation below."
                                showExplanation = true
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Check answer") }
                        if (feedback.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(feedback, style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        if (showExplanation) {
                            Spacer(Modifier.height(8.dp))
                            Text(problem.explanation(), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                OutlinedButton(onClick = { nextQuestion() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Next question")
                }
                Text("Camera worksheet scanning is planned for a future update.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
fun makeProblem(operation: Operation, difficulty: String): Problem {
    val max = when (difficulty) { "Medium" -> 50; "Hard" -> 100; else -> 10 }
    var a = Random.nextInt(1, max + 1)
    var b = Random.nextInt(1, max + 1)
    if (operation == Operation.SUBTRACT && b > a) { val t = a; a = b; b = t }
    if (operation == Operation.MULTIPLY) {
        val factorMax = when (difficulty) { "Medium" -> 12; "Hard" -> 20; else -> 5 }
        a = Random.nextInt(1, factorMax + 1)
        b = Random.nextInt(1, factorMax + 1)
    }
    return Problem(a, b, operation)
}
