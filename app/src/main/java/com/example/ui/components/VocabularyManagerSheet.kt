package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.JapaneseToken
import com.example.data.model.WordStatus
import com.example.data.nlp.JapaneseTextProcessor
import com.example.ui.theme.AmberLearning
import com.example.ui.theme.AmberLearningSoft
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.EmeraldKnown
import com.example.ui.theme.EmeraldKnownSoft
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SakuraCrimsonSoft
import com.example.ui.theme.SoftAsh

private enum class VocabFilter(val label: String) {
  ALL("All"),
  KNOWN("Known"),
  LEARNING("Learning"),
  NEW("New"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyManagerSheet(
  vocabulary: List<JapaneseToken>,
  wordStatusMap: Map<String, WordStatus>,
  onUpdateStatus: (wordKey: String, surface: String, status: WordStatus) -> Unit,
  onResetStatuses: (clearAllToNew: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf(VocabFilter.ALL) }
  var showResetDialog by remember { mutableStateOf(false) }

  val filteredList = remember(vocabulary, wordStatusMap, query, selectedFilter) {
    val q = query.trim().lowercase()
    vocabulary.filter { token ->
      val status = wordStatusMap[token.baseForm] ?: WordStatus.UNKNOWN
      val matchesFilter = when (selectedFilter) {
        VocabFilter.ALL -> true
        VocabFilter.KNOWN -> status == WordStatus.KNOWN
        VocabFilter.LEARNING -> status == WordStatus.LEARNING
        VocabFilter.NEW -> status == WordStatus.UNKNOWN
      }
      val matchesQuery = q.isEmpty() ||
        token.baseForm.lowercase().contains(q) ||
        token.reading.lowercase().contains(q) ||
        token.meaning.lowercase().contains(q) ||
        token.meaningBn.lowercase().contains(q) ||
        JapaneseTextProcessor.kanaToRomaji(token.reading).contains(q)
      matchesFilter && matchesQuery
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.88f)
        .navigationBarsPadding()
        .padding(horizontal = 18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "VOCABULARY TRACKER",
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldKnown,
          )
          Text(
            text = "Manage Known Words (${vocabulary.size})",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close vocabulary manager")
        }
      }

      Spacer(Modifier.height(10.dp))

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        leadingIcon = {
          Icon(Icons.Default.Search, contentDescription = null, tint = SoftAsh)
        },
        placeholder = { Text("Search kanji, kana, romaji, or meaning...") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("vocab_search_input"),
      )

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        VocabFilter.entries.forEach { filter ->
          val selected = selectedFilter == filter
          Surface(
            onClick = { selectedFilter = filter },
            shape = RoundedCornerShape(10.dp),
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
              width = 1.dp,
              color = if (selected) CyanFlow else MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("vocab_filter_${filter.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = filter.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) CyanFlow else SoftAsh,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (filteredList.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Search,
                  contentDescription = null,
                  tint = CyanFlow,
                  modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                  text = "No Matching Words",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "Try a different kanji, kana, romaji query, or switch status filter.",
                  style = MaterialTheme.typography.bodySmall,
                  color = SoftAsh,
                )
              }
            }
          }
        } else {
          items(filteredList, key = { it.baseForm }) { token ->
            val status = wordStatusMap[token.baseForm] ?: WordStatus.UNKNOWN
            val romaji = remember(token.reading) { JapaneseTextProcessor.kanaToRomaji(token.reading) }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = token.baseForm,
                        fontFamily = NotoSansJpFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = "${token.reading} ($romaji)",
                        fontFamily = NotoSansJpFamily,
                        fontSize = 12.sp,
                        color = CyanFlow,
                      )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                      text = token.meaning,
                      style = MaterialTheme.typography.bodySmall,
                      color = SoftAsh,
                    )
                    if (token.meaningBn.isNotBlank()) {
                      Text(
                        text = "বাংলা: ${token.meaningBn}",
                        fontFamily = NotoSansBengaliFamily,
                        fontSize = 12.sp,
                        color = EmeraldKnown,
                      )
                    }
                  }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  WordStatus.entries.forEach { option ->
                    val active = status == option
                    val (accent, bg) = when (option) {
                      WordStatus.UNKNOWN -> SakuraCrimson to SakuraCrimsonSoft
                      WordStatus.LEARNING -> AmberLearning to AmberLearningSoft
                      WordStatus.KNOWN -> EmeraldKnown to EmeraldKnownSoft
                    }
                    Surface(
                      onClick = { onUpdateStatus(token.baseForm, token.surface, option) },
                      shape = RoundedCornerShape(8.dp),
                      color = if (active) bg else MaterialTheme.colorScheme.surface,
                      border = BorderStroke(
                        width = 1.dp,
                        color = if (active) accent else MaterialTheme.colorScheme.outline,
                      ),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                          text = option.label(),
                          style = MaterialTheme.typography.labelLarge,
                          color = if (active) accent else SoftAsh,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      OutlinedButton(
        onClick = { showResetDialog = true },
        border = BorderStroke(1.dp, SakuraCrimson.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_reset_word_statuses_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.RestartAlt,
          contentDescription = null,
          tint = SakuraCrimson,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "Reset / Clear Word Statuses",
          color = SakuraCrimson,
          style = MaterialTheme.typography.labelLarge,
        )
      }
      Spacer(Modifier.height(12.dp))
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Adjust All Word Statuses") },
      text = {
        Text("Restore the starter word familiarity baseline or mark every word as New to start fresh.")
      },
      confirmButton = {
        Button(
          onClick = {
            onResetStatuses(true)
            showResetDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = SakuraCrimson),
        ) {
          Text("Mark All New")
        }
      },
      dismissButton = {
        Row {
          TextButton(
            onClick = {
              onResetStatuses(false)
              showResetDialog = false
            },
          ) {
            Text("Starter Baseline", color = CyanFlow)
          }
          TextButton(onClick = { showResetDialog = false }) {
            Text("Cancel")
          }
        }
      },
    )
  }
}
