package sk.sukupcak.artworkcollector.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import sk.sukupcak.artworkcollector.AppViewModel
import sk.sukupcak.artworkcollector.R

@Composable
fun SearchScreen(model: AppViewModel, go: Go) {
    val collection = model.collection ?: return
    val frame = LocalFrame.current
    val direction = LocalLayoutDirection.current
    val field = rememberTextFieldState()
    val query = field.text.toString()
    val artists = remember(collection, query) { collection.searchArtists(query) }
    val works = remember(collection, query) { collection.searchWorks(query) }

    // The keyboard opens with the page, but not again when coming back from a result.
    val focus = remember { FocusRequester() }
    val keyboard = LocalFocusManager.current
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!opened) focus.requestFocus(); opened = true }

    val list = rememberLazyListState()
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress }.collect { if (it) keyboard.clearFocus() } }
    var shown by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { if (query != shown) { shown = query; list.scrollToItem(0) } }

    Column(Modifier.fillMaxSize().padding(start = frame.calculateStartPadding(direction))) {
        Row(
            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh).statusBarsPadding().heightIn(min = 72.dp)
                .padding(start = 4.dp, end = 4.dp + frame.calculateEndPadding(direction)),
            Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
        ) {
            BackIcon(go::back)
            val label = stringResource(R.string.search)
            BasicTextField(
                field, Modifier.weight(1f).padding(start = 4.dp).focusRequester(focus).semantics { contentDescription = label },
                inputTransformation = InputTransformation.maxLengthTrim(100),
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = { keyboard.clearFocus() },
                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                decorator = { input ->
                    Box(Modifier.heightIn(min = 48.dp), Alignment.CenterStart) {
                        if (field.text.isEmpty()) Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        input()
                    }
                },
            )
            if (query.isNotEmpty()) ActionIcon(R.drawable.ic_close, R.string.clear) { field.clearText(); focus.requestFocus() }
        }
        val padding = PaddingValues(end = frame.calculateEndPadding(direction), bottom = frame.calculateBottomPadding() + 16.dp)
        when {
            query.isBlank() -> Text(
                stringResource(R.string.search_hint), Modifier.padding(16.dp, 24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
            artists.isEmpty() && works.isEmpty() -> EmptyPage(
                R.drawable.ic_search, stringResource(R.string.nothing_found), stringResource(R.string.nothing_found_hint, query.trim()),
                Modifier.imePadding(), padding,
            )
            else -> LazyColumn(Modifier.fillMaxSize().imePadding(), list, padding) {
                if (artists.isNotEmpty()) section(R.string.artists, artists.size)
                items(artists, { "artist ${it.id}" }, { "row" }) { artist ->
                    ListRow(
                        collection.cover(artist), artist.name, artist.facts(movement = ""), initials = artist.initials,
                    ) { go.artist(artist) }
                }
                if (works.isNotEmpty()) section(R.string.paintings, works.size)
                items(works, { it.id }, { "row" }) { work ->
                    ListRow(work, work.title, work.artist.name + " · " + work.yearLabel()) { go.viewer(works, work) }
                }
            }
        }
    }
}

private fun LazyListScope.section(title: Int, count: Int) = item(title, "section") {
    Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(
            stringResource(title), Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleSmall,
        )
        Text("$count", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}
