package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.ArtistOrder
import io.github.michalsukupcak.artworkcollector.data.Work

private val NUMBERS = "No One Two Three Four Five Six Seven Eight Nine Ten Eleven Twelve Thirteen Fourteen Fifteen Sixteen Seventeen Eighteen Nineteen Twenty".split(" ")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(collection: ArtCollection, refreshing: Boolean, offline: Boolean, onRefresh: () -> Unit, onSearch: () -> Unit, onArtist: (String) -> Unit) {
    var order by rememberSaveable { mutableStateOf(ArtistOrder.Born) }
    val groups = remember(collection, order) { collection.grouped(order) }
    val n = collection.artists.size
    // Only the pull itself shows the spinner; the quiet check at start doesn't.
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(refreshing) { if (!refreshing) pulled = false }
    Box(Modifier.fillMaxSize()) {
        Glow(remember(collection) { collection.artists.firstNotNullOfOrNull { collection.cover(it) } }?.thumb)
        PullToRefreshBox(pulled && refreshing, { pulled = true; onRefresh() }) {
            LazyVerticalGrid(
                GridCells.Adaptive(320.dp), Modifier.fillMaxSize(), contentPadding = pagePadding(),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item("head", { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        PageTitle(
                            "${NUMBERS.getOrElse(n) { "$n" }} ${if (n == 1) collection.noun.removeSuffix("s") else collection.noun}",
                            "${collection.span.first}–${collection.span.last} · " + if (offline) "offline, showing the saved copy" else "${plural(collection.thumbUrls.size, "painting")} collected so far",
                        )
                        Surface(onSearch, Modifier.fillMaxWidth(), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .8f)) {
                            Row(Modifier.height(52.dp).padding(horizontal = 18.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                                Icon(Icons.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Search artists and titles", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        ScrollRow { for (o in ArtistOrder.entries) ChoiceChip(o.label, o == order, { order = o }) }
                    }
                }
                val seen = mutableSetOf<String>()
                for (group in groups) {
                    if (group.title != null) item("group-${group.title}", { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.padding(top = 12.dp).animateItem(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Text(group.title, style = MaterialTheme.typography.titleLarge)
                            Text("${group.artists.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    // An artist with two movements appears twice; the first card keeps the plain key so it glides on re-sorting.
                    val cards = group.artists.map { it to seen.add(it.id) }
                    items(cards, { (a, first) -> if (first) a.id else "${a.id}-${group.title}" }) { (artist, first) ->
                        ArtistCard(artist, collection, { onArtist(artist.id) }, Modifier.animateItem(), flies = first)
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(collection: ArtCollection, onBack: () -> Unit, onArtist: (String) -> Unit, onWork: (Work, List<Work>) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val artists = remember(collection, query) { collection.searchArtists(query) }
    val works = remember(collection, query) { collection.searchWorks(query) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!opened) { opened = true; focus.requestFocus() } }

    Column(Modifier.fillMaxSize().imePadding()) {
        val page = pagePadding(top = 8.dp, bottom = 24.dp)
        TextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = page.calculateTopPadding()).focusRequester(focus),
            placeholder = { Text("Artists and titles, in any language") },
            leadingIcon = { IconButton(onBack) { Icon(Icons.Back, "Back") } },
            trailingIcon = { if (query.isNotEmpty()) IconButton({ query = ""; focus.requestFocus() }) { Icon(Icons.Close, "Clear") } },
            singleLine = true, shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions { focusManager.clearFocus() },
            colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
        )
        if (query.isNotBlank() && artists.isEmpty() && works.isEmpty()) {
            Message("Nothing found", "No artist name or artwork title matches “${query.trim()}”.")
            return@Column
        }
        LazyVerticalStaggeredGrid(
            workColumns(), Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 16.dp, 16.dp, page.calculateBottomPadding()),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalItemSpacing = 12.dp,
        ) {
            if (artists.isNotEmpty()) item("artists", span = StaggeredGridItemSpan.FullLine) { Heading("Artists", artists.size) }
            items(artists, { "a-${it.id}" }, span = { StaggeredGridItemSpan.FullLine }) { ArtistCard(it, collection, { onArtist(it.id) }, Modifier.animateItem()) }
            if (works.isNotEmpty()) item("works", span = StaggeredGridItemSpan.FullLine) { Heading("Works", works.size) }
            items(works, { it.id }) { WorkCard(it, { onWork(it, works) }, Modifier.animateItem(), showArtist = true) }
        }
    }
}

@Composable
private fun Heading(text: String, count: Int) = Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
    Text(text, style = MaterialTheme.typography.titleLarge)
    Text("$count", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
