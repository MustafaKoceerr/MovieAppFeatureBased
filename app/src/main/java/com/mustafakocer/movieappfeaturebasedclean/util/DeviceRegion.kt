package com.mustafakocer.movieappfeaturebasedclean.util

/**
 * The country the device is set to (ISO 3166-1, such as "TR"), or blank when unknown.
 *
 * Not `Locale.getDefault()`: the app sets its own language without a country, so the default
 * locale has none.
 */
fun interface DeviceRegion {
    fun country(): String
}
