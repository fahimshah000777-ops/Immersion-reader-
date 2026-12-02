package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.nlp.JapaneseTextProcessor
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SoftAsh
import com.example.ui.viewmodel.SentenceMiningDraft

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SentenceMiningSheet(
  draft: SentenceMiningDraft,
  onMineSentence: (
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
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val candidateTokens = remember(draft) {
    draft.tokens
      .filter { !it.isPunctuation && it.partOfSpeech != "Particle" && it.partOfSpeech != "Copula" }
      .distinctBy { it.baseForm }
  }
  val defaultToken = candidateTokens.firstOrNull()

  var selectedWord by remember(draft) { mutableStateOf(defaultToken?.baseForm ?: "") }
  var reading by remember(draft) { mutableStateOf(defaultToken?.reading ?: "") }
  var meaning by remember(draft) { mutableStateOf(defaultToken?.meaning ?: "") }
  var meaningBn by remember(draft) {
    mutableStateOf(
      defaultToken?.meaningBn?.ifBlank { null }
        ?: defaultToken?.let { JapaneseTextProcessor.lookupMeaningBn(it.baseForm, it.surface) }.orEmpty(),
    )
  }
  var pitchAccent by remember(draft) { mutableStateOf(defaultToken?.pitchAccent ?: "[0]") }
  var jlptLevel by remember(draft) { mutableStateOf(defaultToken?.jlptLevel ?: "N4") }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "SENTENCE MINING",
            style = MaterialTheme.typography.labelMedium,
            color = SakuraCrimson,
          )
          Text(
            text = "Mine Full Sentence Card",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close sentence mining")
        }
      }

      // Source Context + Sentence Preview (Japanese + EN + বাংলা)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          TagPill(label = draft.sourceContext, color = CyanFlow)
          Spacer(Modifier.height(8.dp))
          Text(
            text = draft.sentenceJp,
            fontFamily = NotoSansJpFamily,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(8.dp))
          DualTranslationBlocks(
            englishText = draft.sentenceEn,
            bengaliText = draft.sentenceBn,
            compact = true,
          )
        }
      }

      if (candidateTokens.isNotEmpty()) {
        Text(
          text = "Select Target Word in Sentence",
          style = MaterialTheme.typography.labelLarge,
          color = SoftAsh,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          candidateTokens.forEach { token ->
            val selected = token.baseForm == selectedWord
            FilterChip(
              selected = selected,
              onClick = {
                selectedWord = token.baseForm
                reading = token.reading
                meaning = token.meaning
                meaningBn = token.meaningBn.ifBlank {
                  JapaneseTextProcessor.lookupMeaningBn(token.baseForm, token.surface)
                }
                pitchAccent = token.pitchAccent
                jlptLevel = token.jlptLevel
              },
              label = {
                Text(
                  text = token.baseForm,
                  fontFamily = NotoSansJpFamily,
                  fontSize = 13.sp,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            )
          }
        }
      }

      OutlinedTextField(
        value = selectedWord,
        onValueChange = { selectedWord = it },
        label = { Text("Target Word") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = reading,
        onValueChange = { reading = it },
        label = { Text("Reading (Kana)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = meaning,
        onValueChange = { meaning = it },
        label = { Text("Target Meaning (English)") },
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = meaningBn,
        onValueChange = { meaningBn = it },
        label = { Text("Target Meaning (বাংলা / Bengali)") },
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = {
          onMineSentence(
            selectedWord.ifBlank { draft.sentenceJp.take(10) },
            reading.ifBlank { selectedWord },
            meaning.ifBlank { draft.sentenceEn },
            meaningBn.ifBlank { draft.sentenceBn },
            pitchAccent,
            jlptLevel,
            draft.sentenceJp,
            draft.sentenceEn,
            draft.sentenceBn,
            draft.sourceContext,
          )
        },
        enabled = selectedWord.isNotBlank(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("confirm_mine_sentence_button"),
      ) {
        Icon(Icons.Default.AddCard, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Mine Sentence to SRS Deck", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}
