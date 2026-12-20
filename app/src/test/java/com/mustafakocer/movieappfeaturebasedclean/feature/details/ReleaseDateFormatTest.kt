package com.mustafakocer.movieappfeaturebasedclean.feature.details

import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.formatReleaseDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class ReleaseDateFormatTest {

    @Test
    fun `a valid date is formatted medium length for the locale`() {
        assertEquals("Jan 20, 2008", formatReleaseDate("2008-01-20", Locale.US))
        assertEquals("20.01.2008", formatReleaseDate("2008-01-20", Locale.GERMANY))
    }

    @Test
    fun `a date that cannot be parsed is shown as it is`() {
        assertEquals("", formatReleaseDate("", Locale.US))
        assertEquals("2008", formatReleaseDate("2008", Locale.US))
        assertEquals("2008-13-45", formatReleaseDate("2008-13-45", Locale.US))
        assertEquals("soon", formatReleaseDate("soon", Locale.US))
    }
}
