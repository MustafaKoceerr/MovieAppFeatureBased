package com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.util.formattedRating

/**
 * Formats `TitleDetails` into a user-friendly, shareable plain text string.
 *
 * @param movie The movie details to format.
 * @return A formatted `String` ready to be used in a share intent.
 *
 * Architectural Note:
 * This is a `@Composable` function because it needs access to the composable context to resolve
 * localized string resources (`stringResource`, `getQuantityString`). This is a deliberate
 * design choice that allows the shared text to be correctly localized according to the user's
 * device settings, while keeping the ViewModel completely free of Android `Context` dependencies.
 * Centralizing this logic here ensures a consistent share message format is used everywhere.
 */
@Composable
fun formatShareContent(movie: TitleDetails): String {
    val shareTitle = stringResource(
        if (movie.mediaType == MediaType.TV) R.string.details_share_title_tv
        else R.string.details_share_title_movie
    )
    val textRating = stringResource(R.string.share_text_rating)
    val textRelease = stringResource(
        if (movie.mediaType == MediaType.TV) R.string.details_first_aired else R.string.share_text_release
    )
    val textRuntime = stringResource(R.string.share_text_runtime)
    val textGenres = stringResource(R.string.share_text_genres)
    val textTags = stringResource(R.string.details_share_tags)

    return buildString {
        append("$shareTitle\n\n")
        append("🎬 ${movie.title}\n\n")
        if (movie.hasTagline) {
            append("\"${movie.tagline}\"\n\n")
        }
        append("⭐ $textRating: ${movie.voteAverage.formattedRating}/10\n")
        append("📅 $textRelease: ${formattedReleaseDate(movie.releaseDate)}\n")
        movie.runtimeMinutes?.let { runtime ->
            val formattedRuntime = LocalContext.current.resources.getQuantityString(
                R.plurals.movie_runtime_in_minutes,
                runtime,
                runtime
            )
            append("⏱️ $textRuntime: $formattedRuntime\n")
        }
        seasonsEpisodesText(movie.seasonCount, movie.episodeCount)?.let { append("📺 $it\n") }
        if (movie.genres.isNotEmpty()) {
            append("🎭 $textGenres: ${movie.genres.joinToString { it.name }}\n")
        }
        append("\n📖 ${movie.overview}")
        append("\n\n$textTags #${movie.title.replace(" ", "")}")
    }
}