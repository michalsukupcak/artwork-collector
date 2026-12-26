package sk.sukupcak.artworkcollector.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sk.sukupcak.artworkcollector.AppViewModel
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.Artist
import sk.sukupcak.artworkcollector.data.RequestKind
import sk.sukupcak.artworkcollector.data.Status
import sk.sukupcak.artworkcollector.data.Work
import sk.sukupcak.artworkcollector.data.sorted
import sk.sukupcak.artworkcollector.data.subjectLabel
import kotlinx.coroutines.launch

private val TAB_TITLES = mapOf(Status.Browsing to R.string.browsing, Status.Gallery to R.string.gallery, Status.Hidden to R.string.hidden)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistScreen(model: AppViewModel, go: Go, id: String) {
    val collection = model.collection ?: return
    val artist = collection.artist(id)
    if (artist == null) {
        // The artist was removed from the collection in the meantime.
        LaunchedEffect(Unit) { go.back() }
        return
    }
    val works = remember(collection, id, model.workOrder) { Status.entries.associateWith { collection.works(id, it).sorted(model.workOrder) } }
    val selection = model.selection.filter { it.startsWith("$id/") }
    val choosing = selection.isNotEmpty()
    BackHandler(choosing) { model.clearSelection() }

    val frame = LocalFrame.current
    val direction = LocalLayoutDirection.current
    val window = windowSize()
    val pager = rememberPagerState { Status.entries.size }
    val scope = rememberCoroutineScope()
    var about by rememberSaveable { mutableStateOf(false) }
    var request by rememberSaveable { mutableStateOf<RequestKind?>(null) }

    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(snapAnimationSpec = null)
    var nameHeight by remember { mutableIntStateOf(0) }
    // Beside the name there is always room on a tablet. On a phone it moves into the bar once it has scrolled away.
    val nameInBar by remember(window.wide) { derivedStateOf { window.wide || nameHeight > 0 && -scroll.state.heightOffset >= nameHeight } }
    val collapsed by remember(window.veryWide) { derivedStateOf { !window.veryWide && scroll.state.collapsedFraction > .99f && scroll.state.heightOffsetLimit < -1f } }
    val headColor by animateColorAsState(if (collapsed) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.background, label = "head")
    LaunchedEffect(choosing) {
        if (choosing && !window.veryWide) animate(scroll.state.heightOffset, scroll.state.heightOffsetLimit) { offset, _ -> scroll.state.heightOffset = offset }
    }
    val noWorks = works.values.all { it.isEmpty() }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(start = frame.calculateStartPadding(direction), end = frame.calculateEndPadding(direction))
                .nestedScroll(scroll.nestedScrollConnection),
        ) {
            AnimatedContent(choosing, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "bar") { chosen ->
                if (chosen) {
                    TopAppBar(
                        { Text(stringResource(R.string.selected_count, selection.size)) },
                        navigationIcon = { ActionIcon(R.drawable.ic_close, R.string.stop_choosing, onClick = model::clearSelection) },
                        colors = barColors(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                } else {
                    TopAppBar(
                        {
                            val alpha by animateFloatAsState(if (nameInBar) 1f else 0f, label = "name")
                            Column(Modifier.graphicsLayer { this.alpha = alpha }) {
                                // Read out only here or in the head, never twice.
                                if (nameInBar) Text(artist.name, Modifier.semantics { heading() }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (window.wide) Facts(artist, maxLines = 1)
                            }
                        },
                        navigationIcon = { BackIcon(go::back) },
                        actions = {
                            if (!noWorks) ActionIcon(R.drawable.ic_view_timeline, R.string.show_on_timeline) { go.years(artist) }
                            if (works.getValue(Status.entries[pager.currentPage]).size > 1) {
                                SortMenu(WORK_ORDERS, model.workOrder, model::sortWorks) { open -> ActionIcon(R.drawable.ic_sort, R.string.sort, onClick = open) }
                            }
                        },
                        colors = barColors(headColor),
                    )
                }
            }
            if (noWorks) {
                if (!window.wide) Column(Modifier.padding(horizontal = 16.dp)) { Name(artist); Facts(artist) }
                val hint = stringResource(R.string.no_works_hint, artist.name)
                EmptyPage(R.drawable.ic_imagesmode, stringResource(R.string.no_works), hint, padding = PaddingValues(bottom = frame.calculateBottomPadding()))
                return@Column
            }
            Row {
                Column(Modifier.weight(1f)) {
                    // Dragging the head scrolls the page too, so it can always be opened again.
                    Column(Modifier.background(headColor).scrollable(rememberScrollableState { 0f }, Orientation.Vertical)) {
                        if (!window.veryWide) {
                            Column(Modifier.collapsing(scroll.state).fillMaxWidth().padding(horizontal = 16.dp)) {
                                if (!window.wide) {
                                    Name(artist, Modifier.onSizeChanged { nameHeight = it.height })
                                    Facts(artist)
                                }
                                // With large text the first lines of the life would fill the screen.
                                if (artist.life.isNotEmpty() && LocalDensity.current.fontScale < LARGE_TEXT) {
                                    Text(
                                        artist.life, Modifier.padding(top = 12.dp), color = SoftText, style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 3, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    { about = true }, Modifier.padding(bottom = 8.dp), contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                                ) { Text(stringResource(R.string.about, artist.name)) }
                            }
                        }
                        Tabs(pager.currentPage, works.values.map { it.size }) { scope.launch { pager.animateScrollToPage(it) } }
                    }
                    HorizontalPager(pager, Modifier.fillMaxSize(), key = { it }) { page ->
                        when (val status = Status.entries[page]) {
                            Status.Hidden -> HiddenWorks(works.getValue(status))
                            else -> Works(model, go, status, works.getValue(status), selection)
                        }
                    }
                }
                if (window.veryWide) {
                    Column(
                        Modifier.width(344.dp).verticalScroll(rememberScrollState())
                            .padding(24.dp, 8.dp, 24.dp, 24.dp + frame.calculateBottomPadding()),
                    ) { AboutTexts(artist) }
                }
            }
        }
        AnimatedVisibility(
            choosing && request == null, Modifier.align(Alignment.BottomCenter).padding(frame).padding(bottom = 16.dp),
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
        ) { SelectionToolbar { request = it } }
    }

    if (about) {
        ModalBottomSheet({ about = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
                Text(stringResource(R.string.about, artist.name), Modifier.padding(bottom = 16.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                AboutTexts(artist)
            }
        }
    }
    request?.let { kind ->
        if (choosing) RequestSheet(kind, selection.mapNotNull(collection::work)) { request = null } else request = null
    }
}

@Composable
private fun Name(artist: Artist, modifier: Modifier = Modifier) =
    Text(artist.name, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)

@Composable
private fun Facts(artist: Artist, maxLines: Int = 3) = Text(
    artist.facts(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
    maxLines = maxLines, overflow = TextOverflow.Ellipsis,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutTexts(artist: Artist) {
    val context = LocalContext.current
    for ((title, text) in listOf(R.string.life to artist.life, R.string.style to artist.style)) {
        if (text.isEmpty()) continue
        SmallTitle(title)
        Text(text, Modifier.padding(top = 4.dp, bottom = 16.dp), color = SoftText)
    }
    if (artist.links.isEmpty()) return
    SmallTitle(R.string.read_more)
    FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
        for (link in artist.links) {
            FilledTonalButton({ context.open(link.url) }) { ButtonLabel(R.drawable.ic_open_in_new, link.label) }
        }
    }
}

@Composable
private fun SmallTitle(title: Int) = Text(
    stringResource(title), Modifier.semantics { heading() }, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleSmall,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Tabs(current: Int, counts: List<Int>, onOpen: (Int) -> Unit) {
    val tabs = @Composable {
        for ((i, title) in TAB_TITLES.values.withIndex()) {
            Tab(
                i == current, { onOpen(i) }, unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = { Text(stringResource(R.string.tab_count, stringResource(title), counts[i]), maxLines = 1) },
            )
        }
    }
    val divider = @Composable { HorizontalDivider() }
    if (!windowSize().wide && LocalDensity.current.fontScale >= LARGE_TEXT) {
        PrimaryScrollableTabRow(current, containerColor = Color.Transparent, edgePadding = 0.dp, divider = divider, tabs = tabs)
    } else {
        PrimaryTabRow(current, Modifier.widthIn(max = if (windowSize().wide) 420.dp else 600.dp), containerColor = Color.Transparent, divider = divider, tabs = tabs)
    }
}

@Composable
private fun Works(model: AppViewModel, go: Go, status: Status, works: List<Work>, selection: List<String>) {
    val browsing = status == Status.Browsing
    val bottom = LocalFrame.current.calculateBottomPadding()
    if (works.isEmpty()) {
        EmptyPage(
            R.drawable.ic_imagesmode, stringResource(if (browsing) R.string.no_works else R.string.nothing_in_gallery),
            if (browsing) stringResource(R.string.no_works_hint, "") else stringResource(R.string.artist_gallery_hint),
            padding = PaddingValues(bottom = bottom),
        )
        return
    }
    val subjects = remember(works) { works.filter { it.subject.isNotEmpty() }.groupingBy { it.subject }.eachCount().toSortedMap().map { (s, n) -> Triple(s, subjectLabel(s), n) } }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    val subject = filter?.takeIf { s -> subjects.any { it.first == s } }
    val shown = remember(works, subject) { if (subject == null) works else works.filter { it.subject == subject } }
    Column(Modifier.fillMaxSize()) {
        if (browsing && subjects.size > 1) Filters(works.size, subjects, subject) { filter = it }
        // Room for the toolbar, so that it never covers the last paintings.
        val end = if (selection.isEmpty()) 16.dp else 104.dp
        WorkGrid(
            shown, { it.yearAndSubject() }, PaddingValues(16.dp, if (browsing) 4.dp else 16.dp, 16.dp, bottom + end),
            { go.viewer(shown, it, selecting = browsing) },
            state = key(subject, model.workOrder) { rememberLazyStaggeredGridState() },
            selection = if (browsing) selection else null, onToggle = model::toggle, badge = browsing,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HiddenWorks(works: List<Work>) {
    val bottom = LocalFrame.current.calculateBottomPadding()
    if (works.isEmpty()) {
        EmptyPage(R.drawable.ic_visibility_off, stringResource(R.string.nothing_hidden), stringResource(R.string.nothing_hidden_hint), padding = PaddingValues(bottom = bottom))
        return
    }
    val context = LocalContext.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottom + 16.dp)) {
        items(works, { it.id }) { work ->
            Column(Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp)) {
                Text(work.title)
                Text(work.yearAndSubject(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val source = work.source.site.ifEmpty { stringResource(R.string.source_page) }
                    for ((name, url) in listOf(source to work.pageUrl, stringResource(R.string.original_image) to work.imageUrl)) {
                        if (url == null) continue
                        TextButton(
                            { context.open(url) }, contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                        ) { ButtonLabel(R.drawable.ic_open_in_new, name) }
                    }
                }
            }
            HorizontalDivider()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectionToolbar(onRequest: (RequestKind) -> Unit) = HorizontalFloatingToolbar(
    expanded = true,
    colors = FloatingToolbarDefaults.standardFloatingToolbarColors(toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
) {
    Button({ onRequest(RequestKind.Gallery) }) { ButtonLabel(R.drawable.ic_imagesmode, stringResource(R.string.move_to_gallery)) }
    TextButton(
        { onRequest(RequestKind.Hide) }, Modifier.padding(start = 8.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) { ButtonLabel(R.drawable.ic_visibility_off, stringResource(R.string.hide)) }
}
