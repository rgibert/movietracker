package ca.gibert.movietracker.data

/** Length filter for the To Watch list. Bounds are inclusive minutes. */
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
