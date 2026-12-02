package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ShioriRepository
import com.example.data.model.JlptLevel
import com.example.data.model.WordStatus
import com.example.ui.components.TagPill
import com.example.ui.components.VocabularyManagerSheet
import com.example.ui.components.formatLastSavedLabel
import com.example.ui.theme.AmberLearning
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.EmeraldKnown
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SoftAsh
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.ShioriUiState

@Composable
fun StatsScreen(
  state: ShioriUiState,
  onSetWordStatus: (wordKey: String, surface: String, status: WordStatus) -> Unit,
  onResetWordStatuses: (clearAllToNew: Boolean) -> Unit,
  onExportBackup: (Uri) -> Unit,
  onImportBackup: (Uri) -> Unit,
  onRestoreMirrorSnapshot: () -> Unit,
  onResetStarterData: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showResetConfirm by remember { mutableStateOf(false) }
  var showVocabManager by remember { mutableStateOf(false) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      onExportBackup(uri)
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onImportBackup(uri)
    }
  }

  val knownCount = state.totalKnownWords
  val learningCount = state.totalLearningWords
  val newCount = state.totalNewWords
  val totalLibraryVocab = (knownCount + learningCount + newCount).coerceAtLeast(1)
  val libraryKnownPct = ((knownCount.toFloat() / totalLibraryVocab) * 100f).toInt().coerceIn(0, 100)

  val goalProgress = (state.todayReviews.toFloat() / state.dailyGoalReviews.coerceAtLeast(1)).coerceIn(0f, 1f)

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
        Column {
          Text(
            text = "PROGRESS ANALYTICS",
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldKnown,
          )
          Text(
            text = "Immersion Stats",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      // Total Known Words & Vocabulary Mastery Card
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "TOTAL KNOWN WORDS",
                  style = MaterialTheme.typography.labelMedium,
                  color = EmeraldKnown,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                  verticalAlignment = Alignment.Bottom,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "$knownCount",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "($libraryKnownPct% of library)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftAsh,
                    modifier = Modifier.padding(bottom = 3.dp),
                  )
                }
              }

              FilledTonalButton(
                onClick = { showVocabManager = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("manage_vocabulary_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.ManageSearch,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text("Manage Words")
              }
            }

            Spacer(Modifier.height(14.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.outline),
            ) {
              if (knownCount > 0) {
                Box(
                  modifier = Modifier
                    .weight(knownCount.toFloat() / totalLibraryVocab)
                    .height(12.dp)
                    .background(EmeraldKnown),
                )
              }
              if (learningCount > 0) {
                Box(
                  modifier = Modifier
                    .weight(learningCount.toFloat() / totalLibraryVocab)
                    .height(12.dp)
                    .background(AmberLearning),
                )
              }
              if (newCount > 0) {
                Box(
                  modifier = Modifier
                    .weight(newCount.toFloat() / totalLibraryVocab)
                    .height(12.dp)
                    .background(SakuraCrimson),
                )
              }
            }

            Spacer(Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              LegendLabel("Known ($knownCount)", EmeraldKnown)
              LegendLabel("Learning ($learningCount)", AmberLearning)
              LegendLabel("New ($newCount)", SakuraCrimson)
            }
          }
        }
      }

      // JLPT N5-N1 Study Progress Card
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "JLPT STUDY PATH",
                  style = MaterialTheme.typography.labelMedium,
                  color = VioletAccent,
                )
                Text(
                  text = "N5–N1 Curriculum Mastery",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              TagPill(
                label = "${state.studyProgressMap.size} studied",
                color = VioletAccent,
              )
            }

            JlptLevel.entries.forEach { level ->
              val ids = (
                state.grammarLessons.filter { it.jlptLevel == level }.map { it.id } +
                  state.kanjiLessons.filter { it.jlptLevel == level }.map { it.id } +
                  state.vocabLessons.filter { it.jlptLevel == level }.map { it.id }
                )
              val studied = ids.count { state.studyProgressMap.containsKey(it) }
              val pct = if (ids.isEmpty()) 0f else (studied.toFloat() / ids.size).coerceIn(0f, 1f)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${level.code} • ${level.subtitleEn}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "$studied / ${ids.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanFlow,
                  )
                }
                LinearProgressIndicator(
                  progress = { pct },
                  color = VioletAccent,
                  trackColor = MaterialTheme.colorScheme.outline,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                )
              }
            }
          }
        }
      }

      // Daily Goal + Streak Card
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Daily SRS Goal",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${state.todayReviews} / ${state.dailyGoalReviews} reviews completed today",
                  style = MaterialTheme.typography.bodySmall,
                  color = SoftAsh,
                )
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = "Study streak",
                    tint = SakuraCrimson,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "${state.streakDays}d Streak",
                    style = MaterialTheme.typography.labelLarge,
                    color = SakuraCrimson,
                  )
                }
              }
            }

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
              progress = { goalProgress },
              color = SakuraCrimson,
              trackColor = MaterialTheme.colorScheme.outline,
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            )

            Spacer(Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MiniStatBox(
                label = "Immersed",
                value = "${state.totalImmersionMinutes}m",
                color = CyanFlow,
                modifier = Modifier.weight(1f),
              )
              MiniStatBox(
                label = "Mined Today",
                value = "${state.todayMined}",
                color = AmberLearning,
                modifier = Modifier.weight(1f),
              )
              MiniStatBox(
                label = "Done",
                value = "${state.completedPassageIds.size + state.watchedEpisodeIds.size}",
                color = EmeraldKnown,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Recorded Activity Chart
      item {
        val entries = state.dailyActivity.takeLast(7)
        val maxVal = (entries.maxOfOrNull { it.reviewsCompleted + it.wordsMined } ?: 5).coerceAtLeast(5)

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Recent Study Activity",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Reviews + words mined per session",
                  style = MaterialTheme.typography.bodySmall,
                  color = SoftAsh,
                )
              }
              Icon(
                imageVector = Icons.Outlined.AutoStories,
                contentDescription = null,
                tint = CyanFlow,
              )
            }

            Spacer(Modifier.height(16.dp))

            val barColor = CyanFlow
            val minedColor = SakuraCrimson
            val gridColor = MaterialTheme.colorScheme.outline

            Canvas(
              modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            ) {
              drawLine(
                color = gridColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 2f,
              )
              drawLine(
                color = gridColor.copy(alpha = 0.5f),
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1.5f,
              )

              val count = entries.size.coerceAtLeast(1)
              val slotWidth = size.width / count.coerceAtLeast(5)
              val barWidth = (slotWidth * 0.42f).coerceAtMost(42f)

              entries.forEachIndexed { index, item ->
                val total = item.reviewsCompleted + item.wordsMined
                val barHeight = ((total.toFloat() / maxVal) * (size.height - 12f)).coerceAtLeast(
                  if (total > 0) 12f else 4f,
                )
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                val y = size.height - barHeight

                drawRoundRect(
                  color = if (total > 0) barColor else gridColor,
                  topLeft = Offset(x, y),
                  size = Size(barWidth, barHeight),
                  cornerRadius = CornerRadius(10f, 10f),
                )

                if (item.wordsMined > 0) {
                  val minedH = ((item.wordsMined.toFloat() / maxVal) * (size.height - 12f))
                    .coerceAtMost(barHeight)
                  drawRoundRect(
                    color = minedColor,
                    topLeft = Offset(x, size.height - minedH),
                    size = Size(barWidth, minedH),
                    cornerRadius = CornerRadius(10f, 10f),
                  )
                }
              }
            }

            Spacer(Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              LegendLabel("Reviews (${state.todayReviews})", CyanFlow)
              LegendLabel("Words Mined (${state.todayMined})", SakuraCrimson)
            }
          }
        }
      }

      // Durable Dual-Storage Persistence & JSON Backup / Restore
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, EmeraldKnown.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.Storage,
                  contentDescription = null,
                  tint = EmeraldKnown,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Durable Backup & Sync",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              TagPill(
                label = formatLastSavedLabel(state.lastSavedAtEpochMs),
                color = EmeraldKnown,
                modifier = Modifier.testTag("last_saved_indicator"),
              )
            }

            Spacer(Modifier.height(8.dp))
            Text(
              text = "Dual-layer local persistence active (Room SQLite + Atomic Mirror Snapshot): ${state.srsCards.size} SRS cards • ${state.wordStatusMap.size} tracked words • ${state.studyProgressMap.size} JLPT lessons • ${state.cachedTranslations.size} cached EN+বাংলা lookups.",
              style = MaterialTheme.typography.bodySmall,
              color = SoftAsh,
            )

            Spacer(Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  val dateTag = ShioriRepository.currentDateIso().replace("-", "")
                  exportLauncher.launch("shiori_backup_$dateTag.json")
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("export_backup_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Download,
                  contentDescription = null,
                  modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Export JSON", style = MaterialTheme.typography.labelLarge)
              }

              FilledTonalButton(
                onClick = {
                  importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("import_backup_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.UploadFile,
                  contentDescription = null,
                  modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Import JSON", style = MaterialTheme.typography.labelLarge)
              }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
              onClick = onRestoreMirrorSnapshot,
              border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.5f)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("restore_mirror_snapshot_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Restore,
                contentDescription = null,
                tint = CyanFlow,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Recover from Mirror Snapshot",
                color = CyanFlow,
                style = MaterialTheme.typography.labelLarge,
              )
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
              onClick = { showResetConfirm = true },
              border = BorderStroke(1.dp, SakuraCrimson.copy(alpha = 0.5f)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_starter_data_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.RestartAlt,
                contentDescription = null,
                tint = SakuraCrimson,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Reset Starter Japanese Dataset",
                color = SakuraCrimson,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }

  if (showVocabManager) {
    VocabularyManagerSheet(
      vocabulary = state.trackedVocabulary,
      wordStatusMap = state.wordStatusMap,
      onUpdateStatus = onSetWordStatus,
      onResetStatuses = onResetWordStatuses,
      onDismiss = { showVocabManager = false },
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Reset Starter Dataset?") },
      text = {
        Text("This restores the initial SRS cards, starter word statuses, and removes custom pasted passages & scripts.")
      },
      confirmButton = {
        Button(
          onClick = {
            onResetStarterData()
            showResetConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = SakuraCrimson),
        ) {
          Text("Reset")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun MiniStatBox(
  label: String,
  value: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
      Text(text = value, style = MaterialTheme.typography.titleLarge, color = color)
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = SoftAsh)
    }
  }
}

@Composable
private fun LegendLabel(text: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(color),
    )
    Spacer(Modifier.width(6.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = SoftAsh,
    )
  }
}
