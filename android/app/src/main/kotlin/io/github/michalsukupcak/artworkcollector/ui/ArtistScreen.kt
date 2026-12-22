package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.Artist
import io.github.michalsukupcak.artworkcollector.data.Status
import io.github.michalsukupcak.artworkcollector.data.Work
import io.github.michalsukupcak.artworkcollector.data.WorkOrder
import io.github.michalsukupcak.artworkcollector.data.sorted
import io.github.michalsukupcak.artworkcollector.data.subjectLabel

private val ORDERS = listOf(WorkOrder.Year, WorkOrder.Title)

@Composable
fun ArtistScreen(
    artist: Artist, collection: ArtCollection, selection: List<String>,
    onBack: () -> Unit, onToggle: (Work) -> Unit, onOpen: (Work, List<Work>) -> Unit, onTimeline: () -> Unit,
    panel: @Composable (Modifier) -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(Status.Browsing) }
    var subject by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(WorkOrder.Year) }
    var expanded by rememberSaveable { mutableStateOf(false) }

    val pool = remember(collection, artist, mode) { collection.works(artist.id, mode) }
    val subjects = remember(pool) { pool.groupingBy { it.subject }.eachCount().filterKeys { it.isNotBlank() }.toSortedMap() }
    val filter = subject.takeIf { it in subjects }.orEmpty()
    val shown = remember(pool, filter, order) { pool.filter { filter.isEmpty() || it.subject == filter }.sorted(order) }
    val cover = remember(collection, artist) { collection.cover(artist) }

    val grid = rememberLazyStaggeredGridState()
    val headerGone by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 } }

    Box(Modifier.fillMaxSize()) {
        Glow(cover?.thumb)
        LazyVerticalStaggeredGrid(
            workColumns(), Modifier.fillMaxSize(), grid,
            contentPadding = pagePadding(top = 72.dp, bottom = if (selection.isEmpty()) 32.dp else 240.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalItemSpacing = 12.dp,
        ) {
            item("head", span = StaggeredGridItemSpan.FullLine) {
                Header(artist, cover, expanded, { expanded = true }, { cover?.let { onOpen(it, collection.visible(artist.id).sorted(order)) } }, onTimeline)
            }
            item("modes", span = StaggeredGridItemSpan.FullLine) {
                Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
                    ScrollRow {
                        for (m in Status.entries) ChoiceChip(m.name, m == mode, { mode = m }, count = collection.works(artist.id, m).size)
                    }
                    if (pool.size > 1) SortMenu(ORDERS, order, { it.label }, { order = it })
                    if (subjects.size > 1) ScrollRow {
                        ChoiceChip("All subjects", filter.isEmpty(), { subject = "" }, count = pool.size)
                        for ((s, count) in subjects) ChoiceChip(subjectLabel(s), s == filter, { subject = s }, count = count)
                    }
                }
            }
            if (pool.isEmpty()) item("empty-$mode", span = StaggeredGridItemSpan.FullLine) {
                when (mode) {
                    Status.Browsing -> Message("No works yet", "Ask Claude in a new chat to add ${artist.name}.")
                    Status.Gallery -> Message("Nothing in Gallery yet", "Select works in Browsing, then copy or share the request to a new chat with Claude.")
                    Status.Hidden -> Message("Nothing hidden", "To hide works you don’t like, select them in Browsing, choose Hide, and send the request to a new chat with Claude.")
                }
            }
            if (mode == Status.Hidden) {
                items(shown, { it.id }, span = { StaggeredGridItemSpan.FullLine }) { HiddenRow(it, Modifier.animateItem()) }
            } else {
                items(shown, { it.id }) { work ->
                    WorkCard(
                        work, { onOpen(work, shown) }, Modifier.animateItem(), selected = work.id in selection,
                        onToggle = if (mode == Status.Browsing) ({ onToggle(work) }) else null,
                    )
                }
            }
        }
        Row(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 8.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            RoundButton(Icons.Back, "Back", onBack)
            AnimatedVisibility(headerGone, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(artist.name, Modifier.heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 13.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            }
        }
        panel(Modifier.align(Alignment.BottomCenter))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(artist: Artist, cover: Work?, expanded: Boolean, onExpand: () -> Unit, onCover: () -> Unit, onTimeline: () -> Unit) {
    val text = @Composable {
        Column(Modifier.widthIn(max = 720.dp), Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(artist.name, style = MaterialTheme.typography.displaySmall)
                Text(listOf(artist.years, artist.nationality).filter { it.isNotBlank() }.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { artist.movements.forEach { Tag(it) } }
            }
            Column(Modifier.animateContentSize(), Arrangement.spacedBy(16.dp)) {
                if (artist.life.isNotBlank()) TextSection("Life", artist.life, if (expanded) Int.MAX_VALUE else 4)
                if (expanded && artist.style.isNotBlank()) TextSection("Style", artist.style)
            }
            if (!expanded && artist.life.isNotBlank()) TextButton(onExpand) { Text("Read more") }
            ScrollRowWithTimeline(artist, onTimeline)
        }
    }
    val picture = @Composable { modifier: Modifier ->
        if (cover != null) Column(modifier, Arrangement.spacedBy(6.dp)) {
            val shape = RoundedCornerShape(28.dp)
            Thumbnail(
                cover.thumb, "Open ${cover.title}",
                Modifier.flies("artist-${artist.id}").fillMaxWidth().aspectRatio((cover.thumb?.ratio ?: 1.5f).coerceAtLeast(1f)).clip(shape).clickable(onClick = onCover),
            )
            Text("Cover work · ${cover.title}, ${cover.year}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (isWide()) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Box(Modifier.weight(1.4f)) { text() }
        picture(Modifier.weight(1f))
    } else Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        picture(Modifier)
        text()
    }
}

@Composable
private fun ScrollRowWithTimeline(artist: Artist, onTimeline: () -> Unit) {
    val uri = LocalUriHandler.current
    ScrollRow {
        PillButton("Timeline", Icons.Timeline, onTimeline)
        for (link in artist.links) PillButton(link.label.ifBlank { "Read more" }, Icons.External, { uri.openUri(link.url) }, iconLast = true)
    }
}

/** Hidden works have no picture, only their details and links. */
@Composable
private fun HiddenRow(work: Work, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(4.dp)) {
            Text(work.title, style = MaterialTheme.typography.titleMedium)
            work.originalTitle?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text(workLine(work), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ScrollRow(Modifier.padding(top = 6.dp)) {
                if (work.source.pageUrl.isNotBlank()) PillButton(work.source.site.ifBlank { "Source page" }, Icons.External, { uri.openUri(work.source.pageUrl) }, iconLast = true)
                if (work.source.imageUrl.isNotBlank()) PillButton("Original image", Icons.External, { uri.openUri(work.source.imageUrl) }, iconLast = true)
            }
        }
    }
}
