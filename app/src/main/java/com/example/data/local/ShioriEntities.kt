package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "srs_cards")
data class SrsCardEntity(
  @PrimaryKey val id: String,
  val wordSurface: String,
  val readingKana: String,
  val meaning: String,
  val meaningBn: String = "",
  val pitchAccent: String,
  val jlptLevel: String,
  val partOfSpeech: String,
  val exampleSentenceJp: String,
  val exampleSentenceEn: String,
  val exampleSentenceBn: String = "",
  val sourceContext: String = "Starter Deck",
  val cardType: String = "WORD",
  val isStarter: Boolean,
  val easeFactor: Double,
  val intervalDays: Int,
  val repetitions: Int,
  val dueAtEpochMs: Long,
  val lastReviewedAtEpochMs: Long?,
  val createdAtEpochMs: Long,
  val studyItemId: String = "",
  val explanationEn: String = "",
  val explanationBn: String = "",
  val clueEn: String = "",
  val clueBn: String = "",
)

@Entity(tableName = "word_statuses")
data class WordStatusEntity(
  @PrimaryKey val wordKey: String,
  val surface: String,
  val status: String,
  val updatedAtEpochMs: Long,
)

@Entity(tableName = "app_preferences")
data class AppPreferencesEntity(
  @PrimaryKey val id: Int = 1,
  val activePassageId: String,
  val activeEpisodeId: String,
  val showFurigana: Boolean,
  val showTranslation: Boolean,
  val highlightKnownStatus: Boolean,
  val hideImmersionSubs: Boolean,
  val dailyGoalReviews: Int,
  val streakDays: Int,
  val totalImmersionMinutes: Int,
  val seeded: Boolean,
  val autoGraduateWordToKnown: Boolean = true,
  val lastSavedAtEpochMs: Long = 0L,
)

@Entity(tableName = "passage_completions")
data class PassageCompletionEntity(
  @PrimaryKey val passageId: String,
  val completedAtEpochMs: Long,
)

@Entity(tableName = "episode_completions")
data class EpisodeCompletionEntity(
  @PrimaryKey val episodeId: String,
  val watchedAtEpochMs: Long,
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
  @PrimaryKey val dateIso: String,
  val reviewsCompleted: Int,
  val wordsMined: Int,
  val immersionMinutes: Int,
)

@Entity(tableName = "custom_passages")
data class CustomPassageEntity(
  @PrimaryKey val id: String,
  val titleJp: String,
  val rawText: String,
  val sourceSeries: String = "Custom Import",
  val sourceUrl: String = "",
  val createdAtEpochMs: Long,
)

@Entity(tableName = "custom_episodes")
data class CustomEpisodeEntity(
  @PrimaryKey val id: String,
  val titleJp: String,
  val rawScript: String,
  val sourceSeries: String = "Custom Script",
  val sourceUrl: String = "",
  val createdAtEpochMs: Long,
)

@Entity(tableName = "cached_translations")
data class CachedTranslationEntity(
  @PrimaryKey val cacheKey: String,
  val itemType: String,
  val readingKana: String,
  val partOfSpeech: String,
  val pitchAccent: String,
  val englishText: String,
  val bengaliText: String,
  val updatedAtEpochMs: Long,
)

@Entity(tableName = "study_progress")
data class StudyProgressEntity(
  @PrimaryKey val itemId: String,
  val category: String,
  val jlptLevel: String,
  val completedCount: Int,
  val lastQuizCorrect: Boolean,
  val masteryLevel: Int,
  val updatedAtEpochMs: Long,
)

@Entity(tableName = "generated_study_items")
data class GeneratedStudyItemEntity(
  @PrimaryKey val id: String,
  val category: String,
  val jlptLevel: String,
  val unitTitle: String,
  val payloadJson: String,
  val createdAtEpochMs: Long,
)
