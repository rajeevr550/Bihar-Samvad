package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.GeneratedNewsPackage
import com.example.data.local.NewsCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException

private const val TAG = "NewsAiRepository"
private const val MODEL_ATTEMPT_TIMEOUT_MS = 20_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class NewsAiRepository {

    private val newsSchema = Schema.obj(
        properties = mapOf(
            "headlineHindi" to Schema.string(
                description = "Crisp, high-impact Hindi breaking news headline in Devanagari script, 8 to 14 words max"
            ),
            "subHeadlineHindi" to Schema.string(
                description = "One-line Hindi journalistic deck/summary in Devanagari script, 10 to 18 words"
            ),
            "postBodyHindi" to Schema.string(
                description = "Engaging 3-4 paragraph Facebook post in journalistic Hindi with emojis sparingly and 4 relevant hashtags including #BiharSamvad"
            ),
            "districtTag" to Schema.string(
                description = "Short Hindi location or beat tag like पटना, भागलपुर, बिहार, or राष्ट्रीय"
            ),
            "imagePromptEnglish" to Schema.string(
                description = "Photorealistic editorial news photography prompt in English describing the visual scene without any text, watermarks, or logos"
            )
        )
    )

    private fun buildNewsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = newsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildNewsConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildNewsConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val tertiaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = buildNewsConfig(ThinkingLevel.LOW)
        )
    }

    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isNonTransientMessage(e: Throwable): Boolean {
        val combined = buildString {
            append(e.message.orEmpty())
            append(' ')
            append(e.cause?.message.orEmpty())
        }.lowercase()
        return "app check" in combined || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isNonTransientMessage(e)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException || e is IOException) {
            return true
        }
        if (e is UnknownException) {
            Log.w(TAG, "Transient UnknownException from AI stream: ${e.cause?.message ?: e.message}")
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        val candidates = listOf(primaryTextModel, fallbackTextModel, tertiaryTextModel)
        var lastError: Exception? = null

        for ((index, model) in candidates.withIndex()) {
            try {
                return withTimeout(MODEL_ATTEMPT_TIMEOUT_MS) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Model attempt #$index timed out after ${MODEL_ATTEMPT_TIMEOUT_MS}ms", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) {
                    throw e
                }
                Log.w(TAG, "Model attempt #$index hit transient failure", e)
                lastError = e
            }
            if (index < candidates.lastIndex) {
                delay(900L * (index + 1))
            }
        }
        throw lastError ?: IllegalStateException("All AI model attempts failed.")
    }

    suspend fun generateHindiNewsPackage(
        category: NewsCategory,
        customTopicHint: String? = null,
        dateLabel: String
    ): GeneratedNewsPackage {
        val topicLine = if (!customTopicHint.isNullOrBlank()) {
            "Focus specifically on this topic/angle: $customTopicHint"
        } else {
            "Select a timely, realistic, high-engagement regional Bihar or national story matching category: ${category.label} (${category.promptHint})."
        }

        val prompt = """
            You are the Senior Hindi News Desk Editor for the Facebook Page "बिहार संवाद" (Bihar Samvad).
            Current date context: $dateLabel.
            $topicLine

            Editorial Rules:
            1. Write crisp, authentic, neutral-to-impactful broadcast Hindi in Devanagari script (no Hinglish).
            2. headlineHindi must fit cleanly on a 1080x1350 social news card (around 8 to 14 words).
            3. postBodyHindi should be well-structured for Facebook readers in Bihar, ending with a short reader engagement question and hashtags (#BiharSamvad #BiharNews).
            4. imagePromptEnglish must describe a realistic editorial photojournalism scene with dramatic lighting, no text, no banners, no logos, and no words inside the image.
        """.trimIndent()

        val jsonString = runWithFallback { model ->
            try {
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            } catch (e: UnknownException) {
                if (isNonTransientMessage(e)) throw e
                Log.w(TAG, "Stream failed with UnknownException; retrying unary generateContent", e)
                model.generateContent(prompt).text.orEmpty()
            }
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty news response.")
        }

        val json = JSONObject(jsonString)
        return GeneratedNewsPackage(
            headlineHindi = json.getString("headlineHindi").trim(),
            subHeadlineHindi = json.getString("subHeadlineHindi").trim(),
            postBodyHindi = json.getString("postBodyHindi").trim(),
            districtTag = json.optString("districtTag", category.hindiLabel).trim()
                .ifBlank { category.hindiLabel },
            imagePromptEnglish = json.getString("imagePromptEnglish").trim(),
            category = category
        )
    }

    suspend fun generateNewsBackgroundImage(imagePromptEnglish: String): Bitmap {
        val fullPrompt = """
            Editorial photojournalism photograph, ultra realistic, crisp DSLR newsroom photography,
            dramatic natural lighting, rich depth of field, high contrast suitable for dark news card overlay.
            Scene: $imagePromptEnglish
            Strictly NO text, NO typography, NO headlines, NO watermarks, NO logos.
        """.trimIndent()

        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageModel.generateContent(fullPrompt)
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }

        return bitmap ?: throw IllegalStateException("Image model returned no image bytes.")
    }
}
