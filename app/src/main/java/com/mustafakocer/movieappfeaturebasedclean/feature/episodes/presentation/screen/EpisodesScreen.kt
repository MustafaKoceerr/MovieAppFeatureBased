package com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mustafakocer.core_ui.component.error.ErrorScreen
import com.mustafakocer.core_ui.component.error.toErrorInfo
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.TitleDetailsTopBar
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.formattedReleaseDate
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.viewmodel.EpisodesUiState
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.EpisodeKey
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Episode

@Composable
fun EpisodesScreen(
    state: EpisodesUiState,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onSeasonSelected: (Int) -> Unit,
    onEpisodeClick: (EpisodeKey) -> Unit,
    onNextEpisodeWatched: () -> Unit,
    onSeasonToggle: () -> Unit,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = { TitleDetailsTopBar(title = state.title, onNavigateBack = onBackClick) },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.error != null && state.episodes.isEmpty() ->
                    ErrorScreen(error = state.error.toErrorInfo(), onRetry = onRetry)
                else -> EpisodesContent(state, onSeasonSelected, onEpisodeClick, onNextEpisodeWatched, onSeasonToggle)
            }
        }
    }
}

@Composable
private fun EpisodesContent(
    state: EpisodesUiState,
    onSeasonSelected: (Int) -> Unit,
    onEpisodeClick: (EpisodeKey) -> Unit,
    onNextEpisodeWatched: () -> Unit,
    onSeasonToggle: () -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { NextEpisodeCard(next = state.nextEpisode, onWatched = onNextEpisodeWatched) }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.seasons, key = { it.seasonNumber }) { season ->
                    FilterChip(
                        selected = season.seasonNumber == state.selectedSeason,
                        onClick = { onSeasonSelected(season.seasonNumber) },
                        label = { Text(stringResource(R.string.episodes_season, season.seasonNumber)) },
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onSeasonToggle) {
                    Text(
                        stringResource(
                            if (state.isSelectedSeasonWatched) R.string.episodes_unmark_season
                            else R.string.episodes_mark_season
                        )
                    )
                }
            }
        }
        if (state.isSeasonLoading && state.episodes.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        items(state.episodes, key = { it.episodeNumber }) { episode ->
            val key = EpisodeKey(episode.seasonNumber, episode.episodeNumber)
            EpisodeRow(episode = episode, watched = key in state.watched, onClick = { onEpisodeClick(key) })
        }
    }
}

@Composable
private fun NextEpisodeCard(next: EpisodeKey?, onWatched: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        if (next == null) {
            Text(
                text = stringResource(R.string.episodes_all_watched),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.episodes_next_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.episode_code, next.season, next.episode),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Button(onClick = onWatched) { Text(stringResource(R.string.episodes_mark_watched)) }
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode, watched: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.toggleable(value = watched, role = Role.Checkbox, onValueChange = { onClick() }),
        headlineContent = {
            Text(if (episode.name.isBlank()) "${episode.episodeNumber}." else "${episode.episodeNumber}. ${episode.name}")
        },
        supportingContent = if (episode.airDate.isBlank()) null else {
            { Text(formattedReleaseDate(episode.airDate)) }
        },
        trailingContent = { Checkbox(checked = watched, onCheckedChange = null) },
    )
}
