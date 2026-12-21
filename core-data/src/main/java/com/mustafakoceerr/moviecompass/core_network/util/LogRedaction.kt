package com.mustafakoceerr.moviecompass.core_network.util

private val SECRET_PATTERN = Regex("""(api_key=)[^&"\s]+""")

/**
 * Masks the API key in a network log line (`api_key=abc` becomes `api_key=***`).
 */
fun String.redactSecrets(): String = replace(SECRET_PATTERN) { match ->
    "${match.groupValues[1]}***"
}
