package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiLookupOutcome
import com.example.data.audio.JapaneseSpeechPlayer
import com.example.data.audio.SpeechUiState
import com.example.data.local.AppPreferencesEntity
import com.example.data.local.CachedTranslationEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.DurableBackupManager
import com.example.data.local.GeneratedStudyItemEntity
import com.example.data.local.ShioriDatabase
import com.example.data.local.ShioriRepository
import com.example.data.local.SrsCardEntity
import com.example.data.local.StudyProgressEntity
import com.example.data.model.ComprehensionCalculator
import com.example.data.model.DialogueEpisode
import com.example.data.model.GrammarLessonItem
import com.example.data.model.HikidasuSegmentPreset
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
import com.example.data.sample.JlptCurriculumData
import com.example.data.sample.StarterJapaneseData
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InspectedWordState(
  val token: JapaneseToken,
  val contextSentenceJp: String,
  val contextSentenceEn: String,
  val contextSentenceBn: String = "",
  val sourceContext: String,
  val isAiLoading: Boolean = false,
  val isFromCache: Boolean = false,
  val aiStatusNote: String? = null,
)

data class SentenceMiningDraft(
  val sentenceJp: String,
  val sentenceEn: String,
  val sentenceBn: String = "",
  val sourceContext: String,
  val tokens: List<JapaneseToken>,
)

sealed interface ActiveStudyLesson {
  data class Grammar(val item: GrammarLessonItem) : ActiveStudyLesson
  data class Kanji(val item: KanjiLessonItem) : ActiveStudyLesson
  data class Vocab(val item: VocabLessonItem) : ActiveStudyLesson
}

data class ShioriUiState(
  val isLoaded: Boolean = false,
  val passages: List<ImmersionPassage> = StarterJapaneseData.passages,
  val episodes: List<DialogueEpisode> = StarterJapaneseData.episodes,
  val activePassage: ImmersionPassage = StarterJapaneseData.passages.first(),
  val activeEpisode: DialogueEpisode = StarterJapaneseData.episodes.first(),
  val showFurigana: Boolean = true,
  val showTranslation: Boolean = true,
  val highlightKnownStatus: Boolean = true,
  val hideImmersionSubs: Boolean = false,
  val autoGraduateWordToKnown: Boolean = true,
  val wordStatusMap: Map<String, WordStatus> = emptyMap(),
  val srsCards: List<SrsCardEntity> = emptyList(),
  val dueCards: List<SrsCardEntity> = emptyList(),
  val completedPassageIds: Set<String> = emptySet(),
  val watchedEpisodeIds: Set<String> = emptySet(),
  val dailyActivity: List<DailyActivityEntity> = emptyList(),
  val cachedTranslations: Map<String, CachedTranslationEntity> = emptyMap(),
  val translatingSentenceKeys: Set<String> = emptySet(),
  val isBatchCaching: Boolean = false,
  val todayReviews: Int = 0,
  val todayMined: Int = 0,
  val dailyGoalReviews: Int = 15,
  val streakDays: Int = 1,
  val totalImmersionMinutes: Int = 0,
  val lastSavedAtEpochMs: Long = 0L,
  val trackedVocabulary: List<JapaneseToken> = emptyList(),
  val totalKnownWords: Int = 0,
  val totalLearningWords: Int = 0,
  val totalNewWords: Int = 0,
  val selectedJlptLevel: JlptLevel = JlptLevel.N5,
  val selectedStudyCategory: StudyCategory = StudyCategory.GRAMMAR,
  val grammarLessons: List<GrammarLessonItem> = JlptCurriculumData.grammarLessons,
  val kanjiLessons: List<KanjiLessonItem> = JlptCurriculumData.kanjiLessons,
  val vocabLessons: List<VocabLessonItem> = JlptCurriculumData.vocabLessons,
  val studyProgressMap: Map<String, StudyProgressEntity> = emptyMap(),
  val isGeneratingStudyPack: Boolean = false,
  val studyAiErrorMessage: String? = null,
  val activeStudyLesson: ActiveStudyLesson? = null,
  val inspectedWord: InspectedWordState? = null,
  val sentenceMiningDraft: SentenceMiningDraft? = null,
  val snackbarMessage: String? = null,
)

class ShioriViewModel(application: Application) : AndroidViewModel(application) {

  private val backupManager = DurableBackupManager(application)
  private val repository = ShioriRepository(
    dao = ShioriDatabase.getInstance(application).shioriDao(),
    backupManager = backupManager,
  )
  private val speechPlayer = JapaneseSpeechPlayer(application)

  val speechState: StateFlow<SpeechUiState> = speechPlayer.state

  private val inspectedWordFlow = MutableStateFlow<InspectedWordState?>(null)
  private val sentenceMiningDraftFlow = MutableStateFlow<SentenceMiningDraft?>(null)
  private val snackbarFlow = MutableStateFlow<String?>(null)
  private val translatingKeysFlow = MutableStateFlow<Set<String>>(emptySet())
  private val batchCachingFlow = MutableStateFlow(false)
  private val selectedJlptLevelFlow = MutableStateFlow(JlptLevel.N5)
  private val selectedStudyCategoryFlow = MutableStateFlow(StudyCategory.GRAMMAR)
  private val generatingStudyPackFlow = MutableStateFlow(false)
  private val studyAiErrorFlow = MutableStateFlow<String?>(null)
  private val activeStudyLessonFlow = MutableStateFlow<ActiveStudyLesson?>(null)

  private val errorHandler = CoroutineExceptionHandler { _, throwable ->
    snackbarFlow.value = throwable.localizedMessage ?: "An unexpected error occurred. Please try again."
  }

  private fun launchSafe(block: suspend () -> Unit) {
    viewModelScope.launch(errorHandler) {
      block()
    }
  }

  private data class CoreSnapshot(
    val cards: List<SrsCardEntity>,
    val statuses: Map<String, WordStatus>,
    val prefs: AppPreferencesEntity?,
    val completedPassages: Set<String>,
    val activity: List<DailyActivityEntity>,
  )

  private data class ContentSnapshot(
    val customPassages: List<ImmersionPassage>,
    val customEpisodes: List<DialogueEpisode>,
    val watchedEpisodes: Set<String>,
    val cachedTranslations: Map<String, CachedTranslationEntity>,
  )

  private data class ModalSnapshot(
    val inspected: InspectedWordState?,
    val miningDraft: SentenceMiningDraft?,
    val snackbar: String?,
    val translatingKeys: Set<String>,
    val isBatchCaching: Boolean,
  )

  private data class StudyUiMeta(
    val level: JlptLevel,
    val category: StudyCategory,
    val isGenerating: Boolean,
    val errorMsg: String?,
    val activeLesson: ActiveStudyLesson?,
  )

  private data class StudySnapshot(
    val progress: Map<String, StudyProgressEntity>,
    val generatedItems: List<GeneratedStudyItemEntity>,
    val meta: StudyUiMeta,
  )

  private val coreFlow = combine(
    repository.allSrsCards,
    repository.wordStatusMap,
    repository.preferences,
    repository.completedPassageIds,
    repository.dailyActivity,
  ) { cards, statuses, prefs, completed, activity ->
    CoreSnapshot(cards, statuses, prefs, completed, activity)
  }

  private val contentFlow = combine(
    repository.customPassages,
    repository.customEpisodes,
    repository.watchedEpisodeIds,
    repository.cachedTranslations,
  ) { customPassages, customEpisodes, watchedEpisodes, cached ->
    ContentSnapshot(customPassages, customEpisodes, watchedEpisodes, cached)
  }

  private val modalFlow = combine(
    inspectedWordFlow,
    sentenceMiningDraftFlow,
    snackbarFlow,
    translatingKeysFlow,
    batchCachingFlow,
  ) { inspected, draft, snackbar, translatingKeys, isBatchCaching ->
    ModalSnapshot(inspected, draft, snackbar, translatingKeys, isBatchCaching)
  }

  private val studyMetaFlow = combine(
    selectedJlptLevelFlow,
    selectedStudyCategoryFlow,
    generatingStudyPackFlow,
    studyAiErrorFlow,
    activeStudyLessonFlow,
  ) { level, category, isGen, err, activeLesson ->
    StudyUiMeta(level, category, isGen, err, activeLesson)
  }

  private val studyFlow = combine(
    repository.studyProgressMap,
    repository.generatedStudyItems,
    studyMetaFlow,
  ) { progress, generated, meta ->
    StudySnapshot(progress, generated, meta)
  }

  private fun overlayWordCache(
    token: JapaneseToken,
    cache: Map<String, CachedTranslationEntity>,
  ): JapaneseToken {
    if (token.isPunctuation) return token
    val cachedWord = cache["WORD::${token.baseForm}"] ?: cache["WORD::${token.surface}"]
    return if (cachedWord != null && (cachedWord.englishText.isNotBlank() || cachedWord.bengaliText.isNotBlank())) {
      token.copy(
        reading = cachedWord.readingKana.ifBlank { token.reading },
        partOfSpeech = cachedWord.partOfSpeech.ifBlank { token.partOfSpeech },
        pitchAccent = cachedWord.pitchAccent.ifBlank { token.pitchAccent },
        meaning = cachedWord.englishText.ifBlank { token.meaning },
        meaningBn = cachedWord.bengaliText.ifBlank { token.meaningBn },
      )
    } else {
      token
    }
  }

  val uiState: StateFlow<ShioriUiState> = combine(
    coreFlow,
    contentFlow,
    modalFlow,
    studyFlow,
  ) { core, content, modals, study ->
    val now = System.currentTimeMillis()
    val prefs = core.prefs
    val cache = content.cachedTranslations

    val allPassages = (content.customPassages + StarterJapaneseData.passages).map { passage ->
      passage.copy(
        sentences = passage.sentences.map { sentence ->
          val cached = cache["SENTENCE::${sentence.japanese.trim()}"]
          val updatedTokens = sentence.tokens.map { overlayWordCache(it, cache) }
          if (cached != null && (cached.englishText.isNotBlank() || cached.bengaliText.isNotBlank())) {
            sentence.copy(
              english = cached.englishText.ifBlank { sentence.english },
              bengali = cached.bengaliText.ifBlank { sentence.bengali },
              tokens = updatedTokens,
            )
          } else {
            sentence.copy(tokens = updatedTokens)
          }
        },
      )
    }

    val allEpisodes = (content.customEpisodes + StarterJapaneseData.episodes).map { ep ->
      ep.copy(
        lines = ep.lines.map { line ->
          val cached = cache["SENTENCE::${line.japanese.trim()}"]
          val updatedTokens = line.tokens.map { overlayWordCache(it, cache) }
          if (cached != null && (cached.englishText.isNotBlank() || cached.bengaliText.isNotBlank())) {
            line.copy(
              english = cached.englishText.ifBlank { line.english },
              bengali = cached.bengaliText.ifBlank { line.bengali },
              tokens = updatedTokens,
            )
          } else {
            line.copy(tokens = updatedTokens)
          }
        },
      )
    }

    val activePassage = allPassages.find { it.id == prefs?.activePassageId }
      ?: allPassages.first()
    val activeEpisode = allEpisodes.find { it.id == prefs?.activeEpisodeId }
      ?: allEpisodes.first()
    val dueCards = core.cards.filter { it.dueAtEpochMs <= now }
    val todayIso = ShioriRepository.currentDateIso(now)
    val todayStats = core.activity.find { it.dateIso == todayIso }

    val generatedGrammar = study.generatedItems
      .filter { it.category == StudyCategory.GRAMMAR.name }
      .mapNotNull { StudyItemJsonCodec.decodeGrammar(it.payloadJson) }
    val generatedKanji = study.generatedItems
      .filter { it.category == StudyCategory.KANJI.name }
      .mapNotNull { StudyItemJsonCodec.decodeKanji(it.payloadJson) }
    val generatedVocab = study.generatedItems
      .filter { it.category == StudyCategory.VOCABULARY.name }
      .mapNotNull { StudyItemJsonCodec.decodeVocab(it.payloadJson) }

    val allGrammarLessons = JlptCurriculumData.grammarLessons + generatedGrammar
    val allKanjiLessons = JlptCurriculumData.kanjiLessons + generatedKanji
    val allVocabLessons = JlptCurriculumData.vocabLessons + generatedVocab

    val vocabTokens = allVocabLessons.map { v ->
      JapaneseToken(
        id = "study_tok_${v.id}",
        surface = v.word,
        reading = v.readingKana,
        baseForm = v.word,
        meaning = v.meaningEn,
        meaningBn = v.meaningBn,
        partOfSpeech = v.partOfSpeech,
        pitchAccent = v.pitchAccent,
        jlptLevel = v.jlptLevel.code,
        hasKanji = v.word.any { ch -> Character.UnicodeBlock.of(ch) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS },
      )
    }

    val allLibraryTokens = (
      allPassages.asSequence().flatMap { it.sentences.asSequence() }.flatMap { it.tokens.asSequence() } +
        allEpisodes.asSequence().flatMap { it.lines.asSequence() }.flatMap { it.tokens.asSequence() } +
        vocabTokens.asSequence()
      )
      .filter { !it.isPunctuation && it.partOfSpeech != "Particle" && it.partOfSpeech != "Copula" }
      .distinctBy { it.baseForm }
      .toList()

    val libraryMetrics = ComprehensionCalculator.fromTokens(
      tokens = allLibraryTokens.asSequence(),
      wordStatusMap = core.statuses,
    )

    ShioriUiState(
      isLoaded = prefs != null,
      passages = allPassages,
      episodes = allEpisodes,
      activePassage = activePassage,
      activeEpisode = activeEpisode,
      showFurigana = prefs?.showFurigana ?: true,
      showTranslation = prefs?.showTranslation ?: true,
      highlightKnownStatus = prefs?.highlightKnownStatus ?: true,
      hideImmersionSubs = prefs?.hideImmersionSubs ?: false,
      autoGraduateWordToKnown = prefs?.autoGraduateWordToKnown ?: true,
      wordStatusMap = core.statuses,
      srsCards = core.cards,
      dueCards = dueCards,
      completedPassageIds = core.completedPassages,
      watchedEpisodeIds = content.watchedEpisodes,
      dailyActivity = core.activity,
      cachedTranslations = cache,
      translatingSentenceKeys = modals.translatingKeys,
      isBatchCaching = modals.isBatchCaching,
      todayReviews = todayStats?.reviewsCompleted ?: 0,
      todayMined = todayStats?.wordsMined ?: 0,
      dailyGoalReviews = prefs?.dailyGoalReviews ?: 15,
      streakDays = prefs?.streakDays ?: 1,
      totalImmersionMinutes = prefs?.totalImmersionMinutes ?: 0,
      lastSavedAtEpochMs = prefs?.lastSavedAtEpochMs ?: backupManager.getLastMirrorSavedAtMs(),
      trackedVocabulary = allLibraryTokens,
      totalKnownWords = libraryMetrics.knownCount.coerceAtLeast(
        core.statuses.values.count { it == WordStatus.KNOWN },
      ),
      totalLearningWords = libraryMetrics.learningCount.coerceAtLeast(
        core.statuses.values.count { it == WordStatus.LEARNING },
      ),
      totalNewWords = libraryMetrics.newCount,
      selectedJlptLevel = study.meta.level,
      selectedStudyCategory = study.meta.category,
      grammarLessons = allGrammarLessons,
      kanjiLessons = allKanjiLessons,
      vocabLessons = allVocabLessons,
      studyProgressMap = study.progress,
      isGeneratingStudyPack = study.meta.isGenerating,
      studyAiErrorMessage = study.meta.errorMsg,
      activeStudyLesson = study.meta.activeLesson,
      inspectedWord = modals.inspected,
      sentenceMiningDraft = modals.miningDraft,
      snackbarMessage = modals.snackbar,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = ShioriUiState(),
  )

  init {
    launchSafe {
      repository.ensureSeeded()
    }
  }

  override fun onCleared() {
    super.onCleared()
    speechPlayer.shutdown()
  }

  fun selectPassage(passageId: String) {
    launchSafe {
      repository.updatePreferences { it.copy(activePassageId = passageId) }
    }
  }

  fun saveCustomPassage(
    title: String,
    rawText: String,
    sourceSeries: String = "Custom Import",
    sourceUrl: String = "",
  ) {
    if (rawText.isBlank()) return
    launchSafe {
      val saved = repository.saveCustomPassage(
        title = title,
        rawText = rawText,
        sourceSeries = sourceSeries,
        sourceUrl = sourceUrl,
      )
      snackbarFlow.value = "Split「${saved.titleJp}」into ${saved.sentences.size} study sentences"
    }
  }

  fun deleteCustomPassage(passageId: String) {
    launchSafe {
      repository.deleteCustomPassage(passageId)
      snackbarFlow.value = "Removed custom passage"
    }
  }

  fun selectEpisode(episodeId: String) {
    launchSafe {
      repository.updatePreferences { it.copy(activeEpisodeId = episodeId) }
    }
  }

  fun saveCustomEpisode(
    title: String,
    rawScript: String,
    sourceSeries: String = "Custom Script",
    sourceUrl: String = "",
  ) {
    if (rawScript.isBlank()) return
    launchSafe {
      val saved = repository.saveCustomEpisode(
        title = title,
        rawScript = rawScript,
        sourceSeries = sourceSeries,
        sourceUrl = sourceUrl,
      )
      snackbarFlow.value = "Split「${saved.titleJp}」into ${saved.lines.size} study lines"
    }
  }

  fun deleteCustomEpisode(episodeId: String) {
    launchSafe {
      repository.deleteCustomEpisode(episodeId)
      snackbarFlow.value = "Removed custom immersion item"
    }
  }

  fun loadHikidasuPreset(preset: HikidasuSegmentPreset) {
    selectEpisode(preset.targetEpisodeId)
    snackbarFlow.value = "Loaded Hikidasu: ${preset.titleEn}"
  }

  fun toggleEpisodeWatched(episode: DialogueEpisode) {
    val watched = episode.id in uiState.value.watchedEpisodeIds
    launchSafe {
      repository.toggleEpisodeWatched(episode.id, currentlyWatched = watched)
      snackbarFlow.value = if (!watched) {
        "Marked「${episode.titleJp}」watched (+3m logged)"
      } else {
        "Unmarked「${episode.titleJp}」"
      }
    }
  }

  fun toggleFurigana() {
    launchSafe {
      repository.updatePreferences { it.copy(showFurigana = !it.showFurigana) }
    }
  }

  fun toggleTranslation() {
    launchSafe {
      repository.updatePreferences { it.copy(showTranslation = !it.showTranslation) }
    }
  }

  fun toggleHighlights() {
    launchSafe {
      repository.updatePreferences { it.copy(highlightKnownStatus = !it.highlightKnownStatus) }
    }
  }

  fun toggleHideImmersionSubs() {
    launchSafe {
      repository.updatePreferences { it.copy(hideImmersionSubs = !it.hideImmersionSubs) }
    }
  }

  fun toggleAutoGraduateWordToKnown() {
    launchSafe {
      repository.updatePreferences { it.copy(autoGraduateWordToKnown = !it.autoGraduateWordToKnown) }
    }
  }

  private fun isPlaceholderTranslation(text: String): Boolean =
    text.isBlank() ||
      text.startsWith("Custom script line") ||
      text.startsWith("Custom pasted text") ||
      text.startsWith("কাস্টম সংলাপ") ||
      text.startsWith("কাস্টম জাপানি পাঠ্য")

  private fun isFallbackTokenMeaning(token: JapaneseToken): Boolean =
    token.jlptLevel == "Custom" ||
      token.meaningBn.isBlank() ||
      token.meaning.startsWith("Custom ") ||
      token.meaning.startsWith("Katakana word") ||
      token.meaning.startsWith("Hiragana phrase") ||
      token.meaningBn.startsWith("কাস্টম কাঞ্জি শব্দ") ||
      token.meaningBn.startsWith("কাতাকানা শব্দ") ||
      token.meaningBn.startsWith("হিরাগানা শব্দ")

  fun inspectToken(
    token: JapaneseToken,
    sentenceJp: String,
    sentenceEn: String,
    sentenceBn: String = "",
    sourceContext: String,
  ) {
    speechPlayer.clearFallbackMessage()
    val cache = uiState.value.cachedTranslations
    val cachedWord = cache["WORD::${token.baseForm}"] ?: cache["WORD::${token.surface}"]
    val cachedSentence = cache["SENTENCE::${sentenceJp.trim()}"]

    val resolvedBnWord = cachedWord?.bengaliText?.ifBlank { null }
      ?: token.meaningBn.ifBlank { null }
      ?: JapaneseTextProcessor.lookupMeaningBn(token.baseForm, token.surface)

    val effectiveToken = token.copy(
      reading = cachedWord?.readingKana?.ifBlank { null } ?: token.reading,
      partOfSpeech = cachedWord?.partOfSpeech?.ifBlank { null } ?: token.partOfSpeech,
      pitchAccent = cachedWord?.pitchAccent?.ifBlank { null } ?: token.pitchAccent,
      meaning = cachedWord?.englishText?.ifBlank { null } ?: token.meaning,
      meaningBn = resolvedBnWord,
    )

    val effectiveEn = cachedSentence?.englishText?.ifBlank { null } ?: sentenceEn
    val effectiveBn = cachedSentence?.bengaliText?.ifBlank { null } ?: sentenceBn

    val wordHasCachedEntry = cachedWord != null &&
      cachedWord.englishText.isNotBlank() &&
      cachedWord.bengaliText.isNotBlank()
    val sentenceHasCachedEntry = cachedSentence != null &&
      cachedSentence.englishText.isNotBlank() &&
      cachedSentence.bengaliText.isNotBlank()

    val needsAiWord = !wordHasCachedEntry && isFallbackTokenMeaning(effectiveToken)
    val needsAiSentence = !sentenceHasCachedEntry &&
      (isPlaceholderTranslation(effectiveEn) || isPlaceholderTranslation(effectiveBn))
    val shouldAutoLookup = !effectiveToken.isPunctuation && (needsAiWord || needsAiSentence)

    val statusNote = when {
      wordHasCachedEntry && (sentenceHasCachedEntry || !isPlaceholderTranslation(effectiveEn)) ->
        "Loaded from offline EN + বাংলা cache"
      !shouldAutoLookup && !effectiveToken.isPunctuation ->
        "Offline dictionary + cache ready"
      else -> null
    }

    inspectedWordFlow.value = InspectedWordState(
      token = effectiveToken,
      contextSentenceJp = sentenceJp,
      contextSentenceEn = effectiveEn,
      contextSentenceBn = effectiveBn,
      sourceContext = sourceContext,
      isAiLoading = false,
      isFromCache = wordHasCachedEntry,
      aiStatusNote = statusNote,
    )

    if (!shouldAutoLookup && !effectiveToken.isPunctuation &&
      !isPlaceholderTranslation(effectiveEn) && !isPlaceholderTranslation(effectiveBn)
    ) {
      launchSafe {
        repository.cachePretranslatedLookup(
          token = effectiveToken,
          sentenceJp = sentenceJp,
          sentenceEn = effectiveEn,
          sentenceBn = effectiveBn,
        )
      }
    }

    if (shouldAutoLookup) {
      enrichInspectedWordWithAi(autoTriggered = true)
    }
  }

  fun enrichInspectedWordWithAi(autoTriggered: Boolean = false) {
    val current = inspectedWordFlow.value ?: return
    if (current.isAiLoading) return
    val targetWordKey = current.token.baseForm
    inspectedWordFlow.update { state ->
      if (state?.token?.baseForm == targetWordKey) {
        state.copy(isAiLoading = true, aiStatusNote = "Looking up & caching EN + বাংলা…")
      } else {
        state
      }
    }

    launchSafe {
      when (
        val outcome = repository.lookupWordDualLanguage(
          token = current.token,
          contextSentenceJp = current.contextSentenceJp,
          forceRefresh = !autoTriggered,
        )
      ) {
        is AiLookupOutcome.Success -> {
          val data = outcome.data
          inspectedWordFlow.update { latest ->
            if (latest == null || latest.token.baseForm != targetWordKey) {
              latest
            } else {
              latest.copy(
                token = latest.token.copy(
                  reading = data.readingKana.ifBlank { latest.token.reading },
                  partOfSpeech = data.partOfSpeech.ifBlank { latest.token.partOfSpeech },
                  pitchAccent = data.pitchAccent.ifBlank { latest.token.pitchAccent },
                  meaning = data.meaningEn.ifBlank { latest.token.meaning },
                  meaningBn = data.meaningBn.ifBlank { latest.token.meaningBn },
                ),
                contextSentenceEn = data.contextEn.ifBlank { latest.contextSentenceEn },
                contextSentenceBn = data.contextBn.ifBlank { latest.contextSentenceBn },
                isAiLoading = false,
                isFromCache = true,
                aiStatusNote = "Cached EN + বাংলা offline",
              )
            }
          }
        }
        is AiLookupOutcome.Failure -> {
          inspectedWordFlow.update { latest ->
            if (latest == null || latest.token.baseForm != targetWordKey) {
              latest
            } else {
              latest.copy(
                isAiLoading = false,
                aiStatusNote = if (autoTriggered) {
                  "Local fallback (${outcome.reason})"
                } else {
                  outcome.reason
                },
              )
            }
          }
        }
      }
    }
  }

  fun translateSentenceWithAi(japaneseText: String, forceRefresh: Boolean = false) {
    val key = japaneseText.trim()
    if (key.isBlank() || key in translatingKeysFlow.value) return
    val alreadyCached = uiState.value.cachedTranslations.containsKey("SENTENCE::$key")
    val shouldForceRefresh = forceRefresh || alreadyCached
    translatingKeysFlow.update { it + key }
    launchSafe {
      try {
        when (val outcome = repository.translateSentenceDualLanguage(key, forceRefresh = shouldForceRefresh)) {
          is AiLookupOutcome.Success -> {
            snackbarFlow.value = if (shouldForceRefresh) {
              "Refreshed & cached EN + বাংলা offline"
            } else {
              "Cached EN + বাংলা translation for offline reuse"
            }
          }
          is AiLookupOutcome.Failure -> {
            snackbarFlow.value = outcome.reason
          }
        }
      } finally {
        translatingKeysFlow.update { it - key }
      }
    }
  }

  fun cacheAllEpisodeLines(episode: DialogueEpisode) {
    if (batchCachingFlow.value) return
    val lines = episode.lines.map { it.japanese.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return
    batchCachingFlow.value = true
    launchSafe {
      try {
        val (newlyCached, totalCached) = repository.translateSentencesBatch(lines)
        snackbarFlow.value = if (newlyCached > 0) {
          "Cached $newlyCached new lines ($totalCached/${lines.size} EN + বাংলা ready offline)"
        } else {
          "All ${lines.size} study lines already cached offline"
        }
      } finally {
        batchCachingFlow.value = false
      }
    }
  }

  fun cacheAllPassageSentences(passage: ImmersionPassage) {
    if (batchCachingFlow.value) return
    val sentences = passage.sentences.map { it.japanese.trim() }.filter { it.isNotEmpty() }
    if (sentences.isEmpty()) return
    batchCachingFlow.value = true
    launchSafe {
      try {
        val (newlyCached, totalCached) = repository.translateSentencesBatch(sentences)
        snackbarFlow.value = if (newlyCached > 0) {
          "Cached $newlyCached new sentences ($totalCached/${sentences.size} EN + বাংলা ready offline)"
        } else {
          "All ${sentences.size} sentences already cached offline"
        }
      } finally {
        batchCachingFlow.value = false
      }
    }
  }

  fun dismissInspector() {
    speechPlayer.clearFallbackMessage()
    inspectedWordFlow.value = null
  }

  fun openSentenceMining(
    sentenceJp: String,
    sentenceEn: String,
    sentenceBn: String = "",
    sourceContext: String,
    tokens: List<JapaneseToken>,
  ) {
    speechPlayer.clearFallbackMessage()
    val cached = uiState.value.cachedTranslations["SENTENCE::${sentenceJp.trim()}"]
    sentenceMiningDraftFlow.value = SentenceMiningDraft(
      sentenceJp = sentenceJp,
      sentenceEn = cached?.englishText?.ifBlank { null } ?: sentenceEn,
      sentenceBn = cached?.bengaliText?.ifBlank { null } ?: sentenceBn,
      sourceContext = sourceContext,
      tokens = tokens,
    )
  }

  fun dismissSentenceMining() {
    sentenceMiningDraftFlow.value = null
  }

  fun speakJapanese(text: String, romajiFallback: String = "") {
    speechPlayer.speak(text = text, readingFallback = romajiFallback)
  }

  fun setWordStatus(token: JapaneseToken, status: WordStatus) {
    launchSafe {
      repository.setWordStatus(token, status)
    }
  }

  fun setWordStatusByKey(wordKey: String, surface: String, status: WordStatus) {
    launchSafe {
      repository.setWordStatusByKey(wordKey, surface, status)
    }
  }

  fun resetWordStatuses(clearAllToNew: Boolean) {
    launchSafe {
      repository.resetWordStatuses(clearAllToNew)
      snackbarFlow.value = if (clearAllToNew) {
        "All word statuses reset to New"
      } else {
        "Word statuses restored to starter baseline"
      }
    }
  }

  fun mineInspectedCard(cardType: String) {
    val current = inspectedWordFlow.value ?: return
    launchSafe {
      val added = repository.mineTokenToSrs(
        token = current.token,
        exampleSentenceJp = current.contextSentenceJp,
        exampleSentenceEn = current.contextSentenceEn,
        exampleSentenceBn = current.contextSentenceBn,
        sourceContext = current.sourceContext,
        cardType = cardType,
      )
      snackbarFlow.value = if (added) {
        if (cardType == "SENTENCE") {
          "Mined sentence card for「${current.token.baseForm}」"
        } else {
          "Created word flashcard for「${current.token.baseForm}」"
        }
      } else {
        "「${current.token.baseForm}」is already in your SRS deck"
      }
      inspectedWordFlow.value = null
    }
  }

  fun submitSentenceMining(
    targetWord: String,
    readingKana: String,
    meaning: String,
    meaningBn: String,
    pitchAccent: String,
    jlptLevel: String,
    sentenceJp: String,
    sentenceEn: String,
    sentenceBn: String,
    sourceContext: String,
  ) {
    launchSafe {
      val resolvedBn = meaningBn.ifBlank {
        JapaneseTextProcessor.lookupMeaningBn(targetWord)
      }
      val token = JapaneseToken(
        id = "mine_${System.currentTimeMillis()}",
        surface = targetWord,
        reading = readingKana,
        baseForm = targetWord,
        meaning = meaning,
        meaningBn = resolvedBn,
        partOfSpeech = "Sentence Mine",
        pitchAccent = pitchAccent,
        jlptLevel = jlptLevel,
      )
      repository.mineTokenToSrs(
        token = token,
        exampleSentenceJp = sentenceJp,
        exampleSentenceEn = sentenceEn,
        exampleSentenceBn = sentenceBn,
        sourceContext = sourceContext,
        cardType = "SENTENCE",
      )
      snackbarFlow.value = "Mined sentence card「$targetWord」from $sourceContext"
      sentenceMiningDraftFlow.value = null
    }
  }

  fun gradeSrsCard(card: SrsCardEntity, grade: SrsGrade) {
    launchSafe {
      val graduatedStatus = repository.gradeSrsCard(card, grade)
      if (graduatedStatus == WordStatus.KNOWN) {
        snackbarFlow.value = "Graduated「${card.wordSurface}」→ Known"
      }
    }
  }

  fun addCustomCard(
    wordSurface: String,
    readingKana: String,
    meaning: String,
    meaningBn: String = "",
    pitchAccent: String,
    jlptLevel: String,
    exampleSentenceJp: String,
    exampleSentenceEn: String,
    exampleSentenceBn: String = "",
  ) {
    if (wordSurface.isBlank() || meaning.isBlank()) return
    launchSafe {
      repository.addCustomCard(
        wordSurface = wordSurface,
        readingKana = readingKana,
        meaning = meaning,
        meaningBn = meaningBn,
        pitchAccent = pitchAccent,
        jlptLevel = jlptLevel,
        exampleSentenceJp = exampleSentenceJp,
        exampleSentenceEn = exampleSentenceEn,
        exampleSentenceBn = exampleSentenceBn,
      )
      snackbarFlow.value = "Added「${wordSurface.trim()}」to SRS Deck"
    }
  }

  fun deleteCard(cardId: String) {
    launchSafe {
      repository.deleteSrsCard(cardId)
      snackbarFlow.value = "Removed card from deck"
    }
  }

  fun togglePassageCompleted(passage: ImmersionPassage) {
    val completed = passage.id in uiState.value.completedPassageIds
    launchSafe {
      repository.togglePassageCompleted(
        passageId = passage.id,
        currentlyCompleted = completed,
        estimatedMinutes = passage.estimatedMinutes,
      )
      snackbarFlow.value = if (!completed) {
        "Completed「${passage.titleJp}」(+${passage.estimatedMinutes}m logged)"
      } else {
        "Marked「${passage.titleJp}」as unread"
      }
    }
  }

  fun logImmersionMinutes(minutes: Int) {
    launchSafe {
      repository.logImmersionMinutes(minutes)
      snackbarFlow.value = "Logged +${minutes}m active immersion"
    }
  }

  fun exportBackup(uri: Uri) {
    launchSafe {
      val result = repository.exportBackupToUri(uri)
      snackbarFlow.value = result.fold(
        onSuccess = { "Backup JSON saved safely to device storage" },
        onFailure = { "Export failed: ${it.localizedMessage ?: "unable to write file"}" },
      )
    }
  }

  fun importBackup(uri: Uri) {
    launchSafe {
      val result = repository.importBackupFromUri(uri)
      snackbarFlow.value = result.fold(
        onSuccess = { snap ->
          "Restored ${snap.srsCards.size} cards, ${snap.wordStatuses.size} words & custom content"
        },
        onFailure = { "Import failed: ${it.localizedMessage ?: "invalid backup JSON"}" },
      )
    }
  }

  fun restoreMirrorSnapshot() {
    launchSafe {
      val result = repository.restoreFromMirrorSnapshot()
      snackbarFlow.value = result.fold(
        onSuccess = { snap ->
          "Mirror snapshot restored (${snap.srsCards.size} cards, ${snap.wordStatuses.size} words)"
        },
        onFailure = { it.localizedMessage ?: "No mirror snapshot available yet" },
      )
    }
  }

  fun resetStarterData() {
    launchSafe {
      repository.resetStarterData()
      snackbarFlow.value = "Starter Japanese dataset restored"
    }
  }

  fun selectJlptLevel(level: JlptLevel) {
    selectedJlptLevelFlow.value = level
    studyAiErrorFlow.value = null
  }

  fun selectStudyCategory(category: StudyCategory) {
    selectedStudyCategoryFlow.value = category
    studyAiErrorFlow.value = null
  }

  fun openGrammarLesson(item: GrammarLessonItem) {
    activeStudyLessonFlow.value = ActiveStudyLesson.Grammar(item)
  }

  fun openKanjiLesson(item: KanjiLessonItem) {
    activeStudyLessonFlow.value = ActiveStudyLesson.Kanji(item)
  }

  fun openVocabLesson(item: VocabLessonItem) {
    activeStudyLessonFlow.value = ActiveStudyLesson.Vocab(item)
  }

  fun dismissStudyLesson() {
    activeStudyLessonFlow.value = null
  }

  fun addGrammarToSrs(item: GrammarLessonItem) {
    launchSafe {
      val added = repository.addGrammarToSrs(item, grade = null, quizCorrect = true)
      snackbarFlow.value = if (added) {
        "Added「${item.pattern}」to SRS Deck"
      } else {
        "「${item.pattern}」is already in your SRS Deck"
      }
    }
  }

  fun addKanjiToSrs(item: KanjiLessonItem) {
    launchSafe {
      val added = repository.addKanjiToSrs(item, grade = null, quizCorrect = true)
      snackbarFlow.value = if (added) {
        "Added Kanji「${item.kanji}」to SRS Deck"
      } else {
        "Kanji「${item.kanji}」is already in your SRS Deck"
      }
    }
  }

  fun addVocabToSrs(item: VocabLessonItem) {
    launchSafe {
      val added = repository.addVocabToSrs(item, grade = null, quizCorrect = true)
      snackbarFlow.value = if (added) {
        "Added「${item.word}」to SRS Deck"
      } else {
        "「${item.word}」is already in your SRS Deck"
      }
    }
  }

  fun completeStudyPractice(
    lesson: ActiveStudyLesson,
    grade: SrsGrade,
    quizCorrect: Boolean,
  ) {
    launchSafe {
      when (lesson) {
        is ActiveStudyLesson.Grammar -> {
          repository.addGrammarToSrs(lesson.item, grade = grade, quizCorrect = quizCorrect)
          snackbarFlow.value = "Scheduled「${lesson.item.pattern}」(${grade.label}) in SRS"
        }
        is ActiveStudyLesson.Kanji -> {
          repository.addKanjiToSrs(lesson.item, grade = grade, quizCorrect = quizCorrect)
          snackbarFlow.value = "Scheduled Kanji「${lesson.item.kanji}」(${grade.label}) in SRS"
        }
        is ActiveStudyLesson.Vocab -> {
          repository.addVocabToSrs(lesson.item, grade = grade, quizCorrect = quizCorrect)
          snackbarFlow.value = "Scheduled「${lesson.item.word}」(${grade.label}) in SRS"
        }
      }
      activeStudyLessonFlow.value = null
    }
  }

  fun generateStudyPack(topicHint: String) {
    if (generatingStudyPackFlow.value) return
    val level = selectedJlptLevelFlow.value
    val category = selectedStudyCategoryFlow.value
    val existingKeys = when (category) {
      StudyCategory.GRAMMAR -> uiState.value.grammarLessons.filter { it.jlptLevel == level }.map { it.pattern }
      StudyCategory.KANJI -> uiState.value.kanjiLessons.filter { it.jlptLevel == level }.map { it.kanji }
      StudyCategory.VOCABULARY -> uiState.value.vocabLessons.filter { it.jlptLevel == level }.map { it.word }
    }
    generatingStudyPackFlow.value = true
    studyAiErrorFlow.value = null
    launchSafe {
      try {
        when (val outcome = repository.generateAndCacheStudyPack(level, category, existingKeys, topicHint)) {
          is AiLookupOutcome.Success -> {
            snackbarFlow.value = "Generated & cached ${outcome.data} ${level.code} ${category.label} items offline"
          }
          is AiLookupOutcome.Failure -> {
            studyAiErrorFlow.value = outcome.reason
            snackbarFlow.value = outcome.reason
          }
        }
      } finally {
        generatingStudyPackFlow.value = false
      }
    }
  }

  fun showMessage(message: String) {
    snackbarFlow.value = message
  }

  fun clearSnackbar() {
    snackbarFlow.value = null
  }
}
