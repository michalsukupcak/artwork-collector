package sk.sukupcak.artworkcollector.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import sk.sukupcak.artworkcollector.AppViewModel
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.WorkOrder
import sk.sukupcak.artworkcollector.data.sorted

val WORK_ORDERS = mapOf(WorkOrder.Year to R.string.order_year, WorkOrder.Title to R.string.order_title)
private val GALLERY_ORDERS = WORK_ORDERS + (WorkOrder.Artist to R.string.order_artist)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(model: AppViewModel, go: Go) {
    val gallery = model.collection?.gallery ?: return
    val frame = LocalFrame.current
    val direction = LocalLayoutDirection.current
    val artists = remember(gallery) { gallery.groupBy { it.artist }.map { (a, works) -> Triple(a.id, a.name, works.size) }.sortedByDescending { it.third } }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    val artist = filter?.takeIf { id -> artists.any { it.first == id } }
    val shown = remember(gallery, artist, model.galleryOrder) { gallery.filter { artist == null || it.artist.id == artist }.sorted(model.galleryOrder) }
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()

    Column(
        Modifier.fillMaxSize().padding(start = frame.calculateStartPadding(direction), end = frame.calculateEndPadding(direction))
            .nestedScroll(scroll.nestedScrollConnection),
    ) {
        TopAppBar(
            { Text(stringResource(R.string.gallery), Modifier.semantics { heading() }) },
            actions = {
                if (gallery.isNotEmpty()) {
                    SortMenu(GALLERY_ORDERS, model.galleryOrder, model::sortGallery) { open -> ActionIcon(R.drawable.ic_sort, R.string.sort, onClick = open) }
                }
            },
            colors = barColors(scrolled = MaterialTheme.colorScheme.background),
            scrollBehavior = scroll,
        )
        if (gallery.isEmpty()) {
            EmptyPage(
                R.drawable.ic_imagesmode, stringResource(R.string.nothing_in_gallery), stringResource(R.string.gallery_hint),
                padding = PaddingValues(bottom = frame.calculateBottomPadding()),
            ) { FilledTonalButton(go::artists) { Text(stringResource(R.string.see_artists)) } }
            return
        }
        if (artists.size > 1) Filters(gallery.size, artists, artist) { filter = it }
        WorkGrid(
            shown, { if (artist == null) it.artist.name else it.yearAndSubject() },
            PaddingValues(16.dp, 4.dp, 16.dp, frame.calculateBottomPadding() + 16.dp), { go.viewer(shown, it) }, cell = if (windowSize().veryWide) 240.dp else 180.dp,
        )
    }
}
