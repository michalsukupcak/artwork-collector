package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.Status
import io.github.michalsukupcak.artworkcollector.data.Work

/** Two columns on phones, more as the window widens, as on the site. */
@Composable
fun workColumns() = if (isWide()) StaggeredGridCells.Adaptive(210.dp) else StaggeredGridCells.Fixed(2)

@Composable
fun isWide(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp

/** The whole painting, never cropped. With [onToggle], a corner checkbox or a long press selects it. */
@Composable
fun WorkCard(
    work: Work, onOpen: () -> Unit, modifier: Modifier = Modifier,
    showArtist: Boolean = false, selected: Boolean = false, onToggle: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val corner by animateDpAsState(if (selected) 24.dp else 16.dp, label = "corner")
    val ring by animateColorAsState(if (selected) colors.secondary else Color.Transparent, label = "ring")
    val shape = RoundedCornerShape(corner)
    val selectable = onToggle != null && work.status == Status.Browsing
    Box(modifier) {
        Column(
            Modifier.clip(shape).combinedClickable(
                onClickLabel = "Open", onLongClickLabel = if (selectable) "Select" else null,
                onLongClick = if (selectable) onToggle else null, onClick = onOpen,
            ),
            Arrangement.spacedBy(8.dp),
        ) {
            Box {
                Thumbnail(
                    work.thumb, null,
                    Modifier.flies("work-${work.id}").fillMaxWidth().aspectRatio(work.thumb?.ratio ?: (4f / 3)).clip(shape).border(2.dp, ring, shape),
                )
                if (work.attributed) Badge("Attributed", Modifier.align(Alignment.BottomStart))
                if (onToggle != null && work.status == Status.Gallery) Badge("In Gallery", Modifier.align(Alignment.TopEnd), star = true)
            }
            Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp), Arrangement.spacedBy(1.dp)) {
                Text(work.title, style = MaterialTheme.typography.titleSmall)
                work.originalTitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                if (showArtist) Text(work.artist.name, style = MaterialTheme.typography.bodySmall, color = colors.secondary)
                Text(workLine(work), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
        if (selectable) Checkbox(selected, "Select ${work.title}", onToggle, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun Badge(text: String, modifier: Modifier = Modifier, star: Boolean = false) = Row(
    modifier.padding(8.dp).background(Color(0xCC14161B), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
    Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
) {
    if (star) Icon(Icons.Star, null, Modifier.size(14.dp))
    Text(text, style = MaterialTheme.typography.labelSmall, color = Color.White)
}

@Composable
private fun Checkbox(checked: Boolean, description: String, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val corner by animateDpAsState(if (checked) 9.dp else 14.dp, label = "mark")
    val fill by animateColorAsState(if (checked) colors.primary else Color(0x8014161B), label = "fill")
    val shape = RoundedCornerShape(corner)
    // The touch area is 48 dp; the mark itself is smaller.
    Box(
        modifier.size(48.dp).clip(CircleShape).toggleable(checked, role = Role.Checkbox) { onToggle() }.semantics { contentDescription = description },
        Alignment.Center,
    ) {
        Box(Modifier.size(28.dp).background(fill, shape).border(2.dp, if (checked) colors.primary else Color.White.copy(alpha = .85f), shape), Alignment.Center) {
            if (checked) Icon(Icons.Check, null, Modifier.size(20.dp), colors.onPrimary)
        }
    }
}
