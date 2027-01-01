package ca.gibert.movietracker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ca.gibert.movietracker.util.parseTraktInstant
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

/** How the To Watch list is ordered. */
enum class WatchlistSort(val label: String) {
    ADDED_DESC("Date added · newest first"),
    ADDED_ASC("Date added · oldest first"),
    TITLE_ASC("Title · A to Z"),
    TITLE_DESC("Title · Z to A"),
    RELEASE_DESC("Release date · newest first"),
    RELEASE_ASC("Release date · oldest first"),
    TOP_RATED("Top rated"),
    ;

    companion object {
        val DEFAULT = ADDED_DESC

        fun fromName(name: String?): WatchlistSort =
            entries.firstOrNull { it.name == name } ?: DEFAULT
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

// Roughly the vote count of a modestly popular title on Trakt, and a middling
// Trakt rating, so a few votes can't dominate the ranking.
private const val PRIOR_VOTES = 500.0
private const val PRIOR_RATING = 7.0

/**
 * Orders To Watch rows by [sort]. Rows missing the sort key (no added or
 * release date, or no rating) go last in either direction, and ties fall back to title so
 * the order is stable between refreshes.
 */
fun List<ToWatchItem>.sortedFor(sort: WatchlistSort): List<ToWatchItem> {
    val byTitle = compareBy<ToWatchItem> { it.movie.title.lowercase() }
    val comparator: Comparator<ToWatchItem> = when (sort) {
        WatchlistSort.ADDED_DESC ->
            compareBy<ToWatchItem, Instant?>(nullsLast(reverseOrder())) { it.addedAt() }
        WatchlistSort.ADDED_ASC ->
            compareBy<ToWatchItem, Instant?>(nullsLast()) { it.addedAt() }
        WatchlistSort.TITLE_ASC -> byTitle
        WatchlistSort.TITLE_DESC -> byTitle.reversed()
        WatchlistSort.RELEASE_DESC ->
            compareBy<ToWatchItem, Long?>(nullsLast(reverseOrder())) { it.releaseDate()?.toEpochDay() }
        WatchlistSort.RELEASE_ASC ->
            compareBy<ToWatchItem, Long?>(nullsLast()) { it.releaseDate()?.toEpochDay() }
        WatchlistSort.TOP_RATED ->
            compareBy<ToWatchItem, Double?>(nullsLast(reverseOrder())) { weightedRating(it.movie) }
                .thenByDescending { it.movie.votes ?: 0 }
    }
    return sortedWith(comparator.then(byTitle))
}

private fun ToWatchItem.addedAt() = parseTraktInstant(entry.listedAt)

/** The movie's first release date, or 1 January of its year when that's all Trakt has. */
internal fun ToWatchItem.releaseDate(): LocalDate? =
    parseReleaseDate(movie.released) ?: movie.year?.let { LocalDate.of(it, 1, 1) }

private val Context.viewPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "view_prefs",
)

/** Remembers the chosen To Watch sort between launches. */
class WatchlistSortStore(private val context: Context) {

    suspend fun read(): WatchlistSort {
        val stored = context.viewPrefsDataStore.data
            .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
            .first()[KEY]
        return WatchlistSort.fromName(stored)
    }

    suspend fun set(sort: WatchlistSort) {
        context.viewPrefsDataStore.edit { it[KEY] = sort.name }
    }

    private companion object {
        val KEY = stringPreferencesKey("to_watch_sort")
    }
}
