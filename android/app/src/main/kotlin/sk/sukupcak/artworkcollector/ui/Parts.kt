package sk.sukupcak.artworkcollector.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.Artist
import sk.sukupcak.artworkcollector.data.UNKNOWN
import sk.sukupcak.artworkcollector.data.Work
import sk.sukupcak.artworkcollector.data.subjectLabel
import kotlin.math.roundToInt

/** The room that the navigation, the system bars and a camera cutout take from every page. */
val LocalFrame = compositionLocalOf { PaddingValues() }

/** The size of the window in dp. */
@Composable
fun windowSize(): DpSize {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(size.width.toDp(), size.height.toDp()) }
}

/** From this width on, navigation is at the side and lists have more columns. */
val DpSize.wide get() = width >= 600.dp

/** From this width on, there is room for texts beside a grid. */
val DpSize.veryWide get() = width >= 1000.dp

@Composable
fun Work.yearLabel() = if (year == UNKNOWN) stringResource(R.string.year_unknown) else year

@Composable
fun Work.yearAndSubject() = listOf(yearLabel(), subjectLabel(subject)).filter { it.isNotEmpty() }.joinToString(" · ")

/** "1789–1854 · English · Romanticism" */
fun Artist.facts(movement: String = movements.joinToString(", ")) =
    listOf(years, nationality, movement).filter { it.isNotEmpty() }.joinToString(" · ")

@Composable
fun Glyph(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Icon(painterResource(icon), null, modifier.size(size), tint)

@Composable
fun ActionIcon(@DrawableRes icon: Int, @StringRes label: Int, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) =
    IconButton(onClick) { Icon(painterResource(icon), stringResource(label), tint = tint) }

@Composable
fun BackIcon(onClick: () -> Unit) = ActionIcon(R.drawable.ic_arrow_back, R.string.back, onClick = onClick)

@Composable
fun ButtonLabel(@DrawableRes icon: Int, text: String) {
    Glyph(icon, size = ButtonDefaults.IconSize, tint = LocalContentColor.current)
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** The small copy of a painting, or a sign that it is missing or didn't load. */
@Composable
fun Thumb(work: Work, modifier: Modifier = Modifier, description: String? = null, label: Boolean = false) {
    var failed by remember(work.id) { mutableStateOf(false) }
    val picture = work.thumb
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainer), Alignment.Center) {
        if (picture != null) {
            AsyncImage(
                picture.url, description, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                onState = { state ->
                    if (state is AsyncImagePainter.State.Error) failed = true
                    if (state is AsyncImagePainter.State.Success) failed = false
                },
            )
        }
        if (picture == null || failed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Glyph(if (failed) R.drawable.ic_broken_image else R.drawable.ic_hide_image)
                if (label) {
                    Text(
                        stringResource(if (failed) R.string.picture_failed else R.string.no_picture),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** One painting or artist in a list. */
@Composable
fun ListRow(work: Work?, title: String, text: String, modifier: Modifier = Modifier, initials: String = "", end: String = "", onClick: () -> Unit) {
    Row(
        modifier.clickable(onClick = onClick).fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        val picture = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
        if (work != null) {
            Thumb(work, picture)
        } else {
            Box(picture.background(MaterialTheme.colorScheme.surfaceContainerHigh), Alignment.Center) {
                Text(initials, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (end.isNotEmpty()) Text(end, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
    }
}

/** What a page says when it has nothing to show. It scrolls, so that it fits any text size and can be pulled down. */
@Composable
fun EmptyPage(
    @DrawableRes icon: Int, title: String, text: String, modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(), action: @Composable () -> Unit = {},
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(40.dp, 32.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Glyph(icon, size = 40.dp)
        Text(title, Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Box(Modifier.padding(top = 16.dp)) { action() }
    }
}

/** A button that opens the list of orders, with the current one checked. */
@Composable
fun <T> SortMenu(orders: Map<T, Int>, current: T, onSort: (T) -> Unit, button: @Composable (open: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        button { open = true }
        DropdownMenu(
            open, { open = false }, Modifier.width(220.dp),
            shape = RoundedCornerShape(16.dp), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            for ((order, name) in orders) {
                val chosen = order == current
                DropdownMenuItem(
                    { Text(stringResource(name), style = MaterialTheme.typography.bodyLarge) },
                    { open = false; onSort(order) },
                    Modifier.background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .semantics { selected = chosen; role = Role.RadioButton },
                    leadingIcon = { if (chosen) Glyph(R.drawable.ic_check, tint = MaterialTheme.colorScheme.onSecondaryContainer) else Spacer(Modifier.size(24.dp)) },
                    colors = MenuDefaults.itemColors(
                        textColor = if (chosen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        }
    }
}

/** "All" and one chip for each group of works, in one line that scrolls sideways. */
@Composable
fun <T> Filters(all: Int, counts: List<Triple<T, String, Int>>, chosen: T?, modifier: Modifier = Modifier, onChoose: (T?) -> Unit) {
    Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
        Chip(stringResource(R.string.all), all, chosen == null) { onChoose(null) }
        for ((key, name, count) in counts) Chip(name, count, key == chosen) { onChoose(if (key == chosen) null else key) }
    }
}

@Composable
private fun Chip(name: String, count: Int, chosen: Boolean, onClick: () -> Unit) = FilterChip(
    chosen, onClick,
    label = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name)
            Text("$count", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    },
    leadingIcon = if (chosen) ({ Glyph(R.drawable.ic_check, size = 18.dp, tint = MaterialTheme.colorScheme.onSecondaryContainer) }) else null,
    colors = FilterChipDefaults.filterChipColors(labelColor = MaterialTheme.colorScheme.onSurface),
    border = FilterChipDefaults.filterChipBorder(true, chosen, borderColor = MaterialTheme.colorScheme.outline),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun barColors(container: Color = MaterialTheme.colorScheme.background, scrolled: Color = MaterialTheme.colorScheme.surfaceContainer) =
    TopAppBarDefaults.topAppBarColors(containerColor = container, scrolledContainerColor = scrolled)

/** Moves this part up and out of sight as far as the bar's scroll state says, and gives the room to what is below it. */
@OptIn(ExperimentalMaterial3Api::class)
fun Modifier.collapsing(state: TopAppBarState) = clipToBounds().layout { measurable, constraints ->
    val content = measurable.measure(constraints)
    if (state.heightOffsetLimit != -content.height.toFloat()) state.heightOffsetLimit = -content.height.toFloat()
    val offset = state.heightOffset.roundToInt()
    layout(content.width, (content.height + offset).coerceAtLeast(0)) { content.place(0, offset) }
}

fun Context.open(url: String) = launch(Intent(Intent.ACTION_VIEW, url.toUri()))

fun Context.share(text: String) =
    launch(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

private fun Context.launch(intent: Intent) = try {
    startActivity(intent)
} catch (_: ActivityNotFoundException) {
    Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
}
