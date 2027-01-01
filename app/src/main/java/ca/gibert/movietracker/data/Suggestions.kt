package ca.gibert.movietracker.data

import java.util.Locale

/** Length filter for the Suggested tab. Bounds are inclusive minutes. */
enum class RuntimeFilter(val label: String, val maxMinutes: Int?) {
    ALL("All", null),
    UNDER_90("Under 90m", 90),
    UNDER_120("Under 2h", 120),
    ;

    /** A movie with no runtime on Trakt only appears under [ALL]. */
    fun matches(movie: Movie): Boolean {
        val max = maxMinutes ?: return true
        val runtime = movie.runtime?.takeIf { it > 0 } ?: return false
        return runtime <= max
    }
}

/**
 * Trakt's rating pulled towards [PRIOR_RATING] by how few votes it has, so a
 * movie rated 9.5 by a dozen people doesn't outrank one rated 8.7 by fifty
 * thousand. Returns null for movies nobody has rated.
 */
fun weightedRating(movie: Movie): Double? {
    val rating = movie.rating?.takeIf { it > 0.0 } ?: return null
    val votes = (movie.votes ?: 0).coerceAtLeast(0).toDouble()
    return (votes * rating + PRIOR_VOTES * PRIOR_RATING) / (votes + PRIOR_VOTES)
}

/**
 * The To Watch movies that pass [filter], best rated first. Unrated movies go
 * to the end in title order.
 */
fun rankSuggestions(items: List<ToWatchItem>, filter: RuntimeFilter): List<ToWatchItem> =
    items
        .filter { filter.matches(it.movie) }
        .sortedWith(
            compareByDescending<ToWatchItem> { weightedRating(it.movie) ?: Double.NEGATIVE_INFINITY }
                .thenByDescending { it.movie.votes ?: 0 }
                .thenBy { it.movie.title.lowercase(Locale.ROOT) },
        )

// Roughly the vote count of a modestly popular title on Trakt, and a middling
// Trakt rating, so a few votes can't dominate the ranking.
private const val PRIOR_VOTES = 500.0
private const val PRIOR_RATING = 7.0
