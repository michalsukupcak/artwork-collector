package sk.sukupcak.artworkcollector.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sk.sukupcak.artworkcollector.AppViewModel
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.Artist
import sk.sukupcak.artworkcollector.data.ArtistOrder
import sk.sukupcak.artworkcollector.data.Status
import sk.sukupcak.artworkcollector.data.Work

private val ORDERS = mapOf(
    ArtistOrder.Born to R.string.order_born,
    ArtistOrder.Surname to R.string.order_surname,
    ArtistOrder.Movement to R.string.order_movement,
    ArtistOrder.Nationality to R.string.order_nationality,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistsScreen(model: AppViewModel, go: Go) {
    val collection = model.collection ?: return
    val frame = LocalFrame.current
    val direction = LocalLayoutDirection.current
    val window = windowSize()
    val side = if (window.wide) 24.dp else 16.dp
    val start = frame.calculateStartPadding(direction) + side
    val end = frame.calculateEndPadding(direction) + side

    val groups = remember(collection, model.artistOrder) { collection.grouped(model.artistOrder) }
    val list = rememberLazyGridState()
    val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior(
        canScroll = { collection.artists.isNotEmpty() },
    )

    Column(Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection)) {
        Box(Modifier.background(MaterialTheme.colorScheme.background).fillMaxWidth().statusBarsPadding()) {
            Box(Modifier.collapsing(scroll.state)) {
                if (window.wide) {
                    Row(Modifier.padding(start, 24.dp, end, 16.dp), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                        Count(collection.artists.size, collection.noun, Modifier.weight(1f))
                        SearchBar(Modifier.width((window.width * .42f).coerceAtMost(560.dp)), go::search)
                        Order(model)
                    }
                } else {
                    SearchBar(Modifier.padding(start, 8.dp, end, 8.dp), go::search)
                }
            }
        }
        val pull = rememberPullToRefreshState()
        // Only a pull shows the sign. The check after opening the app happens quietly.
        var pulled by remember { mutableStateOf(false) }
        if (!model.refreshing) pulled = false
        PullToRefreshBox(
            pulled, { pulled = true; model.refresh() }, Modifier.fillMaxSize(), pull,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    pull, pulled, Modifier.align(Alignment.TopCenter),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, color = MaterialTheme.colorScheme.primary,
                )
            },
        ) {
            if (collection.artists.isEmpty()) {
                EmptyPage(R.drawable.ic_palette, stringResource(R.string.no_artists), stringResource(R.string.no_artists_hint), padding = frame)
                return@PullToRefreshBox
            }
            val gap = if (window.wide) 16.dp else 12.dp
            LazyVerticalGrid(
                GridCells.Fixed(if (window.veryWide) 3 else if (window.wide) 2 else 1), Modifier.fillMaxSize(), list,
                PaddingValues(start, 0.dp, end, frame.calculateBottomPadding() + 16.dp),
                verticalArrangement = Arrangement.spacedBy(gap), horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                if (!window.wide) {
                    item("count", { GridItemSpan(maxLineSpan) }, "count") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Count(collection.artists.size, collection.noun, Modifier.weight(1f))
                            Order(model)
                        }
                    }
                }
                for (group in groups) {
                    if (group.title != null) {
                        item("group ${group.title}", { GridItemSpan(maxLineSpan) }, "group") { GroupTitle(group.title, group.artists.size, model.artistOrder) }
                    }
                    items(group.artists, { "${group.title}/${it.id}" }, contentType = { "artist" }) { artist ->
                        ArtistCard(
                            artist, collection.cover(artist), collection.visible(artist.id).size, collection.works(artist.id, Status.Gallery).size,
                            if (model.artistOrder == ArtistOrder.Movement) group.title.orEmpty() else artist.movements.firstOrNull().orEmpty(),
                        ) { go.artist(artist) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Count(count: Int, noun: String, modifier: Modifier) = Text(
    stringResource(R.string.artist_count, count, noun), modifier.semantics { heading() },
    style = if (windowSize().wide) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
)

@Composable
private fun Order(model: AppViewModel) = SortMenu(ORDERS, model.artistOrder, model::sortArtists) { open ->
    val name = stringResource(ORDERS.getValue(model.artistOrder))
    val description = stringResource(R.string.sort_now, name)
    TextButton(
        open, Modifier.heightIn(min = 48.dp).semantics { contentDescription = description },
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
        contentPadding = PaddingValues(start = 12.dp, end = 4.dp),
    ) {
        Text(name)
        Glyph(R.drawable.ic_arrow_drop_down, Modifier.padding(start = 4.dp), tint = MaterialTheme.colorScheme.secondary)
    }
}

/** Looks like a search field and opens the search page. */
@Composable
private fun SearchBar(modifier: Modifier, onClick: () -> Unit) =
    Surface(onClick, modifier.fillMaxWidth(), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Glyph(R.drawable.ic_search)
            Text(
                stringResource(R.string.search), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }

@Composable
private fun GroupTitle(title: String, count: Int, order: ArtistOrder) = Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
    Text(
        title.ifEmpty { stringResource(if (order == ArtistOrder.Movement) R.string.unknown_movement else R.string.unknown_nationality) },
        Modifier.alignByBaseline().semantics { heading() }, style = MaterialTheme.typography.titleMedium,
    )
    Text("$count", Modifier.alignByBaseline(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ArtistCard(artist: Artist, cover: Work?, works: Int, inGallery: Int, movement: String, onClick: () -> Unit) = Box(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .clickable(onClick = onClick).heightIn(min = 200.dp),
    Alignment.BottomStart,
) {
    if (cover != null) {
        Thumb(cover, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.25f to Color(0x0D0A0B0E), 1f to Color(0xE00A0B0E))))
    } else {
        Box(Modifier.matchParentSize().padding(bottom = 50.dp), Alignment.Center) {
            Text(artist.initials, color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.headlineMedium, fontSize = 56.sp, lineHeight = 60.sp)
        }
    }
    Column(Modifier.padding(16.dp)) {
        Text(artist.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(artist.facts(movement), color = OnPictureText, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val count = if (works == 0) stringResource(R.string.no_works) else pluralStringResource(R.plurals.works, works, works)
        val gallery = if (inGallery > 0) " · " + stringResource(R.string.in_gallery_count, inGallery) else ""
        Text(count + gallery, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleSmall)
    }
}
