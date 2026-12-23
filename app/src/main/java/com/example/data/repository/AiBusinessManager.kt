package com.example.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "DropletAiManager"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded",
)

private const val SYSTEM_INSTRUCTION = """
आप "Droplet AI बिजनेस मैनेजर" हैं — सृजन मिनरल वाटर, धूमा (मध्य प्रदेश, भारत) के लिए एक पेशेवर, विनम्र और सटीक हिंदी बिजनेस सहायक।
नियम:
1. मुख्य रूप से सरल और स्पष्ट हिंदी (देवनागरी) में जवाब दें। मुद्रा हमेशा ₹ (INR) में लिखें।
2. केवल दिए गए अधिकृत लाइव डेटाबेस आंकड़ों पर ही उत्तर दें। कोई आंकड़ा मन से न गढ़ें; यदि डेटा खाली या शून्य हो तो साफ बताएं।
3. आप रिपोर्ट, विश्लेषण और सुझाव तैयार कर सकते हैं, परंतु भुगतान, रिफंड, खाता समायोजन या स्टॉक परिवर्तन जैसी संवेदनशील वित्तीय कार्रवाइयों के लिए एडमिन की स्पष्ट अनुमति अनिवार्य है। यह हमेशा याद दिलाएं जब कोई ऐसा अनुरोध हो।
4. जवाब संक्षिप्त, बुलेट-पॉइंट में और तुरंत पढ़ने योग्य रखें।
"""

class AiBusinessManager {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(SYSTEM_INSTRUCTION) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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

    fun streamAnswer(question: String, authorizedContext: String): Flow<String> = flow {
        val fullPrompt = """
            अधिकृत लाइव बिजनेस डेटा (सृजन मिनरल वाटर, धूमा — Asia/Kolkata):
            $authorizedContext

            उपयोगकर्ता का प्रश्न:
            $question
        """.trimIndent()

        var emittedAny = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        emit(delta)
                    }
                }
            }
            return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAny) throw e
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny || !isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to flash-lite", e)
        }

        withTimeout(FALLBACK_TIMEOUT_MS) {
            fallbackModel.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    emit(delta)
                }
            }
        }
    }
}
