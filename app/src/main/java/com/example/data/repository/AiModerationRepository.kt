package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.TimeUtils
import com.example.data.model.ModerationAnalysisResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

class AiModerationRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "HirayaAiModeration"

        private val MODERATION_SYSTEM_INSTRUCTION = """
            You are the automated safety classifier for HIRAYA, a Filipino social and livestreaming community.
            STRICT MODERATION POLICY:
            1. ONLY block content containing nudity, pornography, explicit sexual acts, sexual solicitation, or child sexual exploitation.
            2. Ordinary trashtalk, Tagalog/English profanity, mild insults, teasing, heated gaming banter, slang ("gago", "bobo", "tanga", "pakyu", "lodi", playful roasting), and casual adult conversation are EXPLICITLY ALLOWED and MUST receive decision = "allow" and blocked = false.
            3. Return "review" ONLY if visual media is borderline/ambiguous suggestive attire that a human moderator should double-check.
            4. Never block non-sexual text criticism, gaming trash talk, or emotional venting.
            Respond strictly in JSON matching the requested schema.
        """.trimIndent()
    }

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "decision" to Schema.enumeration(
                values = listOf("allow", "review", "block"),
                description = "Moderation verdict"
            ),
            "blocked" to Schema.boolean(description = "True only when decision is block"),
            "confidence" to Schema.double(description = "Confidence score 0.0 to 1.0"),
            "reason" to Schema.string(description = "Short explanation for the decision")
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = moderationSchema
            },
            systemInstruction = content { text(MODERATION_SYSTEM_INSTRUCTION) }
        )
    }

    suspend fun analyzeContent(
        text: String,
        imageBitmap: Bitmap?,
        contextType: String = "post",
        authorName: String = ""
    ): Result<ModerationAnalysisResult> {
        val cleanText = text.trim().take(2000)
        if (cleanText.isEmpty() && imageBitmap == null) {
            return Result.success(
                ModerationAnalysisResult(
                    configured = true,
                    decision = "allow",
                    blocked = false,
                    confidence = 1.0,
                    reason = "No content supplied."
                )
            )
        }

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        text("Context: $contextType\nSubmitted text: ${cleanText.ifEmpty { "(none)" }}")
                        if (imageBitmap != null) {
                            image(imageBitmap)
                        }
                    }
                )
            }
            val rawJson = response.text ?: error("Model returned empty moderation response.")
            val json = JSONObject(rawJson)
            val decision = json.optString("decision", "allow").let {
                if (it == "block" || it == "review") it else "allow"
            }
            val blocked = decision == "block" || json.optBoolean("blocked", false)
            val confidence = json.optDouble("confidence", 0.9).coerceIn(0.0, 1.0)
            val reason = json.optString("reason", "Classified by HIRAYA policy filter.")
                .ifBlank { "Classified by HIRAYA policy filter." }

            if (decision == "review" || decision == "block") {
                logModerationQueueItem(
                    contextType = contextType,
                    contentText = cleanText,
                    decision = decision,
                    reason = reason,
                    targetName = authorName
                )
            }

            Result.success(
                ModerationAnalysisResult(
                    configured = true,
                    decision = decision,
                    blocked = blocked,
                    confidence = confidence,
                    reason = reason
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini moderation timed out", e)
            Result.failure(IllegalStateException("AI moderation timed out after 60 seconds. Please retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini moderation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "AI moderation check failed.", e))
        }
    }

    private suspend fun logModerationQueueItem(
        contextType: String,
        contentText: String,
        decision: String,
        reason: String,
        targetName: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val id = "mod_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        runCatching {
            firestore.collection("moderationQueue").document(id).set(
                mapOf(
                    "id" to id,
                    "targetUid" to uid,
                    "targetName" to targetName.ifBlank { "Member" }.take(60),
                    "contextType" to contextType.take(40),
                    "contentText" to contentText.take(600),
                    "decision" to decision,
                    "reason" to reason.take(300),
                    "status" to if (decision == "block") "blocked" else "pending_review",
                    "reviewedByUid" to "",
                    "createdAtIso" to TimeUtils.nowIso()
                )
            ).await()
        }
    }
}
