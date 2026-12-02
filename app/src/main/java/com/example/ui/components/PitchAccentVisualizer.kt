package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.nlp.PitchAndKanjiHelpers
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.SakuraCrimson
import com.example.ui.theme.SoftAsh

@Composable
fun PitchAccentCard(
  readingKana: String,
  pitchTag: String,
  modifier: Modifier = Modifier,
) {
  val contour = remember(readingKana, pitchTag) {
    PitchAndKanjiHelpers.computePitchContour(readingKana, pitchTag)
  } ?: return

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "PITCH ACCENT",
          style = MaterialTheme.typography.labelMedium,
          color = CyanFlow,
        )
        Text(
          text = "${contour.patternName} • $pitchTag",
          style = MaterialTheme.typography.labelSmall,
          color = SoftAsh,
        )
      }

      Spacer(Modifier.height(10.dp))

      val highColor = SakuraCrimson
      val lowColor = CyanFlow
      val lineColor = SoftAsh.copy(alpha = 0.65f)

      // Visual H/L pitch step contour across morae
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(26.dp)
          .padding(horizontal = 8.dp),
      ) {
        val count = contour.morae.size.coerceAtLeast(1)
        val slot = size.width / count
        val points = contour.highs.mapIndexed { index, isHigh ->
          Offset(
            x = index * slot + slot / 2f,
            y = if (isHigh) 6f else size.height - 6f,
          )
        }
        for (i in 0 until points.lastIndex) {
          drawLine(
            color = lineColor,
            start = points[i],
            end = points[i + 1],
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
          )
        }
        points.forEachIndexed { index, pt ->
          val isDrop = contour.accentIndex > 0 && index == contour.accentIndex - 1
          drawCircle(
            color = if (isDrop || contour.highs[index]) highColor else lowColor,
            radius = if (isDrop) 7.5f else 5.5f,
            center = pt,
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp),
      ) {
        contour.morae.forEachIndexed { idx, mora ->
          val isHigh = contour.highs[idx]
          Text(
            text = "$mora${if (isHigh) "‾" else "_"}",
            fontFamily = NotoSansJpFamily,
            fontSize = 12.sp,
            color = if (isHigh) SakuraCrimson else CyanFlow,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KanjiBreakdownSection(
  surfaceText: String,
  modifier: Modifier = Modifier,
) {
  val breakdown = remember(surfaceText) {
    PitchAndKanjiHelpers.extractKanjiBreakdown(surfaceText)
  }
  if (breakdown.isEmpty()) return

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = "KANJI BREAKDOWN",
        style = MaterialTheme.typography.labelMedium,
        color = SoftAsh,
      )
      Spacer(Modifier.height(8.dp))
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        breakdown.forEach { info ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
              Text(
                text = info.kanji.toString(),
                fontFamily = NotoSansJpFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = SakuraCrimson,
              )
              Spacer(Modifier.width(8.dp))
              Column {
                Text(
                  text = info.meaning,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = info.readingHint,
                  fontFamily = NotoSansJpFamily,
                  fontSize = 11.sp,
                  color = CyanFlow,
                )
              }
            }
          }
        }
      }
    }
  }
}
