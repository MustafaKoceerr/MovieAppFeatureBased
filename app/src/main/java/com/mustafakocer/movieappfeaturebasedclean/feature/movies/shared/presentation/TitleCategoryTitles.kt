package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory

/**
 * The localized title of each [TitleCategory].
 */
@Composable
fun TitleCategory.toLocalizedTitle(): String {
    return when (this) {
        TitleCategory.MOVIE_NOW_PLAYING -> stringResource(id = R.string.category_title_now_playing)
        TitleCategory.MOVIE_POPULAR -> stringResource(id = R.string.category_title_popular)
        TitleCategory.MOVIE_TOP_RATED -> stringResource(id = R.string.category_title_top_rated)
        TitleCategory.MOVIE_UPCOMING -> stringResource(id = R.string.category_title_upcoming)
    }
}
