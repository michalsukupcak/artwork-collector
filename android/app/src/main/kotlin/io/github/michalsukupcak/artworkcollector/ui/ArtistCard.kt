package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.Artist
import io.github.michalsukupcak.artworkcollector.data.Status

/** A cover painting with the artist's name. [flies] is false for a repeat of the same artist on one screen. */
@Composable
fun ArtistCard(artist: Artist, collection: ArtCollection, onClick: () -> Unit, modifier: Modifier = Modifier, flies: Boolean = true) {
    val shape = RoundedCornerShape(28.dp)
    val cover = collection.cover(artist)
    val count = collection.visible(artist.id).size
    Surface(onClick, modifier.fillMaxWidth().height(208.dp), shape = shape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Box {
            if (cover != null) {
                Thumbnail(cover.thumb, null, Modifier.flies("artist-${artist.id}".takeIf { flies }).fillMaxSize().clip(shape))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.25f to Color.Transparent, 1f to Color(0xE608090C))))
            } else {
                Text(
                    artist.initials, Modifier.align(Alignment.TopStart).padding(20.dp),
                    style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.outline,
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp), Arrangement.spacedBy(2.dp)) {
                Text(artist.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    listOf(artist.years, artist.nationality, artist.movements.joinToString()).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD2D6DE),
                )
                Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
                    if (count > 0) {
                        Count("$count Browsing", false)
                        Count("${collection.works(artist.id, Status.Gallery).size} Gallery", true)
                    } else Count("Details only", false)
                }
            }
        }
    }
}

@Composable
private fun Count(text: String, light: Boolean) = Text(
    text, Modifier.background(if (light) MaterialTheme.colorScheme.primary else Color(0x99282C36), CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
    color = if (light) MaterialTheme.colorScheme.onPrimary else Color.White, style = MaterialTheme.typography.labelMedium,
)
