package io.github.michalsukupcak.artworkcollector.ui

import android.content.ClipData
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.RequestKind
import io.github.michalsukupcak.artworkcollector.data.Work
import io.github.michalsukupcak.artworkcollector.data.requestText
import kotlinx.coroutines.launch

/** Turns the selected works into a request for Claude, to copy or to share straight to another app. */
@Composable
fun SelectionPanel(works: List<Work>, kind: RequestKind, onKind: (RequestKind) -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    // Keeps the last selection on screen while the panel slides away.
    var last by remember { mutableStateOf(works) }
    if (works.isNotEmpty()) last = works
    AnimatedVisibility(works.isNotEmpty(), modifier, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
        val context = LocalContext.current
        val clipboard = LocalClipboard.current
        val scope = rememberCoroutineScope()
        val text = requestText(kind, last)
        var copied by remember(text) { mutableStateOf(false) }
        Surface(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp).widthIn(max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 12.dp,
        ) {
            Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${last.size} selected", style = MaterialTheme.typography.titleMedium)
                        Text("Send the request to a new chat with Claude", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    for (work in last.takeLast(3)) Thumbnail(work.thumb, null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (k in RequestKind.entries) ChoiceChip(k.label, k == kind, { onKind(k) })
                    TextButton(onClear) { Text("Clear") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(if (copied) "Copied" else "Copy", if (copied) Icons.Check else Icons.Copy, {
                        scope.launch { clipboard.setClipEntry(ClipData.newPlainText("Artwork Collector request", text).toClipEntry()); copied = true }
                    }, Modifier.weight(1f))
                    PillButton("Share", Icons.Share, {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                        context.startActivity(Intent.createChooser(send, null))
                    }, Modifier.weight(1f), filled = true)
                }
            }
        }
    }
}
