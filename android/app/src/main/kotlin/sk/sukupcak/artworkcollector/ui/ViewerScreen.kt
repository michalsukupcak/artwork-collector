package sk.sukupcak.artworkcollector.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import sk.sukupcak.artworkcollector.AppViewModel
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.Status
import sk.sukupcak.artworkcollector.data.Work
import sk.sukupcak.artworkcollector.data.subjectLabel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.Viewport
import me.saket.telephoto.ExperimentalTelephotoApi
import me.saket.telephoto.zoomable.ZoomableImageState
import me.saket.telephoto.zoomable.ZoomableState
import me.saket.telephoto.zoomable.spatial.CoordinateSpace
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState

/** One painting on black. Swiping goes through the list it was opened from. */
@Composable
fun ViewerScreen(model: AppViewModel, go: Go, page: ViewerPage) {
    val collection = model.collection ?: return
    val works = remember(collection, page.list) { model.list(page.list).mapNotNull(collection::work) }
    if (works.isEmpty()) {
        LaunchedEffect(Unit) { go.back() }
        return
    }
    val pager = rememberPagerState(page.start.coerceAtMost(works.lastIndex)) { works.size }
    val work = works[pager.currentPage.coerceAtMost(works.lastIndex)]
    val window = windowSize()
    val sideDetails = window.width >= 840.dp && window.height >= 600.dp
    var bars by rememberSaveable { mutableStateOf(true) }
    var details by rememberSaveable(sideDetails) { mutableStateOf(sideDetails) }
    val snackbar = remember { SnackbarHostState() }
    SystemBars(bars)

    Row(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            HorizontalPager(pager, Modifier.fillMaxSize(), key = { works[it].id }, pageSpacing = 16.dp) {
                Painting(works[it], it == pager.settledPage, bars, snackbar) { bars = !bars }
            }
            androidx.compose.animation.AnimatedVisibility(bars, Modifier.align(Alignment.TopCenter), fadeIn(), fadeOut()) {
                TopBar(model, go, pager, work, page.selecting) { details = !details }
            }
            androidx.compose.animation.AnimatedVisibility(bars && !(sideDetails && details), Modifier.align(Alignment.BottomCenter), fadeIn(), fadeOut()) {
                Title(work) { details = true }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 80.dp))
        }
        if (sideDetails) {
            AnimatedVisibility(details) {
                Column(
                    Modifier.width(360.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLow).verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)).padding(24.dp),
                ) { Details(work) { go.artist(work.artist) } }
            }
        }
    }
    if (details && !sideDetails) DetailsSheet(work, { details = false }) { details = false; go.artist(work.artist) }
}

/** Without the title and buttons, the system's bars go too, so only the painting is left. */
@Composable
private fun SystemBars(show: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val controller = remember(window) { WindowCompat.getInsetsController(window, window.decorView) }
    LaunchedEffect(show) {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (show) controller.show(WindowInsetsCompat.Type.systemBars()) else controller.hide(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(controller) { onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(model: AppViewModel, go: Go, pager: PagerState, work: Work, selecting: Boolean, onDetails: () -> Unit) {
    val chosen = model.selection.count { it.startsWith(work.artist.id + "/") }
    val position = stringResource(R.string.position, pager.currentPage + 1, pager.pageCount)
    TopAppBar(
        {
            Text(
                if (selecting && chosen > 0) position + " · " + stringResource(R.string.selected_count, chosen) else position,
                color = OnPictureText, style = MaterialTheme.typography.bodyMedium,
            )
        },
        navigationIcon = { BackIcon(go::back) },
        actions = {
            if (selecting && work.status == Status.Browsing) {
                if (work.id in model.selection) {
                    ActionIcon(R.drawable.ic_check_circle_fill, R.string.is_selected, MaterialTheme.colorScheme.primary) { model.toggle(work) }
                } else {
                    ActionIcon(R.drawable.ic_check_circle, R.string.select) { model.toggle(work) }
                }
            }
            ActionIcon(R.drawable.ic_info, R.string.details, onClick = onDetails)
        },
        colors = barColors(PictureBar, PictureBar),
    )
}

@Composable
private fun Title(work: Work, onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().background(PictureBar).clickable(onClick = onClick)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).padding(16.dp),
) {
    Text(work.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
    val small = if (work.small) stringResource(R.string.small_picture) else null
    Text(
        listOfNotNull(work.artist.name, work.yearLabel(), small).joinToString(" · "),
        color = OnPictureText, style = MaterialTheme.typography.bodyMedium,
    )
}

/** A step of the zoom beyond a picture's own pixels, so that brushwork can still be seen closely. */
private val ZOOM = ZoomSpec(maxZoomFactor = 3f)

@Composable
private fun Painting(work: Work, current: Boolean, bars: Boolean, snackbar: SnackbarHostState, onTap: () -> Unit) {
    val picture = work.display ?: work.thumb
    if (picture == null) {
        Message(R.drawable.ic_hide_image, R.string.no_picture, R.string.no_picture_hint, onTap)
        return
    }
    val context = LocalContext.current
    val description = listOf(work.title, work.artist.name).joinToString(", ")
    var attempt by remember { mutableIntStateOf(0) }
    var smallFailed by remember(attempt) { mutableStateOf(false) }
    var largeFailed by remember(attempt) { mutableStateOf(false) }
    if (largeFailed && (smallFailed || work.display == null)) {
        Message(R.drawable.ic_broken_image, R.string.picture_failed, R.string.check_connection, onTap) {
            FilledTonalButton({ attempt++ }) { ButtonLabel(R.drawable.ic_refresh, stringResource(R.string.try_again)) }
        }
        return
    }

    val large = rememberZoomableImageState(rememberZoomableState(ZOOM))
    val request = remember(picture.url, attempt) {
        ImageRequest.Builder(context).data(picture.url).listener(onError = { _, _ -> largeFailed = true }).build()
    }
    var loadingOriginal by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        // The small copy is on the phone already, so there is something to see while the large picture loads.
        if (!large.isImageDisplayedInFullQuality) {
            AsyncImage(work.thumb?.url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, onError = { smallFailed = true })
        }
        Original(work, large, loading = { loadingOriginal = it }, description, onTap) {
            ZoomableAsyncImage(request, description, Modifier.fillMaxSize(), large, onClick = { onTap() })
        }
        Loading(bars && current && (loadingOriginal || !large.isImageDisplayed && !largeFailed))
    }

    // A painting that was swiped away is whole again when it comes back.
    LaunchedEffect(current) { if (!current) large.zoomableState.resetZoom() }
    val message = stringResource(R.string.large_failed)
    val again = stringResource(R.string.try_again)
    LaunchedEffect(largeFailed, current) {
        if (largeFailed && current && snackbar.showSnackbar(message, again) == SnackbarResult.ActionPerformed) attempt++
    }
}

/**
 * Loads the original once someone zooms in further than the large picture has detail, and puts it in the same place.
 * It waits underneath until it is ready, so nothing flickers or jumps.
 */
@OptIn(FlowPreview::class)
@Composable
private fun Original(
    work: Work, large: ZoomableImageState, loading: (Boolean) -> Unit, description: String, onTap: () -> Unit, picture: @Composable () -> Unit,
) {
    val url = work.original?.url
    var saved by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    val context = LocalContext.current
    if (!ready) picture()
    if (url == null) return
    LaunchedEffect(url) {
        snapshotFlow { large.zoomableState.contentTransformation.scale.scaleX }.first { it > 1f }
        loading(true)
        // Only into the phone's storage. The zoomed part is read from there, so even a huge picture fits into memory.
        val request = ImageRequest.Builder(context).data(url).size(1).memoryCachePolicy(CachePolicy.DISABLED).build()
        saved = SingletonImageLoader.get(context).execute(request) is SuccessResult
        if (!saved) loading(false)
    }
    if (!saved) return
    val original = rememberZoomableImageState(rememberZoomableState(ZOOM))
    ZoomableAsyncImage(url, if (ready) description else null, Modifier.fillMaxSize().zIndex(if (ready) 0f else -1f), original, onClick = { onTap() })
    LaunchedEffect(original) {
        snapshotFlow { original.isImageDisplayed }.first { it }
        val from = large.zoomableState
        val to = original.zoomableState
        // Not in the middle of a movement.
        snapshotFlow { from.bounds() }.debounce(STILL_MS).first()
        val place = from.bounds()
        to.zoomTo(to.contentTransformation.scale.scaleX * place.width / to.bounds().width, animationSpec = snap())
        to.panBy(place.topLeft - to.bounds().topLeft, snap())
        withTimeoutOrNull(FULL_QUALITY_MS) { snapshotFlow { original.isImageDisplayedInFullQuality }.first { it } }
        ready = true
        loading(false)
    }
}

/** Where the whole picture lies, also the parts outside the screen. */
@OptIn(ExperimentalTelephotoApi::class)
private fun ZoomableState.bounds() = with(coordinateSystem) { contentBounds(clipToViewport = false).rectIn(CoordinateSpace.Viewport) }

private const val STILL_MS = 250L
private const val FULL_QUALITY_MS = 2000L

/** Only for loading that takes a while. A picture that is on the phone already shows at once. */
@Composable
private fun Loading(loading: Boolean) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(loading) { if (loading) delay(LOADING_AFTER_MS); show = loading }
    val label = stringResource(R.string.loading_picture)
    Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).padding(top = 64.dp)) {
        AnimatedVisibility(show, enter = fadeIn(), exit = fadeOut()) {
            LinearProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = label })
        }
    }
}

private const val LOADING_AFTER_MS = 400L

@Composable
private fun Message(icon: Int, title: Int, text: Int, onTap: () -> Unit, action: @Composable () -> Unit = {}) =
    EmptyPage(icon, stringResource(title), stringResource(text), Modifier.pointerInput(onTap) { detectTapGestures { onTap() } }, action = action)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailsSheet(work: Work, onClose: () -> Unit, onArtist: () -> Unit) =
    ModalBottomSheet(onClose, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) { Details(work, onArtist) }
    }

@Composable
private fun Details(work: Work, onArtist: () -> Unit) {
    val context = LocalContext.current
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Text(work.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    work.originalTitle?.let { Text(it, color = quiet) }
    Text(work.yearLabel(), color = quiet)
    Row(Modifier.clickable(onClick = onArtist).heightIn(min = 48.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        val color = MaterialTheme.colorScheme.secondary
        Text("${work.artist.name}, ${work.artist.years}", Modifier.weight(1f, fill = false), color = color, style = MaterialTheme.typography.labelLarge)
        Glyph(R.drawable.ic_chevron_right, size = 20.dp, tint = color)
    }
    if (work.small) {
        Row(
            Modifier.padding(top = 4.dp).fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)).padding(16.dp, 12.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            Glyph(R.drawable.ic_photo_size_select_small, tint = MaterialTheme.colorScheme.secondary)
            Text(stringResource(R.string.small_picture_hint), color = OnPictureText, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Column(Modifier.padding(top = 16.dp)) {
        if (work.attributed) Fact(R.string.attribution, stringResource(R.string.attributed_to, work.artist.name))
        Fact(R.string.subject, subjectLabel(work.subject))
        Fact(R.string.style, work.record.style)
        Fact(R.string.medium, work.record.medium)
        Fact(R.string.dimensions, work.record.dimensions)
        Fact(R.string.location, work.record.location)
        val source = work.source
        Fact(R.string.source, source.site.ifEmpty { if (work.pageUrl != null) stringResource(R.string.source_page) else "" }, link = work.pageUrl)
        if (source.credit.isNotEmpty()) Fact(R.string.photo, stringResource(R.string.photo_credit, source.credit, source.licence), source.licence, work.licenceUrl)
    }
    val original = work.imageUrl ?: work.pageUrl ?: return
    FilledTonalButton({ context.open(original) }, Modifier.padding(top = 16.dp).fillMaxWidth().heightIn(min = 48.dp)) {
        ButtonLabel(R.drawable.ic_open_in_new, stringResource(R.string.open_original))
    }
}

/** One line of the details. [linked] is the part of [text] that opens [link]. */
@Composable
private fun Fact(name: Int, text: String, linked: String = text, link: String? = null) {
    if (text.isEmpty()) return
    val context = LocalContext.current
    val style = TextLinkStyles(SpanStyle(MaterialTheme.colorScheme.secondary, textDecoration = TextDecoration.Underline))
    HorizontalDivider()
    Row(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(16.dp)) {
        Text(stringResource(name), Modifier.width(96.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(
            buildAnnotatedString {
                if (link == null || linked.isEmpty()) return@buildAnnotatedString append(text)
                append(text.substringBefore(linked))
                withLink(LinkAnnotation.Clickable(link, style) { context.open(link) }) { append(linked) }
                append(text.substringAfter(linked))
            },
            Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
        )
    }
}
