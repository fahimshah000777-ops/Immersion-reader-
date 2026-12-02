package com.example.data.ai

import android.util.Log
import com.example.data.model.GrammarLessonItem
import com.example.data.model.JlptLevel
import com.example.data.model.KanjiLessonItem
import com.example.data.model.StudyExampleSentence
import com.example.data.model.VocabLessonItem
import com.example.data.nlp.JapaneseTextProcessor
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "StudyAiGenerator"

class StudyContentAiGenerator {

  private val exampleSchema = Schema.obj(
    properties = mapOf(
      "japanese" to Schema.string(description = "Natural Japanese sentence or compound"),
      "readingKana" to Schema.string(description = "Full hiragana reading"),
      "english" to Schema.string(description = "Natural English translation"),
      "bengali" to Schema.string(description = "Natural Bengali (বাংলা) translation"),
      "breakdownNote" to Schema.string(description = "Brief logical note"),
    ),
  )

  private val grammarPackSchema = Schema.obj(
    properties = mapOf(
      "items" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "unitTitle" to Schema.string(description = "Unit label e.g. AI Expansion • Nuance"),
            "pattern" to Schema.string(description = "Japanese grammar pattern"),
            "readingKana" to Schema.string(description = "Kana reading of the pattern"),
            "titleEn" to Schema.string(description = "Short clear English title"),
            "titleBn" to Schema.string(description = "Short clear Bengali (বাংলা) title"),
            "summaryEn" to Schema.string(description = "1-2 sentence English summary"),
            "summaryBn" to Schema.string(description = "1-2 sentence Bengali (বাংলা) summary"),
            "cureDollyBreakdownEn" to Schema.string(
              description = "Cure Dolly-style structural logical explanation in English showing how particles/stems actually work without Western textbook jargon",
            ),
            "cureDollyBreakdownBn" to Schema.string(
              description = "Cure Dolly-style logical structural explanation in natural Bengali (বাংলা)",
            ),
            "examples" to Schema.array(items = exampleSchema),
            "quizPromptJp" to Schema.string(description = "Fill-in-the-blank Japanese sentence using ＿＿＿"),
            "quizReadingKana" to Schema.string(description = "Hiragana reading of quiz prompt"),
            "quizPromptEn" to Schema.string(description = "English meaning of quiz sentence"),
            "quizPromptBn" to Schema.string(description = "Bengali meaning of quiz sentence"),
            "quizOptions" to Schema.array(items = Schema.string(), description = "4 short choice options"),
            "quizCorrectOption" to Schema.string(description = "Exact matching correct option from quizOptions"),
            "quizExplanationEn" to Schema.string(description = "Why the answer is logically correct in English"),
            "quizExplanationBn" to Schema.string(description = "Why the answer is logically correct in Bengali"),
          ),
        ),
      ),
    ),
  )

  private val kanjiPackSchema = Schema.obj(
    properties = mapOf(
      "items" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "unitTitle" to Schema.string(description = "Unit title"),
            "kanji" to Schema.string(description = "Single Japanese Kanji character"),
            "meaningEn" to Schema.string(description = "Core English meanings"),
            "meaningBn" to Schema.string(description = "Core Bengali (বাংলা) meanings"),
            "onyomi" to Schema.string(description = "Katakana On'yomi readings"),
            "kunyomi" to Schema.string(description = "Hiragana Kun'yomi readings"),
            "radicalsAndComponents" to Schema.string(description = "Visible radicals and parts"),
            "strokeCount" to Schema.integer(description = "Stroke count"),
            "detailedExplanationEn" to Schema.string(description = "Detailed usage and component explanation in English"),
            "detailedExplanationBn" to Schema.string(description = "Detailed usage and component explanation in Bengali"),
            "memorableClueEn" to Schema.string(description = "Vivid visual memorable mnemonic clue in English"),
            "memorableClueBn" to Schema.string(description = "Vivid visual memorable mnemonic clue in Bengali"),
            "compounds" to Schema.array(items = exampleSchema),
            "quizPromptJp" to Schema.string(description = "Japanese blank quiz prompt using ＿＿＿"),
            "quizOptions" to Schema.array(items = Schema.string(), description = "4 single kanji choices"),
            "quizCorrectOption" to Schema.string(description = "Correct kanji from quizOptions"),
          ),
        ),
      ),
    ),
  )

  private val vocabPackSchema = Schema.obj(
    properties = mapOf(
      "items" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "unitTitle" to Schema.string(description = "Unit title"),
            "word" to Schema.string(description = "Japanese word in kanji/kana"),
            "readingKana" to Schema.string(description = "Hiragana reading"),
            "partOfSpeech" to Schema.string(description = "Noun, Verb, I-Adj, Na-Adj, Adverb"),
            "pitchAccent" to Schema.string(description = "Pitch accent tag like [0], [1], [2]"),
            "meaningEn" to Schema.string(description = "Concise English meaning"),
            "meaningBn" to Schema.string(description = "Concise natural Bengali (বাংলা) meaning"),
            "example" to exampleSchema,
            "quizPromptJp" to Schema.string(description = "Japanese fill-in-the-blank sentence using ＿＿＿"),
            "quizOptions" to Schema.array(items = Schema.string(), description = "4 word options"),
            "quizCorrectOption" to Schema.string(description = "Correct option from quizOptions"),
          ),
        ),
      ),
    ),
  )

  private val grammarModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = grammarPackSchema
        temperature = 0.35f
      },
    )
  }

  private val kanjiModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = kanjiPackSchema
        temperature = 0.35f
      },
    )
  }

  private val vocabModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = vocabPackSchema
        temperature = 0.35f
      },
    )
  }

  suspend fun generateGrammarPack(
    level: JlptLevel,
    existingPatterns: List<String>,
    topicHint: String,
  ): AiLookupOutcome<List<GrammarLessonItem>> {
    val topicClause = topicHint.trim().takeIf { it.isNotEmpty() }?.let { "Focus on topic: \"$it\"." } ?: ""
    val prompt = """
      Generate 2 distinct JLPT ${level.code} Japanese grammar lessons in Bunpo + Cure Dolly style.
      $topicClause
      Do NOT repeat these existing patterns: ${existingPatterns.joinToString(", ")}.
      Requirements:
      - Cure Dolly-style logical breakdown (explain core sentence engine, particles, helper stems logically without Western grammar myths).
      - Clear, natural English AND natural Bengali (বাংলা script) for titles, summaries, Cure Dolly breakdown, examples, and quiz explanations.
      - Include 1-2 natural Japanese example sentences with full hiragana reading.
      - Include 4 quizOptions and ensure quizCorrectOption exactly matches one of the 4 quizOptions.
    """.trimIndent()

    return try {
      val response = withTimeout(45_000L) {
        grammarModel.generateContent(prompt)
      }
      val raw = response.text ?: return AiLookupOutcome.Failure("AI returned an empty response.")
      val itemsArr = JSONObject(raw).optJSONArray("items") ?: JSONArray()
      val parsed = (0 until itemsArr.length()).mapNotNull { idx ->
        val o = itemsArr.optJSONObject(idx) ?: return@mapNotNull null
        val pattern = o.optString("pattern").trim()
        if (pattern.isBlank()) return@mapNotNull null
        val examples = parseExamples(o.optJSONArray("examples"))
        val options = parseOptions(o.optJSONArray("quizOptions"))
        val correct = o.optString("quizCorrectOption").ifBlank { options.firstOrNull().orEmpty() }
        GrammarLessonItem(
          id = "ai_gram_${level.code.lowercase()}_${UUID.randomUUID().toString().take(8)}",
          jlptLevel = level,
          unitTitle = o.optString("unitTitle").ifBlank { "AI Expansion • ${level.code}" },
          pattern = pattern,
          readingKana = o.optString("readingKana", pattern),
          titleEn = o.optString("titleEn", pattern),
          titleBn = o.optString("titleBn", ""),
          summaryEn = o.optString("summaryEn", ""),
          summaryBn = o.optString("summaryBn", ""),
          cureDollyBreakdownEn = o.optString("cureDollyBreakdownEn", ""),
          cureDollyBreakdownBn = o.optString("cureDollyBreakdownBn", ""),
          examples = examples,
          quizPromptJp = o.optString("quizPromptJp", ""),
          quizReadingKana = o.optString("quizReadingKana", ""),
          quizPromptEn = o.optString("quizPromptEn", ""),
          quizPromptBn = o.optString("quizPromptBn", ""),
          quizOptions = if (options.isNotEmpty()) options else listOf(pattern),
          quizCorrectOption = correct,
          quizExplanationEn = o.optString("quizExplanationEn", ""),
          quizExplanationBn = o.optString("quizExplanationBn", ""),
          isAiGenerated = true,
        )
      }
      if (parsed.isEmpty()) {
        AiLookupOutcome.Failure("AI did not return valid grammar lessons.")
      } else {
        AiLookupOutcome.Success(parsed)
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Grammar generation timed out", e)
      AiLookupOutcome.Failure("Grammar generation timed out. Check connection and try again.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Grammar generation failed", e)
      AiLookupOutcome.Failure(e.localizedMessage?.take(90) ?: "Unable to generate grammar pack offline.")
    }
  }

  suspend fun generateKanjiPack(
    level: JlptLevel,
    existingKanji: List<String>,
    topicHint: String,
  ): AiLookupOutcome<List<KanjiLessonItem>> {
    val topicClause = topicHint.trim().takeIf { it.isNotEmpty() }?.let { "Focus on theme: \"$it\"." } ?: ""
    val prompt = """
      Generate 3 distinct JLPT ${level.code} Kanji study entries.
      $topicClause
      Do NOT repeat these existing Kanji: ${existingKanji.joinToString(", ")}.
      Requirements:
      - Include On'yomi (katakana), Kun'yomi (hiragana), radicals/components, and stroke count.
      - Include detailed explanation in BOTH English and Bengali (বাংলা script).
      - Include a vivid, memorable mnemonic clue linking the visual parts to meaning in BOTH English and Bengali (বাংলা).
      - Include 2 common compound words with reading, English, and Bengali meanings.
      - Include a fill-in-the-blank quiz prompt with 4 single-kanji options.
    """.trimIndent()

    return try {
      val response = withTimeout(45_000L) {
        kanjiModel.generateContent(prompt)
      }
      val raw = response.text ?: return AiLookupOutcome.Failure("AI returned an empty response.")
      val itemsArr = JSONObject(raw).optJSONArray("items") ?: JSONArray()
      val parsed = (0 until itemsArr.length()).mapNotNull { idx ->
        val o = itemsArr.optJSONObject(idx) ?: return@mapNotNull null
        val ch = o.optString("kanji").trim()
        if (ch.isBlank()) return@mapNotNull null
        val compounds = parseExamples(o.optJSONArray("compounds"))
        val options = parseOptions(o.optJSONArray("quizOptions"))
        val correct = o.optString("quizCorrectOption").ifBlank { options.firstOrNull() ?: ch }
        KanjiLessonItem(
          id = "ai_kanji_${level.code.lowercase()}_${UUID.randomUUID().toString().take(8)}",
          jlptLevel = level,
          unitTitle = o.optString("unitTitle").ifBlank { "AI Kanji • ${level.code}" },
          kanji = ch,
          meaningEn = o.optString("meaningEn", ""),
          meaningBn = o.optString("meaningBn", ""),
          onyomi = o.optString("onyomi", ""),
          kunyomi = o.optString("kunyomi", ""),
          radicalsAndComponents = o.optString("radicalsAndComponents", ""),
          strokeCount = o.optInt("strokeCount", 6).coerceIn(1, 30),
          detailedExplanationEn = o.optString("detailedExplanationEn", ""),
          detailedExplanationBn = o.optString("detailedExplanationBn", ""),
          memorableClueEn = o.optString("memorableClueEn", ""),
          memorableClueBn = o.optString("memorableClueBn", ""),
          compounds = compounds,
          quizPromptJp = o.optString("quizPromptJp", ""),
          quizOptions = if (options.isNotEmpty()) options else listOf(ch),
          quizCorrectOption = correct,
          isAiGenerated = true,
        )
      }
      if (parsed.isEmpty()) {
        AiLookupOutcome.Failure("AI did not return valid kanji entries.")
      } else {
        AiLookupOutcome.Success(parsed)
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Kanji generation timed out", e)
      AiLookupOutcome.Failure("Kanji generation timed out. Check connection and try again.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Kanji generation failed", e)
      AiLookupOutcome.Failure(e.localizedMessage?.take(90) ?: "Unable to generate kanji pack offline.")
    }
  }

  suspend fun generateVocabPack(
    level: JlptLevel,
    existingWords: List<String>,
    topicHint: String,
  ): AiLookupOutcome<List<VocabLessonItem>> {
    val topicClause = topicHint.trim().takeIf { it.isNotEmpty() }?.let { "Focus on topic: \"$it\"." } ?: ""
    val prompt = """
      Generate 3 high-frequency JLPT ${level.code} Japanese vocabulary items.
      $topicClause
      Do NOT repeat these existing words: ${existingWords.joinToString(", ")}.
      Requirements:
      - Hiragana reading, part of speech, pitch accent tag (e.g. [0], [1]), English meaning, and natural Bengali (বাংলা) meaning.
      - Include 1 natural example sentence with hiragana reading, English translation, and Bengali (বাংলা) translation.
      - Include a fill-in-the-blank quiz prompt with 4 word options.
    """.trimIndent()

    return try {
      val response = withTimeout(45_000L) {
        vocabModel.generateContent(prompt)
      }
      val raw = response.text ?: return AiLookupOutcome.Failure("AI returned an empty response.")
      val itemsArr = JSONObject(raw).optJSONArray("items") ?: JSONArray()
      val parsed = (0 until itemsArr.length()).mapNotNull { idx ->
        val o = itemsArr.optJSONObject(idx) ?: return@mapNotNull null
        val word = o.optString("word").trim()
        if (word.isBlank()) return@mapNotNull null
        val reading = o.optString("readingKana", word).ifBlank { word }
        val exObj = o.optJSONObject("example") ?: JSONObject()
        val options = parseOptions(o.optJSONArray("quizOptions"))
        val correct = o.optString("quizCorrectOption").ifBlank { options.firstOrNull() ?: word }
        VocabLessonItem(
          id = "ai_vocab_${level.code.lowercase()}_${UUID.randomUUID().toString().take(8)}",
          jlptLevel = level,
          unitTitle = o.optString("unitTitle").ifBlank { "AI Vocab • ${level.code}" },
          word = word,
          readingKana = reading,
          romaji = JapaneseTextProcessor.kanaToRomaji(reading),
          partOfSpeech = o.optString("partOfSpeech", "Noun"),
          pitchAccent = o.optString("pitchAccent", "[0]"),
          meaningEn = o.optString("meaningEn", ""),
          meaningBn = o.optString("meaningBn", ""),
          example = StudyExampleSentence(
            japanese = exObj.optString("japanese", ""),
            readingKana = exObj.optString("readingKana", ""),
            english = exObj.optString("english", ""),
            bengali = exObj.optString("bengali", ""),
            breakdownNote = exObj.optString("breakdownNote", ""),
          ),
          quizPromptJp = o.optString("quizPromptJp", ""),
          quizOptions = if (options.isNotEmpty()) options else listOf(word),
          quizCorrectOption = correct,
          isAiGenerated = true,
        )
      }
      if (parsed.isEmpty()) {
        AiLookupOutcome.Failure("AI did not return valid vocabulary entries.")
      } else {
        AiLookupOutcome.Success(parsed)
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Vocab generation timed out", e)
      AiLookupOutcome.Failure("Vocabulary generation timed out. Check connection and try again.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Vocab generation failed", e)
      AiLookupOutcome.Failure(e.localizedMessage?.take(90) ?: "Unable to generate vocabulary pack offline.")
    }
  }

  private fun parseExamples(arr: JSONArray?): List<StudyExampleSentence> {
    if (arr == null) return emptyList()
    return (0 until arr.length()).mapNotNull { idx ->
      val o = arr.optJSONObject(idx) ?: return@mapNotNull null
      val jp = o.optString("japanese").trim()
      if (jp.isBlank()) return@mapNotNull null
      StudyExampleSentence(
        japanese = jp,
        readingKana = o.optString("readingKana", ""),
        english = o.optString("english", ""),
        bengali = o.optString("bengali", ""),
        breakdownNote = o.optString("breakdownNote", ""),
      )
    }
  }

  private fun parseOptions(arr: JSONArray?): List<String> {
    if (arr == null) return emptyList()
    return (0 until arr.length()).mapNotNull { idx ->
      arr.optString(idx).trim().takeIf { it.isNotEmpty() }
    }
  }
}
