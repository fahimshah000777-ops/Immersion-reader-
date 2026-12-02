package com.example.data.model

enum class WordStatus {
  UNKNOWN,
  LEARNING,
  KNOWN;

  fun label(): String =
    when (this) {
      UNKNOWN -> "New"
      LEARNING -> "Learning"
      KNOWN -> "Known"
    }
}

data class ComprehensionMetrics(
  val knownCount: Int,
  val learningCount: Int,
  val newCount: Int,
  val totalUniqueWords: Int,
  val knownPercent: Int,
)

object ComprehensionCalculator {
  fun fromTokens(
    tokens: Sequence<JapaneseToken>,
    wordStatusMap: Map<String, WordStatus>,
  ): ComprehensionMetrics {
    val contentWords = tokens
      .filter { !it.isPunctuation && it.partOfSpeech != "Particle" && it.partOfSpeech != "Copula" }
      .distinctBy { it.baseForm }
      .toList()

    val total = contentWords.size
    if (total == 0) {
      return ComprehensionMetrics(0, 0, 0, 0, 0)
    }
    var known = 0
    var learning = 0
    var newCount = 0
    contentWords.forEach { token ->
      when (wordStatusMap[token.baseForm] ?: WordStatus.UNKNOWN) {
        WordStatus.KNOWN -> known++
        WordStatus.LEARNING -> learning++
        WordStatus.UNKNOWN -> newCount++
      }
    }
    val pct = ((known.toFloat() / total) * 100f).toInt().coerceIn(0, 100)
    return ComprehensionMetrics(
      knownCount = known,
      learningCount = learning,
      newCount = newCount,
      totalUniqueWords = total,
      knownPercent = pct,
    )
  }
}

enum class SrsGrade(val label: String, val quality: Int) {
  AGAIN("Again", 1),
  HARD("Hard", 3),
  GOOD("Good", 4),
  EASY("Easy", 5),
}

data class JapaneseToken(
  val id: String,
  val surface: String,
  val reading: String,
  val baseForm: String,
  val meaning: String,
  val meaningBn: String = "",
  val partOfSpeech: String,
  val pitchAccent: String,
  val jlptLevel: String,
  val hasKanji: Boolean = true,
  val isPunctuation: Boolean = false,
)

data class ImmersionSentence(
  val id: String,
  val passageId: String,
  val speaker: String? = null,
  val japanese: String,
  val readingKana: String,
  val english: String,
  val bengali: String = "",
  val grammarNote: String? = null,
  val tokens: List<JapaneseToken>,
)

data class ImmersionPassage(
  val id: String,
  val titleJp: String,
  val titleEn: String,
  val category: String,
  val jlptLevel: String,
  val estimatedMinutes: Int,
  val heroDrawableKey: String,
  val summaryEn: String,
  val summaryBn: String = "",
  val sourceSeries: String = "Shiori Library",
  val sourceUrl: String? = null,
  val sentences: List<ImmersionSentence>,
)

data class DialogueLine(
  val id: String,
  val speakerJp: String,
  val speakerRole: String,
  val timestampLabel: String,
  val durationMs: Long,
  val japanese: String,
  val readingKana: String,
  val english: String,
  val bengali: String = "",
  val nuanceNote: String? = null,
  val tokens: List<JapaneseToken>,
)

data class DialogueEpisode(
  val id: String,
  val titleJp: String,
  val titleEn: String,
  val styleTag: String = "Conversation",
  val sourceSeries: String = "Dialogue Studio",
  val sourceUrl: String? = null,
  val mediaType: String = "Audio / Script",
  val isCustom: Boolean = false,
  val settingJp: String,
  val settingEn: String,
  val jlptLevel: String,
  val durationLabel: String,
  val heroDrawableKey: String,
  val lines: List<DialogueLine>,
)

data class HikidasuSegmentPreset(
  val id: String,
  val titleEn: String,
  val titleJp: String,
  val descriptionEn: String,
  val descriptionBn: String,
  val targetEpisodeId: String,
  val officialUrl: String,
  val starterScript: String,
)
