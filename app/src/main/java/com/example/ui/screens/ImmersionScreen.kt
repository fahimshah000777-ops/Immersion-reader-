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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.audio.SpeechUiState
import com.example.data.model.ComprehensionCalculator
import com.example.data.model.DialogueEpisode
import com.example.data.model.HikidasuSegmentPreset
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
import com.example.ui.theme.AmberLearning
import com.example.ui.theme.AmberLearningSoft
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.CyanFlowSoft
import com.example.ui.theme.EmeraldKnown
import com.example.ui.theme.EmeraldKnownSoft
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SoftAsh
import com.example.ui.theme.VoidObsidian
import com.example.ui.viewmodel.ShioriUiState
import kotlinx.coroutines.delay

private enum class ImmersionSourceFilter(val label: String) {
  ALL("All Sources"),
  HIKIDASU("Hikidasu Nihongo"),
  ANIME_DRAMA("Anime & Travel"),
  CUSTOM("Custom"),
}

@Composable
fun ImmersionScreen(
  state: ShioriUiState,
  speechState: SpeechUiState,
  onSelectEpisode: (String) -> Unit,
  onLoadHikidasuPreset: (HikidasuSegmentPreset) -> Unit,
  onSaveCustomEpisode: (title: String, rawScript: String, sourceSeries: String, sourceUrl: String) -> Unit,
  onDeleteCustomEpisode: (String) -> Unit,
  onToggleEpisodeWatched: (DialogueEpisode) -> Unit,
  onToggleHideSubs: () -> Unit,
  onToggleHighlights: () -> Unit,
  onSpeakJapanese: (String, String) -> Unit,
  onInspectToken: (JapaneseToken, String, String, String, String) -> Unit,
  onOpenSentenceMining: (String, String, String, String, List<JapaneseToken>) -> Unit,
  onTranslateSentenceAi: (String) -> Unit,
  onCacheAllLines: (DialogueEpisode) -> Unit,
  onLogImmersionMinutes: (Int) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val episode = state.activeEpisode
  val isWatched = episode.id in state.watchedEpisodeIds
  var activeLineIndex by remember(episode.id) { mutableIntStateOf(0) }
  var isPlaying by remember(episode.id) { mutableStateOf(false) }
  var selectedFilter by remember { mutableStateOf(ImmersionSourceFilter.ALL) }
  var showAddEpisodeSheet by remember { mutableStateOf(false) }
  var webPortalTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

  val filteredEpisodes = remember(state.episodes, selectedFilter, episode.id) {
    val list = when (selectedFilter) {
      ImmersionSourceFilter.ALL -> state.episodes
      ImmersionSourceFilter.HIKIDASU -> state.episodes.filter {
        it.sourceSeries.contains("Hikidasu", ignoreCase = true)
      }
      ImmersionSourceFilter.ANIME_DRAMA -> state.episodes.filter {
        !it.isCustom && !it.sourceSeries.contains("Hikidasu", ignoreCase = true)
      }
      ImmersionSourceFilter.CUSTOM -> state.episodes.filter { it.isCustom }
    }
    list.ifEmpty { state.episodes }
  }

  val comprehension = remember(episode, state.wordStatusMap) {
    ComprehensionCalculator.fromTokens(
      tokens = episode.lines.asSequence().flatMap { it.tokens.asSequence() },
      wordStatusMap = state.wordStatusMap,
    )
  }

  val safeIndex = activeLineIndex.coerceIn(0, (episode.lines.size - 1).coerceAtLeast(0))
  val activeLine = episode.lines.getOrNull(safeIndex)

  LaunchedEffect(isPlaying, safeIndex, episode.id) {
    if (isPlaying && activeLine != null) {
      onSpeakJapanese(activeLine.japanese, "")
      delay(activeLine.durationMs)
      if (safeIndex < episode.lines.lastIndex) {
        activeLineIndex = safeIndex + 1
      } else {
        isPlaying = false
      }
    }
  }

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
              text = "MULTI-SOURCE IMMERSION",
              style = MaterialTheme.typography.labelMedium,
              color = CyanFlow,
            )
            Text(
              text = "Video & Dialogue Hub",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(
              onClick = { showAddEpisodeSheet = true },
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("add_custom_episode_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add custom script or video URL",
                modifier = Modifier.size(17.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("Add", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
              onClick = { onLogImmersionMinutes(5) },
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("log_immersion_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = null,
                tint = EmeraldKnown,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "+5m",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldKnown,
              )
            }
          }
        }
      }

      item {
        DurableSaveStatusStrip(
          lastSavedAtEpochMs = state.lastSavedAtEpochMs,
          cachedLookupCount = state.cachedTranslations.size,
          modifier = Modifier.testTag("immersion_last_saved_strip"),
        )
      }

      // Dedicated Hikidasu Nihongo Featured Hub
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.4f)),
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
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  TagPill(label = "FEATURED", color = SakuraCrimson)
                  TagPill(label = "JPF Official", color = CyanFlow)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                  text = "ひきだすにほんご • Hikidasu Nihongo",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Learn real workplace Japanese, onomatopoeia & culture • বাস্তব জাপানি কথোপকথন ও সংস্কৃতি",
                  fontFamily = NotoSansBengaliFamily,
                  fontSize = 12.sp,
                  color = SoftAsh,
                )
              }

              OutlinedButton(
                onClick = {
                  webPortalTarget = "Hikidasu Nihongo Portal" to HikidasuNihongoData.OFFICIAL_PORTAL_URL
                },
                border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("open_hikidasu_portal_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Language,
                  contentDescription = "Open Hikidasu Nihongo website",
                  tint = CyanFlow,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text("Site", style = MaterialTheme.typography.labelLarge, color = CyanFlow)
              }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(HikidasuNihongoData.segmentPresets, key = { it.id }) { preset ->
                val isSelected = episode.id == preset.targetEpisodeId
                Surface(
                  onClick = { onLoadHikidasuPreset(preset) },
                  shape = RoundedCornerShape(14.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) CyanFlow else MaterialTheme.colorScheme.outline,
                  ),
                  modifier = Modifier
                    .width(210.dp)
                    .testTag("hikidasu_preset_${preset.id}"),
                ) {
                  Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Text(
                      text = preset.titleEn,
                      style = MaterialTheme.typography.labelLarge,
                      color = if (isSelected) CyanFlow else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = preset.titleJp,
                      fontFamily = NotoSansJpFamily,
                      fontSize = 12.sp,
                      color = SakuraCrimson,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = preset.descriptionBn,
                      fontFamily = NotoSansBengaliFamily,
                      fontSize = 11.sp,
                      lineHeight = 15.sp,
                      color = SoftAsh,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Source Filter Row
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(ImmersionSourceFilter.entries) { filter ->
            val selected = selectedFilter == filter
            FilterChip(
              selected = selected,
              onClick = { selectedFilter = filter },
              label = { Text(filter.label, style = MaterialTheme.typography.labelLarge) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = SoftAsh,
              ),
              modifier = Modifier
                .height(44.dp)
                .testTag("immersion_source_filter_${filter.name.lowercase()}"),
            )
          }
        }
      }

      // Episode Selector Carousel
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(filteredEpisodes, key = { it.id }) { ep ->
            val watched = ep.id in state.watchedEpisodeIds
            FilterChip(
              selected = ep.id == episode.id,
              onClick = { onSelectEpisode(ep.id) },
              leadingIcon = if (watched) {
                {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Watched",
                    tint = EmeraldKnown,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else null,
              label = {
                Text(
                  text = if (ep.isCustom) "✎ ${ep.titleJp}" else ep.titleJp,
                  fontFamily = NotoSansJpFamily,
                  fontSize = 13.sp,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = CyanFlow,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = SoftAsh,
              ),
              modifier = Modifier
                .height(48.dp)
                .testTag("episode_chip_${ep.id}"),
            )
          }
        }
      }

      // Active Scene Spotlight Player Card
      item {
        val heroRes = if (episode.heroDrawableKey == "kyoto_cafe") {
          R.drawable.img_kyoto_cafe_1796188930493
        } else {
          R.drawable.img_tokyo_night_1796188930387
        }

        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(192.dp),
            ) {
              Image(
                painter = painterResource(id = heroRes),
                contentDescription = episode.titleEn,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(
                        VoidObsidian.copy(alpha = 0.42f),
                        VoidObsidian.copy(alpha = 0.94f),
                      ),
                    ),
                  ),
              )

              Row(
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .fillMaxWidth()
                  .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  TagPill(label = episode.sourceSeries, color = CyanFlow)
                  TagPill(label = episode.jlptLevel, color = SakuraCrimson)
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  TagPill(
                    label = "${comprehension.knownPercent}% known",
                    color = EmeraldKnown,
                  )
                  if (episode.isCustom) {
                    Surface(
                      onClick = { onDeleteCustomEpisode(episode.id) },
                      shape = RoundedCornerShape(10.dp),
                      color = VoidObsidian.copy(alpha = 0.85f),
                      border = BorderStroke(1.dp, SakuraCrimson.copy(alpha = 0.55f)),
                      modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_custom_episode_button"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Default.DeleteOutline,
                          contentDescription = "Delete custom episode",
                          tint = SakuraCrimson,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              }

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 14.dp),
              ) {
                Text(
                  text = if (activeLine != null) {
                    "${activeLine.speakerJp} (${activeLine.speakerRole}) • ${activeLine.timestampLabel}"
                  } else {
                    episode.titleJp
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = CyanFlow,
                )
                Spacer(Modifier.height(6.dp))
                if (activeLine == null) {
                  Text(
                    text = "No dialogue lines available for this scene.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftAsh,
                    textAlign = TextAlign.Center,
                  )
                } else if (state.hideImmersionSubs) {
                  Text(
                    text = "Blind Listening Mode — Tap 'Subs' below to reveal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftAsh,
                    textAlign = TextAlign.Center,
                  )
                } else {
                  Text(
                    text = activeLine.japanese,
                    fontFamily = NotoSansJpFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    lineHeight = 26.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }

            Column(modifier = Modifier.padding(14.dp)) {
              LinearProgressIndicator(
                progress = { (safeIndex + 1).toFloat() / episode.lines.size.coerceAtLeast(1) },
                color = CyanFlow,
                trackColor = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(5.dp)
                  .clip(RoundedCornerShape(3.dp)),
              )

              Spacer(Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Surface(
                    onClick = onToggleHideSubs,
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.hideImmersionSubs) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                      .height(48.dp)
                      .testTag("toggle_blind_subs_button"),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                      Icon(
                        imageVector = if (state.hideImmersionSubs) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle subtitle visibility",
                        tint = if (state.hideImmersionSubs) SakuraCrimson else SoftAsh,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(5.dp))
                      Text(
                        text = if (state.hideImmersionSubs) "Hidden" else "Subs",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.hideImmersionSubs) SakuraCrimson else SoftAsh,
                      )
                    }
                  }

                  Surface(
                    onClick = onToggleHighlights,
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.highlightKnownStatus) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                      .height(48.dp)
                      .testTag("immersion_toggle_highlights_button"),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = "Toggle word familiarity highlights",
                        tint = if (state.highlightKnownStatus) CyanFlow else SoftAsh,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(5.dp))
                      Text(
                        text = "Highlights",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.highlightKnownStatus) CyanFlow else SoftAsh,
                      )
                    }
                  }
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  IconButton(
                    onClick = { activeLineIndex = (safeIndex - 1).coerceAtLeast(0) },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("prev_line_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.SkipPrevious,
                      contentDescription = "Previous dialogue line",
                      tint = MaterialTheme.colorScheme.onSurface,
                    )
                  }

                  Surface(
                    onClick = { isPlaying = !isPlaying },
                    shape = CircleShape,
                    color = CyanFlow,
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("play_pause_immersion_button"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause scene" else "Play scene",
                        tint = VoidObsidian,
                        modifier = Modifier.size(26.dp),
                      )
                    }
                  }

                  IconButton(
                    onClick = {
                      activeLineIndex = (safeIndex + 1).coerceAtMost(episode.lines.lastIndex)
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("next_line_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.SkipNext,
                      contentDescription = "Next dialogue line",
                      tint = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }

              Spacer(Modifier.height(10.dp))

              // Source video/web link + Watched Toggle strip
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  onClick = { onToggleEpisodeWatched(episode) },
                  shape = RoundedCornerShape(12.dp),
                  color = if (isWatched) EmeraldKnownSoft else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    1.dp,
                    if (isWatched) EmeraldKnown else MaterialTheme.colorScheme.outline,
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("toggle_episode_watched_button"),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = if (isWatched) EmeraldKnown else SoftAsh,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = if (isWatched) "Watched ✓" else "Mark Watched",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (isWatched) EmeraldKnown else SoftAsh,
                    )
                  }
                }

                if (!episode.sourceUrl.isNullOrBlank()) {
                  OutlinedButton(
                    onClick = {
                      webPortalTarget = episode.titleEn to episode.sourceUrl
                    },
                    border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("watch_source_inline_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.OndemandVideo,
                      contentDescription = "Open video or lesson resource",
                      tint = CyanFlow,
                      modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Watch / Site", style = MaterialTheme.typography.labelLarge, color = CyanFlow)
                  }

                  IconButton(
                    onClick = {
                      if (!openExternalUrl(context, episode.sourceUrl)) {
                        onShowMessage("No browser available or invalid URL.")
                      }
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("open_episode_external_button"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = "Open external link",
                      tint = CyanFlow,
                    )
                  }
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
            }
          }
        }
      }

      item {
        val uncachedCount = remember(episode, state.cachedTranslations) {
          episode.lines.count {
            it.english.startsWith("Custom script line") ||
              ("SENTENCE::${it.japanese.trim()}" !in state.cachedTranslations && episode.isCustom)
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Interactive Dialogue Transcript",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = episode.settingEn,
              style = MaterialTheme.typography.labelSmall,
              color = SoftAsh,
            )
          }
          if (episode.isCustom || uncachedCount > 0) {
            AiTranslateActionButton(
              isTranslating = state.isBatchCaching,
              isCached = uncachedCount == 0,
              label = "Cache All ($uncachedCount)",
              onClick = { onCacheAllLines(episode) },
              modifier = Modifier.testTag("cache_all_episode_lines_button"),
            )
          }
        }
      }

      // Transcript Lines
      itemsIndexed(episode.lines, key = { _, line -> line.id }) { index, line ->
        val isActive = index == safeIndex
        val sourceLabel = "${episode.sourceSeries} • ${episode.titleJp}"
        val isTranslating = line.japanese.trim() in state.translatingSentenceKeys

        Surface(
          onClick = { activeLineIndex = index },
          shape = RoundedCornerShape(18.dp),
          color = if (isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) CyanFlow else MaterialTheme.colorScheme.outline,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialogue_line_${line.id}"),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TagPill(
                  label = line.speakerJp,
                  color = if (isActive) CyanFlow else SakuraCrimson,
                )
                Text(
                  text = line.speakerRole,
                  style = MaterialTheme.typography.labelSmall,
                  color = SoftAsh,
                )
              }
              Text(
                text = line.timestampLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) CyanFlow else SoftAsh,
              )
            }

            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(visible = !state.hideImmersionSubs) {
              Column {
                TokenizedJapaneseText(
                  tokens = line.tokens,
                  wordStatusMap = state.wordStatusMap,
                  showFurigana = state.showFurigana,
                  highlightWords = state.highlightKnownStatus,
                  selectedTokenId = state.inspectedWord?.token?.id,
                  fontSize = 18.sp,
                  onTokenClick = { token ->
                    activeLineIndex = index
                    onInspectToken(token, line.japanese, line.english, line.bengali, sourceLabel)
                  },
                )
                Spacer(Modifier.height(10.dp))
                DualTranslationBlocks(
                  englishText = line.english,
                  bengaliText = line.bengali,
                )
                if (!line.nuanceNote.isNullOrBlank()) {
                  Spacer(Modifier.height(8.dp))
                  Text(
                    text = "Tip: ${line.nuanceNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldKnown,
                  )
                }
              }
            }

            if (state.hideImmersionSubs) {
              Text(
                text = "Tap 'Subs' above to reveal Japanese, English & Bengali text.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftAsh,
              )
            }

            Spacer(Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AiTranslateActionButton(
                isTranslating = isTranslating,
                isCached = "SENTENCE::${line.japanese.trim()}" in state.cachedTranslations,
                onClick = { onTranslateSentenceAi(line.japanese) },
                modifier = Modifier.testTag("ai_translate_line_${line.id}"),
              )

              Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                  onClick = {
                    activeLineIndex = index
                    onSpeakJapanese(line.japanese, "")
                  },
                  colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = CyanFlowSoft,
                    contentColor = CyanFlow,
                  ),
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("speak_dialogue_${line.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = "Play audio for line",
                    modifier = Modifier.size(20.dp),
                  )
                }

                Spacer(Modifier.width(8.dp))

                OutlinedButton(
                  onClick = {
                    onOpenSentenceMining(
                      line.japanese,
                      line.english,
                      line.bengali,
                      sourceLabel,
                      line.tokens,
                    )
                  },
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("mine_dialogue_${line.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.AddCard,
                    contentDescription = "Mine dialogue sentence",
                    tint = CyanFlow,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = "Mine",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanFlow,
                  )
                }
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }

  if (showAddEpisodeSheet) {
    AddCustomEpisodeSheet(
      onDismiss = { showAddEpisodeSheet = false },
      onSubmit = { title, script, series, url ->
        onSaveCustomEpisode(title, script, series, url)
        showAddEpisodeSheet = false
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
          onShowMessage("Unable to open external browser for this link.")
        }
      },
      onDismiss = { webPortalTarget = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCustomEpisodeSheet(
  onDismiss: () -> Unit,
  onSubmit: (title: String, rawScript: String, sourceSeries: String, sourceUrl: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val clipboardManager = LocalClipboardManager.current

  var title by remember { mutableStateOf("") }
  var sourceSeries by remember { mutableStateOf("Hikidasu Nihongo") }
  var sourceUrl by remember { mutableStateOf(HikidasuNihongoData.OFFICIAL_PORTAL_URL) }
  var rawScript by remember { mutableStateOf("") }

  val seriesOptions = listOf("Hikidasu Nihongo", "Video / Anime", "Custom Script")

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
            text = "CUSTOM IMMERSION SOURCE",
            style = MaterialTheme.typography.labelMedium,
            color = CyanFlow,
          )
          Text(
            text = "Add Video Link or Script",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close add immersion source sheet")
        }
      }

      Text(
        text = "Source Category",
        style = MaterialTheme.typography.labelLarge,
        color = SoftAsh,
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(seriesOptions) { option ->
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
              rawScript = clip
            }
          },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("paste_episode_clipboard_button"),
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
            val preset = HikidasuNihongoData.segmentPresets.first()
            title = preset.titleJp
            sourceSeries = "Hikidasu Nihongo"
            sourceUrl = preset.officialUrl
            rawScript = preset.starterScript
          },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("fill_hikidasu_script_button"),
        ) {
          Text("Hikidasu Sample", color = SakuraCrimson)
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Episode / Source Title") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_episode_title_input"),
      )

      OutlinedTextField(
        value = sourceUrl,
        onValueChange = { sourceUrl = it },
        label = { Text("Video or Lesson URL (optional, https://...)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_episode_url_input"),
      )

      val parsedPreviewCount = remember(rawScript) {
        JapaneseTextProcessor.parseSubtitleOrScriptLines(rawScript).size
      }

      OutlinedTextField(
        value = rawScript,
        onValueChange = { rawScript = it },
        label = { Text("Script or SRT/VTT subtitles (Speaker: Japanese line)") },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("custom_episode_script_input"),
      )

      Text(
        text = if (rawScript.isBlank()) {
          "Supports Hikidasu scripts, 'Speaker: line' dialogues, and SRT/VTT timestamps — splits cleanly into study lines with automatic EN + বাংলা caching on lookup."
        } else {
          "Detected $parsedPreviewCount clean study line(s) ready for interactive lookup"
        },
        style = MaterialTheme.typography.bodySmall,
        color = if (parsedPreviewCount > 0) CyanFlow else SoftAsh,
      )

      Button(
        onClick = { onSubmit(title, rawScript, sourceSeries, sourceUrl) },
        enabled = parsedPreviewCount > 0,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_custom_episode_button"),
      ) {
        Text("Load into Dialogue Studio", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}
