package sk.sukupcak.artworkcollector.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sk.sukupcak.artworkcollector.AppViewModel
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.Artist
import sk.sukupcak.artworkcollector.data.Status
import sk.sukupcak.artworkcollector.data.Work
import sk.sukupcak.artworkcollector.data.yearRuns

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(model: AppViewModel, go: Go) {
    val collection = model.collection ?: return
    val frame = LocalFrame.current
    val direction = LocalLayoutDirection.current
    val twoPanes = windowSize().width >= 840.dp
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val artist = if (twoPanes) collection.artist(chosen.orEmpty()) ?: collection.artists.firstOrNull() else null
    // Whole decades around all lives.
    val range = remember(collection) { collection.span.let { it.first / 10 * 10..(it.last + 9) / 10 * 10 } }

    Row(Modifier.fillMaxSize().padding(start = frame.calculateStartPadding(direction), end = frame.calculateEndPadding(direction))) {
        Column(Modifier.weight(1f)) {
            TopAppBar({ Text(stringResource(R.string.timeline), Modifier.semantics { heading() }) }, colors = barColors())
            if (collection.artists.isEmpty()) {
                EmptyPage(R.drawable.ic_palette, stringResource(R.string.no_artists), stringResource(R.string.no_artists_hint), padding = PaddingValues(bottom = frame.calculateBottomPadding()))
                return@Row
            }
            val side = if (twoPanes) 16.dp else 0.dp
            Axis(range, Modifier.padding(horizontal = side + 16.dp))
            HorizontalDivider()
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(side, 4.dp, side, frame.calculateBottomPadding() + 8.dp)) {
                items(collection.artists, { it.id }) { a ->
                    ArtistRow(a, collection.visible(a.id), range, a == artist) { if (twoPanes) chosen = a.id else go.years(a) }
                }
            }
        }
        if (artist != null) {
            Column(
                Modifier.weight(1f).statusBarsPadding().padding(end = 24.dp, top = 8.dp, bottom = 24.dp + frame.calculateBottomPadding()).fillMaxSize()
                    .clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(Modifier.padding(16.dp, 12.dp, 8.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ArtistHead(artist, collection.visible(artist.id), Modifier.weight(1f))
                    ActionIcon(R.drawable.ic_person, R.string.artist_page) { go.artist(artist) }
                }
                key(artist.id) {
                    Years(model, go, artist, MaterialTheme.colorScheme.surfaceContainerLow, withBar = false, PaddingValues(bottom = 16.dp))
                }
            }
        }
    }
}

/** The years of one artist: the paintings by decade. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistYearsScreen(model: AppViewModel, go: Go, id: String) {
    val collection = model.collection ?: return
    val artist = collection.artist(id)
    if (artist == null) {
        LaunchedEffect(Unit) { go.back() }
        return
    }
    val frame = LocalFrame.current
    val direction = LocalLayoutDirection.current
    Column(Modifier.fillMaxSize().padding(start = frame.calculateStartPadding(direction), end = frame.calculateEndPadding(direction))) {
        TopAppBar(
            { ArtistHead(artist, collection.visible(id), Modifier) },
            navigationIcon = { BackIcon(go::back) },
            actions = { ActionIcon(R.drawable.ic_person, R.string.artist_page) { go.artist(artist) } },
            colors = barColors(),
        )
        Years(model, go, artist, MaterialTheme.colorScheme.background, withBar = true, PaddingValues(bottom = frame.calculateBottomPadding() + 16.dp))
    }
}

/** "John Martin" and "1789–1854 · 58 works, 1812–1853" */
@Composable
private fun ArtistHead(artist: Artist, works: List<Work>, modifier: Modifier) = Column(modifier) {
    Text(artist.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    val years = works.mapNotNull { it.knownYear }
    val from = if (years.isEmpty()) "" else ", " + if (years.min() == years.max()) "${years.min()}" else "${years.min()}–${years.max()}"
    Text(
        artist.years + " · " + count(works.size) + from, color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun count(works: Int) =
    if (works == 0) stringResource(R.string.no_works).lowercase() else pluralStringResource(R.plurals.works, works, works)

@Composable
private fun Years(model: AppViewModel, go: Go, artist: Artist, background: Color, withBar: Boolean, padding: PaddingValues) {
    val collection = model.collection ?: return
    val decades = remember(collection, artist.id) { collection.decades(artist.id) }
    val works = remember(decades) { decades.flatMap { it.second } }
    if (works.isEmpty()) {
        if (withBar) LifeWithYears(artist, works)
        EmptyPage(R.drawable.ic_imagesmode, stringResource(R.string.no_works), stringResource(R.string.no_works_hint, artist.name), padding = padding)
        return
    }
    LazyColumn(Modifier.fillMaxSize(), rememberLazyListState(), padding) {
        if (withBar) item("life", "life") { LifeWithYears(artist, works) }
        for ((decade, list) in decades) decade(artist, decade, list, background) { go.viewer(works, it) }
    }
}

private fun LazyListScope.decade(artist: Artist, decade: Int?, works: List<Work>, background: Color, onOpen: (Work) -> Unit) {
    stickyHeader(decade ?: "undated", "decade") {
        Row(
            Modifier.background(background).fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 16.dp),
            Arrangement.spacedBy(16.dp, Alignment.End), Alignment.CenterVertically,
        ) {
            Text(
                if (decade == null) stringResource(R.string.undated) else stringResource(R.string.decade, decade),
                Modifier.weight(1f).semantics { heading() }, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleSmall,
            )
            if (decade != null) {
                Text(
                    listOfNotNull(ages(artist, decade), count(works.size)).joinToString(" · "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
    items(works, { it.id }, { "row" }) { work ->
        ListRow(work, work.title, work.yearAndSubject(), end = if (work.status == Status.Gallery) stringResource(R.string.in_gallery) else "") { onOpen(work) }
    }
}

/** The artist's age in the decade, or null if it lies outside the life or the birth isn't known. */
@Composable
private fun ages(artist: Artist, decade: Int): String? {
    val born = artist.born ?: return null
    val from = (decade - born).coerceAtLeast(0)
    val to = minOf(decade + 9, artist.died ?: Int.MAX_VALUE) - born
    return if (to < from) null else stringResource(R.string.age, from, to)
}

@Composable
private fun LifeWithYears(artist: Artist, works: List<Work>) {
    val born = artist.born ?: return
    val died = artist.died ?: return
    Column(Modifier.padding(16.dp, 8.dp, 16.dp, 12.dp), Arrangement.spacedBy(4.dp)) {
        Life(artist, works, born..died, Modifier.fillMaxWidth().height(16.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            for (text in listOf(stringResource(R.string.born, born), stringResource(R.string.died, died))) {
                Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ArtistRow(artist: Artist, works: List<Work>, range: IntRange, chosen: Boolean, onClick: () -> Unit) = Column(
    Modifier.clip(RoundedCornerShape(if (chosen) 12.dp else 0.dp))
        .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
        .clickable(onClick = onClick).semantics { selected = chosen }.padding(16.dp, 8.dp),
    Arrangement.spacedBy(6.dp),
) {
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(artist.name, Modifier.alignByBaseline().padding(end = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
        Text(
            artist.years + " · " + count(works.size), Modifier.alignByBaseline(),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1,
        )
    }
    val life = if (chosen) MaterialTheme.colorScheme.outline.copy(alpha = .5f) else MaterialTheme.colorScheme.surfaceContainerHighest
    Life(artist, works, range, Modifier.fillMaxWidth().height(12.dp), life)
}

/** A life as a bar on [range], with the years of the paintings lit up. */
@Composable
private fun Life(artist: Artist, works: List<Work>, range: IntRange, modifier: Modifier, life: Color = MaterialTheme.colorScheme.surfaceContainerHighest) {
    val born = artist.born ?: return Box(modifier)
    val died = artist.died ?: range.last
    val runs = remember(works, born, died) { yearRuns(works.mapNotNull { it.knownYear }.filter { it in born..died }) }
    val lit = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = .75f)
    Canvas(modifier) {
        val year = size.width / (range.last - range.first)
        fun x(y: Int) = (y - range.first) * year
        val bar = Path().apply { addRoundRect(RoundRect(Rect(x(born), 0f, x(died), size.height), CornerRadius(size.height / 2))) }
        clipPath(bar) {
            drawRect(life)
            for (run in runs) drawRect(lit, Offset(x(run.first), 0f), Size(((run.last + 1 - run.first) * year).coerceAtLeast(2.dp.toPx()), size.height))
        }
    }
}

/** The half centuries above the bars. */
@Composable
private fun Axis(range: IntRange, modifier: Modifier) = Box(modifier.fillMaxWidth().padding(bottom = 6.dp)) {
    for (year in (range.first + 49) / 50 * 50..range.last step 50) {
        val at = (year - range.first).toFloat() / (range.last - range.first)
        Text(
            "$year",
            Modifier.layout { measurable, constraints ->
                val text = measurable.measure(constraints.copy(minWidth = 0))
                layout(constraints.maxWidth, text.height) {
                    text.place((constraints.maxWidth * at - text.width / 2).toInt().coerceIn(0, (constraints.maxWidth - text.width).coerceAtLeast(0)), 0)
                }
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
        )
    }
}
