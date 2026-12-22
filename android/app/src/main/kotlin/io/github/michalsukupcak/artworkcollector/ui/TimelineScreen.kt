package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.Artist
import io.github.michalsukupcak.artworkcollector.data.yearRuns

/** Every artist's lifespan on one axis, with the years that have works lit up inside the bar. */
@Composable
fun TimelineScreen(collection: ArtCollection, onArtist: (String) -> Unit) {
    val span = collection.span
    val low = Math.floorDiv(span.first, 25) * 25
    val years = low..maxOf(low + 50, -Math.floorDiv(-span.last, 25) * 25)
    val step = if (isWide()) 25 else 50
    Box(Modifier.fillMaxSize()) {
        Glow(remember(collection) { collection.artists.firstNotNullOfOrNull { collection.cover(it) } }?.thumb)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pagePadding(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item("head") {
                PageTitle("Timeline", "Lifespans, ${span.first}–${span.last}. Years with works are lit up.", Modifier.padding(bottom = 16.dp))
            }
            item("axis") { Axis(years, step) }
            items(collection.artists, { it.id }) { artist ->
                val count = collection.visible(artist.id).size
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Open timeline") { onArtist(artist.id) }.padding(vertical = 10.dp),
                    Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(artist.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall)
                        Text(artist.years, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (count > 0) plural(count, "work") else "details only", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    LifeBar(artist, remember(collection, artist) { yearRuns(collection.dated(artist.id).mapNotNull { it.sortYear }) }, years, step)
                }
            }
        }
    }
}

@Composable
private fun Axis(years: IntRange, step: Int) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        for (y in years step step) {
            val text = measurer.measure("$y", style)
            val x = size.width * (y - years.first) / (years.last - years.first) - text.size.width / 2
            drawText(text, topLeft = Offset(x.coerceIn(0f, size.width - text.size.width), 0f))
        }
    }
}

@Composable
private fun LifeBar(artist: Artist, runs: List<IntRange>, years: IntRange, step: Int) {
    val lit = MaterialTheme.colorScheme.secondary
    val bar = if (runs.isEmpty()) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFF343B52)
    val line = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        fun x(year: Int) = size.width * (year - years.first) / (years.last - years.first)
        for (y in years step step) drawLine(line, Offset(x(y), -8.dp.toPx()), Offset(x(y), size.height + 8.dp.toPx()), 1f)
        val born = artist.born ?: return@Canvas
        val end = (artist.died ?: born) + 1 // to the end of the last year
        val rect = Rect(x(born), 0f, maxOf(x(end), x(born) + 4.dp.toPx()), size.height)
        clipPath(Path().apply { addRoundRect(RoundRect(rect, CornerRadius(size.height / 2))) }) {
            drawRect(bar, rect.topLeft, rect.size)
            for (run in runs) {
                val from = x(run.first.coerceIn(born, end - 1))
                drawRect(lit, Offset(from, 0f), Size(maxOf(x((run.last + 1).coerceIn(born, end)) - from, 1.5.dp.toPx()), size.height))
            }
        }
    }
}
