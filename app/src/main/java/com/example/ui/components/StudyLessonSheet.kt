package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GrammarLessonItem
import com.example.data.model.KanjiLessonItem
import com.example.data.model.SrsGrade
import com.example.data.model.StudyExampleSentence
import com.example.data.model.VocabLessonItem
import com.example.data.model.WordStatus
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
import com.example.ui.viewmodel.ActiveStudyLesson

private enum class StudyModalMode(val label: String) {
  LESSON("Lesson & Logic"),
  PRACTICE("Practice Quiz"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyLessonModalSheet(
  lesson: ActiveStudyLesson,
  showFurigana: Boolean,
  wordStatusMap: Map<String, WordStatus>,
  isInSrsDeck: Boolean,
  onToggleFurigana: () -> Unit,
  onSpeakJapanese: (String, String) -> Unit,
  onSetWordStatus: (String, WordStatus) -> Unit,
  onAddToSrs: () -> Unit,
  onCompletePractice: (SrsGrade, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var modalMode by remember(lesson) { mutableStateOf(StudyModalMode.LESSON) }
  var selectedOption by remember(lesson) { mutableStateOf<String?>(null) }
  var selfCheckMode by remember(lesson) { mutableStateOf(false) }
  var selfRevealed by remember(lesson) { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.92f)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp),
    ) {
      // Top Header Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val (badge, accent, unitText) = when (lesson) {
          is ActiveStudyLesson.Grammar -> Triple("${lesson.item.jlptLevel.code} GRAMMAR", VioletAccent, lesson.item.unitTitle)
          is ActiveStudyLesson.Kanji -> Triple("${lesson.item.jlptLevel.code} KANJI", AmberLearning, lesson.item.unitTitle)
          is ActiveStudyLesson.Vocab -> Triple("${lesson.item.jlptLevel.code} VOCAB", EmeraldKnown, lesson.item.unitTitle)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(text = badge, style = MaterialTheme.typography.labelMedium, color = accent)
          Text(
            text = unitText,
            style = MaterialTheme.typography.bodySmall,
            color = SoftAsh,
            maxLines = 1,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedButton(
            onClick = onToggleFurigana,
            border = BorderStroke(1.dp, if (showFurigana) CyanFlow else MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Spellcheck,
              contentDescription = null,
              tint = if (showFurigana) CyanFlow else SoftAsh,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = if (showFurigana) "Kana" else "Kanji",
              color = if (showFurigana) CyanFlow else SoftAsh,
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close lesson")
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      // Mode Switcher: Lesson & Logic vs Interactive Practice
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StudyModalMode.entries.forEach { mode ->
          val active = modalMode == mode
          Surface(
            onClick = { modalMode = mode },
            shape = RoundedCornerShape(12.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, if (active) SakuraCrimson else MaterialTheme.colorScheme.outline),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("study_mode_${mode.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else SoftAsh,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))

      // Scrollable Body
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (modalMode == StudyModalMode.LESSON) {
          when (lesson) {
            is ActiveStudyLesson.Grammar -> GrammarLessonDetailBody(
              item = lesson.item,
              showFurigana = showFurigana,
              onSpeak = { jp, kana -> onSpeakJapanese(jp, kana) },
            )
            is ActiveStudyLesson.Kanji -> KanjiLessonDetailBody(
              item = lesson.item,
              showFurigana = showFurigana,
              onSpeak = { jp, kana -> onSpeakJapanese(jp, kana) },
            )
            is ActiveStudyLesson.Vocab -> VocabLessonDetailBody(
              item = lesson.item,
              showFurigana = showFurigana,
              currentStatus = wordStatusMap[lesson.item.word] ?: WordStatus.UNKNOWN,
              onSetWordStatus = { status -> onSetWordStatus(lesson.item.word, status) },
              onSpeak = { jp, kana -> onSpeakJapanese(jp, kana) },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onAddToSrs,
              enabled = !isInSrsDeck,
              border = BorderStroke(
                1.dp,
                if (isInSrsDeck) EmeraldKnown.copy(alpha = 0.5f) else CyanFlow.copy(alpha = 0.6f),
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("study_add_srs_button"),
            ) {
              Icon(
                imageVector = if (isInSrsDeck) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
                contentDescription = null,
                tint = if (isInSrsDeck) EmeraldKnown else CyanFlow,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isInSrsDeck) "In SRS ✓" else "Add to SRS",
                color = if (isInSrsDeck) EmeraldKnown else CyanFlow,
              )
            }

            Button(
              onClick = { modalMode = StudyModalMode.PRACTICE },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1.2f)
                .height(50.dp)
                .testTag("start_practice_button"),
            ) {
              Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Practice Check →")
            }
          }
        } else {
          BunpoPracticeBody(
            lesson = lesson,
            showFurigana = showFurigana,
            selectedOption = selectedOption,
            selfCheckMode = selfCheckMode,
            selfRevealed = selfRevealed,
            onToggleSelfCheck = {
              selfCheckMode = !selfCheckMode
              selectedOption = null
              selfRevealed = false
            },
            onSelectOption = { selectedOption = it },
            onRevealSelf = { selfRevealed = true },
            onSpeak = { jp, kana -> onSpeakJapanese(jp, kana) },
            onGrade = { grade, isCorrect -> onCompletePractice(grade, isCorrect) },
          )
        }
      }
    }
  }
}

@Composable
private fun GrammarLessonDetailBody(
  item: GrammarLessonItem,
  showFurigana: Boolean,
  onSpeak: (String, String) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          if (showFurigana && item.readingKana.isNotBlank()) {
            Text(
              text = item.readingKana,
              fontFamily = NotoSansJpFamily,
              fontSize = 13.sp,
              color = CyanFlow,
            )
          }
          Text(
            text = item.pattern,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        FilledTonalIconButton(
          onClick = { onSpeak(item.pattern, item.readingKana) },
          colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = CyanFlowSoft,
            contentColor = CyanFlow,
          ),
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.VolumeUp, contentDescription = "Speak grammar pattern")
        }
      }

      Text(
        text = item.titleEn,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (item.titleBn.isNotBlank()) {
        Text(
          text = item.titleBn,
          fontFamily = NotoSansBengaliFamily,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          color = EmeraldKnown,
        )
      }
      DualTranslationBlocks(
        englishText = item.summaryEn,
        bengaliText = item.summaryBn,
      )
    }
  }

  // Cure Dolly Logical Structural Explanation
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = VioletAccent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.Psychology,
          contentDescription = null,
          tint = VioletAccent,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "CURE DOLLY LOGICAL BREAKDOWN (EN + বাংলা)",
          style = MaterialTheme.typography.labelMedium,
          color = VioletAccent,
        )
      }
      DualTranslationBlocks(
        englishText = item.cureDollyBreakdownEn,
        bengaliText = item.cureDollyBreakdownBn,
      )
    }
  }

  Text(
    text = "NATURAL EXAMPLES (${item.examples.size})",
    style = MaterialTheme.typography.labelMedium,
    color = CyanFlow,
  )

  item.examples.forEach { ex ->
    ExampleSentenceCard(
      example = ex,
      showFurigana = showFurigana,
      onSpeak = { onSpeak(ex.japanese, ex.readingKana) },
    )
  }
}

@Composable
private fun KanjiLessonDetailBody(
  item: KanjiLessonItem,
  showFurigana: Boolean,
  onSpeak: (String, String) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.5f)),
          modifier = Modifier.size(88.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = item.kanji,
              fontFamily = NotoSansJpFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 52.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TagPill(label = "${item.strokeCount} Strokes", color = CyanFlow)
            TagPill(label = item.jlptLevel.code, color = SakuraCrimson)
          }
          Text(
            text = "Components: ${item.radicalsAndComponents}",
            style = MaterialTheme.typography.bodySmall,
            color = SoftAsh,
          )
          if (item.onyomi.isNotBlank()) {
            Text(
              text = "On: ${item.onyomi}",
              fontFamily = NotoSansJpFamily,
              fontSize = 13.sp,
              color = SakuraCrimson,
            )
          }
          if (item.kunyomi.isNotBlank()) {
            Text(
              text = "Kun: ${item.kunyomi}",
              fontFamily = NotoSansJpFamily,
              fontSize = 13.sp,
              color = CyanFlow,
            )
          }
        }
      }

      DualTranslationBlocks(
        englishText = item.meaningEn,
        bengaliText = item.meaningBn,
      )
    }
  }

  // Memorable Clue Box
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = AmberLearningSoft,
    border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.Lightbulb,
          contentDescription = null,
          tint = AmberLearning,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "MEMORABLE CLUE (EN + বাংলা)",
          style = MaterialTheme.typography.labelMedium,
          color = AmberLearning,
        )
      }
      DualTranslationBlocks(
        englishText = item.memorableClueEn,
        bengaliText = item.memorableClueBn,
      )
    }
  }

  // Detailed Explanation Box
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "DETAILED EXPLANATION (EN + বাংলা)",
        style = MaterialTheme.typography.labelMedium,
        color = CyanFlow,
      )
      DualTranslationBlocks(
        englishText = item.detailedExplanationEn,
        bengaliText = item.detailedExplanationBn,
      )
    }
  }

  if (item.compounds.isNotEmpty()) {
    Text(
      text = "KEY COMPOUNDS (${item.compounds.size})",
      style = MaterialTheme.typography.labelMedium,
      color = EmeraldKnown,
    )
    item.compounds.forEach { comp ->
      ExampleSentenceCard(
        example = comp,
        showFurigana = showFurigana,
        onSpeak = { onSpeak(comp.japanese, comp.readingKana) },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabLessonDetailBody(
  item: VocabLessonItem,
  showFurigana: Boolean,
  currentStatus: WordStatus,
  onSetWordStatus: (WordStatus) -> Unit,
  onSpeak: (String, String) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, EmeraldKnown.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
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
              text = "${item.readingKana}  •  ${item.romaji}",
              fontFamily = NotoSansJpFamily,
              fontSize = 14.sp,
              color = CyanFlow,
            )
          }
          Text(
            text = item.word,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        FilledTonalIconButton(
          onClick = { onSpeak(item.word, item.readingKana) },
          colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = CyanFlowSoft,
            contentColor = CyanFlow,
          ),
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.VolumeUp, contentDescription = "Speak word")
        }
      }

      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TagPill(label = item.partOfSpeech, color = SoftAsh)
        TagPill(label = item.jlptLevel.code, color = SakuraCrimson)
        if (item.pitchAccent.isNotBlank()) {
          TagPill(label = "Pitch ${item.pitchAccent}", color = CyanFlow)
        }
      }

      DualTranslationBlocks(
        englishText = item.meaningEn,
        bengaliText = item.meaningBn,
      )

      Spacer(Modifier.height(2.dp))
      Text("WORD FAMILIARITY", style = MaterialTheme.typography.labelSmall, color = SoftAsh)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WordStatus.entries.forEach { st ->
          val active = currentStatus == st
          val accent = when (st) {
            WordStatus.UNKNOWN -> SakuraCrimson
            WordStatus.LEARNING -> AmberLearning
            WordStatus.KNOWN -> EmeraldKnown
          }
          Surface(
            onClick = { onSetWordStatus(st) },
            shape = RoundedCornerShape(10.dp),
            color = if (active) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (active) accent else MaterialTheme.colorScheme.outline),
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = st.label(),
                style = MaterialTheme.typography.labelLarge,
                color = if (active) accent else SoftAsh,
              )
            }
          }
        }
      }
    }
  }

  if (item.pitchAccent.isNotBlank()) {
    PitchAccentCard(readingKana = item.readingKana, pitchTag = item.pitchAccent)
  }
  KanjiBreakdownSection(surfaceText = item.word)

  if (item.example.japanese.isNotBlank()) {
    Text(
      text = "CONTEXT EXAMPLE",
      style = MaterialTheme.typography.labelMedium,
      color = CyanFlow,
    )
    ExampleSentenceCard(
      example = item.example,
      showFurigana = showFurigana,
      onSpeak = { onSpeak(item.example.japanese, item.example.readingKana) },
    )
  }
}

@Composable
private fun ExampleSentenceCard(
  example: StudyExampleSentence,
  showFurigana: Boolean,
  onSpeak: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          if (showFurigana && example.readingKana.isNotBlank()) {
            Text(
              text = example.readingKana,
              fontFamily = NotoSansJpFamily,
              fontSize = 12.sp,
              color = CyanFlow,
            )
          }
          Text(
            text = example.japanese,
            fontFamily = NotoSansJpFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        IconButton(onClick = onSpeak, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.VolumeUp, contentDescription = "Speak example", tint = CyanFlow)
        }
      }

      DualTranslationBlocks(
        englishText = example.english,
        bengaliText = example.bengali,
        compact = true,
      )

      if (example.breakdownNote.isNotBlank()) {
        Text(
          text = example.breakdownNote,
          style = MaterialTheme.typography.bodySmall,
          color = AmberLearning,
        )
      }
    }
  }
}

@Composable
private fun BunpoPracticeBody(
  lesson: ActiveStudyLesson,
  showFurigana: Boolean,
  selectedOption: String?,
  selfCheckMode: Boolean,
  selfRevealed: Boolean,
  onToggleSelfCheck: () -> Unit,
  onSelectOption: (String) -> Unit,
  onRevealSelf: () -> Unit,
  onSpeak: (String, String) -> Unit,
  onGrade: (SrsGrade, Boolean) -> Unit,
) {
  val promptJp: String
  val promptKana: String
  val promptEn: String
  val promptBn: String
  val options: List<String>
  val correctOption: String
  val explanationEn: String
  val explanationBn: String

  when (lesson) {
    is ActiveStudyLesson.Grammar -> {
      promptJp = lesson.item.quizPromptJp
      promptKana = lesson.item.quizReadingKana
      promptEn = lesson.item.quizPromptEn
      promptBn = lesson.item.quizPromptBn
      options = lesson.item.quizOptions
      correctOption = lesson.item.quizCorrectOption
      explanationEn = lesson.item.quizExplanationEn.ifBlank { lesson.item.cureDollyBreakdownEn }
      explanationBn = lesson.item.quizExplanationBn.ifBlank { lesson.item.cureDollyBreakdownBn }
    }
    is ActiveStudyLesson.Kanji -> {
      promptJp = lesson.item.quizPromptJp
      promptKana = ""
      promptEn = "Select the matching Kanji for: ${lesson.item.meaningEn}"
      promptBn = "সঠিক কাঞ্জি নির্বাচন করুন: ${lesson.item.meaningBn}"
      options = lesson.item.quizOptions
      correctOption = lesson.item.quizCorrectOption
      explanationEn = lesson.item.memorableClueEn.ifBlank { lesson.item.detailedExplanationEn }
      explanationBn = lesson.item.memorableClueBn.ifBlank { lesson.item.detailedExplanationBn }
    }
    is ActiveStudyLesson.Vocab -> {
      promptJp = lesson.item.quizPromptJp
      promptKana = lesson.item.readingKana
      promptEn = "${lesson.item.meaningEn} — ${lesson.item.example.english}"
      promptBn = "${lesson.item.meaningBn} — ${lesson.item.example.bengali}"
      options = lesson.item.quizOptions
      correctOption = lesson.item.quizCorrectOption
      explanationEn = "${lesson.item.word} (${lesson.item.readingKana}): ${lesson.item.meaningEn}"
      explanationBn = "${lesson.item.word} (${lesson.item.readingKana}): ${lesson.item.meaningBn}"
    }
  }

  val isAnswered = if (selfCheckMode) selfRevealed else selectedOption != null
  val isCorrect = selectedOption == correctOption || selfCheckMode

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = if (selfCheckMode) "SELF-CHECK MODE" else "BUNPO INTERACTIVE CHECK",
      style = MaterialTheme.typography.labelMedium,
      color = SakuraCrimson,
    )
    OutlinedButton(
      onClick = onToggleSelfCheck,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.height(48.dp),
    ) {
      Text(if (selfCheckMode) "Switch to Choices" else "Self-Check Mode")
    }
  }

  // Prompt Card
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          if (showFurigana && promptKana.isNotBlank()) {
            Text(
              text = promptKana,
              fontFamily = NotoSansJpFamily,
              fontSize = 13.sp,
              color = CyanFlow,
            )
          }
          Text(
            text = promptJp,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 29.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        IconButton(
          onClick = { onSpeak(promptJp.replace("＿＿＿", correctOption).replace("＿＿", correctOption), promptKana) },
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.VolumeUp, contentDescription = "Listen to prompt", tint = CyanFlow)
        }
      }

      DualTranslationBlocks(
        englishText = promptEn,
        bengaliText = promptBn,
        compact = true,
      )
    }
  }

  if (!selfCheckMode) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      options.forEach { opt ->
        val chosen = selectedOption == opt
        val showAsCorrect = isAnswered && opt == correctOption
        val showAsWrong = isAnswered && chosen && opt != correctOption
        val borderColor = when {
          showAsCorrect -> EmeraldKnown
          showAsWrong -> SakuraCrimson
          chosen -> CyanFlow
          else -> MaterialTheme.colorScheme.outline
        }
        val bgColor = when {
          showAsCorrect -> EmeraldKnownSoft
          showAsWrong -> SakuraCrimsonSoft
          else -> MaterialTheme.colorScheme.surfaceVariant
        }
        Surface(
          onClick = { if (!isAnswered) onSelectOption(opt) },
          shape = RoundedCornerShape(14.dp),
          color = bgColor,
          border = BorderStroke(1.5.dp, borderColor),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("quiz_option_$opt"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = opt,
              fontFamily = NotoSansJpFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 17.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (showAsCorrect) {
              Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = EmeraldKnown)
            }
          }
        }
      }
    }
  } else if (!selfRevealed) {
    FilledTonalButton(
      onClick = onRevealSelf,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("self_check_reveal_button"),
    ) {
      Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text("Reveal Answer & Breakdown")
    }
  }

  AnimatedVisibility(visible = isAnswered) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCorrect) EmeraldKnownSoft else SakuraCrimsonSoft,
        border = BorderStroke(1.dp, (if (isCorrect) EmeraldKnown else SakuraCrimson).copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = when {
              selfCheckMode -> "Answer: $correctOption"
              selectedOption == correctOption -> "Correct! ($correctOption)"
              else -> "Answer: $correctOption (Selected: $selectedOption)"
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (isCorrect) EmeraldKnown else SakuraCrimson,
          )
          DualTranslationBlocks(
            englishText = explanationEn,
            bengaliText = explanationBn,
            compact = true,
          )
        }
      }

      Text(
        text = "SCHEDULE IN UNIFIED SRS QUEUE",
        style = MaterialTheme.typography.labelMedium,
        color = CyanFlow,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SrsGrade.entries.forEach { grade ->
          val (accent, bg) = when (grade) {
            SrsGrade.AGAIN -> SakuraCrimson to SakuraCrimsonSoft
            SrsGrade.HARD -> AmberLearning to AmberLearningSoft
            SrsGrade.GOOD -> CyanFlow to CyanFlowSoft
            SrsGrade.EASY -> EmeraldKnown to EmeraldKnownSoft
          }
          Surface(
            onClick = { onGrade(grade, selectedOption == correctOption || selfCheckMode) },
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag("practice_grade_${grade.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = grade.label,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
              )
            }
          }
        }
      }
    }
  }
}
