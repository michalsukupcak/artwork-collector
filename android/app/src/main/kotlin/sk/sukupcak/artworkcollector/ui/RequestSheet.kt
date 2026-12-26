package sk.sukupcak.artworkcollector.ui

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.RequestKind
import sk.sukupcak.artworkcollector.data.Work
import sk.sukupcak.artworkcollector.data.requestText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The request for the chosen works, ready to copy or share into a chat with Claude. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestSheet(kind: RequestKind, works: List<Work>, onClose: () -> Unit) = ModalBottomSheet(
    onClose, sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)), containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val text = remember(kind, works) { requestText(kind, works) }
    var copies by remember { mutableIntStateOf(0) }
    LaunchedEffect(copies) { delay(COPIED_MS); copies = 0 }
    val gallery = kind == RequestKind.Gallery

    Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Text(
                pluralStringResource(if (gallery) R.plurals.move_title else R.plurals.hide_title, works.size, works.size),
                Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall,
            )
            Row(Modifier.padding(vertical = 16.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                for (work in works.take(MAX_PICTURES)) Thumb(work, Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)))
            }
            Text(
                stringResource(if (gallery) R.string.move_hint else R.string.hide_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
            SelectionContainer(Modifier.padding(top = 16.dp)) {
                Text(
                    text,
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)).padding(16.dp, 12.dp),
                    color = SoftText, fontFamily = Mono, fontSize = 13.sp, lineHeight = 18.sp,
                )
            }
        }
        Row(Modifier.padding(top = 24.dp), Arrangement.spacedBy(8.dp)) {
            val button = Modifier.weight(1f).heightIn(min = 48.dp)
            FilledTonalButton(
                { scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, text))); copies++ } },
                button.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                if (copies > 0) ButtonLabel(R.drawable.ic_check, stringResource(R.string.copied))
                else ButtonLabel(R.drawable.ic_content_copy, stringResource(R.string.copy))
            }
            Button({ context.share(text) }, button) { ButtonLabel(R.drawable.ic_share, stringResource(R.string.share)) }
        }
    }
}

private const val COPIED_MS = 2000L

/** Enough to recognize the choice. Every work is in the text. */
private const val MAX_PICTURES = 20
