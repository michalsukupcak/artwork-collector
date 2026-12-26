package sk.sukupcak.artworkcollector.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.Status
import sk.sukupcak.artworkcollector.data.Work

/** Paintings in their own shape, side by side. [selection] is null where nothing can be chosen. */
@Composable
fun WorkGrid(
    works: List<Work>, caption: @Composable (Work) -> String, padding: PaddingValues, onOpen: (Work) -> Unit, modifier: Modifier = Modifier,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    selection: List<String>? = null, onToggle: (Work) -> Unit = {}, badge: Boolean = false, cell: Dp = 180.dp,
) {
    val wide = windowSize().wide
    val columns = when {
        wide -> StaggeredGridCells.Adaptive(cell)
        LocalDensity.current.fontScale >= LARGE_TEXT -> StaggeredGridCells.Fixed(1)
        else -> StaggeredGridCells.Adaptive(150.dp)
    }
    LazyVerticalStaggeredGrid(
        columns, modifier.fillMaxSize(), state, padding,
        verticalItemSpacing = 18.dp, horizontalArrangement = Arrangement.spacedBy(if (wide) 12.dp else 8.dp),
    ) {
        items(works, { it.id }, { "work" }) { work ->
            val choosing = selection?.isNotEmpty() == true && work.status == Status.Browsing
            WorkCell(
                work, caption(work), badge = badge && work.status == Status.Gallery, chosen = if (choosing) work.id in selection else null,
                onClick = { if (choosing) onToggle(work) else onOpen(work) },
                onHold = if (selection != null && work.status == Status.Browsing) ({ onToggle(work) }) else null,
            )
        }
    }
}

/** From this text size on, a phone shows one painting beside the other no more. */
const val LARGE_TEXT = 1.5f

@Composable
private fun WorkCell(work: Work, caption: String, badge: Boolean, chosen: Boolean?, onClick: () -> Unit, onHold: (() -> Unit)?) = Column(
    Modifier.clip(RoundedCornerShape(12.dp))
        .combinedClickable(onLongClickLabel = stringResource(R.string.select), onLongClick = onHold, onClick = onClick)
        .semantics { if (chosen != null) selected = chosen },
) {
    val inset by animateDpAsState(if (chosen == true) 12.dp else 0.dp, label = "inset")
    val frame by animateColorAsState(if (chosen == true) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, label = "frame")
    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(frame)) {
        Thumb(
            work,
            Modifier.padding(inset).fillMaxWidth().aspectRatio(work.thumb?.ratio ?: DEFAULT_RATIO).clip(RoundedCornerShape(if (chosen == true) 8.dp else 12.dp)),
            label = true,
        )
        if (chosen != null) Check(chosen, Modifier.padding(8.dp))
        if (badge) {
            Text(
                stringResource(R.string.in_gallery),
                Modifier.align(Alignment.TopEnd).padding(8.dp).background(PictureBadge, RoundedCornerShape(8.dp)).padding(8.dp, 4.dp),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
    Column(Modifier.padding(2.dp, 8.dp, 2.dp, 0.dp)) {
        Text(work.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            caption, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val DEFAULT_RATIO = 4f / 3

@Composable
private fun Check(on: Boolean, modifier: Modifier) = Box(
    if (on) modifier.size(24.dp).background(MaterialTheme.colorScheme.primary, CircleShape)
    else modifier.size(24.dp).background(Color(0x730A0B0E), CircleShape).border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
    Alignment.Center,
) { if (on) Glyph(R.drawable.ic_check, size = 18.dp, tint = MaterialTheme.colorScheme.onPrimary) }
