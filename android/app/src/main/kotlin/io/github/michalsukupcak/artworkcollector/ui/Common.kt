package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.michalsukupcak.artworkcollector.data.Link
import io.github.michalsukupcak.artworkcollector.data.Picture
import io.github.michalsukupcak.artworkcollector.data.Work

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalScreenScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Makes the same picture on two screens fly from one to the other. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.flies(key: String?): Modifier {
    val shared = LocalSharedScope.current
    val screen = LocalScreenScope.current
    if (key == null || shared == null || screen == null) return this
    return with(shared) { this@flies.sharedElement(rememberSharedContentState(key), screen) }
}

/** Screen edges plus the page margin, with room for the navigation bar below. */
@Composable
fun pagePadding(top: Dp = 20.dp, bottom: Dp = 112.dp): PaddingValues {
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val dir = LocalLayoutDirection.current
    return PaddingValues(
        start = safe.calculateStartPadding(dir) + 16.dp,
        top = safe.calculateTopPadding() + top,
        end = safe.calculateEndPadding(dir) + 16.dp,
        bottom = safe.calculateBottomPadding() + bottom,
    )
}

@Composable
fun Thumbnail(picture: Picture?, description: String?, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Crop) {
    if (picture == null) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh), Alignment.Center) {
            Text("No image", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    AsyncImage(
        ImageRequest.Builder(LocalContext.current).data(picture.url).memoryCacheKey(picture.url).build(),
        description, modifier.background(MaterialTheme.colorScheme.surfaceContainer), contentScale = scale,
    )
}

/** A soft light taken from a painting. It is loaded a few pixels wide, so scaling it up blurs it on every Android version. */
@Composable
fun Glow(picture: Picture?, modifier: Modifier = Modifier, strength: Float = .45f, background: Color = MaterialTheme.colorScheme.background) {
    Crossfade(picture?.url, modifier.fillMaxSize(), tween(900), label = "glow") { url ->
        Box(Modifier.fillMaxSize()) {
            if (url != null) {
                AsyncImage(
                    ImageRequest.Builder(LocalContext.current).data(url).size(12).memoryCacheKey("$url#glow").build(),
                    null, Modifier.fillMaxWidth().heightIn(max = 460.dp).fillMaxSize().alpha(strength),
                    contentScale = ContentScale.Crop, filterQuality = FilterQuality.High,
                )
                Box(Modifier.fillMaxWidth().heightIn(max = 460.dp).fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, background))))
            }
        }
    }
}

@Composable
fun PageTitle(title: String, subtitle: String, modifier: Modifier = Modifier) = Column(modifier, Arrangement.spacedBy(4.dp)) {
    Text(title, style = MaterialTheme.typography.displaySmall)
    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun Message(title: String, text: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) =
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        action?.invoke()
    }

/** One choice out of a row. The chosen chip is lighter and squarer. */
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, count: Int? = null) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHigh, label = "chip")
    val ink = if (selected) colors.onPrimary else colors.onSurface
    Row(
        modifier.clip(RoundedCornerShape(if (selected) 12.dp else 20.dp)).background(fill)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 40.dp).padding(horizontal = 16.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        Text(label, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        if (count != null) Text("$count", color = ink.copy(alpha = .65f), style = MaterialTheme.typography.labelMedium)
    }
}

/** A row that scrolls sideways when it doesn't fit. */
@Composable
fun ScrollRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp), Alignment.CenterVertically, content)

@Composable
fun <T> SortMenu(options: List<T>, current: T, label: (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        PillButton(label(current), Icons.Sort, { open = true })
        DropdownMenu(open, { open = false }, shape = RoundedCornerShape(20.dp)) {
            for (option in options) DropdownMenuItem(
                { Text(label(option)) },
                { onPick(option); open = false },
                trailingIcon = { if (option == current) Icon(Icons.Check, "Chosen") },
            )
        }
    }
}

@Composable
fun PillButton(
    text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier,
    iconLast: Boolean = false, filled: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick, modifier, shape = CircleShape,
        color = if (filled) colors.primary else colors.surfaceContainerHigh,
        contentColor = if (filled) colors.onPrimary else colors.onSurface,
    ) {
        Row(Modifier.heightIn(min = 40.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            if (!iconLast) Icon(icon, null, Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (iconLast) Icon(icon, null, Modifier.size(18.dp))
        }
    }
}

@Composable
fun RoundButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, active: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick, modifier.size(48.dp).semantics { contentDescription = description }, enabled, CircleShape,
        color = if (active) colors.primary else colors.surfaceContainerHigh.copy(alpha = .88f),
        contentColor = if (active) colors.onPrimary else colors.onSurface.copy(alpha = if (enabled) 1f else .35f),
    ) { Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(22.dp)) } }
}

@Composable
fun Tag(text: String) = Text(
    text, Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
    color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.labelMedium,
)

@Composable
fun Links(links: List<Link>) {
    val uri = LocalUriHandler.current
    ScrollRow { for (link in links) PillButton(link.label.ifBlank { "Read more" }, Icons.External, { uri.openUri(link.url) }, iconLast = true) }
}

@Composable
fun TextSection(title: String, text: String, maxLines: Int = Int.MAX_VALUE) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
}

fun plural(n: Int, one: String, many: String = one + "s") = "$n ${if (n == 1) one else many}"

fun workLine(work: Work) = listOf(work.year, io.github.michalsukupcak.artworkcollector.data.subjectLabel(work.subject)).filter { it.isNotBlank() }.joinToString(" · ")
