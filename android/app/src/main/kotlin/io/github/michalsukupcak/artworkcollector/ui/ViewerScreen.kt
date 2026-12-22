package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.michalsukupcak.artworkcollector.data.Status
import io.github.michalsukupcak.artworkcollector.data.Work
import io.github.michalsukupcak.artworkcollector.data.subjectLabel
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun ViewerScreen(
    works: List<Work>, start: Int, selection: List<String>,
    onToggle: (Work) -> Unit, onArtist: (Work) -> Unit, onBack: () -> Unit,
) {
    val pager = rememberPagerState(start) { works.size }
    val scope = rememberCoroutineScope()
    var details by rememberSaveable { mutableStateOf(true) }
    var controls by rememberSaveable { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    val work = works[pager.currentPage.coerceIn(works.indices)]

    val stage = @Composable { modifier: Modifier ->
        BoxWithConstraints(modifier) {
            Glow(work.thumb, strength = .3f, background = Color.Black)
            // With no room at all, which can happen for a moment while the phone turns, a pager runs on to its last page.
            if (constraints.maxWidth > 0 && constraints.maxHeight > 0) HorizontalPager(pager, Modifier.fillMaxSize(), key = { works[it].id }, userScrollEnabled = !zoomed, beyondViewportPageCount = 1) { page ->
                ZoomablePicture(
                    works[page], active = page == pager.currentPage,
                    onZoomed = { if (page == pager.currentPage) zoomed = it }, onTap = { controls = !controls }, onDismiss = onBack,
                )
            }
            androidx.compose.animation.AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut()) {
                TopRow(work, pager.currentPage, works.size, work.id in selection, details, onBack, { onToggle(work) }, { details = !details })
            }
            if (isWide()) {
                RoundButton(Icons.Back, "Previous work", { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }, Modifier.align(Alignment.CenterStart).padding(16.dp), pager.currentPage > 0)
                RoundButton(Icons.Next, "Next work", { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, Modifier.align(Alignment.CenterEnd).padding(16.dp), pager.currentPage < works.lastIndex)
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (isWide()) Row {
            stage(Modifier.weight(1f).fillMaxHeight())
            AnimatedVisibility(details && controls) {
                Surface(Modifier.width(340.dp).fillMaxHeight(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Details(work, onArtist, Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)))
                }
            }
        } else Column {
            stage(Modifier.weight(1f).fillMaxWidth())
            AnimatedVisibility(details && controls, enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(), exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()) {
                Surface(shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Details(work, onArtist, Modifier.fillMaxWidth().heightIn(max = 380.dp).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)))
                }
            }
        }
    }
}

@Composable
private fun TopRow(work: Work, page: Int, count: Int, selected: Boolean, details: Boolean, onBack: () -> Unit, onSelect: () -> Unit, onDetails: () -> Unit) = Row(
    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start)).padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    RoundButton(Icons.Close, "Close", onBack)
    Box(Modifier.weight(1f)) {
        Text(
            "${page + 1} of $count",
            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .8f), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
    if (work.status == Status.Browsing) RoundButton(Icons.Check, if (selected) "Remove from selection" else "Select", onSelect, active = selected)
    RoundButton(Icons.Info, "Details", onDetails, active = details)
}

/** Pinch or double tap to zoom, drag to move, tap to hide the controls, drag down to close. */
@Composable
private fun ZoomablePicture(work: Work, active: Boolean, onZoomed: (Boolean) -> Unit, onTap: () -> Unit, onDismiss: () -> Unit) {
    var area by remember { mutableStateOf(IntSize.Zero) }
    var picture by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()

    fun clamped(o: Offset, s: Float): Offset {
        val x = ((picture.width * s - area.width) / 2).coerceAtLeast(0f)
        val y = ((picture.height * s - area.height) / 2).coerceAtLeast(0f)
        return Offset(o.x.coerceIn(-x, x), o.y.coerceIn(-y, y))
    }
    /** Zooms so that the point under the fingers stays there. */
    fun zoomTo(target: Float, focus: Offset, pan: Offset = Offset.Zero) {
        val next = target.coerceIn(1f, MAX_ZOOM)
        val from = focus - Offset(area.width / 2f, area.height / 2f)
        offset = clamped((offset - from) * (next / scale) + from + pan, next)
        scale = next
        onZoomed(next > 1.01f)
    }
    suspend fun animateTo(target: Float, focus: Offset) {
        val steps = Animatable(scale)
        steps.animateTo(target) { zoomTo(value, focus) }
        zoomTo(target, focus)
    }
    LaunchedEffect(active) { if (!active) { scale = 1f; offset = Offset.Zero } else onZoomed(scale > 1.01f) }

    BoxWithConstraints(
        Modifier.fillMaxSize().onSizeChanged { area = it }
            .pointerInput(work.id) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { scope.launch { animateTo(if (scale > 1.01f) 1f else 2.5f, it) } },
                )
            }
            .pointerInput(work.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var moved = Offset.Zero
                    var dismissing = false
                    var pinched = false
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        val pan = event.calculatePan()
                        if (fingers > 1 || (scale > 1.01f && !dismissing)) {
                            pinched = pinched || fingers > 1
                            if (fingers > 0) zoomTo(scale * event.calculateZoom(), event.calculateCentroid(), pan)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (!pinched && event.changes.none { it.isConsumed }) {
                            moved += pan
                            if (!dismissing && moved.y > viewConfiguration.touchSlop && moved.y > 2 * abs(moved.x)) dismissing = true
                            if (dismissing) {
                                offset = Offset(moved.x, moved.y.coerceAtLeast(0f))
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    if (dismissing) {
                        if (offset.y > area.height * .16f) onDismiss()
                        else scope.launch {
                            val from = offset
                            Animatable(1f).animateTo(0f) { offset = from * value }
                        }
                    }
                }
            },
        Alignment.Center,
    ) {
        val thumb = work.thumb
        if (thumb == null) {
            Text("No image for this work yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            return@BoxWithConstraints
        }
        val shown = work.display ?: thumb
        val width = minOf(maxWidth, maxHeight * shown.ratio)
        key(work.id) {
            AsyncImage(
                ImageRequest.Builder(LocalContext.current).data(shown.url)
                    .placeholderMemoryCacheKey(thumb.url)
                    .apply { if (work.display == null) memoryCacheKey(thumb.url) else size(coil3.size.Size.ORIGINAL) }
                    .build(),
                "${work.title}, ${work.artist.name}, ${work.year}",
                Modifier.graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }
                    .flies("work-${work.id}".takeIf { active }).size(width, width / shown.ratio).onSizeChanged { picture = it },
                contentScale = ContentScale.Fit,
            )
        }
    }
}

private const val MAX_ZOOM = 6f

@Composable
private fun Details(work: Work, onArtist: (Work) -> Unit, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    val colors = MaterialTheme.colorScheme
    val record = work.record
    Column(Modifier.verticalScroll(rememberScrollState()).then(modifier).padding(20.dp), Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(work.title, style = MaterialTheme.typography.headlineSmall)
            work.originalTitle?.let { Text(it, color = colors.onSurfaceVariant) }
            Text(work.year, color = colors.onSurfaceVariant)
        }
        PillButton("${work.artist.name}, ${work.artist.years}", Icons.Arrow, { onArtist(work) }, iconLast = true)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (work.attributed) Fact("Attribution", "Attributed to ${work.artist.name}")
            Fact("Subject", subjectLabel(work.subject))
            Fact("Style", record.style.ifBlank { work.artist.movements.joinToString() })
            Fact("Medium", record.medium)
            Fact("Dimensions", record.dimensions)
            Fact("Location", record.location)
            FactLink("Source", work.source.site.ifBlank { "Source page" }, work.source.pageUrl)
            if (work.source.credit.isNotBlank()) FactLink("Photo", "${work.source.licence}, resized", work.source.licenceUrl, "${work.source.credit}, ")
        }
        val original = work.source.imageUrl.ifBlank { work.source.pageUrl }
        if (original.isNotBlank()) PillButton("Open full-size original", Icons.External, { uri.openUri(original) }, Modifier.fillMaxWidth(), iconLast = true, filled = true)
        if (work.status == Status.Browsing) Text(
            "This is the Browsing thumbnail. To get it in high resolution, select it and send the request from the artist’s page.",
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun Fact(label: String, value: String) {
    if (value.isNotBlank()) FactRow(label) { Text(value, style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun FactLink(label: String, text: String, url: String, before: String = "") {
    if (url.isBlank()) return
    val style = TextLinkStyles(SpanStyle(MaterialTheme.colorScheme.secondary))
    FactRow(label) {
        Text(buildAnnotatedString { append(before); withLink(LinkAnnotation.Url(url, style)) { append(text) } }, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FactRow(label: String, value: @Composable () -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Text(label, Modifier.width(96.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    value()
}
