package com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Formats a TMDB date (`2008-01-20`) as a medium-length date in [locale]. A value that is not a
 * valid `yyyy-MM-dd` date is returned unchanged. `java.text` is used because minSdk 24 has no
 * `java.time` without core library desugaring.
 */
fun formatReleaseDate(raw: String, locale: Locale): String {
    val utc = TimeZone.getTimeZone("UTC")
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        timeZone = utc
        isLenient = false
    }
    val date = runCatching { parser.parse(raw) }.getOrNull() ?: return raw
    return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).apply { timeZone = utc }.format(date)
}

/** [formatReleaseDate] in the locale of the current configuration. */
@Composable
fun formattedReleaseDate(raw: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return formatReleaseDate(raw, locale)
}
