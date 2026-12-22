package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.michalsukupcak.artworkcollector.AppViewModel
import io.github.michalsukupcak.artworkcollector.data.ArtCollection
import io.github.michalsukupcak.artworkcollector.data.Work
import io.github.michalsukupcak.artworkcollector.data.WorkOrder
import io.github.michalsukupcak.artworkcollector.data.sorted
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object SearchRoute
@Serializable data object GalleryRoute
@Serializable data object TimelineRoute
@Serializable data class ArtistRoute(val id: String)
@Serializable data class ArtistTimelineRoute(val id: String)
@Serializable data class ViewerRoute(val id: String)

private enum class Tab(val label: String, val icon: ImageVector, val route: Any) {
    Artists("Artists", Icons.Artists, HomeRoute),
    Gallery("Gallery", Icons.Gallery, GalleryRoute),
    Timeline("Timeline", Icons.Timeline, TimelineRoute),
}

@Composable
fun CollectorApp(model: AppViewModel) = Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    val collection = model.collection
    if (collection == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            if (model.failed) Message("The collection can’t be reached", "Check your connection. Once it has loaded, it also opens offline.") {
                PillButton("Try again", Icons.Arrow, model::refresh, Modifier.padding(top = 12.dp), iconLast = true, filled = true)
            } else CircularProgressIndicator()
        }
        return@Surface
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val tab = Tab.entries.find { entry?.destination?.hasRoute(it.route::class) == true }
    val viewing = entry?.destination?.hasRoute<ViewerRoute>() == true
    if (isWide()) Row {
        AnimatedVisibility(!viewing) { Rail(tab) { nav.open(it) } }
        Screens(nav, model, collection, Modifier.weight(1f))
    } else Box {
        Screens(nav, model, collection, Modifier)
        AnimatedVisibility(tab != null, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            PillBar(tab) { nav.open(it) }
        }
    }
    // The box is needed because a Surface stretches its direct children to fill it.
    if (!viewing) Box { StatusBarShade() }
}

/** Keeps the clock and icons readable while pictures scroll under them. */
@Composable
private fun StatusBarShade() {
    val background = MaterialTheme.colorScheme.background
    val height = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth().height(height + 8.dp).background(Brush.verticalGradient(0f to background.copy(alpha = .9f), .7f to background.copy(alpha = .7f), 1f to Color.Transparent)))
}

private fun NavHostController.open(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Screens(nav: NavHostController, model: AppViewModel, collection: ArtCollection, modifier: Modifier) = SharedTransitionLayout(modifier) {
    val openWork = { work: Work, list: List<Work> ->
        model.viewerIds = list.map { it.id }
        nav.navigate(ViewerRoute(work.id)) { launchSingleTop = true }
    }
    val openArtist = { id: String -> nav.navigate(ArtistRoute(id)) { launchSingleTop = true } }
    CompositionLocalProvider(LocalSharedScope provides this) {
        NavHost(nav, HomeRoute) {
            composable<HomeRoute> {
                CompositionLocalProvider(LocalScreenScope provides this) {
                    HomeScreen(collection, model.refreshing, model.failed, model::refresh, { nav.navigate(SearchRoute) { launchSingleTop = true } }, openArtist)
                }
            }
            composable<SearchRoute> {
                CompositionLocalProvider(LocalScreenScope provides this) { SearchScreen(collection, nav::navigateUp, openArtist, openWork) }
            }
            composable<GalleryRoute> {
                CompositionLocalProvider(LocalScreenScope provides this) { GalleryScreen(collection, openWork) }
            }
            composable<TimelineRoute> {
                TimelineScreen(collection) { nav.navigate(ArtistTimelineRoute(it)) { launchSingleTop = true } }
            }
            composable<ArtistRoute> { entry ->
                val artist = collection.artist(entry.toRoute<ArtistRoute>().id)
                if (artist == null) return@composable Gone(nav)
                CompositionLocalProvider(LocalScreenScope provides this) {
                    ArtistScreen(
                        artist, collection, model.selection, nav::navigateUp, model::toggle, openWork,
                        { nav.navigate(ArtistTimelineRoute(artist.id)) { launchSingleTop = true } },
                    ) { SelectionPanel(model.selection.mapNotNull(collection::work), model.requestKind, { k -> model.requestKind = k }, model.selection::clear, it) }
                }
            }
            composable<ArtistTimelineRoute> { entry ->
                val artist = collection.artist(entry.toRoute<ArtistTimelineRoute>().id)
                if (artist == null) return@composable Gone(nav)
                CompositionLocalProvider(LocalScreenScope provides this) {
                    ArtistTimelineScreen(artist, collection, nav::navigateUp, { openArtist(artist.id) }, openWork)
                }
            }
            composable<ViewerRoute> { entry ->
                val work = collection.work(entry.toRoute<ViewerRoute>().id)
                if (work == null) return@composable Gone(nav)
                // The list is lost if Android ends the app in the background; then step through the artist's works.
                val works = model.viewerIds.mapNotNull(collection::work).takeIf { work in it }
                    ?: collection.works(work.artist.id, work.status).sorted(WorkOrder.Year)
                CompositionLocalProvider(LocalScreenScope provides this) {
                    ViewerScreen(
                        works, works.indexOf(work), model.selection, model::toggle,
                        { nav.navigate(ArtistRoute(it.artist.id)) { popUpTo<ViewerRoute> { inclusive = true }; launchSingleTop = true } }, nav::navigateUp,
                    )
                }
            }
        }
    }
}

/** The artist or work was removed from the collection while its page was open. */
@Composable
private fun Gone(nav: NavHostController) = LaunchedEffect(Unit) { nav.navigateUp() }

@Composable
private fun PillBar(current: Tab?, onTab: (Tab) -> Unit) = Surface(
    Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp),
    shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .97f), shadowElevation = 12.dp,
) {
    // Three icons and labels don't fit side by side in large text, and the labels say more.
    val icons = LocalDensity.current.fontScale < 1.25f
    Row(Modifier.padding(6.dp), Arrangement.spacedBy(2.dp)) {
        for (tab in Tab.entries) {
            val on = tab == current
            val fill by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else Color.Transparent, label = "tab")
            val ink = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            Row(
                Modifier.weight(1f, fill = false).clip(CircleShape).background(fill).selectable(on, role = Role.Tab) { onTab(tab) }.height(48.dp).padding(horizontal = 16.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                if (icons) Icon(tab.icon, null, Modifier.size(20.dp), ink)
                Text(tab.label, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Rail(current: Tab?, onTab: (Tab) -> Unit) = NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
    for (tab in Tab.entries) NavigationRailItem(tab == current, { onTab(tab) }, { Icon(tab.icon, null) }, label = { Text(tab.label) })
}
