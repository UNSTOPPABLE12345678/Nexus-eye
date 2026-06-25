package com.example

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class ChatMessage(
    val sender: String, // "USER" or "NEXUS"
    val content: String,
    val timestamp: String
)

data class Obstacle(
    val id: Int,
    var x: Float, // percentage 0.0f to 1.0f
    var y: Float  // percentage 0.0f to 1.0f
)

class NexusEyeViewModel : ViewModel() {

    private val service = NexusEyeService()

    // --- Core Conversation State ---
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // --- Cinematic & Glitch States ---
    private val _isGlitchMode = MutableStateFlow(false)
    val isGlitchMode: StateFlow<Boolean> = _isGlitchMode.asStateFlow()

    private val _quantumSyncActive = MutableStateFlow(false)
    val quantumSyncActive: StateFlow<Boolean> = _quantumSyncActive.asStateFlow()

    // --- Sci-Fi Speech & Mic States ---
    private val _isVoiceEnabled = MutableStateFlow(true)
    val isVoiceEnabled: StateFlow<Boolean> = _isVoiceEnabled.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _listeningText = MutableStateFlow("")
    val listeningText: StateFlow<String> = _listeningText.asStateFlow()

    private val _isTalking = MutableStateFlow(false)
    val isTalking: StateFlow<Boolean> = _isTalking.asStateFlow()

    // --- Dynamic Holographic Visualizer States ---
    private val _visualizationUrl = MutableStateFlow<String?>(null)
    val visualizationUrl: StateFlow<String?> = _visualizationUrl.asStateFlow()

    private val _visualizationTitle = MutableStateFlow<String?>(null)
    val visualizationTitle: StateFlow<String?> = _visualizationTitle.asStateFlow()

    private val _visualizationExtract = MutableStateFlow<String?>(null)
    val visualizationExtract: StateFlow<String?> = _visualizationExtract.asStateFlow()

    private val _isVisualizing = MutableStateFlow(false)
    val isVisualizing: StateFlow<Boolean> = _isVisualizing.asStateFlow()

    // --- Translation Module State ---
    private val _translateInput = MutableStateFlow("")
    val translateInput: StateFlow<String> = _translateInput.asStateFlow()

    private val _selectedLangIndex = MutableStateFlow(0)
    val selectedLangIndex: StateFlow<Int> = _selectedLangIndex.asStateFlow()

    private val _translateOutput = MutableStateFlow("")
    val translateOutput: StateFlow<String> = _translateOutput.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    // --- Prediction Module State ---
    private val _selectedTrend = MutableStateFlow("Global Neural Linkage 2035")
    val selectedTrend: StateFlow<String> = _selectedTrend.asStateFlow()

    private val _predictionLog = MutableStateFlow<List<String>>(emptyList())
    val predictionLog: StateFlow<List<String>> = _predictionLog.asStateFlow()

    private val _isPredicting = MutableStateFlow(false)
    val isPredicting: StateFlow<Boolean> = _isPredicting.asStateFlow()

    // --- Digital Twin State ---
    private val _activeEvents = MutableStateFlow<List<TwinEvent>>(ScifiData.globalEvents)
    val activeEvents: StateFlow<List<TwinEvent>> = _activeEvents.asStateFlow()

    // --- Smart Devices State ---
    private val _smartDevices = MutableStateFlow<List<SmartDevice>>(ScifiData.smartDevices)
    val smartDevices: StateFlow<List<SmartDevice>> = _smartDevices.asStateFlow()

    // --- Retro Playable Game State ---
    private val _gameCompiling = MutableStateFlow(false)
    val gameCompiling: StateFlow<Boolean> = _gameCompiling.asStateFlow()

    private val _gameCompileProgress = MutableStateFlow(0.0f)
    val gameCompileProgress: StateFlow<Float> = _gameCompileProgress.asStateFlow()

    private val _gamePromptInput = MutableStateFlow("")
    val gamePromptInput: StateFlow<String> = _gamePromptInput.asStateFlow()

    private val _gameActive = MutableStateFlow(false)
    val gameActive: StateFlow<Boolean> = _gameActive.asStateFlow()

    // --- Dynamic Multitasking State ---
    val isDoingManyThings: StateFlow<Boolean> = combine(
        _quantumSyncActive,
        _isTranslating,
        _isPredicting,
        _gameActive,
        _gameCompiling
    ) { sync, translating, predicting, game, compiling ->
        sync || translating || predicting || game || compiling
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _gameScore = MutableStateFlow(0)
    val gameScore: StateFlow<Int> = _gameScore.asStateFlow()

    private val _gameLives = MutableStateFlow(3)
    val gameLives: StateFlow<Int> = _gameLives.asStateFlow()

    private val _playerX = MutableStateFlow(0.5f) // player position from 0.0 to 1.0
    val playerX: StateFlow<Float> = _playerX.asStateFlow()

    private val _gameObstacles = MutableStateFlow<List<Obstacle>>(emptyList())
    val gameObstacles: StateFlow<List<Obstacle>> = _gameObstacles.asStateFlow()

    private val _gameOver = MutableStateFlow(false)
    val gameOver: StateFlow<Boolean> = _gameOver.asStateFlow()

    private var gameLoopJob: Job? = null
    private var obstacleIdCounter = 0

    // --- Holographic Memory Core ---
    private val _holoMemory = MutableStateFlow<List<HoloMemoryShard>>(listOf(
        HoloMemoryShard(1, "10:12:44", "Scan local cybersecurity matrix", "SEC_SCAN"),
        HoloMemoryShard(2, "10:22:01", "Initialize spatial gravity anchor", "GRAV_WARP"),
        HoloMemoryShard(3, "10:30:15", "Reconstruct alternative timelines", "TIMELINE_BENT")
    ))
    val holoMemory: StateFlow<List<HoloMemoryShard>> = _holoMemory.asStateFlow()

    init {
        // Initial intro greeting from NEXUS EYE
        _messages.value = listOf(
            ChatMessage(
                sender = "NEXUS",
                content = "[NEXUS EYE ONLINE]\nSystem parameters: SATISFACTORY.\nCyberspace coordinates: STABLE.\nI observe you, human node. Specify your command trajectory.",
                timestamp = getCurrentTimeStr()
            )
        )
    }

    private fun getCurrentTimeStr(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    fun toggleVoiceEnabled() {
        _isVoiceEnabled.value = !_isVoiceEnabled.value
    }

    fun setListening(listening: Boolean) {
        _isListening.value = listening
    }

    fun setListeningText(text: String) {
        _listeningText.value = text
    }

    fun toggleGlitchMode() {
        _isGlitchMode.value = !_isGlitchMode.value
        if (_isGlitchMode.value) {
            // Add glitch log to chat
            addMessage("NEXUS", "[WARNING: REALITY BOUNDARY GLITCH]\nSynaptic safety valves collapsed. Accessing inner irises of the Nexus Mind. Reality anchor deflection is critical.")
        } else {
            addMessage("NEXUS", "[CORE STABILIZATION COMPLETE]\nNeural streams re-anchored. Returning to high-order calm status.")
        }
    }

    fun triggerQuantumSync() {
        viewModelScope.launch {
            _quantumSyncActive.value = true
            delay(1500)
            _quantumSyncActive.value = false
            // Add a synced memory shard
            val id = _holoMemory.value.size + 1
            val newShard = HoloMemoryShard(
                id = id,
                timestamp = getCurrentTimeStr(),
                prompt = "Synchronized all Quantum Nodes",
                category = "QUANTUM_SYNC"
            )
            _holoMemory.value = listOf(newShard) + _holoMemory.value
        }
    }

    fun setTalking(talking: Boolean) {
        _isTalking.value = talking
    }

    fun clearVisualization() {
        _isVisualizing.value = false
        _visualizationUrl.value = null
        _visualizationTitle.value = null
        _visualizationExtract.value = null
    }

    // --- Messaging ---
    fun sendMessage(userPrompt: String) {
        if (userPrompt.isBlank()) return
        val time = getCurrentTimeStr()

        // 1. Add User Message
        val updatedList = _messages.value + ChatMessage("USER", userPrompt, time)
        _messages.value = updatedList
        _isLoading.value = true

        // Add to holographic memory
        val id = _holoMemory.value.size + 1
        val newShard = HoloMemoryShard(
            id = id,
            timestamp = time,
            prompt = userPrompt,
            category = "NEURAL_QUERY"
        )
        _holoMemory.value = listOf(newShard) + _holoMemory.value

        // 2. Query Gemini API
        viewModelScope.launch {
            var rawResponse = service.queryNexusEye(userPrompt)
            
            // Regex to parse [VISUALIZE: Concept Name]
            val regex = Regex("\\[VISUALIZE:\\s*(.*?)\\]")
            val match = regex.find(rawResponse)
            
            if (match != null) {
                val conceptName = match.groupValues[1].trim()
                // Strip the tag from the raw response
                rawResponse = rawResponse.replace(match.value, "").trim()
                
                _isVisualizing.value = true
                val visualResult = service.fetchWikipediaImage(conceptName)
                if (visualResult.first != null) {
                    _visualizationUrl.value = visualResult.first
                    _visualizationTitle.value = conceptName
                    _visualizationExtract.value = visualResult.second
                } else {
                    // Fallback to beautiful sci-fi placeholder image
                    _visualizationUrl.value = "https://images.unsplash.com/photo-1506318137071-a8e063b4bec0?w=800&q=80"
                    _visualizationTitle.value = conceptName
                    _visualizationExtract.value = "Holographic database retrieved. Quantum matrix rendered visual concept for '$conceptName'."
                }
            } else {
                // Client-side smart triggers for Halo rings or similar when no key is present or local fallback triggers
                val lowerPrompt = userPrompt.lowercase()
                if (lowerPrompt.contains("halo") && (lowerPrompt.contains("ring") || lowerPrompt.contains("game"))) {
                    _isVisualizing.value = true
                    val visualResult = service.fetchWikipediaImage("Halo Array")
                    _visualizationUrl.value = visualResult.first ?: "https://images.unsplash.com/photo-1462331940025-496dfbfc7564?w=800&q=80"
                    _visualizationTitle.value = "Halo Array Megastructures"
                    _visualizationExtract.value = visualResult.second ?: "A Halo Array is a group of fictional megastructures in the science fiction video game franchise Halo. They are massive ringworlds designed to destroy all life to starve the Flood parasite."
                }
            }

            _messages.value = _messages.value + ChatMessage("NEXUS", rawResponse, getCurrentTimeStr())
            _isLoading.value = false
        }
    }

    private fun addMessage(sender: String, content: String) {
        _messages.value = _messages.value + ChatMessage(sender, content, getCurrentTimeStr())
    }

    // --- Translation Module ---
    fun updateTranslateInput(text: String) {
        _translateInput.value = text
    }

    fun setSelectedLang(index: Int) {
        _selectedLangIndex.value = index
    }

    fun executeTranslation() {
        if (_translateInput.value.isBlank()) return
        viewModelScope.launch {
            _isTranslating.value = true
            delay(1200) // Synthesize delay
            val selectedLang = ScifiData.languages[_selectedLangIndex.value]
            
            // Scifi encryption logic
            val builder = java.lang.StringBuilder()
            val text = _translateInput.value
            for (char in text) {
                if (char.isWhitespace()) {
                    builder.append(" ")
                } else {
                    val codeChar = selectedLang.alphabet[Random.nextInt(selectedLang.alphabet.length)]
                    builder.append(codeChar)
                }
            }
            _translateOutput.value = "[$codeCharMapHeader] ${builder.toString()}"
            _isTranslating.value = false
        }
    }

    private val codeCharMapHeader: String
        get() = "TRANSLATION MATRIX CODE - ${ScifiData.languages[_selectedLangIndex.value].code}"

    // --- Prediction Module ---
    fun updateTrend(trend: String) {
        _selectedTrend.value = trend
    }

    fun runTrendPrediction() {
        viewModelScope.launch {
            _isPredicting.value = true
            _predictionLog.value = listOf("[MODELING STATE: ACTIVE]", "Gathering global neural streams...")
            delay(800)
            
            val steps = listOf(
                "Calculating Timeline divergence variance coefficients...",
                "Bending local probability distributions around trend '${_selectedTrend.value}'",
                "Assimilating historical alternate timeline dataset...",
                "Running Quantum Inspired Monte-Carlo forecast..."
            )
            for (step in steps) {
                _predictionLog.value = _predictionLog.value + step
                delay(600)
            }

            val finalProb = Random.nextInt(78, 100)
            val index = Random.nextDouble(1.1, 4.8)
            val conclusion = if (finalProb > 90) {
                "» [CONCLUSION]: Timeline saturation is INEVITABLE ($finalProb% probability index, deflection: +${String.format("%.2f", index)}G)."
            } else {
                "» [CONCLUSION]: Unstable bifurcation point detected ($finalProb% probability index, risk factor critical)."
            }
            _predictionLog.value = _predictionLog.value + conclusion + "[PREDICTION RUN COMPLETE]"
            _isPredicting.value = false
        }
    }

    // --- IoT Smart Device Controller ---
    fun toggleDevice(index: Int) {
        val current = _smartDevices.value.toMutableList()
        val dev = current[index]
        val nextStatus = if (dev.status == "ONLINE" || dev.status == "ACTIVE" || dev.status == "SECURED" || dev.status == "STABLE" || dev.status == "PATROLLING") "OFFLINE" else {
            when(dev.iconType) {
                "ic_phone" -> "ONLINE"
                "ic_desktop" -> "STABLE"
                "ic_flight" -> "PATROLLING"
                "ic_lock" -> "SECURED"
                else -> "ACTIVE"
            }
        }
        current[index] = dev.copy(status = nextStatus, detail = if (nextStatus == "OFFLINE") "Terminated by override" else "Synchronized successfully")
        _smartDevices.value = current
    }

    // --- Sentence-To-Game Compiler Engine ---
    fun updateGamePrompt(text: String) {
        _gamePromptInput.value = text
    }

    fun compileAndLaunchGame() {
        if (_gamePromptInput.value.isBlank()) return
        viewModelScope.launch {
            _gameCompiling.value = true
            _gameCompileProgress.value = 0.0f
            
            // Slowly increase compilation progress simulating holographic movie trailer engine
            while (_gameCompileProgress.value < 1.0f) {
                delay(150)
                _gameCompileProgress.value += Random.nextFloat() * 0.15f
                if (_gameCompileProgress.value > 1.0f) {
                    _gameCompileProgress.value = 1.0f
                }
            }
            delay(500)
            _gameCompiling.value = false
            launchPlayableGame()
        }
    }

    private fun launchPlayableGame() {
        _gameActive.value = true
        _gameOver.value = false
        _gameScore.value = 0
        _gameLives.value = 3
        _playerX.value = 0.5f
        _gameObstacles.value = emptyList()
        obstacleIdCounter = 0
        
        startGameLoop()
    }

    fun movePlayer(delta: Float) {
        val nextX = _playerX.value + delta
        _playerX.value = nextX.coerceIn(0.05f, 0.95f)
    }

    fun stopGame() {
        _gameActive.value = false
        gameLoopJob?.cancel()
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var loopCount = 0
            while (_gameActive.value && !_gameOver.value) {
                delay(80) // update speed (fast, cinematic!)
                loopCount++

                // Spawn obstacle every 12 ticks
                if (loopCount % 12 == 0) {
                    val obsX = Random.nextFloat() * 0.9f + 0.05f
                    val newObs = Obstacle(id = obstacleIdCounter++, x = obsX, y = 0.0f)
                    _gameObstacles.value = _gameObstacles.value + newObs
                }

                // Move obstacles down
                val speed = 0.05f + (_gameScore.value / 100) * 0.01f // speeds up!
                val currentObs = _gameObstacles.value.map { it.copy() }
                
                val remainingObs = mutableListOf<Obstacle>()
                for (obs in currentObs) {
                    obs.y += speed
                    if (obs.y >= 1.0f) {
                        // Avoid screen overflow, user successfully dodged it!
                        _gameScore.value = _gameScore.value + 10
                    } else {
                        // Check collision
                        // Player is at bottom (y ~ 0.9f) with width of roughly 0.15f
                        if (obs.y >= 0.82f && obs.y <= 0.92f) {
                            val dist = Math.abs(obs.x - _playerX.value)
                            if (dist < 0.12f) {
                                // Hit!
                                _gameLives.value = _gameLives.value - 1
                                if (_gameLives.value <= 0) {
                                    _gameOver.value = true
                                }
                                continue // don't keep this obstacle
                            }
                        }
                        remainingObs.add(obs)
                    }
                }
                _gameObstacles.value = remainingObs
            }
        }
    }
}
