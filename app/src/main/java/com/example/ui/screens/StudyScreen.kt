package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GrammarLessonItem
import com.example.data.model.JlptLevel
import com.example.data.model.KanjiLessonItem
import com.example.data.model.StudyCategory
import com.example.data.model.VocabLessonItem
import com.example.data.model.WordStatus
import com.example.ui.components.DurableSaveStatusStrip
import com.example.ui.components.TagPill
import com.example.ui.theme.AmberLearning
import com.example.ui.theme.AmberLearningSoft
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.CyanFlowSoft
import com.example.ui.theme.EmeraldKnown
import com.example.ui.theme.EmeraldKnownSoft
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SakuraCrimsonSoft
import com.example.ui.theme.SoftAsh
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.ShioriUiState

@Composable
fun StudyScreen(
  state: ShioriUiState,
  onSelectLevel: (JlptLevel) -> Unit,
  onSelectCategory: (StudyCategory) -> Unit,
  onOpenGrammar: (GrammarLessonItem) -> Unit,
  onOpenKanji: (KanjiLessonItem) -> Unit,
  onOpenVocab: (VocabLessonItem) -> Unit,
  onAddGrammarToSrs: (GrammarLessonItem) -> Unit,
  onAddKanjiToSrs: (KanjiLessonItem) -> Unit,
  onAddVocabToSrs: (VocabLessonItem) -> Unit,
  onSetWordStatus: (String, WordStatus) -> Unit,
  onGenerateStudyPack: (String) -> Unit,
  onNavigateToDeck: () -> Unit,
  onToggleFurigana: () -> Unit,
  onSpeakJapanese: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var topicHint by remember { mutableStateOf("") }

  val selectedLevel = state.selectedJlptLevel
  val selectedCategory = state.selectedStudyCategory
  val srsByStudyId = remember(state.srsCards) {
    state.srsCards.filter { it.studyItemId.isNotBlank() }.associateBy { it.studyItemId }
  }
  val dueStudyIds = remember(state.dueCards) {
    state.dueCards.mapNotNull { it.studyItemId.takeIf(String::isNotBlank) }.toSet()
  }

  val levelGrammar = remember(state.grammarLessons, selectedLevel) {
    state.grammarLessons.filter { it.jlptLevel == selectedLevel }
  }
  val levelKanji = remember(state.kanjiLessons, selectedLevel) {
    state.kanjiLessons.filter { it.jlptLevel == selectedLevel }
  }
  val levelVocab = remember(state.vocabLessons, selectedLevel) {
    state.vocabLessons.filter { it.jlptLevel == selectedLevel }
  }

  val vocabKnownCount = remember(levelVocab, state.wordStatusMap) {
    levelVocab.count { state.wordStatusMap[it.word] == WordStatus.KNOWN }
  }
  val vocabKnownPct = if (levelVocab.isEmpty()) 0 else ((vocabKnownCount.toFloat() / levelVocab.size) * 100f).toInt()

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "BUNPO + CURE DOLLY PATH",
              style = MaterialTheme.typography.labelMedium,
              color = VioletAccent,
            )
            Text(
              text = "JLPT Study Hub",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          OutlinedButton(
            onClick = onToggleFurigana,
            border = BorderStroke(1.dp, if (state.showFurigana) CyanFlow else MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("study_toggle_furigana"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Spellcheck,
              contentDescription = null,
              tint = if (state.showFurigana) CyanFlow else SoftAsh,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = if (state.showFurigana) "Furigana" else "Kanji",
              color = if (state.showFurigana) CyanFlow else SoftAsh,
            )
          }
        }
      }

      // Durable Persistence Strip
      item {
        DurableSaveStatusStrip(
          lastSavedAtEpochMs = state.lastSavedAtEpochMs,
          cachedLookupCount = state.cachedTranslations.size,
        )
      }

      // Unified SRS Queue Banner
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = if (state.dueCards.isNotEmpty()) SakuraCrimsonSoft else EmeraldKnownSoft,
          border = BorderStroke(
            1.dp,
            (if (state.dueCards.isNotEmpty()) SakuraCrimson else EmeraldKnown).copy(alpha = 0.45f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.Style,
                  contentDescription = null,
                  tint = if (state.dueCards.isNotEmpty()) SakuraCrimson else EmeraldKnown,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (state.dueCards.isNotEmpty()) {
                    "${state.dueCards.size} Unified SRS Reviews Due"
                  } else {
                    "SRS Queue Caught Up!"
                  },
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Spacer(Modifier.height(2.dp))
              Text(
                text = "Combines Grammar, Kanji, Vocab & mined immersion cards.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftAsh,
              )
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onNavigateToDeck,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (state.dueCards.isNotEmpty()) SakuraCrimson else EmeraldKnown,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("study_open_srs_button"),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (state.dueCards.isNotEmpty()) "Review" else "Deck")
            }
          }
        }
      }

      // JLPT Level Selector Carousel (N5 - N1)
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(JlptLevel.entries, key = { it.code }) { level ->
            val selected = selectedLevel == level
            val levelItemIds = remember(level, state.grammarLessons, state.kanjiLessons, state.vocabLessons) {
              (
                state.grammarLessons.filter { it.jlptLevel == level }.map { it.id } +
                  state.kanjiLessons.filter { it.jlptLevel == level }.map { it.id } +
                  state.vocabLessons.filter { it.jlptLevel == level }.map { it.id }
                )
            }
            val studiedCount = levelItemIds.count { state.studyProgressMap.containsKey(it) }
            val levelDueCount = state.dueCards.count { it.jlptLevel.equals(level.code, ignoreCase = true) }
            val progress = if (levelItemIds.isEmpty()) 0f else (studiedCount.toFloat() / levelItemIds.size)

            Surface(
              onClick = { onSelectLevel(level) },
              shape = RoundedCornerShape(16.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                1.5.dp,
                if (selected) SakuraCrimson else MaterialTheme.colorScheme.outline,
              ),
              modifier = Modifier
                .width(136.dp)
                .testTag("jlpt_level_${level.code.lowercase()}"),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = level.code,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (selected) SakuraCrimson else MaterialTheme.colorScheme.onSurface,
                  )
                  if (levelDueCount > 0) {
                    TagPill(label = "$levelDueCount due", color = AmberLearning)
                  }
                }
                Text(
                  text = level.subtitleEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = SoftAsh,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                  progress = { progress.coerceIn(0f, 1f) },
                  color = if (selected) SakuraCrimson else CyanFlow,
                  trackColor = MaterialTheme.colorScheme.outline,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "$studiedCount/${levelItemIds.size} studied",
                  style = MaterialTheme.typography.labelSmall,
                  color = SoftAsh,
                )
              }
            }
          }
        }
      }

      // Category Switcher (Grammar / Kanji / Vocabulary)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StudyCategory.entries.forEach { cat ->
            val selected = selectedCategory == cat
            val count = when (cat) {
              StudyCategory.GRAMMAR -> levelGrammar.size
              StudyCategory.KANJI -> levelKanji.size
              StudyCategory.VOCABULARY -> levelVocab.size
            }
            val accent = when (cat) {
              StudyCategory.GRAMMAR -> VioletAccent
              StudyCategory.KANJI -> AmberLearning
              StudyCategory.VOCABULARY -> EmeraldKnown
            }
            Surface(
              onClick = { onSelectCategory(cat) },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("study_cat_${cat.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "${cat.label} ($count)",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) accent else SoftAsh,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      // Active Category Progress Summary Bar
      item {
        val (studiedInCat, totalInCat, catAccent, subtitleText) = when (selectedCategory) {
          StudyCategory.GRAMMAR -> {
            val studied = levelGrammar.count { state.studyProgressMap.containsKey(it.id) }
            Quad(
              studied,
              levelGrammar.size,
              VioletAccent,
              "Cure Dolly structural breakdowns (EN + বাংলা) for ${selectedLevel.code}",
            )
          }
          StudyCategory.KANJI -> {
            val studied = levelKanji.count { state.studyProgressMap.containsKey(it.id) }
            Quad(
              studied,
              levelKanji.size,
              AmberLearning,
              "Detailed meanings + memorable clues (EN + বাংলা) for ${selectedLevel.code}",
            )
          }
          StudyCategory.VOCABULARY -> {
            Quad(
              vocabKnownCount,
              levelVocab.size,
              EmeraldKnown,
              "Vocab Known: $vocabKnownPct% ($vocabKnownCount/${levelVocab.size}) • Tap to check & mine",
            )
          }
        }
        val pct = if (totalInCat == 0) 0f else (studiedInCat.toFloat() / totalInCat).coerceIn(0f, 1f)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${selectedLevel.code} ${selectedCategory.label} • ${selectedCategory.labelBn}",
                style = MaterialTheme.typography.titleSmall,
                color = catAccent,
              )
              Text(
                text = "$studiedInCat/$totalInCat",
                style = MaterialTheme.typography.labelLarge,
                color = catAccent,
              )
            }
            LinearProgressIndicator(
              progress = { pct },
              color = catAccent,
              trackColor = MaterialTheme.colorScheme.outline,
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            )
            Text(
              text = subtitleText,
              style = MaterialTheme.typography.bodySmall,
              color = SoftAsh,
            )
          }
        }
      }

      // Lesson Cards List
      when (selectedCategory) {
        StudyCategory.GRAMMAR -> {
          items(levelGrammar, key = { it.id }) { item ->
            val progress = state.studyProgressMap[item.id]
            val isDue = item.id in dueStudyIds
            val inSrs = srsByStudyId.containsKey(item.id)
            GrammarUnitCard(
              item = item,
              masteryLevel = progress?.masteryLevel ?: 0,
              isDue = isDue,
              inSrs = inSrs,
              onOpen = { onOpenGrammar(item) },
              onAddToSrs = { onAddGrammarToSrs(item) },
              onSpeak = { onSpeakJapanese(item.pattern, item.readingKana) },
            )
          }
        }

        StudyCategory.KANJI -> {
          items(levelKanji, key = { it.id }) { item ->
            val progress = state.studyProgressMap[item.id]
            val isDue = item.id in dueStudyIds
            val inSrs = srsByStudyId.containsKey(item.id)
            KanjiUnitCard(
              item = item,
              masteryLevel = progress?.masteryLevel ?: 0,
              isDue = isDue,
              inSrs = inSrs,
              onOpen = { onOpenKanji(item) },
              onAddToSrs = { onAddKanjiToSrs(item) },
              onSpeak = {
                val firstComp = item.compounds.firstOrNull()
                onSpeakJapanese(firstComp?.japanese ?: item.kanji, firstComp?.readingKana ?: item.kunyomi)
              },
            )
          }
        }

        StudyCategory.VOCABULARY -> {
          items(levelVocab, key = { it.id }) { item ->
            val status = state.wordStatusMap[item.word] ?: WordStatus.UNKNOWN
            val isDue = item.id in dueStudyIds
            val inSrs = srsByStudyId.containsKey(item.id) || state.srsCards.any { it.wordSurface == item.word }
            VocabUnitCard(
              item = item,
              wordStatus = status,
              isDue = isDue,
              inSrs = inSrs,
              showFurigana = state.showFurigana,
              onOpen = { onOpenVocab(item) },
              onCycleKnown = {
                val next = when (status) {
                  WordStatus.UNKNOWN -> WordStatus.LEARNING
                  WordStatus.LEARNING -> WordStatus.KNOWN
                  WordStatus.KNOWN -> WordStatus.UNKNOWN
                }
                onSetWordStatus(item.word, next)
              },
              onAddToSrs = { onAddVocabToSrs(item) },
              onSpeak = { onSpeakJapanese(item.word, item.readingKana) },
            )
          }
        }
      }

      // AI Expansion Pack Generator Card (Cached locally in Room + Backup)
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = CyanFlow,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Generate & Cache ${selectedLevel.code} ${selectedCategory.label}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = "Expand ${selectedLevel.code} with fresh English + বাংলা lessons (${if (selectedCategory == StudyCategory.GRAMMAR) "Cure Dolly logic" else if (selectedCategory == StudyCategory.KANJI) "Memorable Clues" else "Pitch + Examples"}). Saved locally for offline study.",
              style = MaterialTheme.typography.bodySmall,
              color = SoftAsh,
            )

            OutlinedTextField(
              value = topicHint,
              onValueChange = { topicHint = it },
              label = { Text("Optional topic (e.g. travel, emotions, particles)") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_study_topic_input"),
            )

            if (!state.studyAiErrorMessage.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = SakuraCrimsonSoft,
                border = BorderStroke(1.dp, SakuraCrimson.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = state.studyAiErrorMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = SakuraCrimson,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            FilledTonalButton(
              onClick = { onGenerateStudyPack(topicHint) },
              enabled = !state.isGeneratingStudyPack,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("generate_study_pack_button"),
            ) {
              if (state.isGeneratingStudyPack) {
                CircularProgressIndicator(
                  color = CyanFlow,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Generating ${selectedLevel.code} EN + বাংলা Pack…")
              } else {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Generate More ${selectedLevel.code} ${selectedCategory.label}")
              }
            }
          }
        }
        Spacer(Modifier.height(10.dp))
      }
    }
  }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun GrammarUnitCard(
  item: GrammarLessonItem,
  masteryLevel: Int,
  isDue: Boolean,
  inSrs: Boolean,
  onOpen: () -> Unit,
  onAddToSrs: () -> Unit,
  onSpeak: () -> Unit,
) {
  Surface(
    onClick = onOpen,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      1.dp,
      when {
        isDue -> AmberLearning.copy(alpha = 0.65f)
        masteryLevel >= 2 -> EmeraldKnown.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outline
      },
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("grammar_card_${item.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = item.unitTitle,
          style = MaterialTheme.typography.labelSmall,
          color = VioletAccent,
          modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (item.isAiGenerated) TagPill(label = "AI", color = CyanFlow)
          when {
            isDue -> TagPill(label = "Due", color = AmberLearning)
            masteryLevel >= 2 -> TagPill(label = "Mastered ✓", color = EmeraldKnown)
            masteryLevel == 1 -> TagPill(label = "Studied", color = CyanFlow)
            else -> TagPill(label = "New", color = SakuraCrimson)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.pattern,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = item.titleEn,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (item.titleBn.isNotBlank()) {
            Text(
              text = item.titleBn,
              fontFamily = NotoSansBengaliFamily,
              fontSize = 13.sp,
              color = EmeraldKnown,
            )
          }
        }
        IconButton(onClick = onSpeak, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.VolumeUp, contentDescription = "Speak ${item.pattern}", tint = CyanFlow)
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = VioletAccent.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Outlined.Psychology,
            contentDescription = null,
            tint = VioletAccent,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = item.cureDollyBreakdownEn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onAddToSrs,
          enabled = !inSrs,
          border = BorderStroke(
            1.dp,
            if (inSrs) EmeraldKnown.copy(alpha = 0.45f) else CyanFlow.copy(alpha = 0.55f),
          ),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Icon(
            imageVector = if (inSrs) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
            contentDescription = null,
            tint = if (inSrs) EmeraldKnown else CyanFlow,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(5.dp))
          Text(
            text = if (inSrs) "In SRS" else "Add SRS",
            color = if (inSrs) EmeraldKnown else CyanFlow,
          )
        }
        FilledTonalButton(
          onClick = onOpen,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1.3f)
            .height(48.dp),
        ) {
          Text("Study & Practice →")
        }
      }
    }
  }
}

@Composable
private fun KanjiUnitCard(
  item: KanjiLessonItem,
  masteryLevel: Int,
  isDue: Boolean,
  inSrs: Boolean,
  onOpen: () -> Unit,
  onAddToSrs: () -> Unit,
  onSpeak: () -> Unit,
) {
  Surface(
    onClick = onOpen,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      1.dp,
      when {
        isDue -> AmberLearning.copy(alpha = 0.65f)
        masteryLevel >= 2 -> EmeraldKnown.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outline
      },
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("kanji_card_${item.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = AmberLearningSoft,
          border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.45f)),
          modifier = Modifier.size(64.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = item.kanji,
              fontFamily = NotoSansJpFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 36.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = item.meaningEn,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            when {
              isDue -> TagPill(label = "Due", color = AmberLearning)
              masteryLevel >= 2 -> TagPill(label = "Mastered ✓", color = EmeraldKnown)
              masteryLevel == 1 -> TagPill(label = "Studied", color = CyanFlow)
            }
          }
          Text(
            text = "বাংলা: ${item.meaningBn}",
            fontFamily = NotoSansBengaliFamily,
            fontSize = 13.sp,
            color = EmeraldKnown,
          )
          Text(
            text = "On: ${item.onyomi}  •  Kun: ${item.kunyomi}",
            fontFamily = NotoSansJpFamily,
            fontSize = 12.sp,
            color = CyanFlow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(onClick = onSpeak, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.VolumeUp, contentDescription = "Speak compound", tint = CyanFlow)
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = AmberLearningSoft,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Outlined.Lightbulb,
            contentDescription = null,
            tint = AmberLearning,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = item.memorableClueEn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onAddToSrs,
          enabled = !inSrs,
          border = BorderStroke(
            1.dp,
            if (inSrs) EmeraldKnown.copy(alpha = 0.45f) else CyanFlow.copy(alpha = 0.55f),
          ),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Text(
            text = if (inSrs) "In SRS ✓" else "Add SRS",
            color = if (inSrs) EmeraldKnown else CyanFlow,
          )
        }
        FilledTonalButton(
          onClick = onOpen,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1.3f)
            .height(48.dp),
        ) {
          Text("Clue & Quiz →")
        }
      }
    }
  }
}

@Composable
private fun VocabUnitCard(
  item: VocabLessonItem,
  wordStatus: WordStatus,
  isDue: Boolean,
  inSrs: Boolean,
  showFurigana: Boolean,
  onOpen: () -> Unit,
  onCycleKnown: () -> Unit,
  onAddToSrs: () -> Unit,
  onSpeak: () -> Unit,
) {
  val statusAccent = when (wordStatus) {
    WordStatus.KNOWN -> EmeraldKnown
    WordStatus.LEARNING -> AmberLearning
    WordStatus.UNKNOWN -> SakuraCrimson
  }
  Surface(
    onClick = onOpen,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("vocab_card_${item.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          if (showFurigana) {
            Text(
              text = "${item.readingKana} (${item.romaji}) ${item.pitchAccent}",
              fontFamily = NotoSansJpFamily,
              fontSize = 12.sp,
              color = CyanFlow,
            )
          }
          Text(
            text = item.word,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = item.meaningEn,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (item.meaningBn.isNotBlank()) {
            Text(
              text = "বাংলা: ${item.meaningBn}",
              fontFamily = NotoSansBengaliFamily,
              fontSize = 13.sp,
              color = EmeraldKnown,
            )
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          if (isDue) {
            TagPill(label = "Due", color = AmberLearning)
            Spacer(Modifier.height(4.dp))
          }
          IconButton(onClick = onSpeak, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.VolumeUp, contentDescription = "Speak ${item.word}", tint = CyanFlow)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          onClick = onCycleKnown,
          shape = RoundedCornerShape(10.dp),
          color = statusAccent.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.55f)),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = wordStatus.label(),
              style = MaterialTheme.typography.labelLarge,
              color = statusAccent,
            )
          }
        }
        OutlinedButton(
          onClick = onAddToSrs,
          enabled = !inSrs,
          border = BorderStroke(
            1.dp,
            if (inSrs) EmeraldKnown.copy(alpha = 0.45f) else CyanFlow.copy(alpha = 0.55f),
          ),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Text(
            text = if (inSrs) "In SRS ✓" else "Add SRS",
            color = if (inSrs) EmeraldKnown else CyanFlow,
          )
        }
        FilledTonalButton(
          onClick = onOpen,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Text("Quiz →")
        }
      }
    }
  }
}
