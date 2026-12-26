package sk.sukupcak.artworkcollector.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import sk.sukupcak.artworkcollector.AppViewModel
import sk.sukupcak.artworkcollector.R
import sk.sukupcak.artworkcollector.data.Artist
import sk.sukupcak.artworkcollector.data.Work
import kotlinx.serialization.Serializable

@Serializable object ArtistsPage
@Serializable object GalleryPage
@Serializable object TimelinePage
@Serializable object SearchPage
@Serializable data class ArtistPage(val id: String)
@Serializable data class ArtistYearsPage(val id: String)
@Serializable data class ViewerPage(val list: Int, val start: Int, val selecting: Boolean)

private enum class Tab(val route: Any, @StringRes val title: Int, @DrawableRes val icon: Int, @DrawableRes val chosenIcon: Int) {
    Artists(ArtistsPage, R.string.artists, R.drawable.ic_palette, R.drawable.ic_palette_fill),
    Gallery(GalleryPage, R.string.gallery, R.drawable.ic_imagesmode, R.drawable.ic_imagesmode_fill),
    Timeline(TimelinePage, R.string.timeline, R.drawable.ic_view_timeline, R.drawable.ic_view_timeline_fill),
}

private fun NavBackStackEntry.tab() = Tab.entries.find { destination.hasRoute(it.route::class) }

/** Where the pages can lead. */
class Go(private val nav: NavHostController, private val model: AppViewModel) {
    fun back() { nav.popBackStack() }
    fun search() = nav.navigate(SearchPage)
    fun artist(artist: Artist) = nav.navigate(ArtistPage(artist.id))
    fun years(artist: Artist) = nav.navigate(ArtistYearsPage(artist.id))
    fun artists() = tab(ArtistsPage)

    /** Opens a painting. Swiping goes through [works], the list it was opened from. */
    fun viewer(works: List<Work>, work: Work, selecting: Boolean = false) =
        nav.navigate(ViewerPage(model.keepList(works), works.indexOf(work).coerceAtLeast(0), selecting))

    /** Changes the tab. Each tab keeps its place. */
    fun tab(route: Any) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun CollectorApp(model: AppViewModel) {
    val nav = rememberNavController()
    val go = remember(nav, model) { Go(nav, model) }
    val entry by nav.currentBackStackEntryAsState()
    val wide = windowSize().wide
    val viewing = entry?.destination?.hasRoute(ViewerPage::class) == true
    // On a phone the bar belongs to the three main pages. On a tablet the rail stays, except beside a painting.
    val showBar = entry != null && !viewing && (wide || entry?.tab() != null)
    // The tab that the open page was reached from.
    var tab by remember { mutableIntStateOf(0) }
    LaunchedEffect(entry) { entry?.tab()?.let { tab = it.ordinal } }

    var barHeight by remember { mutableIntStateOf(0) }
    var railWidth by remember { mutableIntStateOf(0) }
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    fun frame(withBar: Boolean) = with(density) {
        PaddingValues(
            start = if (wide) railWidth.toDp() else insets.calculateStartPadding(direction),
            end = insets.calculateEndPadding(direction),
            bottom = if (withBar && !wide) barHeight.toDp() else insets.calculateBottomPadding(),
        )
    }

    val snackbar = remember { SnackbarHostState() }
    val offline = stringResource(R.string.offline)
    val again = stringResource(R.string.try_again)
    val showOffline = model.failures > 0 && model.collection != null
    LaunchedEffect(model.failures, showOffline) {
        if (showOffline && snackbar.showSnackbar(offline, again, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) model.refresh()
    }

    Surface(Modifier.fillMaxSize()) {
        Box {
            NavHost(
                nav, ArtistsPage,
                enterTransition = { enter(forward = true) },
                exitTransition = { exit(forward = true) },
                popEnterTransition = { enter(forward = false) },
                popExitTransition = { exit(forward = false) },
            ) {
                composable<ArtistsPage> { Framed(model, frame(true)) { ArtistsScreen(model, go) } }
                composable<GalleryPage> { Framed(model, frame(true)) { GalleryScreen(model, go) } }
                composable<TimelinePage> { Framed(model, frame(true)) { TimelineScreen(model, go) } }
                composable<SearchPage> { Framed(model, frame(false)) { SearchScreen(model, go) } }
                composable<ArtistPage> { Framed(model, frame(false)) { ArtistScreen(model, go, it.toRoute<ArtistPage>().id) } }
                composable<ArtistYearsPage> { Framed(model, frame(false)) { ArtistYearsScreen(model, go, it.toRoute<ArtistYearsPage>().id) } }
                composable<ViewerPage> { Framed(model, PaddingValues()) { ViewerScreen(model, go, it.toRoute()) } }
            }
            if (wide) {
                AnimatedVisibility(
                    showBar, enter = slideInHorizontally { -it } + fadeIn(), exit = slideOutHorizontally { -it } + fadeOut(),
                ) { Rail(Modifier.onSizeChanged { railWidth = it.width }, tab, go) }
            } else {
                AnimatedVisibility(
                    showBar, Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
                ) { Bar(Modifier.onSizeChanged { barHeight = it.height }, tab, go) }
            }
            if (!viewing) SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(frame(showBar)))
        }
    }
}

/** A page, or how the loading goes as long as there is no collection. */
@Composable
private fun Framed(model: AppViewModel, frame: PaddingValues, page: @Composable () -> Unit) =
    CompositionLocalProvider(LocalFrame provides frame) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when {
                model.collection != null -> page()
                model.failures > 0 && !model.refreshing -> EmptyPage(
                    R.drawable.ic_cloud_off, stringResource(R.string.load_failed), stringResource(R.string.load_failed_hint), padding = frame,
                ) { Button(model::refresh) { ButtonLabel(R.drawable.ic_refresh, stringResource(R.string.try_again)) } }
                else -> Column(
                    Modifier.fillMaxSize().padding(frame), Arrangement.spacedBy(24.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

@Composable
private fun Bar(modifier: Modifier, current: Int, go: Go) = ShortNavigationBar(modifier, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
    for (tab in Tab.entries) {
        val chosen = tab.ordinal == current
        ShortNavigationBarItem(
            chosen, { go.tab(tab.route) },
            icon = { Icon(painterResource(if (chosen) tab.chosenIcon else tab.icon), null) },
            label = { Text(stringResource(tab.title), style = MaterialTheme.typography.labelMedium) },
            colors = ShortNavigationBarItemDefaults.colors(selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSurface),
        )
    }
}

@Composable
private fun Rail(modifier: Modifier, current: Int, go: Go) = Row(modifier) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.background,
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
            for (tab in Tab.entries) {
                val chosen = tab.ordinal == current
                NavigationRailItem(
                    chosen, { go.tab(tab.route) },
                    icon = { Icon(painterResource(if (chosen) tab.chosenIcon else tab.icon), null) },
                    label = { Text(stringResource(tab.title), style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationRailItemDefaults.colors(selectedTextColor = MaterialTheme.colorScheme.onSurface),
                )
            }
        }
    }
    VerticalDivider()
}

private typealias Step = AnimatedContentTransitionScope<NavBackStackEntry>

/** Between tabs, and into and out of the viewer, there is no direction to show, so those only fade. */
private val Step.onlyFades
    get() = initialState.tab() != null && targetState.tab() != null ||
        listOf(initialState, targetState).any { it.destination.hasRoute(ViewerPage::class) }

private fun Step.enter(forward: Boolean): EnterTransition =
    if (onlyFades) fadeIn(tween(FADE_MS)) else fadeIn(tween(SLIDE_MS)) + slideInHorizontally(tween(SLIDE_MS)) { if (forward) it / 8 else -it / 8 }

private fun Step.exit(forward: Boolean): ExitTransition =
    if (onlyFades) fadeOut(tween(FADE_MS)) else fadeOut(tween(SLIDE_MS / 2)) + slideOutHorizontally(tween(SLIDE_MS)) { if (forward) -it / 8 else it / 8 }

private const val FADE_MS = 200
private const val SLIDE_MS = 300
