package com.example.data.local

import android.net.Uri
import com.example.data.ai.AiLookupOutcome
import com.example.data.ai.DualLanguageAiTranslator
import com.example.data.ai.DualWordLookup
import com.example.data.ai.StudyContentAiGenerator
import com.example.data.model.DialogueEpisode
import com.example.data.model.GrammarLessonItem
import com.example.data.model.ImmersionPassage
import com.example.data.model.JapaneseToken
import com.example.data.model.JlptLevel
import com.example.data.model.KanjiLessonItem
import com.example.data.model.SrsGrade
import com.example.data.model.StudyCategory
import com.example.data.model.StudyItemJsonCodec
import com.example.data.model.VocabLessonItem
import com.example.data.model.WordStatus
import com.example.data.nlp.JapaneseTextProcessor
import com.example.data.sample.StarterJapaneseData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ShioriRepository(
  private val dao: ShioriDao,
  private val backupManager: DurableBackupManager? = null,
  private val aiTranslator: DualLanguageAiTranslator = DualLanguageAiTranslator(),
  private val studyAiGenerator: StudyContentAiGenerator = StudyContentAiGenerator(),
) {

  val allSrsCards: Flow<List<SrsCardEntity>> = dao.observeAllSrsCards()

  val wordStatusMap: Flow<Map<String, WordStatus>> =
    dao.observeWordStatuses().map { list ->
      list.associate { entity ->
        entity.wordKey to runCatching { WordStatus.valueOf(entity.status) }.getOrDefault(WordStatus.UNKNOWN)
      }
    }

  val preferences: Flow<AppPreferencesEntity?> = dao.observePreferences()

  val completedPassageIds: Flow<Set<String>> =
    dao.observePassageCompletions().map { list -> list.map { it.passageId }.toSet() }

  val watchedEpisodeIds: Flow<Set<String>> =
    dao.observeEpisodeCompletions().map { list -> list.map { it.episodeId }.toSet() }

  val dailyActivity: Flow<List<DailyActivityEntity>> = dao.observeDailyActivity()

  val cachedTranslations: Flow<Map<String, CachedTranslationEntity>> =
    dao.observeCachedTranslations().map { list -> list.associateBy { it.cacheKey } }

  val studyProgressMap: Flow<Map<String, StudyProgressEntity>> =
    dao.observeStudyProgress().map { list -> list.associateBy { it.itemId } }

  val generatedStudyItems: Flow<List<GeneratedStudyItemEntity>> = dao.observeGeneratedStudyItems()

  val customPassages: Flow<List<ImmersionPassage>> =
    combine(dao.observeCustomPassages(), cachedTranslations) { list, cache ->
      val sentenceMap = cache.values
        .filter { it.itemType == "SENTENCE" }
        .associate {
          it.cacheKey.removePrefix("SENTENCE::") to (it.englishText to it.bengaliText)
        }
      list.map { entity ->
        JapaneseTextProcessor.buildCustomPassage(
          rawTitle = entity.titleJp,
          rawText = entity.rawText,
          id = entity.id,
          sourceSeries = entity.sourceSeries,
          sourceUrl = entity.sourceUrl,
          cachedSentenceTranslations = sentenceMap,
        )
      }
    }

  val customEpisodes: Flow<List<DialogueEpisode>> =
    combine(dao.observeCustomEpisodes(), cachedTranslations) { list, cache ->
      val sentenceMap = cache.values
        .filter { it.itemType == "SENTENCE" }
        .associate {
          it.cacheKey.removePrefix("SENTENCE::") to (it.englishText to it.bengaliText)
        }
      list.map { entity ->
        JapaneseTextProcessor.buildCustomEpisode(
          rawTitle = entity.titleJp,
          rawScript = entity.rawScript,
          sourceSeries = entity.sourceSeries,
          sourceUrl = entity.sourceUrl,
          id = entity.id,
          cachedSentenceTranslations = sentenceMap,
        )
      }
    }

  suspend fun ensureSeeded() {
    val existingPrefs = dao.getPreferencesOnce()
    if (existingPrefs?.seeded == true) {
      if (backupManager != null && !backupManager.hasMirrorSnapshot()) {
        syncMirrorSnapshot()
      }
      return
    }

    // Attempt automatic recovery from secondary durable mirror before falling back to starter seed
    val mirror = backupManager?.readMirrorSnapshot()
    if (mirror != null && (mirror.srsCards.isNotEmpty() || mirror.wordStatuses.isNotEmpty())) {
      restoreFromSnapshot(mirror, updateTimestamp = false)
      return
    }

    val now = System.currentTimeMillis()
    dao.upsertPreferences(
      AppPreferencesEntity(
        id = 1,
        activePassageId = StarterJapaneseData.passages.first().id,
        activeEpisodeId = StarterJapaneseData.episodes.first().id,
        showFurigana = true,
        showTranslation = true,
        highlightKnownStatus = true,
        hideImmersionSubs = false,
        dailyGoalReviews = 15,
        streakDays = 1,
        totalImmersionMinutes = 0,
        seeded = true,
        autoGraduateWordToKnown = true,
        lastSavedAtEpochMs = now,
      ),
    )
    dao.insertWordStatuses(StarterJapaneseData.starterWordStatuses(now))
    dao.insertSrsCards(StarterJapaneseData.starterSrsCards(now))

    val todayIso = currentDateIso(now)
    dao.upsertDailyActivity(
      DailyActivityEntity(
        dateIso = todayIso,
        reviewsCompleted = 0,
        wordsMined = 0,
        immersionMinutes = 0,
      ),
    )
    syncMirrorSnapshot(now)
  }

  private suspend fun touchAndSync(now: Long = System.currentTimeMillis()) {
    val current = dao.getPreferencesOnce()
    if (current != null) {
      dao.upsertPreferences(current.copy(lastSavedAtEpochMs = now))
    }
    syncMirrorSnapshot(now)
  }

  suspend fun buildBackupSnapshot(now: Long = System.currentTimeMillis()): ShioriBackupSnapshot =
    ShioriBackupSnapshot(
      schemaVersion = ShioriBackupSnapshot.CURRENT_SCHEMA_VERSION,
      exportedAtEpochMs = now,
      preferences = dao.getPreferencesOnce()?.copy(lastSavedAtEpochMs = now),
      srsCards = dao.getAllSrsCardsOnce(),
      wordStatuses = dao.getWordStatusesOnce(),
      passageCompletions = dao.getPassageCompletionsOnce(),
      episodeCompletions = dao.getEpisodeCompletionsOnce(),
      dailyActivity = dao.getDailyActivityOnce(),
      customPassages = dao.getCustomPassagesOnce(),
      customEpisodes = dao.getCustomEpisodesOnce(),
      cachedTranslations = dao.getCachedTranslationsOnce(),
      studyProgress = dao.getStudyProgressOnce(),
      generatedStudyItems = dao.getGeneratedStudyItemsOnce(),
    )

  suspend fun syncMirrorSnapshot(now: Long = System.currentTimeMillis()) {
    val manager = backupManager ?: return
    val snapshot = buildBackupSnapshot(now)
    manager.writeMirrorSnapshot(snapshot)
  }

  suspend fun exportBackupToUri(uri: Uri): Result<Long> {
    val manager = backupManager ?: return Result.failure(IllegalStateException("Backup manager unavailable"))
    val now = System.currentTimeMillis()
    val snapshot = buildBackupSnapshot(now)
    manager.writeMirrorSnapshot(snapshot)
    return manager.exportJsonToUri(uri, snapshot)
  }

  suspend fun importBackupFromUri(uri: Uri): Result<ShioriBackupSnapshot> {
    val manager = backupManager ?: return Result.failure(IllegalStateException("Backup manager unavailable"))
    val decoded = manager.importJsonFromUri(uri)
    return decoded.mapCatching { snapshot ->
      restoreFromSnapshot(snapshot, updateTimestamp = true)
      snapshot
    }
  }

  suspend fun restoreFromMirrorSnapshot(): Result<ShioriBackupSnapshot> {
    val manager = backupManager ?: return Result.failure(IllegalStateException("Backup manager unavailable"))
    val snapshot = manager.readMirrorSnapshot()
      ?: return Result.failure(IllegalStateException("No local mirror snapshot found yet."))
    restoreFromSnapshot(snapshot, updateTimestamp = true)
    return Result.success(snapshot)
  }

  private suspend fun restoreFromSnapshot(
    snapshot: ShioriBackupSnapshot,
    updateTimestamp: Boolean,
  ) {
    val now = if (updateTimestamp) System.currentTimeMillis() else snapshot.exportedAtEpochMs
    dao.clearSrsCards()
    dao.clearWordStatuses()
    dao.clearPassageCompletions()
    dao.clearEpisodeCompletions()
    dao.clearDailyActivity()
    dao.clearCustomPassages()
    dao.clearCustomEpisodes()
    dao.clearCachedTranslations()
    dao.clearStudyProgress()
    dao.clearGeneratedStudyItems()

    val restoredPrefs = (snapshot.preferences ?: AppPreferencesEntity(
      id = 1,
      activePassageId = StarterJapaneseData.passages.first().id,
      activeEpisodeId = StarterJapaneseData.episodes.first().id,
      showFurigana = true,
      showTranslation = true,
      highlightKnownStatus = true,
      hideImmersionSubs = false,
      dailyGoalReviews = 15,
      streakDays = 1,
      totalImmersionMinutes = 0,
      seeded = true,
      autoGraduateWordToKnown = true,
      lastSavedAtEpochMs = now,
    )).copy(id = 1, seeded = true, lastSavedAtEpochMs = now)

    dao.upsertPreferences(restoredPrefs)
    if (snapshot.srsCards.isNotEmpty()) dao.insertSrsCards(snapshot.srsCards)
    if (snapshot.wordStatuses.isNotEmpty()) dao.insertWordStatuses(snapshot.wordStatuses)
    if (snapshot.passageCompletions.isNotEmpty()) dao.insertPassageCompletions(snapshot.passageCompletions)
    if (snapshot.episodeCompletions.isNotEmpty()) dao.insertEpisodeCompletions(snapshot.episodeCompletions)
    if (snapshot.dailyActivity.isNotEmpty()) dao.insertDailyActivities(snapshot.dailyActivity)
    if (snapshot.customPassages.isNotEmpty()) dao.insertCustomPassages(snapshot.customPassages)
    if (snapshot.customEpisodes.isNotEmpty()) dao.insertCustomEpisodes(snapshot.customEpisodes)
    if (snapshot.cachedTranslations.isNotEmpty()) dao.insertCachedTranslations(snapshot.cachedTranslations)
    if (snapshot.studyProgress.isNotEmpty()) dao.insertStudyProgressList(snapshot.studyProgress)
    if (snapshot.generatedStudyItems.isNotEmpty()) dao.insertGeneratedStudyItems(snapshot.generatedStudyItems)

    backupManager?.writeMirrorSnapshot(snapshot.copy(exportedAtEpochMs = now, preferences = restoredPrefs))
  }

  suspend fun updatePreferences(transform: (AppPreferencesEntity) -> AppPreferencesEntity) {
    val current = dao.getPreferencesOnce() ?: return
    val now = System.currentTimeMillis()
    dao.upsertPreferences(transform(current).copy(lastSavedAtEpochMs = now))
    syncMirrorSnapshot(now)
  }

  suspend fun setWordStatus(token: JapaneseToken, status: WordStatus) {
    setWordStatusByKey(
      wordKey = token.baseForm,
      surface = token.surface,
      status = status,
    )
  }

  suspend fun setWordStatusByKey(wordKey: String, surface: String, status: WordStatus) {
    val now = System.currentTimeMillis()
    dao.upsertWordStatus(
      WordStatusEntity(
        wordKey = wordKey,
        surface = surface,
        status = status.name,
        updatedAtEpochMs = now,
      ),
    )
    touchAndSync(now)
  }

  suspend fun resetWordStatuses(clearAllToNew: Boolean) {
    dao.clearWordStatuses()
    val now = System.currentTimeMillis()
    if (!clearAllToNew) {
      dao.insertWordStatuses(StarterJapaneseData.starterWordStatuses(now))
    }
    touchAndSync(now)
  }

  suspend fun lookupWordDualLanguage(
    token: JapaneseToken,
    contextSentenceJp: String,
    forceRefresh: Boolean = false,
  ): AiLookupOutcome<DualWordLookup> {
    val baseCacheKey = "WORD::${token.baseForm}"
    val surfaceCacheKey = "WORD::${token.surface}"
    val sentenceClean = contextSentenceJp.trim()
    val sentenceCacheKey = "SENTENCE::$sentenceClean"

    if (!forceRefresh) {
      val cachedWord = dao.getCachedTranslation(baseCacheKey)
        ?: dao.getCachedTranslation(surfaceCacheKey)
      val cachedSentence = if (sentenceClean.isNotEmpty()) dao.getCachedTranslation(sentenceCacheKey) else null
      if (cachedWord != null && cachedWord.englishText.isNotBlank() && cachedWord.bengaliText.isNotBlank()) {
        return AiLookupOutcome.Success(
          DualWordLookup(
            readingKana = cachedWord.readingKana.ifBlank { token.reading },
            partOfSpeech = cachedWord.partOfSpeech.ifBlank { token.partOfSpeech },
            pitchAccent = cachedWord.pitchAccent.ifBlank { token.pitchAccent },
            meaningEn = cachedWord.englishText,
            meaningBn = cachedWord.bengaliText,
            contextEn = cachedSentence?.englishText.orEmpty(),
            contextBn = cachedSentence?.bengaliText.orEmpty(),
          ),
        )
      }
    }

    val outcome = aiTranslator.lookupWord(
      word = token.baseForm,
      readingHint = token.reading,
      contextSentenceJp = sentenceClean,
    )
    if (outcome is AiLookupOutcome.Success) {
      val now = System.currentTimeMillis()
      val wordEntry = CachedTranslationEntity(
        cacheKey = baseCacheKey,
        itemType = "WORD",
        readingKana = outcome.data.readingKana,
        partOfSpeech = outcome.data.partOfSpeech,
        pitchAccent = outcome.data.pitchAccent,
        englishText = outcome.data.meaningEn,
        bengaliText = outcome.data.meaningBn,
        updatedAtEpochMs = now,
      )
      dao.upsertCachedTranslation(wordEntry)
      if (token.surface.isNotBlank() && token.surface != token.baseForm) {
        dao.upsertCachedTranslation(wordEntry.copy(cacheKey = surfaceCacheKey))
      }
      if (sentenceClean.isNotEmpty() && outcome.data.contextEn.isNotBlank() && outcome.data.contextBn.isNotBlank()) {
        dao.upsertCachedTranslation(
          CachedTranslationEntity(
            cacheKey = sentenceCacheKey,
            itemType = "SENTENCE",
            readingKana = "",
            partOfSpeech = "",
            pitchAccent = "",
            englishText = outcome.data.contextEn,
            bengaliText = outcome.data.contextBn,
            updatedAtEpochMs = now,
          ),
        )
      }
      touchAndSync(now)
    }
    return outcome
  }

  suspend fun cachePretranslatedLookup(
    token: JapaneseToken,
    sentenceJp: String,
    sentenceEn: String,
    sentenceBn: String,
  ) {
    val now = System.currentTimeMillis()
    var changed = false
    if (!token.isPunctuation && token.meaning.isNotBlank() && token.meaningBn.isNotBlank()) {
      val baseKey = "WORD::${token.baseForm}"
      if (dao.getCachedTranslation(baseKey) == null) {
        dao.upsertCachedTranslation(
          CachedTranslationEntity(
            cacheKey = baseKey,
            itemType = "WORD",
            readingKana = token.reading,
            partOfSpeech = token.partOfSpeech,
            pitchAccent = token.pitchAccent,
            englishText = token.meaning,
            bengaliText = token.meaningBn,
            updatedAtEpochMs = now,
          ),
        )
        changed = true
      }
    }
    val cleanSentence = sentenceJp.trim()
    if (cleanSentence.isNotEmpty() && sentenceEn.isNotBlank() && sentenceBn.isNotBlank()) {
      val sentKey = "SENTENCE::$cleanSentence"
      if (dao.getCachedTranslation(sentKey) == null) {
        dao.upsertCachedTranslation(
          CachedTranslationEntity(
            cacheKey = sentKey,
            itemType = "SENTENCE",
            readingKana = "",
            partOfSpeech = "",
            pitchAccent = "",
            englishText = sentenceEn,
            bengaliText = sentenceBn,
            updatedAtEpochMs = now,
          ),
        )
        changed = true
      }
    }
    if (changed) {
      touchAndSync(now)
    }
  }

  suspend fun translateSentenceDualLanguage(
    japaneseSentence: String,
    forceRefresh: Boolean = false,
  ): AiLookupOutcome<Pair<String, String>> {
    val clean = japaneseSentence.trim()
    val cacheKey = "SENTENCE::$clean"
    if (!forceRefresh) {
      val cached = dao.getCachedTranslation(cacheKey)
      if (cached != null && cached.englishText.isNotBlank() && cached.bengaliText.isNotBlank()) {
        return AiLookupOutcome.Success(cached.englishText to cached.bengaliText)
      }
    }

    return when (val outcome = aiTranslator.translateSentence(clean)) {
      is AiLookupOutcome.Success -> {
        val now = System.currentTimeMillis()
        dao.upsertCachedTranslation(
          CachedTranslationEntity(
            cacheKey = cacheKey,
            itemType = "SENTENCE",
            readingKana = "",
            partOfSpeech = "",
            pitchAccent = "",
            englishText = outcome.data.english,
            bengaliText = outcome.data.bengali,
            updatedAtEpochMs = now,
          ),
        )
        touchAndSync(now)
        AiLookupOutcome.Success(outcome.data.english to outcome.data.bengali)
      }
      is AiLookupOutcome.Failure -> outcome
    }
  }

  suspend fun translateSentencesBatch(
    sentences: List<String>,
  ): Pair<Int, Int> {
    val unique = sentences.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    var newlyTranslated = 0
    var totalAvailable = 0
    for (line in unique) {
      val cached = dao.getCachedTranslation("SENTENCE::$line")
      if (cached != null && cached.englishText.isNotBlank() && cached.bengaliText.isNotBlank()) {
        totalAvailable++
        continue
      }
      if (translateSentenceDualLanguage(line, forceRefresh = false) is AiLookupOutcome.Success) {
        newlyTranslated++
        totalAvailable++
      }
    }
    return newlyTranslated to totalAvailable
  }

  suspend fun mineTokenToSrs(
    token: JapaneseToken,
    exampleSentenceJp: String,
    exampleSentenceEn: String,
    exampleSentenceBn: String = "",
    sourceContext: String = "Reader",
    cardType: String = "WORD",
  ): Boolean {
    val existing = dao.getSrsCardBySurface(token.baseForm) ?: dao.getSrsCardBySurface(token.surface)
    if (existing != null && existing.cardType == cardType && existing.exampleSentenceJp == exampleSentenceJp) {
      return false
    }

    val now = System.currentTimeMillis()
    val resolvedBnMeaning = token.meaningBn.ifBlank {
      JapaneseTextProcessor.lookupMeaningBn(token.baseForm, token.surface)
    }
    val card = SrsCardEntity(
      id = "mined_${UUID.randomUUID()}",
      wordSurface = token.baseForm,
      readingKana = token.reading,
      meaning = token.meaning,
      meaningBn = resolvedBnMeaning,
      pitchAccent = token.pitchAccent.ifBlank { "[0]" },
      jlptLevel = token.jlptLevel.ifBlank { "N4" },
      partOfSpeech = token.partOfSpeech,
      exampleSentenceJp = exampleSentenceJp,
      exampleSentenceEn = exampleSentenceEn,
      exampleSentenceBn = exampleSentenceBn,
      sourceContext = sourceContext,
      cardType = cardType,
      isStarter = false,
      easeFactor = 2.5,
      intervalDays = 0,
      repetitions = 0,
      dueAtEpochMs = now,
      lastReviewedAtEpochMs = null,
      createdAtEpochMs = now,
    )
    dao.upsertSrsCard(card)

    dao.upsertWordStatus(
      WordStatusEntity(
        wordKey = token.baseForm,
        surface = token.surface,
        status = WordStatus.LEARNING.name,
        updatedAtEpochMs = now,
      ),
    )

    val todayIso = currentDateIso(now)
    val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
    dao.upsertDailyActivity(today.copy(wordsMined = today.wordsMined + 1))
    touchAndSync(now)
    return true
  }

  suspend fun addCustomCard(
    wordSurface: String,
    readingKana: String,
    meaning: String,
    meaningBn: String = "",
    pitchAccent: String,
    jlptLevel: String,
    exampleSentenceJp: String,
    exampleSentenceEn: String,
    exampleSentenceBn: String = "",
    sourceContext: String = "Custom",
    cardType: String = if (exampleSentenceJp.isNotBlank()) "SENTENCE" else "WORD",
  ) {
    val now = System.currentTimeMillis()
    val card = SrsCardEntity(
      id = "custom_${UUID.randomUUID()}",
      wordSurface = wordSurface.trim(),
      readingKana = readingKana.trim(),
      meaning = meaning.trim(),
      meaningBn = meaningBn.trim(),
      pitchAccent = pitchAccent.ifBlank { "[0]" },
      jlptLevel = jlptLevel.ifBlank { "N4" },
      partOfSpeech = "Custom",
      exampleSentenceJp = exampleSentenceJp.trim(),
      exampleSentenceEn = exampleSentenceEn.trim(),
      exampleSentenceBn = exampleSentenceBn.trim(),
      sourceContext = sourceContext,
      cardType = cardType,
      isStarter = false,
      easeFactor = 2.5,
      intervalDays = 0,
      repetitions = 0,
      dueAtEpochMs = now,
      lastReviewedAtEpochMs = null,
      createdAtEpochMs = now,
    )
    dao.upsertSrsCard(card)
    val todayIso = currentDateIso(now)
    val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
    dao.upsertDailyActivity(today.copy(wordsMined = today.wordsMined + 1))
    touchAndSync(now)
  }

  suspend fun gradeSrsCard(card: SrsCardEntity, grade: SrsGrade): WordStatus? {
    val now = System.currentTimeMillis()
    val schedule = SrsScheduler.schedule(card, grade, now)
    dao.upsertSrsCard(
      card.copy(
        easeFactor = schedule.nextEaseFactor,
        intervalDays = schedule.nextIntervalDays,
        repetitions = schedule.nextRepetitions,
        dueAtEpochMs = schedule.nextDueAtEpochMs,
        lastReviewedAtEpochMs = now,
      ),
    )

    val prefs = dao.getPreferencesOnce()
    val autoGraduate = prefs?.autoGraduateWordToKnown ?: true
    var updatedStatus: WordStatus? = null

    if (autoGraduate) {
      val promoted = when {
        grade == SrsGrade.EASY -> WordStatus.KNOWN
        grade == SrsGrade.GOOD && (schedule.nextIntervalDays >= 3 || schedule.nextRepetitions >= 2) -> WordStatus.KNOWN
        grade == SrsGrade.GOOD || grade == SrsGrade.HARD -> WordStatus.LEARNING
        else -> null
      }
      if (promoted != null) {
        dao.upsertWordStatus(
          WordStatusEntity(
            wordKey = card.wordSurface,
            surface = card.wordSurface,
            status = promoted.name,
            updatedAtEpochMs = now,
          ),
        )
        updatedStatus = promoted
      }
    }

    if (card.studyItemId.isNotBlank()) {
      val existingProg = dao.getStudyProgressById(card.studyItemId)
      val nextMastery = when {
        grade == SrsGrade.EASY || schedule.nextIntervalDays >= 3 -> 2
        grade == SrsGrade.AGAIN -> 1
        else -> (existingProg?.masteryLevel ?: 1).coerceAtLeast(1)
      }
      dao.upsertStudyProgress(
        StudyProgressEntity(
          itemId = card.studyItemId,
          category = existingProg?.category ?: when (card.cardType) {
            "GRAMMAR" -> StudyCategory.GRAMMAR.name
            "KANJI" -> StudyCategory.KANJI.name
            else -> StudyCategory.VOCABULARY.name
          },
          jlptLevel = existingProg?.jlptLevel ?: card.jlptLevel,
          completedCount = (existingProg?.completedCount ?: 0) + 1,
          lastQuizCorrect = grade != SrsGrade.AGAIN,
          masteryLevel = nextMastery,
          updatedAtEpochMs = now,
        ),
      )
    }

    val todayIso = currentDateIso(now)
    val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
    dao.upsertDailyActivity(today.copy(reviewsCompleted = today.reviewsCompleted + 1))
    touchAndSync(now)
    return updatedStatus
  }

  suspend fun deleteSrsCard(cardId: String) {
    dao.deleteSrsCardById(cardId)
    touchAndSync()
  }

  suspend fun togglePassageCompleted(passageId: String, currentlyCompleted: Boolean, estimatedMinutes: Int) {
    val now = System.currentTimeMillis()
    if (currentlyCompleted) {
      dao.unmarkPassageCompleted(passageId)
    } else {
      dao.markPassageCompleted(PassageCompletionEntity(passageId, now))
      val prefs = dao.getPreferencesOnce()
      if (prefs != null) {
        dao.upsertPreferences(prefs.copy(totalImmersionMinutes = prefs.totalImmersionMinutes + estimatedMinutes))
      }
      val todayIso = currentDateIso(now)
      val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
      dao.upsertDailyActivity(today.copy(immersionMinutes = today.immersionMinutes + estimatedMinutes))
    }
    touchAndSync(now)
  }

  suspend fun toggleEpisodeWatched(episodeId: String, currentlyWatched: Boolean) {
    val now = System.currentTimeMillis()
    if (currentlyWatched) {
      dao.unmarkEpisodeWatched(episodeId)
    } else {
      dao.markEpisodeWatched(EpisodeCompletionEntity(episodeId, now))
      val prefs = dao.getPreferencesOnce()
      if (prefs != null) {
        dao.upsertPreferences(prefs.copy(totalImmersionMinutes = prefs.totalImmersionMinutes + 3))
      }
      val todayIso = currentDateIso(now)
      val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
      dao.upsertDailyActivity(today.copy(immersionMinutes = today.immersionMinutes + 3))
    }
    touchAndSync(now)
  }

  suspend fun logImmersionMinutes(minutes: Int) {
    if (minutes <= 0) return
    val now = System.currentTimeMillis()
    val prefs = dao.getPreferencesOnce()
    if (prefs != null) {
      dao.upsertPreferences(prefs.copy(totalImmersionMinutes = prefs.totalImmersionMinutes + minutes))
    }
    val todayIso = currentDateIso(now)
    val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
    dao.upsertDailyActivity(today.copy(immersionMinutes = today.immersionMinutes + minutes))
    touchAndSync(now)
  }

  suspend fun saveCustomPassage(
    title: String,
    rawText: String,
    sourceSeries: String = "Custom Import",
    sourceUrl: String = "",
  ): ImmersionPassage {
    val now = System.currentTimeMillis()
    val built = JapaneseTextProcessor.buildCustomPassage(
      rawTitle = title,
      rawText = rawText,
      sourceSeries = sourceSeries,
      sourceUrl = sourceUrl,
    )
    dao.upsertCustomPassage(
      CustomPassageEntity(
        id = built.id,
        titleJp = built.titleJp,
        rawText = rawText.trim(),
        sourceSeries = sourceSeries.ifBlank { "Custom Import" },
        sourceUrl = sourceUrl.trim(),
        createdAtEpochMs = now,
      ),
    )
    updatePreferences { it.copy(activePassageId = built.id) }
    return built
  }

  suspend fun deleteCustomPassage(passageId: String) {
    dao.deleteCustomPassageById(passageId)
    val prefs = dao.getPreferencesOnce()
    if (prefs?.activePassageId == passageId) {
      dao.upsertPreferences(prefs.copy(activePassageId = StarterJapaneseData.passages.first().id))
    }
    touchAndSync()
  }

  suspend fun saveCustomEpisode(
    title: String,
    rawScript: String,
    sourceSeries: String = "Custom Script",
    sourceUrl: String = "",
  ): DialogueEpisode {
    val now = System.currentTimeMillis()
    val built = JapaneseTextProcessor.buildCustomEpisode(
      rawTitle = title,
      rawScript = rawScript,
      sourceSeries = sourceSeries,
      sourceUrl = sourceUrl,
    )
    dao.upsertCustomEpisode(
      CustomEpisodeEntity(
        id = built.id,
        titleJp = built.titleJp,
        rawScript = rawScript.trim(),
        sourceSeries = sourceSeries.ifBlank { "Custom Script" },
        sourceUrl = sourceUrl.trim(),
        createdAtEpochMs = now,
      ),
    )
    updatePreferences { it.copy(activeEpisodeId = built.id) }
    return built
  }

  suspend fun deleteCustomEpisode(episodeId: String) {
    dao.deleteCustomEpisodeById(episodeId)
    val prefs = dao.getPreferencesOnce()
    if (prefs?.activeEpisodeId == episodeId) {
      dao.upsertPreferences(prefs.copy(activeEpisodeId = StarterJapaneseData.episodes.first().id))
    }
    touchAndSync()
  }

  suspend fun addGrammarToSrs(
    item: GrammarLessonItem,
    grade: SrsGrade? = null,
    quizCorrect: Boolean = true,
  ): Boolean {
    val now = System.currentTimeMillis()
    val existing = dao.getSrsCardByStudyItemId(item.id)
    val firstEx = item.examples.firstOrNull()
    val baseCard = existing ?: SrsCardEntity(
      id = "study_${item.id}",
      wordSurface = item.pattern,
      readingKana = item.readingKana,
      meaning = "${item.titleEn} — ${item.summaryEn}",
      meaningBn = "${item.titleBn} — ${item.summaryBn}",
      pitchAccent = "",
      jlptLevel = item.jlptLevel.code,
      partOfSpeech = "Grammar • ${item.unitTitle}",
      exampleSentenceJp = firstEx?.japanese ?: item.quizPromptJp,
      exampleSentenceEn = firstEx?.english ?: item.quizPromptEn,
      exampleSentenceBn = firstEx?.bengali ?: item.quizPromptBn,
      sourceContext = "Study Path • ${item.jlptLevel.code}",
      cardType = "GRAMMAR",
      isStarter = false,
      easeFactor = 2.5,
      intervalDays = 0,
      repetitions = 0,
      dueAtEpochMs = now,
      lastReviewedAtEpochMs = null,
      createdAtEpochMs = now,
      studyItemId = item.id,
      explanationEn = item.cureDollyBreakdownEn,
      explanationBn = item.cureDollyBreakdownBn,
    )

    val savedCard = if (grade != null) {
      val schedule = SrsScheduler.schedule(baseCard, grade, now)
      baseCard.copy(
        easeFactor = schedule.nextEaseFactor,
        intervalDays = schedule.nextIntervalDays,
        repetitions = schedule.nextRepetitions,
        dueAtEpochMs = schedule.nextDueAtEpochMs,
        lastReviewedAtEpochMs = now,
      )
    } else {
      if (existing != null) return false
      baseCard
    }
    dao.upsertSrsCard(savedCard)

    val prevProg = dao.getStudyProgressById(item.id)
    val mastery = when {
      grade == SrsGrade.EASY || savedCard.intervalDays >= 3 -> 2
      grade != null -> 1
      else -> prevProg?.masteryLevel ?: 1
    }
    dao.upsertStudyProgress(
      StudyProgressEntity(
        itemId = item.id,
        category = StudyCategory.GRAMMAR.name,
        jlptLevel = item.jlptLevel.code,
        completedCount = (prevProg?.completedCount ?: 0) + 1,
        lastQuizCorrect = quizCorrect,
        masteryLevel = mastery,
        updatedAtEpochMs = now,
      ),
    )
    if (grade != null) {
      val todayIso = currentDateIso(now)
      val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
      dao.upsertDailyActivity(today.copy(reviewsCompleted = today.reviewsCompleted + 1))
    }
    touchAndSync(now)
    return true
  }

  suspend fun addKanjiToSrs(
    item: KanjiLessonItem,
    grade: SrsGrade? = null,
    quizCorrect: Boolean = true,
  ): Boolean {
    val now = System.currentTimeMillis()
    val existing = dao.getSrsCardByStudyItemId(item.id)
    val firstCompound = item.compounds.firstOrNull()
    val readingsLabel = listOfNotNull(
      item.onyomi.takeIf { it.isNotBlank() }?.let { "On: $it" },
      item.kunyomi.takeIf { it.isNotBlank() }?.let { "Kun: $it" },
    ).joinToString(" • ")

    val baseCard = existing ?: SrsCardEntity(
      id = "study_${item.id}",
      wordSurface = item.kanji,
      readingKana = readingsLabel,
      meaning = item.meaningEn,
      meaningBn = item.meaningBn,
      pitchAccent = "",
      jlptLevel = item.jlptLevel.code,
      partOfSpeech = "Kanji (${item.strokeCount} strokes) • ${item.radicalsAndComponents}",
      exampleSentenceJp = firstCompound?.let { "${it.japanese} (${it.readingKana})" } ?: item.quizPromptJp,
      exampleSentenceEn = firstCompound?.english.orEmpty(),
      exampleSentenceBn = firstCompound?.bengali.orEmpty(),
      sourceContext = "Kanji Lab • ${item.jlptLevel.code}",
      cardType = "KANJI",
      isStarter = false,
      easeFactor = 2.5,
      intervalDays = 0,
      repetitions = 0,
      dueAtEpochMs = now,
      lastReviewedAtEpochMs = null,
      createdAtEpochMs = now,
      studyItemId = item.id,
      explanationEn = item.detailedExplanationEn,
      explanationBn = item.detailedExplanationBn,
      clueEn = item.memorableClueEn,
      clueBn = item.memorableClueBn,
    )

    val savedCard = if (grade != null) {
      val schedule = SrsScheduler.schedule(baseCard, grade, now)
      baseCard.copy(
        easeFactor = schedule.nextEaseFactor,
        intervalDays = schedule.nextIntervalDays,
        repetitions = schedule.nextRepetitions,
        dueAtEpochMs = schedule.nextDueAtEpochMs,
        lastReviewedAtEpochMs = now,
      )
    } else {
      if (existing != null) return false
      baseCard
    }
    dao.upsertSrsCard(savedCard)

    val prevProg = dao.getStudyProgressById(item.id)
    val mastery = when {
      grade == SrsGrade.EASY || savedCard.intervalDays >= 3 -> 2
      grade != null -> 1
      else -> prevProg?.masteryLevel ?: 1
    }
    dao.upsertStudyProgress(
      StudyProgressEntity(
        itemId = item.id,
        category = StudyCategory.KANJI.name,
        jlptLevel = item.jlptLevel.code,
        completedCount = (prevProg?.completedCount ?: 0) + 1,
        lastQuizCorrect = quizCorrect,
        masteryLevel = mastery,
        updatedAtEpochMs = now,
      ),
    )
    if (grade != null) {
      val todayIso = currentDateIso(now)
      val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
      dao.upsertDailyActivity(today.copy(reviewsCompleted = today.reviewsCompleted + 1))
    }
    touchAndSync(now)
    return true
  }

  suspend fun addVocabToSrs(
    item: VocabLessonItem,
    grade: SrsGrade? = null,
    quizCorrect: Boolean = true,
  ): Boolean {
    val now = System.currentTimeMillis()
    val existing = dao.getSrsCardByStudyItemId(item.id) ?: dao.getSrsCardBySurface(item.word)
    val baseCard = existing ?: SrsCardEntity(
      id = "study_${item.id}",
      wordSurface = item.word,
      readingKana = item.readingKana,
      meaning = item.meaningEn,
      meaningBn = item.meaningBn,
      pitchAccent = item.pitchAccent.ifBlank { "[0]" },
      jlptLevel = item.jlptLevel.code,
      partOfSpeech = item.partOfSpeech,
      exampleSentenceJp = item.example.japanese,
      exampleSentenceEn = item.example.english,
      exampleSentenceBn = item.example.bengali,
      sourceContext = "Vocab Path • ${item.jlptLevel.code}",
      cardType = "VOCAB",
      isStarter = false,
      easeFactor = 2.5,
      intervalDays = 0,
      repetitions = 0,
      dueAtEpochMs = now,
      lastReviewedAtEpochMs = null,
      createdAtEpochMs = now,
      studyItemId = item.id,
    )

    val savedCard = if (grade != null) {
      val schedule = SrsScheduler.schedule(baseCard, grade, now)
      baseCard.copy(
        easeFactor = schedule.nextEaseFactor,
        intervalDays = schedule.nextIntervalDays,
        repetitions = schedule.nextRepetitions,
        dueAtEpochMs = schedule.nextDueAtEpochMs,
        lastReviewedAtEpochMs = now,
      )
    } else {
      if (existing != null) return false
      baseCard
    }
    dao.upsertSrsCard(savedCard)

    val prevProg = dao.getStudyProgressById(item.id)
    val mastery = when {
      grade == SrsGrade.EASY || savedCard.intervalDays >= 3 -> 2
      grade != null -> 1
      else -> prevProg?.masteryLevel ?: 1
    }
    dao.upsertStudyProgress(
      StudyProgressEntity(
        itemId = item.id,
        category = StudyCategory.VOCABULARY.name,
        jlptLevel = item.jlptLevel.code,
        completedCount = (prevProg?.completedCount ?: 0) + 1,
        lastQuizCorrect = quizCorrect,
        masteryLevel = mastery,
        updatedAtEpochMs = now,
      ),
    )

    val targetWordStatus = when {
      grade == SrsGrade.EASY || savedCard.intervalDays >= 3 -> WordStatus.KNOWN
      else -> WordStatus.LEARNING
    }
    dao.upsertWordStatus(
      WordStatusEntity(
        wordKey = item.word,
        surface = item.word,
        status = targetWordStatus.name,
        updatedAtEpochMs = now,
      ),
    )

    if (grade != null) {
      val todayIso = currentDateIso(now)
      val today = dao.getDailyActivity(todayIso) ?: DailyActivityEntity(todayIso, 0, 0, 0)
      dao.upsertDailyActivity(today.copy(reviewsCompleted = today.reviewsCompleted + 1))
    }
    touchAndSync(now)
    return true
  }

  suspend fun generateAndCacheStudyPack(
    level: JlptLevel,
    category: StudyCategory,
    existingKeys: List<String>,
    topicHint: String,
  ): AiLookupOutcome<Int> {
    val now = System.currentTimeMillis()
    return when (category) {
      StudyCategory.GRAMMAR -> {
        when (val outcome = studyAiGenerator.generateGrammarPack(level, existingKeys, topicHint)) {
          is AiLookupOutcome.Success -> {
            val entities = outcome.data.map { item ->
              GeneratedStudyItemEntity(
                id = item.id,
                category = StudyCategory.GRAMMAR.name,
                jlptLevel = level.code,
                unitTitle = item.unitTitle,
                payloadJson = StudyItemJsonCodec.encodeGrammar(item),
                createdAtEpochMs = now,
              )
            }
            dao.insertGeneratedStudyItems(entities)
            touchAndSync(now)
            AiLookupOutcome.Success(entities.size)
          }
          is AiLookupOutcome.Failure -> outcome
        }
      }
      StudyCategory.KANJI -> {
        when (val outcome = studyAiGenerator.generateKanjiPack(level, existingKeys, topicHint)) {
          is AiLookupOutcome.Success -> {
            val entities = outcome.data.map { item ->
              GeneratedStudyItemEntity(
                id = item.id,
                category = StudyCategory.KANJI.name,
                jlptLevel = level.code,
                unitTitle = item.unitTitle,
                payloadJson = StudyItemJsonCodec.encodeKanji(item),
                createdAtEpochMs = now,
              )
            }
            dao.insertGeneratedStudyItems(entities)
            touchAndSync(now)
            AiLookupOutcome.Success(entities.size)
          }
          is AiLookupOutcome.Failure -> outcome
        }
      }
      StudyCategory.VOCABULARY -> {
        when (val outcome = studyAiGenerator.generateVocabPack(level, existingKeys, topicHint)) {
          is AiLookupOutcome.Success -> {
            val entities = outcome.data.map { item ->
              GeneratedStudyItemEntity(
                id = item.id,
                category = StudyCategory.VOCABULARY.name,
                jlptLevel = level.code,
                unitTitle = item.unitTitle,
                payloadJson = StudyItemJsonCodec.encodeVocab(item),
                createdAtEpochMs = now,
              )
            }
            dao.insertGeneratedStudyItems(entities)
            touchAndSync(now)
            AiLookupOutcome.Success(entities.size)
          }
          is AiLookupOutcome.Failure -> outcome
        }
      }
    }
  }

  suspend fun resetStarterData() {
    dao.clearSrsCards()
    dao.clearWordStatuses()
    dao.clearPassageCompletions()
    dao.clearEpisodeCompletions()
    dao.clearDailyActivity()
    dao.clearCustomPassages()
    dao.clearCustomEpisodes()
    dao.clearCachedTranslations()
    dao.clearStudyProgress()
    dao.clearGeneratedStudyItems()
    val current = dao.getPreferencesOnce()
    if (current != null) {
      dao.upsertPreferences(current.copy(seeded = false))
    }
    ensureSeeded()
  }

  companion object {
    fun currentDateIso(epochMs: Long = System.currentTimeMillis()): String {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      return sdf.format(Date(epochMs))
    }
  }
}
