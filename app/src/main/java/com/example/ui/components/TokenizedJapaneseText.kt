package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.JapaneseToken
import com.example.data.model.WordStatus
import com.example.ui.theme.AmberLearning
import com.example.ui.theme.AmberLearningSoft
import com.example.ui.theme.EmeraldKnown
import com.example.ui.theme.EmeraldKnownSoft
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SakuraCrimsonSoft
import com.example.ui.theme.SoftAsh

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TokenizedJapaneseText(
  tokens: List<JapaneseToken>,
  wordStatusMap: Map<String, WordStatus>,
  showFurigana: Boolean,
  highlightWords: Boolean,
  selectedTokenId: String? = null,
  fontSize: TextUnit = 19.sp,
  onTokenClick: (JapaneseToken) -> Unit,
  modifier: Modifier = Modifier,
) {
  FlowRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    tokens.forEach { token ->
      if (token.isPunctuation) {
        Box(
          modifier = Modifier
            .align(Alignment.Bottom)
            .padding(bottom = 4.dp, end = 2.dp),
        ) {
          Text(
            text = token.surface,
            fontFamily = NotoSansJpFamily,
            fontSize = fontSize,
            color = SoftAsh,
          )
        }
      } else {
        val isGrammarParticle =
          token.partOfSpeech == "Particle" || token.partOfSpeech == "Copula"
        val status = wordStatusMap[token.baseForm] ?: WordStatus.UNKNOWN
        val isSelected = token.id == selectedTokenId

        val underlineColor = when {
          !highlightWords || isGrammarParticle -> Color.Transparent
          status == WordStatus.UNKNOWN -> SakuraCrimson
          status == WordStatus.LEARNING -> AmberLearning
          status == WordStatus.KNOWN -> EmeraldKnown.copy(alpha = 0.55f)
          else -> Color.Transparent
        }

        val chipBg = when {
          isSelected -> MaterialTheme.colorScheme.secondaryContainer
          !highlightWords || isGrammarParticle -> Color.Transparent
          status == WordStatus.UNKNOWN -> SakuraCrimsonSoft.copy(alpha = 0.42f)
          status == WordStatus.LEARNING -> AmberLearningSoft.copy(alpha = 0.36f)
          status == WordStatus.KNOWN -> EmeraldKnownSoft.copy(alpha = 0.16f)
          else -> Color.Transparent
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(chipBg)
            .clickable { onTokenClick(token) }
            .defaultMinSize(minHeight = 36.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .semantics {
              contentDescription = "${token.surface}, ${token.reading}, ${token.meaning}"
            },
        ) {
          if (showFurigana && token.hasKanji) {
            Text(
              text = token.reading,
              fontFamily = NotoSansJpFamily,
              fontSize = 10.sp,
              lineHeight = 12.sp,
              color = if (isSelected) MaterialTheme.colorScheme.secondary else SoftAsh,
              textAlign = TextAlign.Center,
              maxLines = 1,
            )
          } else if (showFurigana) {
            Box(modifier = Modifier.height(12.dp))
          }

          Text(
            text = token.surface,
            fontFamily = NotoSansJpFamily,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = fontSize,
            lineHeight = (fontSize.value + 6).sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          if (underlineColor != Color.Transparent) {
            Box(
              modifier = Modifier
                .padding(top = 2.dp)
                .widthIn(min = 14.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(underlineColor),
            )
          }
        }
      }
    }
  }
}
