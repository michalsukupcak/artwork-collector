package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.Work
import io.github.michalsukupcak.artworkcollector.data.WorkOrder
import io.github.michalsukupcak.artworkcollector.data.sorted

@Composable
fun GalleryScreen(collection: ArtCollection, onOpen: (Work, List<Work>) -> Unit) {
    var artist by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(WorkOrder.Year) }
    val all = remember(collection) { collection.gallery }
    val artists = remember(all) { collection.artists.filter { a -> all.any { it.artist.id == a.id } } }
    val filter = artist.takeIf { id -> artists.any { it.id == id } }.orEmpty()
    val shown = remember(all, filter, order) { all.filter { filter.isEmpty() || it.artist.id == filter }.sorted(order) }
    Box(Modifier.fillMaxSize()) {
        Glow(shown.firstOrNull()?.thumb)
        LazyVerticalStaggeredGrid(
            workColumns(), Modifier.fillMaxSize(), contentPadding = pagePadding(),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalItemSpacing = 12.dp,
        ) {
            item("head", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    PageTitle(
                        "Gallery",
                        if (all.isEmpty()) "High-resolution works from every artist" else "${plural(all.size, "work")} from ${plural(artists.size, "artist")}, in high resolution",
                    )
                    if (all.size > 1) SortMenu(WorkOrder.entries, order, { it.label }, { order = it })
                    if (artists.size > 1) ScrollRow {
                        ChoiceChip("All artists", filter.isEmpty(), { artist = "" })
                        for (a in artists) ChoiceChip(a.name, a.id == filter, { artist = a.id })
                    }
                }
            }
            if (all.isEmpty()) item("empty", span = StaggeredGridItemSpan.FullLine) {
                Message("Nothing in Gallery yet", "Open an artist, select works in Browsing, then copy or share the request to a new chat with Claude.")
            }
            items(shown, { it.id }) { WorkCard(it, { onOpen(it, shown) }, Modifier.animateItem(), showArtist = true) }
        }
    }
}
