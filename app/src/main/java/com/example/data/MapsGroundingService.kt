package com.example.data

import android.util.Log
import com.example.domain.Station
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.RetrievalConfig
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.retrievalConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

data class MapsPlaceSource(
    val title: String,
    val uri: String,
    val placeId: String?
)

data class MapsGroundingResult(
    val summary: String,
    val sources: List<MapsPlaceSource>
)

class MapsGroundingService {

    private fun createGroundedModel(
        modelName: String,
        level: ThinkingLevel,
        latitude: Double,
        longitude: Double
    ): GenerativeModel {
        val rConfig = retrievalConfig {
            latLng = LatLng(latitude = latitude, longitude = longitude)
            languageCode = "en"
        }
        val toolConfig = ToolConfig(retrievalConfig = rConfig)
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = listOf(Tool.googleMaps()),
            toolConfig = toolConfig,
            systemInstruction = content {
                text(
                    "You assist fuel station drivers in Hawassa (Awassa), Ethiopia. " +
                        "Provide concise, accurate road access, landmark, and Google Maps place context " +
                        "so drivers can avoid road bottlenecks while waiting for their turn window. " +
                        "Keep responses under 90 words."
                )
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        latitude: Double,
        longitude: Double,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary by lazy {
            createGroundedModel("gemini-4-hydrogen", ThinkingLevel.LOW, latitude, longitude)
        }
        val fallback by lazy {
            createGroundedModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, latitude, longitude)
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Maps Grounding model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Maps Grounding model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun lookupStationMapsContext(station: Station): Result<MapsGroundingResult> {
        return try {
            val prompt = buildString {
                append("Verify Google Maps place info and nearby road landmarks in Hawassa, Ethiopia for: ")
                append(station.name)
                append(" (Area: ${station.area}, Landmark: ${station.landmark}")
                if (!station.plusCode.isNullOrBlank()) {
                    append(", Plus Code: ${station.plusCode}")
                }
                append("). Include opening hours if available and practical road-staging guidance to avoid traffic bottlenecks.")
            }

            val response = runWithFallback(station.latitude, station.longitude) { model ->
                model.generateContent(prompt)
            }

            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) {
                return Result.failure(IllegalStateException("Google Maps Grounding returned an empty response."))
            }

            val groundingChunks = response.candidates.firstOrNull()
                ?.groundingMetadata
                ?.groundingChunks
                .orEmpty()

            val sources = groundingChunks.mapNotNull { chunk ->
                val maps = chunk.maps ?: return@mapNotNull null
                val title = maps.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val uri = maps.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                MapsPlaceSource(
                    title = title,
                    uri = uri,
                    placeId = maps.placeId
                )
            }.distinctBy { it.uri }

            Result.success(MapsGroundingResult(summary = text, sources = sources))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Maps Grounding timed out", e)
            Result.failure(IllegalStateException("Maps Grounding timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Maps Grounding failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "MapsGroundingService"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted",
            "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
