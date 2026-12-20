package com.mustafakocer.movieappfeaturebasedclean.navigation

import kotlinx.serialization.Serializable

/**
 * Defines all type-safe navigation destinations within the `feature.movies` package.
 */

/**
 * Represents the nested navigation graph for the entire movies feature.
 *
 * Architectural Note:
 * This object serves as the root route for the movies feature's subgraph. Using `@Serializable`
 * objects for navigation destinations is a core concept of modern, type-safe navigation libraries
 * in Compose. It provides compile-time safety, eliminating `String`-based routes and reducing
 * the risk of runtime errors. This graph object allows for encapsulating all movie-related
 * screens within a single, cohesive navigation flow.
 */
@Serializable
object MoviesFeatureGraph

/**
 * Represents the type-safe route for the Discover tab (the start destination).
 */
@Serializable
object HomeScreen

/**
 * Represents the type-safe route for the screen that displays a paged list of one category.
 * @param category The `TitleCategory.name` of the list (e.g., "MOVIE_POPULAR").
 */
@Serializable
data class TitleListScreen(val category: String)

/**
 * Represents the type-safe route for the details screen of a single movie or TV show.
 * @param id The TMDB identifier of the title.
 * @param mediaType The `MediaType.name` of the title ("MOVIE" or "TV").
 */
@Serializable
data class TitleDetailsScreen(val id: Int, val mediaType: String)

/**
 * Represents the type-safe route for the Search tab.
 */
@Serializable
data class EpisodesScreen(val showId: Int)

@Serializable
object SearchScreen

/**
 * Represents the type-safe route for the application Settings screen.
 */
@Serializable
object SettingsScreen

/**
 * Represents the type-safe route for the My List tab.
 */
@Serializable
object MyListScreen
