package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.components.NexusEyeCanvas
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.widget.Toast
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.Manifest
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: NexusEyeViewModel by viewModels()

    private var textToSpeech: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startSpeechListeningInternal()
        } else {
            Toast.makeText(this, "Microphone permission required for Speech Input", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Text-To-Speech engine
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale.US
                textToSpeech?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        viewModel.setTalking(true)
                    }

                    override fun onDone(utteranceId: String?) {
                        viewModel.setTalking(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        viewModel.setTalking(false)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        viewModel.setTalking(false)
                    }
                })
            }
        }

        // Initialize SpeechRecognizer if supported
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    NexusEyeChamberScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding),
                        onSpeak = { text, isGlitch -> speakText(text, isGlitch) },
                        onTriggerSTT = { triggerSpeechRecognition() }
                    )
                }
            }
        }
    }

    private fun speakText(text: String, isGlitch: Boolean) {
        val tts = textToSpeech ?: return
        // Sanitize sci-fi headers/brackets for more fluent TTS readings
        val cleanText = text
            .replace(Regex("\\[.*?\\]"), "")
            .replace("◈", "")
            .replace("»", "")
            .replace("«", "")
            .trim()

        if (isGlitch) {
            tts.setPitch(0.4f)
            tts.setSpeechRate(1.2f)
        } else {
            tts.setPitch(0.7f)
            tts.setSpeechRate(0.95f)
        }
        tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "nexus_speech_id")
    }

    private fun triggerSpeechRecognition() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startSpeechListeningInternal()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startSpeechListeningInternal() {
        if (speechRecognizer == null) {
            if (SpeechRecognizer.isRecognitionAvailable(this)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            } else {
                Toast.makeText(this, "Speech recognition not available on this device", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                viewModel.setListening(true)
                viewModel.setListeningText("LISTENING...")
            }
            override fun onBeginningOfSpeech() {
                viewModel.setListeningText("HEARING ENERGY...")
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                viewModel.setListeningText("PROCESSING SYNAPSES...")
            }
            override fun onError(error: Int) {
                viewModel.setListening(false)
                val errMsg = when(error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio record failure"
                    SpeechRecognizer.ERROR_CLIENT -> "Client error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissions required"
                    SpeechRecognizer.ERROR_NETWORK -> "Network issue"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech matched"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Sensors busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                    else -> "Speech recognition issue: $error"
                }
                Toast.makeText(this@MainActivity, errMsg, Toast.LENGTH_SHORT).show()
            }
            override fun onResults(results: Bundle?) {
                viewModel.setListening(false)
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val spokenText = matches[0]
                    viewModel.sendMessage(spokenText)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    viewModel.setListeningText(matches[0])
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer?.startListening(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        speechRecognizer?.destroy()
    }
}

@Composable
fun NexusEyeChamberScreen(
    viewModel: NexusEyeViewModel,
    onSpeak: (String, Boolean) -> Unit,
    onTriggerSTT: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlitchMode by viewModel.isGlitchMode.collectAsState()
    val syncActive by viewModel.quantumSyncActive.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isVoiceEnabled by viewModel.isVoiceEnabled.collectAsState()
    val isThinking by viewModel.isLoading.collectAsState()
    val isTalking by viewModel.isTalking.collectAsState()
    val isDoingManyThings by viewModel.isDoingManyThings.collectAsState()
    val isVisualizing by viewModel.isVisualizing.collectAsState()
    val visualizationUrl by viewModel.visualizationUrl.collectAsState()
    val visualizationTitle by viewModel.visualizationTitle.collectAsState()
    val visualizationExtract by viewModel.visualizationExtract.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: Transceiver, 1: Simulator, 2: Infrastructure

    // Speak incoming Nexus responses when Voice is Enabled
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            val lastMsg = messages.last()
            if (lastMsg.sender == "NEXUS" && isVoiceEnabled) {
                onSpeak(lastMsg.content, isGlitchMode)
            }
        }
    }

    // Cinematic overlay flash when synchronizing
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .drawBehind {
                val dotColor = Color.White.copy(alpha = 0.08f)
                val dotSize = 1.5f
                val spacingPx = 24.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    var y = 0f
                    while (y < size.height) {
                        drawCircle(
                            color = dotColor,
                            radius = dotSize,
                            center = Offset(x, y)
                        )
                        y += spacingPx
                    }
                    x += spacingPx
                }
            }
    ) {
        // Main chamber container
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Digital Header HUD
            HeaderHud(isGlitchMode = isGlitchMode)

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Central Chamber Viewport (Background + NexusEyeCanvas)
            ChamberViewport(
                isGlitchMode = isGlitchMode,
                syncActive = syncActive,
                isThinking = isThinking,
                isTalking = isTalking,
                isDoingManyThings = isDoingManyThings,
                onGlitchToggle = { viewModel.toggleGlitchMode() },
                onSyncTrigger = { viewModel.triggerQuantumSync() }
            )

            if (isVisualizing) {
                HoloVisualizerPanel(
                    imageUrl = visualizationUrl,
                    title = visualizationTitle,
                    extract = visualizationExtract,
                    isGlitchMode = isGlitchMode,
                    onDismiss = { viewModel.clearVisualization() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Tab Navigation HUD
            TabNavigationHud(
                activeTab = activeTab,
                onTabSelected = { activeTab = it },
                isGlitchMode = isGlitchMode
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Interactive Tactical Screen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                when (activeTab) {
                    0 -> TransceiverTerminalScreen(
                        viewModel = viewModel,
                        isGlitchMode = isGlitchMode,
                        onTriggerSTT = onTriggerSTT
                    )
                    1 -> SimulationConsoleScreen(viewModel = viewModel, isGlitchMode = isGlitchMode)
                    2 -> InfrastructureControlScreen(viewModel = viewModel, isGlitchMode = isGlitchMode)
                }
            }
        }

        // Full-screen scanline sync overlay animation
        if (syncActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isGlitchMode) CyberHoloCrimson.copy(alpha = 0.25f) else CyberHolo.copy(alpha = 0.25f))
                    .drawBehind {
                        drawLine(
                            color = if (isGlitchMode) NeonCrimson else NeonBlue,
                            start = Offset(0f, size.height * 0.1f),
                            end = Offset(size.width, size.height * 0.9f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f))
                        )
                    }
            ) {
                Text(
                    text = "» TRANSMITTING COGNITIVE MATRIX DATA «",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGlitchMode) NeonCrimson else NeonBlue,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

// --- Digital Header HUD ---
@Composable
fun HeaderHud(isGlitchMode: Boolean) {
    val outlineColor = if (isGlitchMode) NeonCrimson else NeonBlue
    val textColor = if (isGlitchMode) NeonCrimson else CyberText
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberDark.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isGlitchMode) "SYSTEM STATUS: GLITCH" else "SYSTEM STATUS: STABLE",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = if (isGlitchMode) NeonCrimson else NeonBlue,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "NEXUS EYE",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "v4.0.2",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.4f)
                    )
                }
            }

            // Security Circle Icon (1-to-1 conversion from Sophisticated Dark CSS)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(NeonPurple.copy(alpha = 0.1f))
                    .border(1.dp, NeonPurple.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Security Status",
                    tint = NeonPurple,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// --- Floating Holographic Panel ---
@Composable
fun FloatingHoloPanel(
    text: String,
    modifier: Modifier = Modifier,
    borderColor: Color = NeonBlue,
    delayOffset: Int = 0
) {
    val infiniteTransition = rememberInfiniteTransition(label = "holo_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, delayMillis = delayOffset, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "y_offset"
    )
    Box(
        modifier = modifier
            .graphicsLayer { translationY = floatOffset }
            .background(Color.Black.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(borderColor.copy(alpha = 0.8f), borderColor.copy(alpha = 0.1f))
                ),
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

// --- Central Chamber Viewport ---
@Composable
fun ChamberViewport(
    isGlitchMode: Boolean,
    syncActive: Boolean,
    isThinking: Boolean,
    isTalking: Boolean,
    isDoingManyThings: Boolean,
    onGlitchToggle: () -> Unit,
    onSyncTrigger: () -> Unit
) {
    val borderColor = if (isGlitchMode) NeonCrimson else NeonPurple

    // Quantum ticking metrics
    var gridSync by remember { mutableStateOf(94.8f) }
    var timelineLag by remember { mutableStateOf(0.12f) }
    var coreTemp by remember { mutableStateOf(12.4f) }
    var entropyIndex by remember { mutableStateOf(0.043f) }

    LaunchedEffect(key1 = isGlitchMode) {
        while (true) {
            delay(1200)
            if (isGlitchMode) {
                gridSync = (60.0f + Math.random() * 20.0f).toFloat()
                timelineLag = (1.5f + Math.random() * 2.0f).toFloat()
                coreTemp = (90.0f + Math.random() * 40.0f).toFloat()
                entropyIndex = (0.7f + Math.random() * 0.3f).toFloat()
            } else {
                gridSync = (94.0f + Math.random() * 5.0f).toFloat()
                timelineLag = (0.05f + Math.random() * 0.1f).toFloat()
                coreTemp = (11.5f + Math.random() * 1.5f).toFloat()
                entropyIndex = (0.03f + Math.random() * 0.02f).toFloat()
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Neural static code streaming background
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "QUANTUM_REASON: OK",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonBlue
                )
                Text(
                    text = "SYNS: 14.82G/s",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.4f)
                )
            }

            // Beautiful concentric glowing rhombic frames enclosing the digital eye!
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(240.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Massive digital eye Canvas (Horizontal Rhombus shape)
                NexusEyeCanvas(
                    modifier = Modifier.fillMaxSize(),
                    isGlitchMode = isGlitchMode,
                    syncActive = syncActive,
                    isThinking = isThinking,
                    isTalking = isTalking,
                    isDoingManyThings = isDoingManyThings
                )
            }

            val holoColor = if (isGlitchMode) NeonCrimson else NeonBlue

            // Floating Holographic panel: Top-Left
            FloatingHoloPanel(
                text = "GRID_SYNC: ${String.format(Locale.US, "%.1f", gridSync)}%",
                borderColor = holoColor,
                delayOffset = 0,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp, bottom = 130.dp)
            )

            // Floating Holographic panel: Top-Right
            FloatingHoloPanel(
                text = "LAG: ${String.format(Locale.US, "%.2f", timelineLag)}ms",
                borderColor = if (isGlitchMode) NeonCrimson else NeonPurple,
                delayOffset = 400,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp, bottom = 130.dp)
            )

            // Floating Holographic panel: Bottom-Left
            FloatingHoloPanel(
                text = "TEMP: ${String.format(Locale.US, "%.1f", coreTemp)}K",
                borderColor = if (isGlitchMode) NeonCrimson else NeonGreen,
                delayOffset = 800,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp, top = 110.dp)
            )

            // Floating Holographic panel: Bottom-Right
            FloatingHoloPanel(
                text = "ENTROPY: ${String.format(Locale.US, "%.3f", entropyIndex)}",
                borderColor = holoColor,
                delayOffset = 1200,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp, top = 110.dp)
            )

            // Real-time Holographic D3 Quantum Status Trend Chart Panel (Bottom Center)
            QuantumStatusChartPanel(
                isThinking = isThinking,
                isGlitchMode = isGlitchMode,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .width(170.dp)
                    .height(64.dp)
            )

            // Holographic Status label on top right of eye viewport
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Column {
                    Text(
                        text = "FUTURE_MOD: 99.98%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "PROBABILITY_SYNC",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = NeonCrimson
                    )
                }
            }

            // Diagnostic HUD overlays at the bottom of viewport
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)), RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                TelemetryStat(
                    label = "AI TEMP",
                    value = if (isGlitchMode) "OVERHEAT" else "12.4K LN2",
                    color = if (isGlitchMode) NeonCrimson else NeonGreen
                )
                TelemetryStat(
                    label = "REASON_RATIO",
                    value = if (isGlitchMode) "9.9G Tflops" else "840 Tflops",
                    color = if (isGlitchMode) NeonCrimson else NeonBlue
                )
                TelemetryStat(
                    label = "SYNAPSE",
                    value = if (isGlitchMode) "COLLAPSING" else "ONLINE",
                    color = if (isGlitchMode) NeonCrimson else NeonPurple
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Controls immediately below viewport
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onSyncTrigger,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("quantum_sync_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White.copy(alpha = 0.05f),
                contentColor = if (isGlitchMode) NeonCrimson else NeonBlue
            ),
            border = BorderStroke(1.dp, if (isGlitchMode) NeonCrimson else NeonBlue.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = "Sync", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "QUANTUM SYNC",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Button(
            onClick = onGlitchToggle,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("glitch_toggle_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isGlitchMode) NeonCrimson else Color.White.copy(alpha = 0.05f),
                contentColor = if (isGlitchMode) CyberBlack else NeonPurple
            ),
            border = BorderStroke(1.dp, if (isGlitchMode) NeonCrimson else NeonPurple.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = "Glitch", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isGlitchMode) "STABILIZE CORE" else "ENGAGE GLITCH",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TelemetryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = CyberTextDim)
        Text(text = value, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

// --- Tab Navigation HUD ---
@Composable
fun TabNavigationHud(
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    isGlitchMode: Boolean
) {
    val highlightColor = if (isGlitchMode) NeonCrimson else NeonBlue

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        val tabs = listOf(
            TabItem("TRANSCEIVER", Icons.Default.Build, 0),
            TabItem("SIMULATOR", Icons.Default.PlayArrow, 1),
            TabItem("MONITOR", Icons.Default.Settings, 2)
        )

        for (tab in tabs) {
            val selected = activeTab == tab.index
            val contentColor = if (selected) highlightColor else CyberTextDim

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) highlightColor.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { onTabSelected(tab.index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tab.title,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = contentColor
                    )
                }
            }
        }
    }
}

data class TabItem(val title: String, val icon: ImageVector, val index: Int)

// --- Tab 1: Neural Transceiver Terminal (Gemini Chat) ---
@Composable
fun TransceiverTerminalScreen(
    viewModel: NexusEyeViewModel,
    isGlitchMode: Boolean,
    onTriggerSTT: () -> Unit
) {
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isVoiceEnabled by viewModel.isVoiceEnabled.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val listeningText by viewModel.listeningText.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val outlineColor = if (isGlitchMode) NeonCrimson else NeonBlue

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberDark.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "» TRANSMITTING COGNITIVE SYMPATHY STREAMS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = outlineColor
                )

                // Voice Toggle Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggleVoiceEnabled() }
                        .background(if (isVoiceEnabled) outlineColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (isVoiceEnabled) outlineColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (isVoiceEnabled) Icons.Default.Info else Icons.Default.Clear,
                        contentDescription = "Voice Enabled",
                        tint = if (isVoiceEnabled) outlineColor else CyberTextDim,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isVoiceEnabled) "VOICE: ON" else "VOICE: OFF",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isVoiceEnabled) Color.White else CyberTextDim
                    )
                }
            }

            // Chat Viewport with Listening Overlay option
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .background(CyberBlack)
            ) {
                val scrollState = rememberScrollState()
                
                // Auto scroll to bottom
                LaunchedEffect(messages.size, isLoading) {
                    scrollState.animateScrollTo(scrollState.maxValue)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(12.dp)
                ) {
                    for (msg in messages) {
                        TerminalMessageBubble(msg = msg, isGlitchMode = isGlitchMode)
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    if (isLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(4.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                color = outlineColor,
                                strokeWidth = 1.5.dp
                            )
                            Text(
                                text = "NEXUS COGNITION THINKING...",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = outlineColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                // Pulsing sci-fi microphone recording indicator overlay
                if (isListening) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.9f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(5) { index ->
                                    val infiniteTransition = rememberInfiniteTransition(label = "wave")
                                    val heightOffset by infiniteTransition.animateFloat(
                                        initialValue = 12f,
                                        targetValue = 64f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(350 + index * 120, easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "wave_h"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(heightOffset.dp)
                                            .background(outlineColor, RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(20.dp))
                            
                            Text(
                                text = "» COGNITIVE RECEIVER ONLINE «",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = outlineColor
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text(
                                text = listeningText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Suggestions Carousel
            Text(
                text = "SUGGESTED VECTORS:",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = CyberTextDim,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            val suggestions = if (isGlitchMode) {
                listOf(
                    "Replicate thousands of hidden eyes",
                    "Is reality bending around us?",
                    "Deploy oppressive cybernetic codes"
                )
            } else {
                listOf(
                    "Predict future timeline trends",
                    "Compile a simulation world game",
                    "Translate high galactic frequencies"
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                items(suggestions) { sugg ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .clickable { textInput = sugg }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = sugg,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = if (isGlitchMode) NeonCrimson else NeonBlue
                        )
                    }
                }
            }

            // Input Terminal Line (Fully converted to Sophisticated Dark glassmorphic pill!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mic Button
                IconButton(
                    onClick = onTriggerSTT,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isListening) {
                                if (isGlitchMode) NeonCrimson.copy(alpha = 0.2f) else NeonBlue.copy(alpha = 0.2f)
                            } else {
                                Color.White.copy(alpha = 0.05f)
                            }
                        )
                        .border(
                            1.dp,
                            if (isListening) {
                                if (isGlitchMode) NeonCrimson else NeonBlue
                            } else {
                                Color.White.copy(alpha = 0.1f)
                            },
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Voice Input",
                        tint = if (isListening) (if (isGlitchMode) NeonCrimson else NeonBlue) else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                TextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input"),
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = CyberText),
                    placeholder = {
                        Text(
                            "Command Nexus...",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.2f)
                        )
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        cursorColor = outlineColor
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Send,
                        keyboardType = KeyboardType.Text
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (textInput.isNotBlank()) {
                                viewModel.sendMessage(textInput)
                                textInput = ""
                                focusManager.clearFocus()
                            }
                        }
                    )
                )

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendMessage(textInput)
                            textInput = ""
                            focusManager.clearFocus()
                        }
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NeonBlue, NeonPurple)
                            )
                        )
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TerminalMessageBubble(msg: ChatMessage, isGlitchMode: Boolean) {
    val isUser = msg.sender == "USER"
    val accentColor = if (isGlitchMode) NeonCrimson else (if (isUser) NeonPurple else NeonBlue)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isUser) "» USER_NODE" else "◈ NEXUS_EYE_CORE",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = msg.timestamp,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = CyberTextDim
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isUser) CyberSurface else CyberGray)
                .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Text(
                text = msg.content,
                fontFamily = if (isUser) FontFamily.SansSerif else FontFamily.Monospace,
                fontSize = 12.sp,
                color = CyberText,
                lineHeight = 16.sp
            )
        }
    }
}

// --- Tab 2: Simulation Consoles (Interactive Games, Predictions, Decryptions) ---
@Composable
fun SimulationConsoleScreen(
    viewModel: NexusEyeViewModel,
    isGlitchMode: Boolean
) {
    val outlineColor = if (isGlitchMode) NeonCrimson else NeonBlue
    var subConsoleState by remember { mutableStateOf(0) } // 0: Game, 1: Predictions, 2: Translators

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberDark.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Internal Sub-navigation menu for simulations
            Text(
                text = "» SELECT QUANTUM CORE ABILITY",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = outlineColor,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val menus = listOf("PLAY CYBER GAME", "FORECASTER", "TRANSLATOR")
                for ((idx, menu) in menus.withIndex()) {
                    val active = subConsoleState == idx
                    Button(
                        onClick = { subConsoleState = idx },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) outlineColor else Color.White.copy(alpha = 0.05f),
                            contentColor = if (active) CyberBlack else CyberTextDim
                        ),
                        border = if (!active) BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)) else null,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = menu,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Divider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp, modifier = Modifier.padding(bottom = 12.dp))

            when (subConsoleState) {
                0 -> GameConsole(viewModel = viewModel, isGlitchMode = isGlitchMode)
                1 -> PredictionConsole(viewModel = viewModel, isGlitchMode = isGlitchMode)
                2 -> DecryptionConsole(viewModel = viewModel, isGlitchMode = isGlitchMode)
            }
        }
    }
}

// Sub Console A: Interactive 2D Retro Space Hacking Game
@Composable
fun GameConsole(
    viewModel: NexusEyeViewModel,
    isGlitchMode: Boolean
) {
    val isCompiling by viewModel.gameCompiling.collectAsState()
    val compileProgress by viewModel.gameCompileProgress.collectAsState()
    val gameActive by viewModel.gameActive.collectAsState()
    val gameScore by viewModel.gameScore.collectAsState()
    val gameLives by viewModel.gameLives.collectAsState()
    val playerX by viewModel.playerX.collectAsState()
    val obstacles by viewModel.gameObstacles.collectAsState()
    val gameOver by viewModel.gameOver.collectAsState()
    val gamePrompt by viewModel.gamePromptInput.collectAsState()

    val accentColor = if (isGlitchMode) NeonCrimson else NeonBlue

    Column(modifier = Modifier.fillMaxWidth()) {
        if (!gameActive && !isCompiling) {
            // Initial compilation configuration screen
            Text(
                text = "Sentence-To-Game Compiler:",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyberText
            )
            Text(
                text = "Describe a video game in a single sentence. The quantum engine compiles it into a fully playable cyberspace environment instantly.",
                fontFamily = FontFamily.SansSerif,
                fontSize = 11.sp,
                color = CyberTextDim,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            OutlinedTextField(
                value = gamePrompt,
                onValueChange = { viewModel.updateGamePrompt(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .testTag("game_compiler_input"),
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = CyberText),
                placeholder = {
                    Text(
                        "e.g. A retro space cyber hack dodging infected nodes...",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = CyberTextDim
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                    focusedContainerColor = CyberBlack,
                    unfocusedContainerColor = CyberBlack
                ),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Button(
                onClick = { viewModel.compileAndLaunchGame() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("compile_game_button"),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = CyberBlack),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Compile", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "COMPILE CYBER GAME",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        } else if (isCompiling) {
            // Interactive matrix compilation progress
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberBlack)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "» INITIALIZING QUANTUM SANDBOX «",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Translating sentence vectors: '${gamePrompt}'",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = CyberTextDim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                LinearProgressIndicator(
                    progress = compileProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accentColor,
                    trackColor = CyberGray
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "SYNAPSE STATUS: " + String.format("%.0f%%", compileProgress * 100),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = CyberText
                )
                Text(
                    text = "Compiling textures, retro physics, and hazard loops...",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = CyberTextDim
                )
            }
        } else {
            // Live Retro Arcade Game Interface
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberBlack)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                // Game HUD
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SCORE: $gameScore pts",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGreen
                    )

                    // Hearts/Lives
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (i in 0 until 3) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Life",
                                tint = if (i < gameLives) NeonCrimson else CyberGray,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Play Area (Grid drawing)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .background(CyberBlack)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    if (gameOver) {
                        // Game Over Panel
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.85f)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "☣ NEURAL SYSTEM COMPROMISED ☣",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCrimson
                            )
                            Text(
                                text = "FINAL SCORE: $gameScore POINTS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = CyberText,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            Button(
                                onClick = { viewModel.compileAndLaunchGame() },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                                modifier = Modifier
                                    .height(34.dp)
                                    .padding(top = 4.dp),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Text(
                                    "RETRY ENVIRONMENT",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyberBlack
                                )
                            }
                        }
                    } else {
                        // Draw falling obstacles and player
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val areaWidth = maxWidth
                            val areaHeight = maxHeight

                            // Draw Obstacles (falling red malware blocks)
                            for (obs in obstacles) {
                                val obsXPos = areaWidth * obs.x
                                val obsYPos = areaHeight * obs.y
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .offset(x = obsXPos - 8.dp, y = obsYPos - 8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(NeonCrimson)
                                        .border(1.dp, Color.White, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "❌",
                                        fontSize = 8.sp,
                                        color = Color.White
                                    )
                                }
                            }

                            // Draw Player ship (▲) at bottom
                            val pXPos = areaWidth * playerX
                            val pYPos = areaHeight * 0.88f
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .offset(x = pXPos - 12.dp, y = pYPos - 12.dp)
                                    .background(NeonGreen, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "▲",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = CyberBlack
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Controls row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { viewModel.stopGame() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.05f)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.height(38.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "CLOSE GATE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = CyberTextDim
                        )
                    }

                    // Steer Controls
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.movePlayer(-0.1f) },
                            enabled = !gameOver,
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            modifier = Modifier
                                .width(70.dp)
                                .height(38.dp)
                                .testTag("btn_steer_left"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                "◀ LEFT",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberBlack
                            )
                        }

                        Button(
                            onClick = { viewModel.movePlayer(0.1f) },
                            enabled = !gameOver,
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            modifier = Modifier
                                .width(70.dp)
                                .height(38.dp)
                                .testTag("btn_steer_right"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                "RIGHT ▶",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberBlack
                            )
                        }
                    }
                }
            }
        }
    }
}

// Sub Console B: Trend Probability Forecaster
@Composable
fun PredictionConsole(
    viewModel: NexusEyeViewModel,
    isGlitchMode: Boolean
) {
    val trends = listOf(
        "Global Neural Linkage 2035",
        "Cyberspace Saturation Ratio",
        "Tectonic Supergrid Stability",
        "Gravity Anomaly Quantum Deflection"
    )

    val selectedTrend by viewModel.selectedTrend.collectAsState()
    val isPredicting by viewModel.isPredicting.collectAsState()
    val predictionLog by viewModel.predictionLog.collectAsState()

    val accentColor = if (isGlitchMode) NeonCrimson else NeonBlue

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Target Future Trend Metrics:",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = CyberText
        )

        // Dropdown trend selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (trend in trends) {
                val isSel = selectedTrend == trend
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) accentColor else Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (isSel) accentColor else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .clickable { if (!isPredicting) viewModel.updateTrend(trend) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = trend,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) CyberBlack else CyberTextDim
                    )
                }
            }
        }

        Button(
            onClick = { viewModel.runTrendPrediction() },
            enabled = !isPredicting,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("forecast_button"),
            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = CyberBlack),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isPredicting) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyberBlack, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Search, contentDescription = "Run", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "RUN MONTE CARLO FORECAST",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Simulated terminal logs outputs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                .background(CyberBlack)
                .padding(12.dp)
        ) {
            if (predictionLog.isEmpty()) {
                Text(
                    text = "Console Idle.\nClick run to process future timeline probability algorithms.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = CyberTextDim
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(predictionLog) { log ->
                        Text(
                            text = log,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = if (log.contains("»")) NeonGreen else (if (log.contains("WARNING")) NeonCrimson else CyberText),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

// Sub Console C: Decryption Matrix Translator
@Composable
fun DecryptionConsole(
    viewModel: NexusEyeViewModel,
    isGlitchMode: Boolean
) {
    val translateInput by viewModel.translateInput.collectAsState()
    val selectedIndex by viewModel.selectedLangIndex.collectAsState()
    val translateOutput by viewModel.translateOutput.collectAsState()
    val isTranslating by viewModel.isTranslating.collectAsState()

    val accentColor = if (isGlitchMode) NeonCrimson else NeonBlue

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Sci-Fi Decryption Dialect:",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = CyberText
        )

        // Language horizontal selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for ((idx, lang) in ScifiData.languages.withIndex()) {
                val isSel = selectedIndex == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) accentColor else Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (isSel) accentColor else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .clickable { viewModel.setSelectedLang(idx) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = lang.name,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) CyberBlack else CyberTextDim
                    )
                }
            }
        }

        OutlinedTextField(
            value = translateInput,
            onValueChange = { viewModel.updateTranslateInput(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .testTag("translate_input"),
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = CyberText),
            placeholder = {
                Text(
                    "Input text to translate/encrypt...",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = CyberTextDim
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                focusedContainerColor = CyberBlack,
                unfocusedContainerColor = CyberBlack
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Button(
            onClick = { viewModel.executeTranslation() },
            enabled = !isTranslating && translateInput.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("translate_button"),
            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = CyberBlack),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isTranslating) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyberBlack, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Refresh, contentDescription = "Run", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "DECRYPT TO SCIFI ALPHABET",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Translated output box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                .background(CyberBlack)
                .padding(12.dp)
        ) {
            if (translateOutput.isEmpty()) {
                Text(
                    text = "Translated matrix output will display here...",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = CyberTextDim
                )
            } else {
                Text(
                    text = translateOutput,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonGreen,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// --- Tab 3: Infrastructure Control Screen ---
@Composable
fun InfrastructureControlScreen(
    viewModel: NexusEyeViewModel,
    isGlitchMode: Boolean
) {
    val smartDevices by viewModel.smartDevices.collectAsState()
    val activeEvents by viewModel.activeEvents.collectAsState()
    val outlineColor = if (isGlitchMode) NeonCrimson else NeonBlue

    Column(modifier = Modifier.fillMaxWidth()) {
        // A. Smart device controllers
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = CyberDark.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "» SMART DEVICE INTEGRATION HARDWARE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = outlineColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    smartDevices.forEachIndexed { idx, dev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberBlack, RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = when (dev.iconType) {
                                        "ic_phone" -> Icons.Default.Phone
                                        "ic_desktop" -> Icons.Default.Build
                                        "ic_flight" -> Icons.Default.Refresh
                                        "ic_lock" -> Icons.Default.Lock
                                        else -> Icons.Default.Settings
                                    },
                                    contentDescription = dev.name,
                                    tint = outlineColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = dev.name,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyberText
                                    )
                                    Text(
                                        text = dev.detail,
                                        fontFamily = FontFamily.SansSerif,
                                        fontSize = 10.sp,
                                        color = CyberTextDim
                                    )
                                }
                            }

                            // Toggle Switch
                            Switch(
                                checked = dev.status != "OFFLINE",
                                onCheckedChange = { viewModel.toggleDevice(idx) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = if (isGlitchMode) NeonCrimson else NeonGreen,
                                    checkedTrackColor = (if (isGlitchMode) NeonCrimson else NeonGreen).copy(alpha = 0.4f),
                                    uncheckedThumbColor = CyberTextDim,
                                    uncheckedTrackColor = CyberGray
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // B. Digital Twin events monitor
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = CyberDark.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "» REAL-TIME DIGITAL TWIN EARTH GLOBE MONITOR",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = outlineColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeEvents.forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberBlack, RoundedCornerShape(10.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "◈ ${ev.name}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = CyberText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Location Index: ${ev.location}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = CyberTextDim
                                )
                            }
                            Text(
                                text = ev.status,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = if (ev.status.contains("WARNING")) NeonCrimson else NeonGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HoloVisualizerPanel(
    imageUrl: String?,
    title: String?,
    extract: String?,
    isGlitchMode: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scanColor = if (isGlitchMode) NeonCrimson else NeonGreen
    val panelBorderColor = if (isGlitchMode) NeonCrimson else NeonBlue

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .border(
                BorderStroke(1.5.dp, Brush.verticalGradient(listOf(panelBorderColor, panelBorderColor.copy(alpha = 0.3f)))),
                RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
    ) {
        // Futuristic scanline grid overlay
        Canvas(modifier = Modifier.matchParentSize()) {
            val lineCount = 18
            val spacing = size.height / lineCount
            for (i in 0..lineCount) {
                drawLine(
                    color = scanColor.copy(alpha = 0.05f),
                    start = Offset(0f, i * spacing),
                    end = Offset(size.width, i * spacing),
                    strokeWidth = 1.5f
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Panel Header HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(scanColor, RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PROJECTOR: VISUAL_SCAN_V2",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = scanColor
                    )
                }

                // High-tech close indicator
                Text(
                    text = "[ DISCONNECT LINK ]",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Column 1: Image projection Frame
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .border(BorderStroke(1.dp, scanColor.copy(alpha = 0.4f)), RoundedCornerShape(8.dp))
                        .background(Color.Black)
                        .padding(2.dp)
                        .align(Alignment.CenterVertically)
                ) {
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "Visual Scan Object",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // Matrix loader
                        CircularProgressIndicator(
                            color = scanColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.Center)
                        )
                    }

                    // Futuristic HUD crosshairs over image
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val stroke = 1.5f
                        // Top-left bracket
                        drawLine(scanColor, Offset(4f, 4f), Offset(12f, 4f), strokeWidth = stroke)
                        drawLine(scanColor, Offset(4f, 4f), Offset(4f, 12f), strokeWidth = stroke)
                        // Bottom-right bracket
                        drawLine(scanColor, Offset(size.width - 4f, size.height - 4f), Offset(size.width - 12f, size.height - 4f), strokeWidth = stroke)
                        drawLine(scanColor, Offset(size.width - 4f, size.height - 4f), Offset(size.width - 4f, size.height - 12f), strokeWidth = stroke)
                    }
                }

                // Column 2: Details & descriptions
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title ?: "SYNAPSE OBJECT SCAN",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        text = extract ?: "Processing high-resolution spatial details through alternative Wikipedia nodes...",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        lineHeight = 15.sp,
                        maxLines = 5,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun QuantumStatusChartPanel(
    isThinking: Boolean,
    isGlitchMode: Boolean,
    modifier: Modifier = Modifier
) {
    val accentColor = if (isGlitchMode) NeonCrimson else NeonGreen
    val infiniteTransition = rememberInfiniteTransition(label = "quantum_chart_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "y_offset_chart"
    )

    // Historical data points representing real-time CPU/Quantum brain status (0f to 100f)
    var dataPoints by remember { mutableStateOf(List(14) { 20f + it * 2f }) }
    var tickCount by remember { mutableStateOf(0) }

    LaunchedEffect(isThinking) {
        while (true) {
            delay(150)
            val newVal = if (isThinking) {
                // Wild fluctuations when thinking / processing Gemini query
                45f + (Math.random() * 50f).toFloat()
            } else {
                // Calm resting state wave with subtle noise
                25f + (Math.sin(tickCount * 0.4) * 8f).toFloat() + (Math.random() * 4f).toFloat()
            }
            tickCount++
            dataPoints = dataPoints.drop(1) + newVal
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer { translationY = floatOffset }
            .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.8f), accentColor.copy(alpha = 0.15f))
                ),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isThinking) "Q-CORE: SOLVING..." else "Q-CORE: STEADY",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = "${dataPoints.last().toInt()}%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Real-time Canvas-drawn Line & Area Chart (reminiscent of SVG D3)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                val width = size.width
                val height = size.height
                val pointsCount = dataPoints.size
                if (pointsCount < 2) return@Canvas

                val stepX = width / (pointsCount - 1)

                // Background dotted grid lines (D3 style)
                val gridLines = 3
                val gridSpacing = height / (gridLines + 1)
                for (i in 1..gridLines) {
                    val y = i * gridSpacing
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                }

                // Construct Area Path
                val areaPath = androidx.compose.ui.graphics.Path()
                // Construct Line Path
                val linePath = androidx.compose.ui.graphics.Path()

                dataPoints.forEachIndexed { index, pct ->
                    // Convert percentage load to Y coordinate (0% at bottom, 100% at top)
                    val clampedPct = pct.coerceIn(0f, 100f)
                    val x = index * stepX
                    val y = height - (clampedPct / 100f) * height

                    if (index == 0) {
                        areaPath.moveTo(x, height)
                        areaPath.lineTo(x, y)
                        linePath.moveTo(x, y)
                    } else {
                        areaPath.lineTo(x, y)
                        linePath.lineTo(x, y)
                    }
                    if (index == pointsCount - 1) {
                        areaPath.lineTo(x, height)
                        areaPath.close()
                    }
                }

                // Draw translucent filled area under line (SVG D3 style area)
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.25f), Color.Transparent),
                        startY = 0f,
                        endY = height
                    )
                )

                // Draw stroke outline line (SVG D3 style path)
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 1.8f
                    )
                )

                // Render dynamic pulsing point at the current/last head value
                val lastPct = dataPoints.last().coerceIn(0f, 100f)
                val headX = width
                val headY = height - (lastPct / 100f) * height
                drawCircle(
                    color = accentColor,
                    radius = 3f,
                    center = Offset(headX, headY)
                )
            }

            Text(
                text = "HOLOGRAPHIC D3 MATRIX V3.5",
                fontFamily = FontFamily.Monospace,
                fontSize = 6.5.sp,
                color = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

