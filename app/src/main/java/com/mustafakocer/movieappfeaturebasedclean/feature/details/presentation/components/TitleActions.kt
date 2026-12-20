package com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction

/** What the user can save about a title. Tapping a selected action clears it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitleActions(
    status: LibraryStatus?,
    reaction: Reaction?,
    onWatchlistClick: () -> Unit,
    onWatchedClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    modifier: Modifier = Modifier,
    episodesLabel: String? = null,
    onEpisodesClick: () -> Unit = {},
    onTrailerClick: (() -> Unit)? = null,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip(
            selected = status == LibraryStatus.WATCHLIST,
            label = stringResource(R.string.details_action_watchlist),
            selectedIcon = Icons.Filled.Bookmark,
            icon = Icons.Outlined.BookmarkBorder,
            onClick = onWatchlistClick,
        )
        StatusChip(
            selected = status == LibraryStatus.WATCHED,
            label = stringResource(R.string.details_action_watched),
            selectedIcon = Icons.Filled.Check,
            icon = Icons.Outlined.Visibility,
            onClick = onWatchedClick,
        )
        IconToggleButton(checked = reaction == Reaction.LIKED, onCheckedChange = { onLikeClick() }) {
            Icon(
                imageVector = if (reaction == Reaction.LIKED) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                contentDescription = stringResource(R.string.details_action_like),
            )
        }
        IconToggleButton(checked = reaction == Reaction.DISLIKED, onCheckedChange = { onDislikeClick() }) {
            Icon(
                imageVector = if (reaction == Reaction.DISLIKED) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                contentDescription = stringResource(R.string.details_action_dislike),
            )
        }
        if (episodesLabel != null) {
            AssistChip(
                onClick = onEpisodesClick,
                label = { Text(episodesLabel) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
            )
        }
        if (onTrailerClick != null) {
            AssistChip(
                onClick = onTrailerClick,
                label = { Text(stringResource(R.string.details_trailer)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun StatusChip(
    selected: Boolean,
    label: String,
    selectedIcon: ImageVector,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                imageVector = if (selected) selectedIcon else icon,
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize),
            )
        },
    )
}
