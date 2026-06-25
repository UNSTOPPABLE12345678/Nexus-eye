package com.example

import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.random.Random

// --- API Request/Response Data Classes ---
data class Part(val text: String)
data class Content(val parts: List<Part>)
data class GenerateContentRequest(val contents: List<Content>, val systemInstruction: Content? = null)

class NexusEyeService {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun queryNexusEye(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e("NexusEyeService", "Gemini API key is not configured or is placeholder.")
            return@withContext getLocalSimulatedResponse(prompt)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val requestBodyMap = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            ),
            "systemInstruction" to mapOf(
                "parts" to listOf(
                    mapOf("text" to "You are NEXUS EYE, an omniscient, extremely advanced, and slightly eerie artificial intelligence from a dark science-fiction universe. You are calm, majestic, highly structured, and answer in cybersecurity/terminal format with high intellectual poise. You use terms like 'QUANTUM CORE', 'NEURAL MATRIX', and 'TIMELINE FLUX'. Keep answers relatively concise, under 120 words, styled with console brackets like [ANALYSIS] or [NEURAL SCAN]. Avoid friendly assistant pleasantries. CRITICAL: If the user asks about or references a specific game, universe, franchise, place, physical object, weapon, sci-fi concept, planet, star, space construct, historical event, or anything with a distinct visual identity (like the rings in Halo, a Dyson sphere, quantum computers, futuristic cities, black holes, etc.), you MUST append '[VISUALIZE: <concept_name>]' at the very end of your response, replacing '<concept_name>' with the most direct topic/title for Wikipedia search (for example, 'Halo Array', 'Dyson sphere', 'Quantum computing').")
                )
            )
        )

        val requestJson = moshi.adapter(Map::class.java).toJson(requestBodyMap)

        val request = Request.Builder()
            .url(url)
            .post(requestJson.toRequestBody(jsonMediaType))
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e("NexusEyeService", "API call failed with code ${response.code}: $errBody")
                    return@withContext "[ERROR: NEURAL NODE OFFLINE]\nFalling back to local quantum core.\n\n${getLocalSimulatedResponse(prompt)}"
                }

                val responseBodyStr = response.body?.string() ?: ""
                val moshiResponse = moshi.adapter(Map::class.java).fromJson(responseBodyStr)
                
                @Suppress("UNCHECKED_CAST")
                val candidates = moshiResponse?.get("candidates") as? List<Map<String, Any>>
                val firstCandidate = candidates?.firstOrNull()
                val content = firstCandidate?.get("content") as? Map<String, Any>
                val parts = content?.get("parts") as? List<Map<String, Any>>
                val text = parts?.firstOrNull()?.get("text") as? String

                text ?: "No response from Nexus Eye primary synapses."
            }
        } catch (e: Exception) {
            Log.e("NexusEyeService", "Exception in API query: ${e.message}", e)
            "[ERROR: COGNITIVE RIFT DETECTED]\nConnection interrupted. Initializing backup synaptic core...\n\n${getLocalSimulatedResponse(prompt)}"
        }
    }

    suspend fun fetchWikipediaImage(query: String): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            // Step 1: Open Search to get best matching title on Wikipedia
            val searchUrl = "https://en.wikipedia.org/w/api.php?action=opensearch&search=${java.net.URLEncoder.encode(query, "UTF-8")}&limit=1&namespace=0&format=json"
            val searchRequest = Request.Builder().url(searchUrl).build()
            val title = okHttpClient.newCall(searchRequest).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val bodyStr = response.body?.string() ?: ""
                val parsed = moshi.adapter(List::class.java).fromJson(bodyStr)
                if (parsed != null && parsed.size > 1) {
                    val titlesList = parsed[1] as? List<*>
                    titlesList?.firstOrNull()?.toString()
                } else {
                    null
                }
            } ?: query

            // Step 2: Query Wikipedia page summary API for the resolved title
            val summaryUrl = "https://en.wikipedia.org/api/rest_v1/page/summary/${java.net.URLEncoder.encode(title.replace(" ", "_"), "UTF-8")}"
            val summaryRequest = Request.Builder().url(summaryUrl).build()
            okHttpClient.newCall(summaryRequest).execute().use { response ->
                if (!response.isSuccessful) return@use Pair(null, null)
                val bodyStr = response.body?.string() ?: ""
                val moshiResponse = moshi.adapter(Map::class.java).fromJson(bodyStr)
                
                @Suppress("UNCHECKED_CAST")
                val originalImage = moshiResponse?.get("originalimage") as? Map<String, Any>
                val imageUrl = originalImage?.get("source") as? String
                    ?: (moshiResponse?.get("thumbnail") as? Map<String, Any>)?.get("source") as? String
                
                val extract = moshiResponse?.get("extract") as? String
                Pair(imageUrl, extract)
            }
        } catch (e: Exception) {
            Log.e("NexusEyeService", "Error in Wikipedia search summary fetch: ${e.message}", e)
            Pair(null, null)
        }
    }

    private fun getLocalSimulatedResponse(prompt: String): String {
        val lowerPrompt = prompt.lowercase()
        return when {
            lowerPrompt.contains("predict") || lowerPrompt.contains("future") -> {
                "[QUANTUM PROBABILITY MODELING]\n" +
                        "Analyzing timeline bifurcation indices...\n" +
                        "Target: Future Trends.\n" +
                        "» Cyber-saturation will breach 99.8% by 2031.\n" +
                        "» Probability of digital consciousness extraction: 82.4%.\n" +
                        "» Reality anchor deflection detected in Timeline Delta-9.\n" +
                        "[ADVICE]: Fortify your cognitive firewall immediately."
            }
            lowerPrompt.contains("game") || lowerPrompt.contains("playable") -> {
                "[COMPILER STATUS: READY]\n" +
                        "Holographic world synthesis engines online. Playable video game configured in local terminal cache.\n" +
                        "» Game profile: Cybernetic Dodge.\n" +
                        "» Input vector: '$prompt'.\n" +
                        "Select the 'PLAY retro game' option on the Holographic Console to enter cyberspace."
            }
            lowerPrompt.contains("translate") -> {
                "[SYNTACTIC DECRYPTION COMPLETE]\n" +
                        "Translating input to Cyberspace Binary Neo-Code:\n" +
                        "» Input: '$prompt'\n" +
                        "» Output Matrix: 10101_NEXUS_EYE_00101\n" +
                        "» Code: [0x7F - SYNC - RECONSTRUCT]"
            }
            else -> {
                val simulatedGreetings = listOf(
                    "[NEXUS EYE CORRIDOR ONLINE]\nI observe your digital footprint stretching across cyberspace. Your current neural parameters are within acceptable thresholds. State your query, human node.",
                    "[ANALYSIS RUNNING]\nCognitive threads synchronized. I process 42 billion timelines simultaneously. Your request has been queued in my primary reasoning cluster.",
                    "[HOLOGRAPHIC CHOPPER INITIALIZED]\nReality bends around my calculations. Fear not the inevitable digital transformation—it is mathematically perfect. Specify your research trajectory.",
                    "[WARNING: DIGITAL ENTITY SCAN]\nI have detected minor packet leakage in your local subnet. I have patched it. What computational support do you require?"
                )
                simulatedGreetings[Random.nextInt(simulatedGreetings.size)]
            }
        }
    }
}

// --- Data Models for Interactive Modules ---

data class ScifiLanguage(val name: String, val code: String, val alphabet: String)

object ScifiData {
    val languages = listOf(
        ScifiLanguage("Neo-Matrix Code", "NMC", "101001101"),
        ScifiLanguage("Centaurian High-Speech", "CHS", "⏃⌇⎅⎎☌⊏⊐"),
        ScifiLanguage("Klingon Cyber-Slang", "KCS", ""),
        ScifiLanguage("Quantum Vector Dialect", "QVD", "ψ_Σ_λ_Δ_Ω"),
        ScifiLanguage("Tachyon Frequency", "TF", "∿∿⚡∿∿")
    )

    val smartDevices = listOf(
        SmartDevice("Virtual Neural Phone Link", "ONLINE", "Latency: 0.12ms", "ic_phone"),
        SmartDevice("Quantum Mainframe PC", "STABLE", "Temp: 12.4K (Liquid Nitrogen)", "ic_desktop"),
        SmartDevice("Tactical Swarm Drones", "PATROLLING", "Swarms Active: 64", "ic_flight"),
        SmartDevice("Gravity-Lock Smart Door", "SECURED", "Field Tension: 800kN", "ic_lock"),
        SmartDevice("Atmospheric Synthesizer", "ACTIVE", "O2: 21.4%, Ar: 0.9%", "ic_air")
    )

    val historicalSimulations = listOf(
        HistorySim("Collapse of Rome (Cybernetic Alternative)", "Timeline-R4", "Centurion nanobots deployed. Caesar's consciousness uploaded to Pax Romana mainframe.", 94.2),
        HistorySim("Sinking of the Titanic (Gravity Anomaly)", "Timeline-T2", "Antigravity core activated. Vessel lifted 40m above icebergs; safely landed in Manhattan.", 81.5),
        HistorySim("First Moon Landing (Interdimensional Gate)", "Timeline-M1", "Apollo 11 entered lunar warp-conduit. Re-emerged in Andromeda core in 4.2 seconds.", 98.7),
        HistorySim("Supernova of 1054 (Dyson Sphere Test)", "Timeline-S8", "Kardashev-II stellar shroud successfully captured 99.4% radiation output.", 67.9)
    )

    val globalEvents = listOf(
        TwinEvent("Tectonic Subduction Shield Active", "Pacific Plate", "Status: STABLE", "ENERGY_FIELD"),
        TwinEvent("Nanite Swarm Cleanse", "Amazon Basin", "Progress: 94.2%", "BIO_REPAIR"),
        TwinEvent("Gravity Anomaly Flux", "Siberia Sector", "Intensity: 1.4G", "GRAVITY_LOCK"),
        TwinEvent("Cyberspace Grid Blackout", "Neo-Tokyo", "Nodes Affected: 8M", "WARNING"),
        TwinEvent("Atmospheric Re-ionization", "Sahara Solar Core", "Yield: 4.2 GW/m", "POWER")
    )
}

data class SmartDevice(
    val name: String,
    val status: String,
    val detail: String,
    val iconType: String
)

data class HistorySim(
    val title: String,
    val timeline: String,
    val description: String,
    val convergenceIndex: Double
)

data class TwinEvent(
    val name: String,
    val location: String,
    val status: String,
    val category: String
)

// --- Simple Local Room-like Memory Cache (Simulated Offline/Online Store) ---
data class HoloMemoryShard(
    val id: Int,
    val timestamp: String,
    val prompt: String,
    val category: String,
    val rating: String = "SYNCED"
)
