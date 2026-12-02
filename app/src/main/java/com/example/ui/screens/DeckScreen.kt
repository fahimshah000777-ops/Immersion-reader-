package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.SpeechUiState
import com.example.data.local.SrsCardEntity
import com.example.data.local.SrsScheduler
import com.example.data.model.SrsGrade
import com.example.data.nlp.JapaneseTextProcessor
import com.example.ui.components.DualTranslationBlocks
import com.example.ui.components.KanjiBreakdownSection
import com.example.ui.components.PitchAccentCard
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

private enum class DeckFilter(val label: String) {
  DUE("Review Due"),
  ALL("All Cards"),
  MINED("Mined"),
}

@Composable
fun DeckScreen(
  state: ShioriUiState,
  speechState: SpeechUiState,
  onSpeakJapanese: (String, String) -> Unit,
  onToggleFurigana: () -> Unit,
  onToggleAutoGraduate: () -> Unit,
  onGradeCard: (SrsCardEntity, SrsGrade) -> Unit,
  onAddCustomCard: (
    wordSurface: String,
    readingKana: String,
    meaning: String,
    meaningBn: String,
    pitchAccent: String,
    jlptLevel: String,
    exampleSentenceJp: String,
    exampleSentenceEn: String,
    exampleSentenceBn: String,
  ) -> Unit,
  onDeleteCard: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedFilter by remember { mutableStateOf(DeckFilter.DUE) }
  var isRevealed by remember { mutableStateOf(false) }
  var showAddDialog by remember { mutableStateOf(false) }

  val currentDueCard = state.dueCards.firstOrNull()
  val minedCards = remember(state.srsCards) { state.srsCards.filter { !it.isStarter } }
  val masteredCount = remember(state.srsCards) { state.srsCards.count { it.intervalDays >= 3 } }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "SPACED REPETITION",
              style = MaterialTheme.typography.labelMedium,
              color = SakuraCrimson,
            )
            Text(
              text = "SRS Deck",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          FilledTonalButton(
            onClick = { showAddDialog = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("add_custom_card_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Add Card")
          }
        }
      }

      // Summary Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DeckMetricChip(
            label = "Due Now",
            value = state.dueCards.size.toString(),
            accent = SakuraCrimson,
            modifier = Modifier.weight(1f),
          )
          DeckMetricChip(
            label = "Total Deck",
            value = state.srsCards.size.toString(),
            accent = CyanFlow,
            modifier = Modifier.weight(1f),
          )
          DeckMetricChip(
            label = "Mastered",
            value = masteredCount.toString(),
            accent = EmeraldKnown,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Filter Switcher
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DeckFilter.entries.forEach { filter ->
            val selected = selectedFilter == filter
            val badgeCount = when (filter) {
              DeckFilter.DUE -> state.dueCards.size
              DeckFilter.ALL -> state.srsCards.size
              DeckFilter.MINED -> minedCards.size
            }
            Surface(
              onClick = {
                selectedFilter = filter
                isRevealed = false
              },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(
                width = 1.dp,
                color = if (selected) SakuraCrimson else MaterialTheme.colorScheme.outline,
              ),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("deck_filter_${filter.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "${filter.label} ($badgeCount)",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else SoftAsh,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      when (selectedFilter) {
        DeckFilter.DUE -> {
          // SRS Review Controls (Furigana toggle + Auto-Known graduation toggle)
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                onClick = onToggleFurigana,
                shape = RoundedCornerShape(12.dp),
                color = if (state.showFurigana) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                  1.dp,
                  if (state.showFurigana) CyanFlow.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("srs_toggle_furigana_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                  modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Spellcheck,
                    contentDescription = null,
                    tint = if (state.showFurigana) CyanFlow else SoftAsh,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(5.dp))
                  Text(
                    text = if (state.showFurigana) "Furigana: ON" else "Furigana: OFF",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.showFurigana) CyanFlow else SoftAsh,
                    maxLines = 1,
                  )
                }
              }

              Surface(
                onClick = onToggleAutoGraduate,
                shape = RoundedCornerShape(12.dp),
                color = if (state.autoGraduateWordToKnown) EmeraldKnownSoft else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                  1.dp,
                  if (state.autoGraduateWordToKnown) EmeraldKnown.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("srs_toggle_auto_known_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                  modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = null,
                    tint = if (state.autoGraduateWordToKnown) EmeraldKnown else SoftAsh,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(5.dp))
                  Text(
                    text = if (state.autoGraduateWordToKnown) "Auto-Known: ON" else "Auto-Known: OFF",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.autoGraduateWordToKnown) EmeraldKnown else SoftAsh,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          if (currentDueCard == null) {
            item {
              Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = EmeraldKnown,
                    modifier = Modifier.size(48.dp),
                  )
                  Spacer(Modifier.height(12.dp))
                  Text(
                    text = "All Due Cards Reviewed!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                  )
                  Spacer(Modifier.height(6.dp))
                  Text(
                    text = "You've completed ${state.todayReviews} reviews today. Tap words or sentences in Reader & Immersion to mine new cards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftAsh,
                    textAlign = TextAlign.Center,
                  )
                  Spacer(Modifier.height(16.dp))
                  FilledTonalButton(
                    onClick = { selectedFilter = DeckFilter.ALL },
                    modifier = Modifier.height(48.dp),
                  ) {
                    Text("Browse All ${state.srsCards.size} Cards")
                  }
                }
              }
            }
          } else {
            item(key = currentDueCard.id) {
              SrsReviewCard(
                card = currentDueCard,
                dueRemainingCount = state.dueCards.size,
                nextUpWord = state.dueCards.getOrNull(1)?.wordSurface,
                showFurigana = state.showFurigana,
                isRevealed = isRevealed,
                speechState = speechState,
                onSpeakJapanese = onSpeakJapanese,
                onToggleReveal = { isRevealed = !isRevealed },
                onGrade = { grade ->
                  onGradeCard(currentDueCard, grade)
                  isRevealed = false
                },
              )
            }
          }
        }

        DeckFilter.ALL, DeckFilter.MINED -> {
          val list = if (selectedFilter == DeckFilter.MINED) minedCards else state.srsCards
          if (list.isEmpty()) {
            item {
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Style,
                    contentDescription = null,
                    tint = CyanFlow,
                    modifier = Modifier.size(40.dp),
                  )
                  Spacer(Modifier.height(10.dp))
                  val emptyTitle = if (selectedFilter == DeckFilter.ALL) {
                    "Your SRS Deck Is Empty"
                  } else {
                    "No Mined Cards Yet"
                  }
                  val emptySubtitle = if (selectedFilter == DeckFilter.ALL) {
                    "Tap 'Add Card' above or mine words and sentences from Reader & Immersion to build your deck."
                  } else {
                    "Tap any word or 'Mine Sentence' button in Reader or Immersion to add mined cards here."
                  }
                  Text(
                    text = emptyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = emptySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftAsh,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(list, key = { it.id }) { card ->
              SrsBrowseRow(
                card = card,
                onSpeak = { onSpeakJapanese(card.wordSurface, JapaneseTextProcessor.kanaToRomaji(card.readingKana)) },
                onDelete = { onDeleteCard(card.id) },
              )
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddCustomCardDialog(
      onDismiss = { showAddDialog = false },
      onSave = { word, kana, meaning, meaningBn, pitch, jlpt, exJp, exEn, exBn ->
        onAddCustomCard(word, kana, meaning, meaningBn, pitch, jlpt, exJp, exEn, exBn)
        showAddDialog = false
      },
    )
  }
}

@Composable
private fun DeckMetricChip(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = accent,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = SoftAsh,
      )
    }
  }
}

@Composable
private fun SrsReviewCard(
  card: SrsCardEntity,
  dueRemainingCount: Int,
  nextUpWord: String?,
  showFurigana: Boolean,
  isRevealed: Boolean,
  speechState: SpeechUiState,
  onSpeakJapanese: (String, String) -> Unit,
  onToggleReveal: () -> Unit,
  onGrade: (SrsGrade) -> Unit,
) {
  val rotation by animateFloatAsState(
    targetValue = if (isRevealed) 180f else 0f,
    animationSpec = tween(durationMillis = 320),
    label = "srs_card_flip",
  )
  val isBackVisible = rotation > 90f
  val romaji = remember(card.readingKana) { JapaneseTextProcessor.kanaToRomaji(card.readingKana) }
  val resolvedMeaningBn = remember(card.id, card.meaningBn, card.wordSurface) {
    card.meaningBn.ifBlank { JapaneseTextProcessor.lookupMeaningBn(card.wordSurface) }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Queue Status Strip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Queue: $dueRemainingCount card${if (dueRemainingCount == 1) "" else "s"} remaining",
        style = MaterialTheme.typography.labelMedium,
        color = SoftAsh,
      )
      if (!nextUpWord.isNullOrBlank()) {
        Text(
          text = "Next: $nextUpWord",
          style = MaterialTheme.typography.labelSmall,
          color = CyanFlow,
        )
      }
    }

    // 3D Flip Card Surface
    Surface(
      onClick = onToggleReveal,
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(
        width = 1.dp,
        color = if (isBackVisible) CyanFlow.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .graphicsLayer {
          rotationY = rotation
          cameraDistance = 12f * density
        }
        .testTag("srs_flashcard_surface"),
    ) {
      if (!isBackVisible) {
        // FRONT FACE
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              val (typeLabel, typeColor) = when (card.cardType) {
                "GRAMMAR" -> "GRAMMAR" to VioletAccent
                "KANJI" -> "KANJI" to AmberLearning
                "VOCAB" -> "VOCAB" to EmeraldKnown
                "SENTENCE" -> "SENTENCE" to CyanFlow
                else -> "WORD" to SakuraCrimson
              }
              TagPill(label = typeLabel, color = typeColor)
              TagPill(label = card.jlptLevel, color = SakuraCrimson)
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              TagPill(
                label = if (card.repetitions == 0) "NEW" else "${card.intervalDays}d",
                color = SoftAsh,
              )
              FilledTonalIconButton(
                onClick = { onSpeakJapanese(card.wordSurface, romaji) },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = CyanFlowSoft,
                  contentColor = CyanFlow,
                ),
                modifier = Modifier
                  .size(48.dp)
                  .testTag("srs_front_tts_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.VolumeUp,
                  contentDescription = "Listen to Japanese pronunciation",
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          Spacer(Modifier.height(24.dp))

          if (showFurigana) {
            Text(
              text = card.readingKana,
              fontFamily = NotoSansJpFamily,
              fontSize = 18.sp,
              color = CyanFlow,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
          }

          Text(
            text = card.wordSurface,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = when {
              card.cardType == "KANJI" && card.wordSurface.length == 1 -> 64.sp
              card.wordSurface.length > 10 -> 26.sp
              else -> 40.sp
            },
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          if (card.cardType == "SENTENCE" && card.exampleSentenceJp.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
              text = card.exampleSentenceJp,
              fontFamily = NotoSansJpFamily,
              fontSize = 16.sp,
              lineHeight = 25.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }

          Spacer(Modifier.height(14.dp))
          Text(
            text = "Source: ${card.sourceContext} • Tap card to flip (EN + বাংলা)",
            style = MaterialTheme.typography.bodySmall,
            color = SoftAsh,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(16.dp))

          FilledTonalButton(
            onClick = onToggleReveal,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("reveal_answer_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Flip,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Flip Card / Show Answer", style = MaterialTheme.typography.titleMedium)
          }
        }
      } else {
        // BACK FACE (rotated 180deg so text is upright)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .graphicsLayer { rotationY = 180f }
            .padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TagPill(label = card.sourceContext, color = CyanFlow)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilledTonalIconButton(
                onClick = { onSpeakJapanese(card.wordSurface, romaji) },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = CyanFlowSoft,
                  contentColor = CyanFlow,
                ),
                modifier = Modifier
                  .size(48.dp)
                  .testTag("srs_back_tts_word_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.VolumeUp,
                  contentDescription = "Pronounce word",
                  modifier = Modifier.size(20.dp),
                )
              }
              FilledTonalIconButton(
                onClick = onToggleReveal,
                modifier = Modifier.size(48.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Flip,
                  contentDescription = "Flip back to front",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          Spacer(Modifier.height(14.dp))

          if (showFurigana) {
            Text(
              text = "${card.readingKana}  •  $romaji",
              fontFamily = NotoSansJpFamily,
              fontSize = 16.sp,
              color = CyanFlow,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = card.wordSurface,
              fontFamily = NotoSansJpFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 32.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (card.pitchAccent.isNotBlank()) {
              TagPill(label = card.pitchAccent, color = CyanFlow)
            }
          }

          Spacer(Modifier.height(12.dp))

          // Dual-Language EN + Bengali Answer Block
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              DualTranslationBlocks(
                englishText = card.meaning,
                bengaliText = resolvedMeaningBn,
              )
            }
          }

          Spacer(Modifier.height(14.dp))

          if (card.clueEn.isNotBlank() || card.clueBn.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = AmberLearningSoft,
              border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "MEMORABLE CLUE (EN + বাংলা)",
                  style = MaterialTheme.typography.labelMedium,
                  color = AmberLearning,
                )
                DualTranslationBlocks(
                  englishText = card.clueEn,
                  bengaliText = card.clueBn,
                  compact = true,
                )
              }
            }
            Spacer(Modifier.height(10.dp))
          }

          if (card.explanationEn.isNotBlank() || card.explanationBn.isNotBlank()) {
            val expTitle = if (card.cardType == "GRAMMAR") {
              "CURE DOLLY LOGICAL BREAKDOWN (EN + বাংলা)"
            } else {
              "DETAILED EXPLANATION (EN + বাংলা)"
            }
            val expAccent = if (card.cardType == "GRAMMAR") VioletAccent else CyanFlow
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = expAccent.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, expAccent.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = expTitle,
                  style = MaterialTheme.typography.labelMedium,
                  color = expAccent,
                )
                DualTranslationBlocks(
                  englishText = card.explanationEn,
                  bengaliText = card.explanationBn,
                  compact = true,
                )
              }
            }
            Spacer(Modifier.height(10.dp))
          }

          if (card.pitchAccent.isNotBlank() && card.readingKana.isNotBlank()) {
            PitchAccentCard(
              readingKana = card.readingKana,
              pitchTag = card.pitchAccent,
            )
            Spacer(Modifier.height(10.dp))
          }

          KanjiBreakdownSection(surfaceText = card.wordSurface)

          if (card.exampleSentenceJp.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "CONTEXT SENTENCE",
                style = MaterialTheme.typography.labelMedium,
                color = SoftAsh,
              )
              FilledTonalIconButton(
                onClick = { onSpeakJapanese(card.exampleSentenceJp, "") },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = CyanFlowSoft,
                  contentColor = CyanFlow,
                ),
                modifier = Modifier
                  .size(48.dp)
                  .testTag("srs_back_tts_sentence_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.VolumeUp,
                  contentDescription = "Speak context sentence",
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            Spacer(Modifier.height(6.dp))

            Text(
              text = card.exampleSentenceJp,
              fontFamily = NotoSansJpFamily,
              fontSize = 16.sp,
              lineHeight = 25.sp,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            if (card.exampleSentenceEn.isNotBlank() || card.exampleSentenceBn.isNotBlank()) {
              Spacer(Modifier.height(8.dp))
              DualTranslationBlocks(
                englishText = card.exampleSentenceEn,
                bengaliText = card.exampleSentenceBn,
                compact = true,
              )
            }
          }
        }
      }
    }

    AnimatedVisibility(visible = !speechState.fallbackMessage.isNullOrBlank()) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = AmberLearningSoft,
        border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.RecordVoiceOver,
            contentDescription = null,
            tint = AmberLearning,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = speechState.fallbackMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = AmberLearning,
          )
        }
      }
    }

    AnimatedVisibility(visible = isRevealed) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SrsGrade.entries.forEach { grade ->
          val preview = remember(card.id, card.repetitions, card.intervalDays) {
            SrsScheduler.schedule(card, grade).previewLabel
          }
          val (accent, bg) = when (grade) {
            SrsGrade.AGAIN -> SakuraCrimson to SakuraCrimsonSoft
            SrsGrade.HARD -> AmberLearning to AmberLearningSoft
            SrsGrade.GOOD -> CyanFlow to CyanFlowSoft
            SrsGrade.EASY -> EmeraldKnown to EmeraldKnownSoft
          }
          Surface(
            onClick = { onGrade(grade) },
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            modifier = Modifier
              .weight(1f)
              .height(58.dp)
              .testTag("grade_${grade.name.lowercase()}_button"),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Text(
                text = grade.label,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
              )
              Text(
                text = preview,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SrsBrowseRow(
  card: SrsCardEntity,
  onSpeak: () -> Unit,
  onDelete: () -> Unit,
) {
  val bnMeaning = remember(card.id, card.meaningBn, card.wordSurface) {
    card.meaningBn.ifBlank { JapaneseTextProcessor.lookupMeaningBn(card.wordSurface) }
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = card.wordSurface,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = card.readingKana,
            fontFamily = NotoSansJpFamily,
            fontSize = 13.sp,
            color = CyanFlow,
          )
          TagPill(label = card.jlptLevel, color = SakuraCrimson)
          TagPill(
            label = card.cardType,
            color = when (card.cardType) {
              "GRAMMAR" -> VioletAccent
              "KANJI" -> AmberLearning
              "VOCAB" -> EmeraldKnown
              "SENTENCE" -> CyanFlow
              else -> SakuraCrimson
            },
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = card.meaning,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (bnMeaning.isNotBlank()) {
          Spacer(Modifier.height(2.dp))
          Text(
            text = "বাংলা: $bnMeaning",
            fontFamily = NotoSansBengaliFamily,
            fontSize = 13.sp,
            color = EmeraldKnown,
          )
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val intervalText = if (card.repetitions == 0) "New" else "Interval: ${card.intervalDays}d"
          Text(
            text = intervalText,
            style = MaterialTheme.typography.labelMedium,
            color = if (card.intervalDays >= 3) EmeraldKnown else SoftAsh,
          )
          Text(
            text = "• ${card.sourceContext}",
            style = MaterialTheme.typography.labelMedium,
            color = if (!card.isStarter) AmberLearning else SoftAsh,
          )
        }
      }

      IconButton(
        onClick = onSpeak,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.Default.VolumeUp,
          contentDescription = "Speak ${card.wordSurface}",
          tint = CyanFlow,
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.Default.DeleteOutline,
          contentDescription = "Delete card ${card.wordSurface}",
          tint = SoftAsh,
        )
      }
    }
  }
}

@Composable
private fun AddCustomCardDialog(
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, String, String, String, String, String) -> Unit,
) {
  var word by remember { mutableStateOf("") }
  var kana by remember { mutableStateOf("") }
  var meaning by remember { mutableStateOf("") }
  var meaningBn by remember { mutableStateOf("") }
  var sentenceJp by remember { mutableStateOf("") }
  var sentenceEn by remember { mutableStateOf("") }
  var sentenceBn by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text("Add Japanese Flashcard", style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = word,
          onValueChange = { word = it },
          label = { Text("Kanji / Word (e.g. 木漏れ日)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = kana,
          onValueChange = { kana = it },
          label = { Text("Reading Kana (e.g. こもれび)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = meaning,
          onValueChange = { meaning = it },
          label = { Text("English Meaning") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = meaningBn,
          onValueChange = { meaningBn = it },
          label = { Text("Bengali Meaning (বাংলা, optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = sentenceJp,
          onValueChange = { sentenceJp = it },
          label = { Text("Example Sentence (Japanese, optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = sentenceEn,
          onValueChange = { sentenceEn = it },
          label = { Text("Example English (optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = sentenceBn,
          onValueChange = { sentenceBn = it },
          label = { Text("Example Bengali (বাংলা, optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            word,
            kana.ifBlank { word },
            meaning,
            meaningBn,
            "[0]",
            "Custom",
            sentenceJp,
            sentenceEn,
            sentenceBn,
          )
        },
        enabled = word.isNotBlank() && meaning.isNotBlank(),
      ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Save Card")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
