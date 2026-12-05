package com.sandhyaseekho.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Locale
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

data class ChatLine(val fromUser: Boolean, val text: String)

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

    val context = LocalContext.current
    var chatInput by remember { mutableStateOf("") }
    var listeningMessage by remember { mutableStateOf("Tap the microphone and speak.") }
    val chat = remember {
        mutableStateListOf(
            ChatLine(false, "नमस्ते! मैं संध्या एआई हूँ। मैं आपको गणित सीखने में मदद करूँगी।")
        )
    }

    val tts = remember {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val hindi = Locale("hi", "IN")
                tts.setLanguage(hindi)
            }
        }
    }
    DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    fun answerLocally(message: String): String {
        val q = message.trim().lowercase(Locale.getDefault())
        return when {
            q.isBlank() -> "कृपया कुछ लिखें या बोलें।"
            q.contains("hello") || q == "hi" || q.contains("hey") || q.contains("नमस्ते") || q.contains("नमस्कार") ->
                "नमस्ते! आज आप गणित का कौन-सा विषय सीखना चाहते हैं?"
            q.contains("addition") || q.contains("add") || q.contains("जोड़") || q.contains("जमा") ->
                "जोड़ का मतलब है संख्याओं को मिलाना। उदाहरण के लिए, तीन और दो को जोड़ने पर पाँच मिलता है।"
            q.contains("subtract") || q.contains("minus") || q.contains("घटाना") ->
                "घटाने का मतलब है एक संख्या में से दूसरी संख्या कम करना। उदाहरण के लिए, सात में से चार घटाने पर तीन मिलता है।"
            q.contains("multiply") || q.contains("multiplication") || q.contains("times table") || q.contains("गुणा") ->
                "गुणा बार-बार जोड़ने का आसान तरीका है। उदाहरण के लिए, चार गुणा तीन का उत्तर बारह है।"
            q.contains("who are you") || q.contains("your name") || q.contains("तुम कौन") || q.contains("नाम") ->
                "मैं संध्या एआई हूँ, संध्या सीखो ऐप की पढ़ाई में मदद करने वाली सहायक।"
            q.contains("help") || q.contains("मदद") || q.contains("सहायता") ->
                "मैं जोड़, घटाव और गुणा समझा सकती हूँ। अभ्यास वाले भाग में आप विषय और कठिनाई भी चुन सकते हैं।"
            else ->
                "मैंने आपकी बात सुनी: $message। अभी मैं गणित से जुड़े कुछ सवालों के जवाब दे सकती हूँ। हर तरह की बातचीत के लिए सुरक्षित एआई बैकएंड जोड़ना बाकी है।"
        }
    }

    fun sendMessage(message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        chat.add(ChatLine(true, clean))
        val reply = answerLocally(clean)
        chat.add(ChatLine(false, reply))
        tts.language = Locale("hi", "IN")
        tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "sandhya-reply")
        chatInput = ""
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            listeningMessage = "Heard: $spoken"
            sendMessage(spoken)
        } else {
            listeningMessage = "I couldn't recognise that. Please try again."
        }
    }

    fun startListening() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Sandhya AI")
            }
            speechLauncher.launch(intent)
            listeningMessage = "Listening…"
        } catch (_: Exception) {
            listeningMessage = "Speech recognition is unavailable. Check that a speech service is installed."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else listeningMessage = "Microphone permission was denied. Allow it in Android Settings to use voice input."
    }

    fun onMicTap() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startListening()
        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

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
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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
                        Text(
                            "${problem.left} ${problem.operation.symbol} ${problem.right} = ?",
                            style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold
                        )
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
                            Text(feedback, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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

                HorizontalDivider()
                Text("Sandhya AI Assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("अपने सहायक से हिंदी में बात करें या संदेश लिखें।", style = MaterialTheme.typography.bodyMedium)
                Card {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        chat.takeLast(8).forEach { line ->
                            Surface(
                                color = if (line.fromUser) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text(
                                    (if (line.fromUser) "You: " else "Sandhya AI: ") + line.text,
                                    Modifier.fillMaxWidth().padding(10.dp)
                                )
                            }
                        }
                        Text(listeningMessage, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Message Sandhya AI") }
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onMicTap() }, modifier = Modifier.weight(1f)) {
                                Text("🎙 Speak")
                            }
                            Button(onClick = { sendMessage(chatInput) }, modifier = Modifier.weight(1f)) {
                                Text("Send")
                            }
                        }
                    }
                }
                Text(
                    "हिंदी आवाज़ पहचान और बोलने के लिए आपके डिवाइस में हिंदी भाषा का speech service/voice data उपलब्ध होना चाहिए। सभी विषयों पर बातचीत के लिए सुरक्षित AI backend जोड़ना बाकी है।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
