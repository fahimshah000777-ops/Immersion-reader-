package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AmberLearning
import com.example.ui.theme.CyanFlow
import com.example.ui.theme.EmeraldKnown
import com.example.ui.theme.EmeraldKnownSoft
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.SoftAsh
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun openExternalUrl(context: Context, rawUrl: String): Boolean {
  val trimmed = rawUrl.trim()
  if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return false
  return runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
  }.getOrDefault(false)
}

fun formatLastSavedLabel(epochMs: Long): String {
  if (epochMs <= 0L) return "Waiting for initial sync"
  val sdf = SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
  return "Saved ${sdf.format(Date(epochMs))}"
}

@Composable
fun DurableSaveStatusStrip(
  lastSavedAtEpochMs: Long,
  cachedLookupCount: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = EmeraldKnownSoft,
    border = BorderStroke(1.dp, EmeraldKnown.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Outlined.CloudDone,
          contentDescription = "Local durable save status",
          tint = EmeraldKnown,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
          text = "${formatLastSavedLabel(lastSavedAtEpochMs)} • Local DB + Mirror",
          style = MaterialTheme.typography.labelMedium,
          color = EmeraldKnown,
        )
      }
      if (cachedLookupCount > 0) {
        Text(
          text = "$cachedLookupCount cached",
          style = MaterialTheme.typography.labelSmall,
          color = CyanFlow,
        )
      }
    }
  }
}

@Composable
fun DualTranslationBlocks(
  englishText: String,
  bengaliText: String,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
  ) {
    if (englishText.isNotBlank()) {
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = CyanFlow.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.35f)),
        ) {
          Text(
            text = "EN",
            style = MaterialTheme.typography.labelSmall,
            color = CyanFlow,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
        Text(
          text = englishText,
          style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
      }
    }

    if (bengaliText.isNotBlank()) {
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = EmeraldKnownSoft,
          border = BorderStroke(1.dp, EmeraldKnown.copy(alpha = 0.38f)),
        ) {
          Text(
            text = "বাংলা",
            fontFamily = NotoSansBengaliFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = EmeraldKnown,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
        Text(
          text = bengaliText,
          fontFamily = NotoSansBengaliFamily,
          fontSize = if (compact) 13.sp else 14.sp,
          lineHeight = if (compact) 19.sp else 21.sp,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
fun AiTranslateActionButton(
  isTranslating: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isCached: Boolean = false,
  label: String = "AI EN + বাংলা",
) {
  val accent = if (isCached) EmeraldKnown else AmberLearning
  OutlinedButton(
    onClick = onClick,
    enabled = !isTranslating,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.height(48.dp),
  ) {
    if (isTranslating) {
      CircularProgressIndicator(
        color = AmberLearning,
        strokeWidth = 2.dp,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text("Translating…", style = MaterialTheme.typography.labelLarge, color = AmberLearning)
    } else {
      Icon(
        imageVector = if (isCached) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = if (isCached) "Cached ✓" else label,
        style = MaterialTheme.typography.labelLarge,
        color = accent,
      )
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmbeddedWebPortalSheet(
  title: String,
  url: String,
  onOpenExternal: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var isLoading by remember { mutableStateOf(true) }
  var loadError by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.9f)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "IMMERSION SOURCE VIEWER",
            style = MaterialTheme.typography.labelMedium,
            color = CyanFlow,
          )
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedButton(
            onClick = onOpenExternal,
            border = BorderStroke(1.dp, CyanFlow.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("open_external_browser_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = "Open in external browser",
              tint = CyanFlow,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Browser", color = CyanFlow)
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close web viewer")
          }
        }
      }

      Spacer(Modifier.height(6.dp))

      if (isLoading) {
        LinearProgressIndicator(
          color = CyanFlow,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
      }

      if (loadError != null) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(20.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Language,
              contentDescription = null,
              tint = CyanFlow,
              modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Unable to load inline page",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = loadError ?: "Network unavailable or blocked by site settings.",
              style = MaterialTheme.typography.bodySmall,
              color = SoftAsh,
            )
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = onOpenExternal,
              modifier = Modifier.height(48.dp),
            ) {
              Text("Open in Device Browser")
            }
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
              factory = { ctx ->
                WebView(ctx).apply {
                  settings.javaScriptEnabled = true
                  settings.domStorageEnabled = true
                  settings.mediaPlaybackRequiresUserGesture = false
                  webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                      isLoading = false
                    }

                    override fun onReceivedError(
                      view: WebView?,
                      request: WebResourceRequest?,
                      error: WebResourceError?,
                    ) {
                      if (request?.isForMainFrame == true) {
                        isLoading = false
                        loadError = error?.description?.toString() ?: "Failed to load URL"
                      }
                    }
                  }
                  loadUrl(url)
                }
              },
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }
  }
}
