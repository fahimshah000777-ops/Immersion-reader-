package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.SpeechUiState
import com.example.data.model.JapaneseToken
import com.example.data.model.WordStatus
import com.example.data.nlp.JapaneseTextProcessor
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordInspectorSheet(
  token: JapaneseToken,
  contextSentenceJp: String,
  contextSentenceEn: String,
  contextSentenceBn: String,
  sourceContext: String,
  currentStatus: WordStatus,
  isAlreadyInDeck: Boolean,
  isAiLoading: Boolean,
  isFromCache: Boolean,
  aiStatusNote: String?,
  speechState: SpeechUiState,
  onSpeakWord: (String, String) -> Unit,
  onSpeakSentence: (String) -> Unit,
  onAiEnrichWord: () -> Unit,
  onStatusChange: (WordStatus) -> Unit,
  onCreateWordCard: () -> Unit,
  onMineFullSentence: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val romaji = remember(token.reading) {
    JapaneseTextProcessor.kanaToRomaji(token.reading).ifBlank { token.reading }
  }
  val isKnown = currentStatus == WordStatus.KNOWN

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
    ) {
      // Top Word Header: Surface, Kana, Romaji, Pitch, Close
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = token.reading,
              fontFamily = NotoSansJpFamily,
              fontSize = 15.sp,
              color = CyanFlow,
            )
            Text(
              text = "• $romaji",
              style = MaterialTheme.typography.labelMedium,
              color = SoftAsh,
            )
            if (token.pitchAccent.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = CyanFlowSoft,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.GraphicEq,
                    contentDescription = "Pitch accent",
                    tint = CyanFlow,
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(Modifier.width(3.dp))
                  Text(
                    text = token.pitchAccent,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanFlow,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(4.dp))

          Text(
            text = token.surface,
            fontFamily = NotoSansJpFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (token.surface != token.baseForm) {
            Text(
              text = "Dictionary form: ${token.baseForm}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .testTag("close_inspector_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close word inspector",
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      // Part of speech & JLPT tags + Pronunciation Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TagPill(label = token.partOfSpeech, color = CyanFlow)
          if (token.jlptLevel.isNotBlank()) {
            TagPill(label = token.jlptLevel, color = MaterialTheme.colorScheme.primary)
          }
        }

        OutlinedButton(
          onClick = { onSpeakWord(token.surface, romaji) },
          border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.6f)),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("pronounce_word_button"),
        ) {
          Icon(
            imageVector = Icons.Default.VolumeUp,
            contentDescription = "Pronounce word in Japanese",
            tint = CyanFlow,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (speechState.isSpeaking) "Speaking..." else "Listen (ja-JP)",
            style = MaterialTheme.typography.labelLarge,
            color = CyanFlow,
          )
        }
      }

      AnimatedVisibility(visible = !speechState.fallbackMessage.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = AmberLearningSoft,
          border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.45f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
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

      Spacer(Modifier.height(14.dp))

      // Dual-Language Definitions Card (English + Bengali)
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "MEANINGS (EN + বাংলা)",
                style = MaterialTheme.typography.labelMedium,
                color = CyanFlow,
              )
              if (isFromCache) {
                TagPill(label = "Offline Cache ✓", color = EmeraldKnown)
              }
            }
            OutlinedButton(
              onClick = onAiEnrichWord,
              enabled = !isAiLoading,
              border = BorderStroke(1.dp, AmberLearning.copy(alpha = 0.55f)),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("ai_enrich_word_button"),
            ) {
              if (isAiLoading) {
                CircularProgressIndicator(
                  color = AmberLearning,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("AI Lookup…", style = MaterialTheme.typography.labelLarge, color = AmberLearning)
              } else {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = "Lookup English and Bengali definition with AI",
                  tint = AmberLearning,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text("AI EN + বাংলা", style = MaterialTheme.typography.labelLarge, color = AmberLearning)
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "ENGLISH",
              style = MaterialTheme.typography.labelSmall,
              color = CyanFlow,
            )
            Text(
              text = token.meaning,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldKnownSoft,
            border = BorderStroke(1.dp, EmeraldKnown.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = "বাংলা (BENGALI)",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldKnown,
              )
              Text(
                text = token.meaningBn.ifBlank {
                  "বাংলা অর্থ দেখতে 'AI EN + বাংলা' বাটনে ট্যাপ করুন।"
                },
                fontFamily = NotoSansBengaliFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          if (!aiStatusNote.isNullOrBlank()) {
            Text(
              text = aiStatusNote,
              style = MaterialTheme.typography.labelSmall,
              color = SoftAsh,
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Visual Pitch Accent Pattern & Kanji Breakdown
      if (token.pitchAccent.isNotBlank()) {
        PitchAccentCard(
          readingKana = token.reading,
          pitchTag = token.pitchAccent,
        )
        Spacer(Modifier.height(10.dp))
      }

      KanjiBreakdownSection(surfaceText = token.surface)
      Spacer(Modifier.height(10.dp))

      // Example Usage / Context Sentence Card (Japanese + EN + বাংলা)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "EXAMPLE / CONTEXT SENTENCE",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalIconButton(
              onClick = { onSpeakSentence(contextSentenceJp) },
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = CyanFlowSoft,
                contentColor = CyanFlow,
              ),
              modifier = Modifier
                .size(48.dp)
                .testTag("pronounce_sentence_button"),
            ) {
              Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = "Speak context sentence",
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = contextSentenceJp,
            fontFamily = NotoSansJpFamily,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(8.dp))
          DualTranslationBlocks(
            englishText = contextSentenceEn,
            bengaliText = contextSentenceBn,
            compact = true,
          )
        }
      }

      Spacer(Modifier.height(16.dp))

      // Mark as Known Toggle Row + Familiarity Selector
      Surface(
        onClick = {
          onStatusChange(if (isKnown) WordStatus.LEARNING else WordStatus.KNOWN)
        },
        shape = RoundedCornerShape(14.dp),
        color = if (isKnown) EmeraldKnownSoft else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
          width = 1.dp,
          color = if (isKnown) EmeraldKnown else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("mark_as_known_toggle"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Mark as Known",
              style = MaterialTheme.typography.titleMedium,
              color = if (isKnown) EmeraldKnown else MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (isKnown) "Tracked as known vocabulary" else "Toggle on when you recognize this word",
              style = MaterialTheme.typography.bodySmall,
              color = SoftAsh,
            )
          }
          Switch(
            checked = isKnown,
            onCheckedChange = { checked ->
              onStatusChange(if (checked) WordStatus.KNOWN else WordStatus.LEARNING)
            },
            colors = SwitchDefaults.colors(
              checkedThumbColor = EmeraldKnown,
              checkedTrackColor = EmeraldKnownSoft,
            ),
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WordStatus.entries.forEach { status ->
          val selected = currentStatus == status
          val (accent, bg) = when (status) {
            WordStatus.UNKNOWN -> SakuraCrimson to SakuraCrimsonSoft
            WordStatus.LEARNING -> AmberLearning to AmberLearningSoft
            WordStatus.KNOWN -> EmeraldKnown to EmeraldKnownSoft
          }
          Surface(
            onClick = { onStatusChange(status) },
            shape = RoundedCornerShape(12.dp),
            color = if (selected) bg else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) accent else MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("status_${status.name.lowercase()}_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = status.label(),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(16.dp))

      // Create Word Flashcard + Mine Full Sentence Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onCreateWordCard,
          enabled = !isAlreadyInDeck,
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = EmeraldKnownSoft,
            disabledContentColor = EmeraldKnown,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .testTag("create_flashcard_button"),
        ) {
          Icon(
            imageVector = if (isAlreadyInDeck) Icons.Default.CheckCircle else Icons.Default.AddCard,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isAlreadyInDeck) "In SRS Deck" else "Word Card",
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onMineFullSentence,
          border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.7f)),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .testTag("mine_full_sentence_button"),
        ) {
          Icon(
            imageVector = Icons.Default.AddCard,
            contentDescription = null,
            tint = CyanFlow,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Mine Sentence",
            style = MaterialTheme.typography.labelLarge,
            color = CyanFlow,
          )
        }
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Source: $sourceContext",
        style = MaterialTheme.typography.labelSmall,
        color = SoftAsh,
      )
    }
  }
}

@Composable
fun TagPill(
  label: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = color.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.32f)),
    modifier = modifier,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = color,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}
