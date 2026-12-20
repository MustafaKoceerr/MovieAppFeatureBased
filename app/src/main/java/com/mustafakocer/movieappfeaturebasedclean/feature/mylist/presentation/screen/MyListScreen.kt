package com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.presentation.components.atoms.MoviePoster
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.presentation.components.atoms.PosterSize
import com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.viewmodel.MyListUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListScreen(
    state: MyListUiState,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit,
    onShowClick: (showId: Int) -> Unit,
) {
    val tabs = listOf(
        R.string.my_list_tab_watching to state.watching,
        R.string.my_list_tab_watchlist to state.watchlist,
        R.string.my_list_tab_watched to state.watched,
    )
    // Until the user picks a tab, the first list that has something in it is shown.
    var pickedTab by rememberSaveable { mutableStateOf<Int?>(null) }
    val selectedTab = pickedTab ?: tabs.indexOfFirst { it.second.isNotEmpty() }.coerceAtLeast(0)

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_my_list)) }) }
    ) { paddingValues ->
        if (tabs.all { it.second.isEmpty() }) {
            EmptyLibrary(modifier = Modifier.fillMaxSize().padding(paddingValues))
            return@Scaffold
        }
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, (label, _) ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { pickedTab = index },
                        text = { Text(stringResource(label)) },
                    )
                }
            }
            val titles = tabs[selectedTab].second
            if (titles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.my_list_tab_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(titles, key = { "${it.mediaType.name}_${it.id}" }) { title ->
                        LibraryRow(
                            title = title,
                            onClick = {
                                // A show in progress opens where the user continues: its episodes.
                                if (selectedTab == 0) onShowClick(title.id) else onTitleClick(title.id, title.mediaType)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(title: LibraryItem, onClick: () -> Unit) {
    val type = stringResource(
        if (title.mediaType == MediaType.TV) R.string.media_type_tv else R.string.media_type_movie
    )
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            MoviePoster(posterPath = title.posterUrl, contentDescription = title.title, size = PosterSize.Small)
        },
        headlineContent = {
            Text(
                text = title.title.ifBlank { stringResource(R.string.unknown_title) },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            val next = title.progress?.takeIf { it.nextSeason != null && it.nextEpisode != null }
            Text(
                when {
                    next != null -> stringResource(R.string.episode_code, next.nextSeason!!, next.nextEpisode!!) +
                        " · ${next.watchedEpisodes}/${next.totalEpisodes}"
                    title.releaseYear.isBlank() -> type
                    else -> "${title.releaseYear} · $type"
                }
            )
        },
    )
}

@Composable
private fun EmptyLibrary(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = Icons.Default.Bookmarks,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.my_list_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.my_list_empty_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MyListScreenPreview() {
    MovieDiscoveryTheme { MyListScreen(state = MyListUiState(), onTitleClick = { _, _ -> }, onShowClick = {}) }
}
