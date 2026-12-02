package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "DualLanguageAi"

data class DualWordLookup(
  val readingKana: String,
  val partOfSpeech: String,
  val pitchAccent: String,
  val meaningEn: String,
  val meaningBn: String,
  val contextEn: String,
  val contextBn: String,
)

data class DualSentenceTranslation(
  val english: String,
  val bengali: String,
)

sealed interface AiLookupOutcome<out T> {
  data class Success<T>(val data: T) : AiLookupOutcome<T>
  data class Failure(val reason: String) : AiLookupOutcome<Nothing>
}

class DualLanguageAiTranslator {

  private val wordSchema = Schema.obj(
    properties = mapOf(
      "readingKana" to Schema.string(description = "Hiragana reading of the Japanese word"),
      "partOfSpeech" to Schema.string(description = "Concise part of speech e.g. Noun, Verb, I-Adj, Na-Adj, Onomatopoeia"),
      "pitchAccent" to Schema.string(description = "Tokyo pitch accent index tag like [0], [1], or [2]"),
      "meaningEn" to Schema.string(description = "Concise natural English definition"),
      "meaningBn" to Schema.string(description = "Concise natural Bengali (বাংলা) definition"),
      "contextEn" to Schema.string(description = "Natural English translation of the context sentence"),
      "contextBn" to Schema.string(description = "Natural Bengali (বাংলা) translation of the context sentence"),
    ),
  )

  private val sentenceSchema = Schema.obj(
    properties = mapOf(
      "english" to Schema.string(description = "Natural, accurate English translation"),
      "bengali" to Schema.string(description = "Natural, accurate Bengali (বাংলা) translation"),
    ),
  )

  private val wordModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = wordSchema
        temperature = 0.2f
      },
    )
  }

  private val sentenceModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sentenceSchema
        temperature = 0.2f
      },
    )
  }

  suspend fun lookupWord(
    word: String,
    readingHint: String,
    contextSentenceJp: String,
  ): AiLookupOutcome<DualWordLookup> {
    val prompt = """
      You are a Japanese-to-English and Japanese-to-Bengali dictionary assistant for learners.
      Analyze the Japanese word "$word" (reading hint: "$readingHint") in the context sentence:
      "$contextSentenceJp"
      Return accurate hiragana reading, part of speech, pitch accent tag ([0], [1], etc.),
      concise English meaning, concise natural Bengali (বাংলা) meaning, and English + Bengali
      translations of the context sentence.
    """.trimIndent()

    return try {
      val response = withTimeout(45_000L) {
        wordModel.generateContent(prompt)
      }
      val jsonStr = response.text ?: return AiLookupOutcome.Failure("AI returned an empty response.")
      val obj = JSONObject(jsonStr)
      val result = DualWordLookup(
        readingKana = obj.optString("readingKana", readingHint).ifBlank { readingHint },
        partOfSpeech = obj.optString("partOfSpeech", "Vocabulary").ifBlank { "Vocabulary" },
        pitchAccent = obj.optString("pitchAccent", "[0]"),
        meaningEn = obj.optString("meaningEn", ""),
        meaningBn = obj.optString("meaningBn", ""),
        contextEn = obj.optString("contextEn", ""),
        contextBn = obj.optString("contextBn", ""),
      )
      if (result.meaningEn.isBlank() && result.meaningBn.isBlank()) {
        AiLookupOutcome.Failure("AI response did not include definitions.")
      } else {
        AiLookupOutcome.Success(result)
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Word AI lookup timed out", e)
      AiLookupOutcome.Failure("AI lookup timed out. Showing local dictionary data.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Word AI lookup failed", e)
      AiLookupOutcome.Failure(
        e.localizedMessage?.take(90) ?: "Offline or AI unavailable. Using local dictionary.",
      )
    }
  }

  suspend fun translateSentence(japaneseText: String): AiLookupOutcome<DualSentenceTranslation> {
    val prompt = """
      Translate this Japanese sentence/dialogue line into:
      1) Clear, natural English
      2) Clear, natural Bengali (বাংলা script)
      Japanese: "$japaneseText"
    """.trimIndent()

    return try {
      val response = withTimeout(45_000L) {
        sentenceModel.generateContent(prompt)
      }
      val jsonStr = response.text ?: return AiLookupOutcome.Failure("AI returned an empty response.")
      val obj = JSONObject(jsonStr)
      val en = obj.optString("english", "").trim()
      val bn = obj.optString("bengali", "").trim()
      if (en.isBlank() && bn.isBlank()) {
        AiLookupOutcome.Failure("AI response had empty translations.")
      } else {
        AiLookupOutcome.Success(DualSentenceTranslation(english = en, bengali = bn))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Sentence AI translation timed out", e)
      AiLookupOutcome.Failure("Translation timed out. Check connection and retry.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Sentence AI translation failed", e)
      AiLookupOutcome.Failure(
        e.localizedMessage?.take(90) ?: "Offline or AI unavailable right now.",
      )
    }
  }
}
