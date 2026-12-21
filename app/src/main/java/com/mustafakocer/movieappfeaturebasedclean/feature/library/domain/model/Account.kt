package com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model

/** The Google account the user signed in with. Google may withhold either field. */
data class Account(
    val email: String?,
    val name: String?,
)
