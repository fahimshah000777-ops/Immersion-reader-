package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ComprehensionCalculator
import com.example.data.model.ImmersionPassage
import com.example.data.model.JapaneseToken
import com.example.data.nlp.JapaneseTextProcessor
import com.example.data.sample.HikidasuNihongoData
import com.example.ui.components.AiTranslateActionButton
import com.example.ui.components.DualTranslationBlocks
import com.example.ui.components.DurableSaveStatusStrip
import com.example.ui.components.EmbeddedWebPortalSheet
import com.example.ui.components.TagPill
import com.example.ui.components.TokenizedJapaneseText
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.EmeraldKnown
import com.example.ui.theme.EmeraldKnownSoft
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SoftAsh
import com.example.ui.theme.VoidObsidian
import com.example.ui.viewmodel.ShioriUiState

private enum class ReaderSourceFilter(val label: String) {
  ALL("All"),
  HIKIDASU("Hikidasu Nihongo"),
  STORIES("Library Stories"),
  CUSTOM("Custom"),
}

@Composable
fun ReaderScreen(
  state: ShioriUiState,
  onSelectPassage: (String) -> Unit,
  onSaveCustomPassage: (title: String, rawText: String, sourceSeries: String, sourceUrl: String) -> Unit,
  onDeleteCustomPassage: (String) -> Unit,
  onToggleFurigana: () -> Unit,
  onToggleTranslation: () -> Unit,
  onToggleHighlights: () -> Unit,
  onInspectToken: (JapaneseToken, String, String, String, String) -> Unit,
  onOpenSentenceMining: (String, String, String, String, List<JapaneseToken>) -> Unit,
  onTranslateSentenceAi: (String) -> Unit,
  onCacheAllSentences: (ImmersionPassage) -> Unit,
  onTogglePassageCompleted: (ImmersionPassage) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val passage = state.activePassage
  val isCompleted = passage.id in state.completedPassageIds
  val isCustomPassage = passage.category == "Custom"
  var showPasteSheet by remember { mutableStateOf(false) }
  var selectedFilter by remember { mutableStateOf(ReaderSourceFilter.ALL) }
  var webPortalTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

  val filteredPassages = remember(state.passages, selectedFilter) {
    val list = when (selectedFilter) {
      ReaderSourceFilter.ALL -> state.passages
      ReaderSourceFilter.HIKIDASU -> state.passages.filter {
        it.sourceSeries.contains("Hikidasu", ignoreCase = true) || it.category.contains("Hikidasu", ignoreCase = true)
      }
      ReaderSourceFilter.STORIES -> state.passages.filter {
        it.category != "Custom" && !it.sourceSeries.contains("Hikidasu", ignoreCase = true)
      }
      ReaderSourceFilter.CUSTOM -> state.passages.filter { it.category == "Custom" }
    }
    list.ifEmpty { state.passages }
  }

  val comprehension = remember(passage, state.wordStatusMap) {
    ComprehensionCalculator.fromTokens(
      tokens = passage.sentences.asSequence().flatMap { it.tokens.asSequence() },
      wordStatusMap = state.wordStatusMap,
    )
  }
  val comprehensionPct = comprehension.knownPercent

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
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "栞 SHIORI READER",
              style = MaterialTheme.typography.labelMedium,
              color = SakuraCrimson,
            )
            Text(
              text = "Immersion Reading",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }

          FilledTonalButton(
            onClick = { showPasteSheet = true },
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("paste_custom_text_button"),
          ) {
            Icon(
              imageVector = Icons.Default.ContentPaste,
              contentDescription = "Paste custom Japanese text",
              modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Paste Text", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      item {
        DurableSaveStatusStrip(
          lastSavedAtEpochMs = state.lastSavedAtEpochMs,
          cachedLookupCount = state.cachedTranslations.size,
          modifier = Modifier.testTag("reader_last_saved_strip"),
        )
      }

      // Source Filter Row
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(ReaderSourceFilter.entries) { filter ->
            FilterChip(
              selected = selectedFilter == filter,
              onClick = { selectedFilter = filter },
              label = { Text(filter.label, style = MaterialTheme.typography.labelLarge) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = CyanFlow,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = SoftAsh,
              ),
              modifier = Modifier
                .height(44.dp)
                .testTag("reader_source_filter_${filter.name.lowercase()}"),
            )
          }
        }
      }

      // Passage Picker Carousel (Custom + Hikidasu + Starter Passages)
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filteredPassages, key = { it.id }) { item ->
            val selected = item.id == passage.id
            val done = item.id in state.completedPassageIds
            val isCustom = item.category == "Custom"
            FilterChip(
              selected = selected,
              onClick = { onSelectPassage(item.id) },
              label = {
                Text(
                  text = if (isCustom) "✎ ${item.titleJp}" else item.titleJp,
                  fontFamily = NotoSansJpFamily,
                  fontSize = 13.sp,
                )
              },
              leadingIcon = if (done) {
                {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Completed",
                    tint = EmeraldKnown,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else null,
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = SoftAsh,
              ),
              modifier = Modifier
                .height(46.dp)
                .testTag("passage_chip_${item.id}"),
            )
          }
        }
      }

      // Hero Banner Card
      item {
        val heroRes = if (passage.heroDrawableKey == "kyoto_cafe") {
          R.drawable.img_kyoto_cafe_1796188930493
        } else {
          R.drawable.img_tokyo_night_1796188930387
        }

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
            ) {
              Image(
                painter = painterResource(id = heroRes),
                contentDescription = passage.titleEn,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(
                        VoidObsidian.copy(alpha = 0.25f),
                        VoidObsidian.copy(alpha = 0.92f),
                      ),
                    ),
                  ),
              )

              // Top badges: Comprehension % + Delete Custom if applicable
              Row(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = VoidObsidian.copy(alpha = 0.78f),
                  border = BorderStroke(1.dp, EmeraldKnown.copy(alpha = 0.45f)),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.AutoAwesome,
                      contentDescription = null,
                      tint = EmeraldKnown,
                      modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = "$comprehensionPct% known",
                      style = MaterialTheme.typography.labelMedium,
                      color = EmeraldKnown,
                    )
                  }
                }

                if (isCustomPassage) {
                  Surface(
                    onClick = { onDeleteCustomPassage(passage.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = VoidObsidian.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, SakuraCrimson.copy(alpha = 0.55f)),
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("delete_custom_passage_button"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete custom passage",
                        tint = SakuraCrimson,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }

              Column(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(14.dp),
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TagPill(label = passage.jlptLevel, color = SakuraCrimson)
                  TagPill(label = passage.sourceSeries, color = CyanFlow)
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Outlined.Schedule,
                      contentDescription = null,
                      tint = SoftAsh,
                      modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                      text = "${passage.estimatedMinutes}m",
                      style = MaterialTheme.typography.labelMedium,
                      color = SoftAsh,
                    )
                  }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                  text = passage.titleJp,
                  fontFamily = NotoSansJpFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 22.sp,
                  color = Color.White,
                )
                Text(
                  text = passage.titleEn,
                  style = MaterialTheme.typography.bodySmall,
                  color = SoftAsh,
                )
              }
            }

            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = passage.summaryEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (passage.summaryBn.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                  text = passage.summaryBn,
                  fontFamily = NotoSansBengaliFamily,
                  fontSize = 13.sp,
                  lineHeight = 19.sp,
                  color = EmeraldKnown,
                )
              }

              if (!passage.sourceUrl.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedButton(
                    onClick = { webPortalTarget = passage.titleEn to passage.sourceUrl },
                    border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("reader_open_source_inline_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Language,
                      contentDescription = null,
                      tint = CyanFlow,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Open ${passage.sourceSeries}", color = CyanFlow)
                  }

                  IconButton(
                    onClick = {
                      if (!openExternalUrl(context, passage.sourceUrl)) {
                        onShowMessage("Unable to open browser for this URL.")
                      }
                    },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = "Open external source",
                      tint = CyanFlow,
                    )
                  }
                }
              }

              Spacer(Modifier.height(10.dp))
              LinearProgressIndicator(
                progress = { comprehension.knownPercent / 100f },
                color = EmeraldKnown,
                trackColor = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
              )
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${comprehension.knownCount} Known • ${comprehension.learningCount} Learning • ${comprehension.newCount} New",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${comprehension.totalUniqueWords} unique",
                  style = MaterialTheme.typography.labelSmall,
                  color = SoftAsh,
                )
              }
            }
          }
        }
      }

      // Global Reader Controls Toolbar
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ReaderToggleButton(
            label = "振り仮名",
            active = state.showFurigana,
            icon = Icons.Outlined.Spellcheck,
            onClick = onToggleFurigana,
            modifier = Modifier
              .weight(1f)
              .testTag("toggle_furigana_button"),
          )
          ReaderToggleButton(
            label = "EN + বাংলা",
            active = state.showTranslation,
            icon = Icons.Outlined.Translate,
            onClick = onToggleTranslation,
            modifier = Modifier
              .weight(1f)
              .testTag("toggle_translation_button"),
          )
          ReaderToggleButton(
            label = "Highlights",
            active = state.highlightKnownStatus,
            icon = Icons.Outlined.Palette,
            onClick = onToggleHighlights,
            modifier = Modifier
              .weight(1f)
              .testTag("toggle_highlights_button"),
          )
        }

        if (isCustomPassage) {
          val uncachedCount = remember(passage, state.cachedTranslations) {
            passage.sentences.count {
              "SENTENCE::${it.japanese.trim()}" !in state.cachedTranslations
            }
          }
          Spacer(Modifier.height(8.dp))
          AiTranslateActionButton(
            isTranslating = state.isBatchCaching,
            isCached = uncachedCount == 0,
            label = "Cache All Sentences EN + বাংলা ($uncachedCount)",
            onClick = { onCacheAllSentences(passage) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cache_all_passage_sentences_button"),
          )
        }
      }

      // Tokenized Sentence Cards
      items(passage.sentences, key = { it.id }) { sentence ->
        val sourceLabel = "${passage.sourceSeries} • ${passage.titleJp}"
        val isTranslating = sentence.japanese.trim() in state.translatingSentenceKeys

        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            TokenizedJapaneseText(
              tokens = sentence.tokens,
              wordStatusMap = state.wordStatusMap,
              showFurigana = state.showFurigana,
              highlightWords = state.highlightKnownStatus,
              selectedTokenId = state.inspectedWord?.token?.id,
              fontSize = 20.sp,
              onTokenClick = { token ->
                onInspectToken(
                  token,
                  sentence.japanese,
                  sentence.english,
                  sentence.bengali,
                  sourceLabel,
                )
              },
            )

            AnimatedVisibility(visible = state.showTranslation) {
              Column {
                Spacer(Modifier.height(10.dp))
                DualTranslationBlocks(
                  englishText = sentence.english,
                  bengaliText = sentence.bengali,
                )
                if (!sentence.grammarNote.isNullOrBlank()) {
                  Spacer(Modifier.height(8.dp))
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "Note: ${sentence.grammarNote}",
                      style = MaterialTheme.typography.bodySmall,
                      color = CyanFlow,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                  }
                }
              }
            }

            Spacer(Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AiTranslateActionButton(
                isTranslating = isTranslating,
                isCached = "SENTENCE::${sentence.japanese.trim()}" in state.cachedTranslations,
                onClick = { onTranslateSentenceAi(sentence.japanese) },
                modifier = Modifier.testTag("ai_translate_sentence_${sentence.id}"),
              )

              OutlinedButton(
                onClick = {
                  onOpenSentenceMining(
                    sentence.japanese,
                    sentence.english,
                    sentence.bengali,
                    sourceLabel,
                    sentence.tokens,
                  )
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("mine_sentence_${sentence.id}"),
              ) {
                Icon(
                  imageVector = Icons.Default.AddCard,
                  contentDescription = null,
                  tint = CyanFlow,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "Mine Sentence",
                  style = MaterialTheme.typography.labelLarge,
                  color = CyanFlow,
                )
              }
            }
          }
        }
      }

      // Complete Passage Action
      item {
        Button(
          onClick = { onTogglePassageCompleted(passage) },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isCompleted) EmeraldKnownSoft else MaterialTheme.colorScheme.primary,
            contentColor = if (isCompleted) EmeraldKnown else Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("complete_passage_button"),
        ) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isCompleted) {
              "Passage Completed ✓ (Tap to undo)"
            } else {
              "Mark Passage Complete (+${passage.estimatedMinutes}m)"
            },
            style = MaterialTheme.typography.titleMedium,
          )
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }

  if (showPasteSheet) {
    PasteJapaneseTextSheet(
      onDismiss = { showPasteSheet = false },
      onSubmit = { title, rawText, sourceSeries, sourceUrl ->
        onSaveCustomPassage(title, rawText, sourceSeries, sourceUrl)
        showPasteSheet = false
      },
    )
  }

  val portal = webPortalTarget
  if (portal != null) {
    EmbeddedWebPortalSheet(
      title = portal.first,
      url = portal.second,
      onOpenExternal = {
        if (!openExternalUrl(context, portal.second)) {
          onShowMessage("Unable to open browser for this URL.")
        }
      },
      onDismiss = { webPortalTarget = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasteJapaneseTextSheet(
  onDismiss: () -> Unit,
  onSubmit: (title: String, rawText: String, sourceSeries: String, sourceUrl: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val clipboardManager = LocalClipboardManager.current

  var title by remember { mutableStateOf("") }
  var sourceSeries by remember { mutableStateOf("Custom Import") }
  var sourceUrl by remember { mutableStateOf("") }
  var rawText by remember { mutableStateOf("") }

  val sentencePreviewCount = remember(rawText) {
    val cleaned = JapaneseTextProcessor.cleanSubtitleOrTranscriptText(rawText).joinToString("\n")
    JapaneseTextProcessor.splitIntoSentences(cleaned).size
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
            text = "CUSTOM READER IMPORT",
            style = MaterialTheme.typography.labelMedium,
            color = CyanFlow,
          )
          Text(
            text = "Paste Japanese Text",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close paste sheet")
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(listOf("Custom Import", "Hikidasu Nihongo", "Article / Web")) { option ->
          FilterChip(
            selected = sourceSeries == option,
            onClick = {
              sourceSeries = option
              if (option == "Hikidasu Nihongo" && sourceUrl.isBlank()) {
                sourceUrl = HikidasuNihongoData.OFFICIAL_PORTAL_URL
              }
            },
            label = { Text(option) },
            modifier = Modifier.height(44.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            val clip = clipboardManager.getText()?.text
            if (!clip.isNullOrBlank()) {
              rawText = clip
            }
          },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("paste_from_clipboard_button"),
        ) {
          Icon(
            imageVector = Icons.Default.ContentPaste,
            contentDescription = null,
            tint = CyanFlow,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Clipboard", color = CyanFlow)
        }

        OutlinedButton(
          onClick = {
            title = "春の京都散歩"
            sourceSeries = "Custom Import"
            sourceUrl = ""
            rawText = "毎朝コーヒーを飲みながら、日本語の読書を楽しみます。今日は京都の静かな街を歩いて、友達と会話の練習をしました。桜の香りがとても綺麗でした。"
          },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("fill_sample_japanese_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.AutoFixHigh,
            contentDescription = null,
            tint = SakuraCrimson,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Try Sample", color = SakuraCrimson)
        }
      }

      OutlinedButton(
        onClick = {
          title = "オノマトペで気持ち"
          sourceSeries = "Hikidasu Nihongo"
          sourceUrl = HikidasuNihongoData.OFFICIAL_PORTAL_URL
          rawText = "新しい挑戦の前は、少しどきどきしますよね。でも、みんなの優しい笑顔を見たら、ほっとしました。毎日がわくわくする発見でいっぱいです。"
        },
        border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("fill_hikidasu_reader_sample_button"),
      ) {
        Text("Load Hikidasu Nihongo Sample Text", color = CyanFlow)
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Title (optional, e.g. 朝の散歩)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_passage_title_input"),
      )

      OutlinedTextField(
        value = sourceUrl,
        onValueChange = { sourceUrl = it },
        label = { Text("Source URL (optional, https://...)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_passage_url_input"),
      )

      OutlinedTextField(
        value = rawText,
        onValueChange = { rawText = it },
        label = { Text("Japanese text (articles, lyrics, transcripts)") },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_passage_body_input"),
      )

      Text(
        text = if (rawText.isBlank()) {
          "Text will be automatically segmented into clickable word tokens with Romaji, TTS audio, AI EN + বাংলা translation, and SRS mining."
        } else {
          "Ready to tokenize: ${rawText.trim().length} characters • $sentencePreviewCount sentence(s)"
        },
        style = MaterialTheme.typography.bodySmall,
        color = SoftAsh,
      )

      Button(
        onClick = { onSubmit(title, rawText, sourceSeries, sourceUrl) },
        enabled = rawText.isNotBlank(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("import_custom_passage_button"),
      ) {
        Text("Tokenize & Open in Reader", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}

@Composable
private fun ReaderToggleButton(
  label: String,
  active: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(
      width = 1.dp,
      color = if (active) CyanFlow.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
    ),
    modifier = modifier.height(48.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (active) CyanFlow else SoftAsh,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (active) CyanFlow else SoftAsh,
        maxLines = 1,
      )
    }
  }
}
