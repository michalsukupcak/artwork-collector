package io.github.michalsukupcak.artworkcollector.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.Artist
import io.github.michalsukupcak.artworkcollector.data.Status
import io.github.michalsukupcak.artworkcollector.data.Work
import io.github.michalsukupcak.artworkcollector.data.lanes

/** One artist's works as dots inside their lifespan. Years run down the page on phones and across on wide screens. */
@Composable
fun ArtistTimelineScreen(artist: Artist, collection: ArtCollection, onBack: () -> Unit, onArtist: () -> Unit, onOpen: (Work, List<Work>) -> Unit) {
    val works = remember(collection, artist) { collection.dated(artist.id) }
    val undated = collection.visible(artist.id).size - works.size
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val index = works.indexOfFirst { it.id == chosen }
    val scroll = rememberScrollState()
    BackHandler(index >= 0) { chosen = null }

    Box(Modifier.fillMaxSize()) {
        Glow(works.getOrNull(index)?.thumb ?: collection.cover(artist)?.thumb)
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(pagePadding(top = 72.dp, bottom = if (index >= 0) 300.dp else 32.dp)),
            Arrangement.spacedBy(20.dp),
        ) {
            PageTitle(
                artist.name,
                listOf(
                    artist.years, artist.nationality,
                    if (works.isEmpty()) "No works yet" else "${plural(works.size, "work")}, ${works.first().sortYear}–${works.last().sortYear}",
                ).filter { it.isNotBlank() }.joinToString(" · "),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton("Artist page", Icons.Arrow, onArtist, iconLast = true)
                Legend("In Gallery", true)
                Legend("Browsing only", false)
            }
            Chart(artist, works, chosen, scroll) { chosen = if (chosen == it) null else it }
            if (undated > 0) Text(
                "${plural(undated, "work has", "works have")} no known year and ${if (undated == 1) "isn’t" else "aren’t"} shown.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
            Column(Modifier.widthIn(max = 720.dp), Arrangement.spacedBy(16.dp)) {
                if (artist.life.isNotBlank()) TextSection("Life", artist.life)
                if (artist.style.isNotBlank()) TextSection("Style", artist.style)
                Links(artist.links)
            }
        }
        RoundButton(Icons.Back, "Back", onBack, Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 8.dp))
        // Keeps the last preview on screen while the card shrinks away.
        var last by remember { mutableIntStateOf(0) }
        if (index >= 0) last = index
        AnimatedVisibility(index >= 0, Modifier.align(Alignment.BottomCenter), enter = scaleIn(initialScale = .7f) + fadeIn(), exit = scaleOut(targetScale = .7f) + fadeOut()) {
            works.getOrNull(last)?.let { Preview(it, last, works, { i -> chosen = works[i].id }, { onOpen(it, works) }) }
        }
    }
}

@Composable
private fun Legend(text: String, filled: Boolean) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    DotMark(filled, false)
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DotMark(filled: Boolean, on: Boolean) {
    val colors = MaterialTheme.colorScheme
    val size by animateDpAsState(if (on) 20.dp else 12.dp, label = "dot")
    val fill by animateColorAsState(if (on) colors.primary else if (filled) colors.secondary else colors.background, label = "dot fill")
    Box(Modifier.size(size).background(fill, CircleShape).border(2.dp, if (on) colors.primary else colors.secondary, CircleShape))
}

private val LANE = 32.dp
private val LABELS = 48.dp

@Composable
private fun Chart(artist: Artist, works: List<Work>, chosen: String?, page: ScrollState, onDot: (String) -> Unit) {
    val first = works.firstOrNull()?.sortYear
    val last = works.lastOrNull()?.sortYear
    val born = artist.born ?: first?.minus(20) ?: 1800
    val died = artist.died ?: last ?: (born + 60)
    val low = Math.floorDiv(minOf(born, first ?: born), 5) * 5
    val high = -Math.floorDiv(-maxOf(died, last ?: died), 5) * 5
    val wide = isWide()
    val density = LocalDensity.current

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val perYear = if (wide) maxOf(18.dp, (maxWidth - 48.dp) / (high - low)) else 18.dp
        val length = perYear * (high - low)
        fun along(year: Int) = perYear * (year - low) + 24.dp
        // Gallery works get the first lanes, so filled and outlined dots stay apart.
        val placed = remember(works, perYear) {
            var used = 0
            listOf(Status.Gallery, Status.Browsing).flatMap { status ->
                val list = works.filter { it.status == status }
                val lane = lanes(list.map { along(it.sortYear!!).value }, LANE.value)
                list.zip(lane.map { it + used }).also { used += (lane.maxOrNull() ?: -1) + 1 }
            }
        }
        val laneCount = (placed.maxOfOrNull { it.second } ?: 0) + 1
        // Many works in one year must still fit across a phone.
        val laneGap = if (wide) LANE else minOf(LANE, (maxWidth - LABELS - 24.dp) / laneCount)
        val across = LABELS + 12.dp
        val band = laneGap * laneCount + 12.dp

        var top by remember { mutableFloatStateOf(0f) }
        val sideways = rememberScrollState()
        LaunchedEffect(chosen) {
            val year = works.find { it.id == chosen }?.sortYear ?: return@LaunchedEffect
            with(density) {
                if (wide) sideways.animateScrollTo((along(year).toPx() - 300.dp.toPx()).toInt().coerceAtLeast(0))
                else {
                    // Only move when the dot is under the preview card or off the screen.
                    val y = top + along(year).toPx()
                    val from = page.value + 120.dp.toPx()
                    val to = page.value + page.viewportSize - 340.dp.toPx()
                    if (y !in from..to) page.animateScrollTo((y - 220.dp.toPx()).toInt().coerceAtLeast(0))
                }
            }
        }

        val line = MaterialTheme.colorScheme.outlineVariant
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        val bandColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .7f)
        val place: Modifier.(Dp, Dp) -> Modifier = { a, c -> if (wide) offset(a, c) else offset(c, a) }

        Box(
            (if (wide) Modifier.horizontalScroll(sideways).size(length + 48.dp, across + band)
            else Modifier.fillMaxWidth().height(length + 48.dp)).onGloballyPositioned { top = it.parentLayoutCoordinates?.parentLayoutCoordinates?.positionInParent()?.y ?: 0f },
        ) {
            val lifeLength = along(died) - along(born)
            val bandSize = if (wide) Modifier.size(lifeLength, band) else Modifier.fillMaxWidth().padding(start = across).height(lifeLength)
            Box((if (wide) Modifier.offset(along(born), across) else Modifier.offset(y = along(born))).then(bandSize).background(bandColor, RoundedCornerShape(20.dp)))
            for (year in low..high step 10) {
                val shownYear = -Math.floorDiv(-year, 10) * 10
                if (shownYear > high) continue
                Text("$shownYear", Modifier.place(along(shownYear) - (if (wide) 16.dp else 8.dp), 0.dp), style = MaterialTheme.typography.labelMedium, color = quiet)
                Box(Modifier.place(along(shownYear), if (wide) 24.dp else LABELS).then(if (wide) Modifier.size(1.dp, across + band) else Modifier.fillMaxWidth().height(1.dp)).background(line))
            }
            for ((work, lane) in placed) {
                val on = work.id == chosen
                // A 40 dp touch area around a small dot.
                Box(
                    Modifier.place(along(work.sortYear!!) - 20.dp, across + 6.dp + laneGap * lane + laneGap / 2 - 20.dp)
                        .size(40.dp).clip(CircleShape).clickable { onDot(work.id) }
                        .semantics { selected = on; contentDescription = "${work.title}, ${work.year}" },
                    Alignment.Center,
                ) { DotMark(work.status == Status.Gallery, on) }
            }
        }
    }
}

@Composable
private fun Preview(work: Work, index: Int, works: List<Work>, onStep: (Int) -> Unit, onOpen: () -> Unit) {
    Surface(
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp).widthIn(max = 480.dp).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 12.dp,
    ) {
        Column(Modifier.padding(12.dp), Arrangement.spacedBy(12.dp)) {
            AnimatedContent(work, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "preview") { w ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Thumbnail(w.thumb, null, Modifier.size(132.dp, 120.dp).clip(RoundedCornerShape(18.dp)).clickable(onClickLabel = "Open", onClick = onOpen), ContentScale.Fit)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(w.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(workLine(w), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (w.status == Status.Gallery) "In Gallery" else "Browsing only", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                PillButton("Open", Icons.Arrow, onOpen, Modifier.weight(1f), iconLast = true, filled = true)
                RoundButton(Icons.Back, "Earlier work", { onStep(index - 1) }, enabled = index > 0)
                Text("${index + 1} of ${works.size}", style = MaterialTheme.typography.labelMedium)
                RoundButton(Icons.Next, "Later work", { onStep(index + 1) }, enabled = index < works.lastIndex)
            }
        }
    }
}
