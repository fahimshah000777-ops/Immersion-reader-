package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShioriDao {

  @Query("SELECT * FROM srs_cards ORDER BY dueAtEpochMs ASC, createdAtEpochMs DESC")
  fun observeAllSrsCards(): Flow<List<SrsCardEntity>>

  @Query("SELECT * FROM srs_cards ORDER BY dueAtEpochMs ASC, createdAtEpochMs DESC")
  suspend fun getAllSrsCardsOnce(): List<SrsCardEntity>

  @Query("SELECT * FROM srs_cards WHERE id = :id LIMIT 1")
  suspend fun getSrsCardById(id: String): SrsCardEntity?

  @Query("SELECT * FROM srs_cards WHERE wordSurface = :surface LIMIT 1")
  suspend fun getSrsCardBySurface(surface: String): SrsCardEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSrsCard(card: SrsCardEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSrsCards(cards: List<SrsCardEntity>)

  @Query("DELETE FROM srs_cards WHERE id = :id")
  suspend fun deleteSrsCardById(id: String)

  @Query("DELETE FROM srs_cards")
  suspend fun clearSrsCards()

  @Query("SELECT * FROM word_statuses")
  fun observeWordStatuses(): Flow<List<WordStatusEntity>>

  @Query("SELECT * FROM word_statuses")
  suspend fun getWordStatusesOnce(): List<WordStatusEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWordStatus(entity: WordStatusEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWordStatuses(entities: List<WordStatusEntity>)

  @Query("DELETE FROM word_statuses")
  suspend fun clearWordStatuses()

  @Query("SELECT * FROM app_preferences WHERE id = 1 LIMIT 1")
  fun observePreferences(): Flow<AppPreferencesEntity?>

  @Query("SELECT * FROM app_preferences WHERE id = 1 LIMIT 1")
  suspend fun getPreferencesOnce(): AppPreferencesEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPreferences(prefs: AppPreferencesEntity)

  @Query("SELECT * FROM passage_completions")
  fun observePassageCompletions(): Flow<List<PassageCompletionEntity>>

  @Query("SELECT * FROM passage_completions")
  suspend fun getPassageCompletionsOnce(): List<PassageCompletionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun markPassageCompleted(completion: PassageCompletionEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPassageCompletions(completions: List<PassageCompletionEntity>)

  @Query("DELETE FROM passage_completions WHERE passageId = :passageId")
  suspend fun unmarkPassageCompleted(passageId: String)

  @Query("DELETE FROM passage_completions")
  suspend fun clearPassageCompletions()

  @Query("SELECT * FROM episode_completions")
  fun observeEpisodeCompletions(): Flow<List<EpisodeCompletionEntity>>

  @Query("SELECT * FROM episode_completions")
  suspend fun getEpisodeCompletionsOnce(): List<EpisodeCompletionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun markEpisodeWatched(completion: EpisodeCompletionEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEpisodeCompletions(completions: List<EpisodeCompletionEntity>)

  @Query("DELETE FROM episode_completions WHERE episodeId = :episodeId")
  suspend fun unmarkEpisodeWatched(episodeId: String)

  @Query("DELETE FROM episode_completions")
  suspend fun clearEpisodeCompletions()

  @Query("SELECT * FROM daily_activity ORDER BY dateIso ASC")
  fun observeDailyActivity(): Flow<List<DailyActivityEntity>>

  @Query("SELECT * FROM daily_activity ORDER BY dateIso ASC")
  suspend fun getDailyActivityOnce(): List<DailyActivityEntity>

  @Query("SELECT * FROM daily_activity WHERE dateIso = :dateIso LIMIT 1")
  suspend fun getDailyActivity(dateIso: String): DailyActivityEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyActivity(activity: DailyActivityEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDailyActivities(activities: List<DailyActivityEntity>)

  @Query("DELETE FROM daily_activity")
  suspend fun clearDailyActivity()

  @Query("SELECT * FROM custom_passages ORDER BY createdAtEpochMs DESC")
  fun observeCustomPassages(): Flow<List<CustomPassageEntity>>

  @Query("SELECT * FROM custom_passages ORDER BY createdAtEpochMs DESC")
  suspend fun getCustomPassagesOnce(): List<CustomPassageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomPassage(passage: CustomPassageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomPassages(passages: List<CustomPassageEntity>)

  @Query("DELETE FROM custom_passages WHERE id = :id")
  suspend fun deleteCustomPassageById(id: String)

  @Query("DELETE FROM custom_passages")
  suspend fun clearCustomPassages()

  @Query("SELECT * FROM custom_episodes ORDER BY createdAtEpochMs DESC")
  fun observeCustomEpisodes(): Flow<List<CustomEpisodeEntity>>

  @Query("SELECT * FROM custom_episodes ORDER BY createdAtEpochMs DESC")
  suspend fun getCustomEpisodesOnce(): List<CustomEpisodeEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomEpisode(episode: CustomEpisodeEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomEpisodes(episodes: List<CustomEpisodeEntity>)

  @Query("DELETE FROM custom_episodes WHERE id = :id")
  suspend fun deleteCustomEpisodeById(id: String)

  @Query("DELETE FROM custom_episodes")
  suspend fun clearCustomEpisodes()

  @Query("SELECT * FROM srs_cards WHERE studyItemId = :studyItemId LIMIT 1")
  suspend fun getSrsCardByStudyItemId(studyItemId: String): SrsCardEntity?

  @Query("SELECT * FROM cached_translations")
  fun observeCachedTranslations(): Flow<List<CachedTranslationEntity>>

  @Query("SELECT * FROM cached_translations")
  suspend fun getCachedTranslationsOnce(): List<CachedTranslationEntity>

  @Query("SELECT * FROM cached_translations WHERE cacheKey = :cacheKey LIMIT 1")
  suspend fun getCachedTranslation(cacheKey: String): CachedTranslationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCachedTranslation(entity: CachedTranslationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCachedTranslations(entities: List<CachedTranslationEntity>)

  @Query("DELETE FROM cached_translations")
  suspend fun clearCachedTranslations()

  @Query("SELECT * FROM study_progress")
  fun observeStudyProgress(): Flow<List<StudyProgressEntity>>

  @Query("SELECT * FROM study_progress")
  suspend fun getStudyProgressOnce(): List<StudyProgressEntity>

  @Query("SELECT * FROM study_progress WHERE itemId = :itemId LIMIT 1")
  suspend fun getStudyProgressById(itemId: String): StudyProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStudyProgress(progress: StudyProgressEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudyProgressList(items: List<StudyProgressEntity>)

  @Query("DELETE FROM study_progress")
  suspend fun clearStudyProgress()

  @Query("SELECT * FROM generated_study_items ORDER BY createdAtEpochMs ASC")
  fun observeGeneratedStudyItems(): Flow<List<GeneratedStudyItemEntity>>

  @Query("SELECT * FROM generated_study_items ORDER BY createdAtEpochMs ASC")
  suspend fun getGeneratedStudyItemsOnce(): List<GeneratedStudyItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGeneratedStudyItems(items: List<GeneratedStudyItemEntity>)

  @Query("DELETE FROM generated_study_items")
  suspend fun clearGeneratedStudyItems()
}
