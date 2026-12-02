package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.configureAppCheck
import com.example.data.model.WordStatus
import com.example.ui.components.SentenceMiningSheet
import com.example.ui.components.StudyLessonModalSheet
import com.example.ui.components.WordInspectorSheet
import com.example.ui.navigation.ShioriTab
import com.example.ui.screens.DeckScreen
import com.example.ui.screens.ImmersionScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.StudyScreen
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SakuraCrimsonSoft
import com.example.ui.theme.ShioriTheme
import com.example.ui.theme.SoftAsh
import com.example.ui.viewmodel.ActiveStudyLesson
import com.example.ui.viewmodel.ShioriViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      ShioriTheme {
        ShioriApp()
      }
    }
  }
}

@Composable
fun ShioriApp(
  viewModel: ShioriViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val speechState by viewModel.speechState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ShioriTab.STUDY.route
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      NavigationBar(
        containerColor = DeepSlate,
        windowInsets = WindowInsets.navigationBars,
      ) {
        ShioriTab.entries.forEach { tab ->
          val selected = currentRoute == tab.route
          NavigationBarItem(
            selected = selected,
            onClick = {
              navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                  saveState = true
                }
                launchSingleTop = true
                restoreState = true
              }
            },
            icon = {
              val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
              if (tab == ShioriTab.DECK && uiState.dueCards.isNotEmpty()) {
                BadgedBox(
                  badge = {
                    Badge(containerColor = SakuraCrimson) {
                      Text(text = uiState.dueCards.size.toString())
                    }
                  },
                ) {
                  Icon(imageVector = iconVector, contentDescription = tab.label)
                }
              } else {
                Icon(imageVector = iconVector, contentDescription = tab.label)
              }
            },
            label = {
              Text(
                text = tab.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = SakuraCrimson,
              selectedTextColor = SakuraCrimson,
              indicatorColor = SakuraCrimsonSoft,
              unselectedIconColor = SoftAsh,
              unselectedTextColor = SoftAsh,
            ),
            modifier = Modifier.testTag("nav_${tab.route}_item"),
          )
        }
      }
    },
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = ShioriTab.STUDY.route,
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .padding(innerPadding),
    ) {
      composable(ShioriTab.STUDY.route) {
        StudyScreen(
          state = uiState,
          onSelectLevel = viewModel::selectJlptLevel,
          onSelectCategory = viewModel::selectStudyCategory,
          onOpenGrammar = viewModel::openGrammarLesson,
          onOpenKanji = viewModel::openKanjiLesson,
          onOpenVocab = viewModel::openVocabLesson,
          onAddGrammarToSrs = viewModel::addGrammarToSrs,
          onAddKanjiToSrs = viewModel::addKanjiToSrs,
          onAddVocabToSrs = viewModel::addVocabToSrs,
          onSetWordStatus = { word, status ->
            viewModel.setWordStatusByKey(word, word, status)
          },
          onGenerateStudyPack = viewModel::generateStudyPack,
          onNavigateToDeck = {
            navController.navigate(ShioriTab.DECK.route) {
              popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
              }
              launchSingleTop = true
              restoreState = true
            }
          },
          onToggleFurigana = viewModel::toggleFurigana,
          onSpeakJapanese = viewModel::speakJapanese,
        )
      }
      composable(ShioriTab.READER.route) {
        ReaderScreen(
          state = uiState,
          onSelectPassage = viewModel::selectPassage,
          onSaveCustomPassage = viewModel::saveCustomPassage,
          onDeleteCustomPassage = viewModel::deleteCustomPassage,
          onToggleFurigana = viewModel::toggleFurigana,
          onToggleTranslation = viewModel::toggleTranslation,
          onToggleHighlights = viewModel::toggleHighlights,
          onInspectToken = viewModel::inspectToken,
          onOpenSentenceMining = viewModel::openSentenceMining,
          onTranslateSentenceAi = { jp -> viewModel.translateSentenceWithAi(jp) },
          onCacheAllSentences = viewModel::cacheAllPassageSentences,
          onTogglePassageCompleted = viewModel::togglePassageCompleted,
          onShowMessage = viewModel::showMessage,
        )
      }
      composable(ShioriTab.IMMERSION.route) {
        ImmersionScreen(
          state = uiState,
          speechState = speechState,
          onSelectEpisode = viewModel::selectEpisode,
          onLoadHikidasuPreset = viewModel::loadHikidasuPreset,
          onSaveCustomEpisode = viewModel::saveCustomEpisode,
          onDeleteCustomEpisode = viewModel::deleteCustomEpisode,
          onToggleEpisodeWatched = viewModel::toggleEpisodeWatched,
          onToggleHideSubs = viewModel::toggleHideImmersionSubs,
          onToggleHighlights = viewModel::toggleHighlights,
          onSpeakJapanese = viewModel::speakJapanese,
          onInspectToken = viewModel::inspectToken,
          onOpenSentenceMining = viewModel::openSentenceMining,
          onTranslateSentenceAi = { jp -> viewModel.translateSentenceWithAi(jp) },
          onCacheAllLines = viewModel::cacheAllEpisodeLines,
          onLogImmersionMinutes = viewModel::logImmersionMinutes,
          onShowMessage = viewModel::showMessage,
        )
      }
      composable(ShioriTab.DECK.route) {
        DeckScreen(
          state = uiState,
          speechState = speechState,
          onSpeakJapanese = viewModel::speakJapanese,
          onToggleFurigana = viewModel::toggleFurigana,
          onToggleAutoGraduate = viewModel::toggleAutoGraduateWordToKnown,
          onGradeCard = viewModel::gradeSrsCard,
          onAddCustomCard = viewModel::addCustomCard,
          onDeleteCard = viewModel::deleteCard,
        )
      }
      composable(ShioriTab.STATS.route) {
        StatsScreen(
          state = uiState,
          onSetWordStatus = viewModel::setWordStatusByKey,
          onResetWordStatuses = viewModel::resetWordStatuses,
          onExportBackup = viewModel::exportBackup,
          onImportBackup = viewModel::importBackup,
          onRestoreMirrorSnapshot = viewModel::restoreMirrorSnapshot,
          onResetStarterData = viewModel::resetStarterData,
        )
      }
    }
  }

  val inspected = uiState.inspectedWord
  if (inspected != null) {
    val currentStatus = uiState.wordStatusMap[inspected.token.baseForm] ?: WordStatus.UNKNOWN
    val isInDeck = uiState.srsCards.any {
      it.wordSurface == inspected.token.baseForm || it.wordSurface == inspected.token.surface
    }
    WordInspectorSheet(
      token = inspected.token,
      contextSentenceJp = inspected.contextSentenceJp,
      contextSentenceEn = inspected.contextSentenceEn,
      contextSentenceBn = inspected.contextSentenceBn,
      sourceContext = inspected.sourceContext,
      currentStatus = currentStatus,
      isAlreadyInDeck = isInDeck,
      isAiLoading = inspected.isAiLoading,
      isFromCache = inspected.isFromCache,
      aiStatusNote = inspected.aiStatusNote,
      speechState = speechState,
      onSpeakWord = { text, romaji -> viewModel.speakJapanese(text, romaji) },
      onSpeakSentence = { text -> viewModel.speakJapanese(text) },
      onAiEnrichWord = { viewModel.enrichInspectedWordWithAi(autoTriggered = false) },
      onStatusChange = { status -> viewModel.setWordStatus(inspected.token, status) },
      onCreateWordCard = { viewModel.mineInspectedCard("WORD") },
      onMineFullSentence = { viewModel.mineInspectedCard("SENTENCE") },
      onDismiss = viewModel::dismissInspector,
    )
  }

  val miningDraft = uiState.sentenceMiningDraft
  if (miningDraft != null) {
    SentenceMiningSheet(
      draft = miningDraft,
      onMineSentence = viewModel::submitSentenceMining,
      onDismiss = viewModel::dismissSentenceMining,
    )
  }

  val activeLesson = uiState.activeStudyLesson
  if (activeLesson != null) {
    val lessonId = when (activeLesson) {
      is ActiveStudyLesson.Grammar -> activeLesson.item.id
      is ActiveStudyLesson.Kanji -> activeLesson.item.id
      is ActiveStudyLesson.Vocab -> activeLesson.item.id
    }
    val isInSrs = uiState.srsCards.any { it.studyItemId == lessonId }
    StudyLessonModalSheet(
      lesson = activeLesson,
      showFurigana = uiState.showFurigana,
      wordStatusMap = uiState.wordStatusMap,
      isInSrsDeck = isInSrs,
      onToggleFurigana = viewModel::toggleFurigana,
      onSpeakJapanese = viewModel::speakJapanese,
      onSetWordStatus = { word, status ->
        viewModel.setWordStatusByKey(word, word, status)
      },
      onAddToSrs = {
        when (activeLesson) {
          is ActiveStudyLesson.Grammar -> viewModel.addGrammarToSrs(activeLesson.item)
          is ActiveStudyLesson.Kanji -> viewModel.addKanjiToSrs(activeLesson.item)
          is ActiveStudyLesson.Vocab -> viewModel.addVocabToSrs(activeLesson.item)
        }
      },
      onCompletePractice = { grade, isCorrect ->
        viewModel.completeStudyPractice(activeLesson, grade, isCorrect)
      },
      onDismiss = viewModel::dismissStudyLesson,
    )
  }
}
