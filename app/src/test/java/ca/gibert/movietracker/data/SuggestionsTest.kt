package ca.gibert.movietracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SuggestionsTest {

    private fun item(
        id: Int,
        rating: Double? = null,
        votes: Int? = null,
        runtime: Int? = null,
        title: String = "Movie $id",
    ) = ToWatchItem(
        entry = WatchlistMovie(
            movie = Movie(
                title = title,
                ids = TraktIds(trakt = id),
                rating = rating,
                votes = votes,
                runtime = runtime,
            ),
        ),
        availability = Availability.STREAMING,
        service = null,
        nextHome = null,
    )

    private fun List<ToWatchItem>.ids() = map { it.movie.ids.trakt }

    @Test
    fun `runtime filters are inclusive and skip unknown runtimes`() {
        fun matching(filter: RuntimeFilter) =
            listOf(89, 90, 91, 120, 121, 0, null).filter { filter.matches(item(1, runtime = it).movie) }

        assertEquals(listOf(89, 90), matching(RuntimeFilter.UNDER_90))
        assertEquals(listOf(89, 90, 91, 120), matching(RuntimeFilter.UNDER_120))
        assertEquals(listOf(89, 90, 91, 120, 121, 0, null), matching(RuntimeFilter.ALL))
    }

    @Test
    fun `few votes pull a rating towards the prior`() {
        val niche = weightedRating(item(1, rating = 9.8, votes = 10).movie)!!
        val popular = weightedRating(item(2, rating = 8.7, votes = 50_000).movie)!!

        assertTrue(niche < popular)
        assertTrue(popular > 8.6)
        assertEquals(7.0, weightedRating(item(3, rating = 9.0).movie)!!, 0.0001)
        assertNull(weightedRating(item(4, rating = null).movie))
        assertNull(weightedRating(item(5, rating = 0.0, votes = 0).movie))
    }

    @Test
    fun `ranks best rated first and unrated last by title`() {
        val items = listOf(
            item(1, title = "Zeta"),
            item(2, rating = 7.5, votes = 2_000),
            item(3, rating = 8.9, votes = 40_000),
            item(4, title = "alpha"),
            item(5, rating = 9.9, votes = 3),
            item(6, rating = 4.0, votes = 9_000),
        )

        assertEquals(listOf(3, 2, 5, 6, 4, 1), rankSuggestions(items, RuntimeFilter.ALL).ids())
    }

    @Test
    fun `applies the runtime filter before ranking`() {
        val items = listOf(
            item(1, rating = 8.0, votes = 1_000, runtime = 85),
            item(2, rating = 9.0, votes = 1_000, runtime = 115),
            item(3, rating = 8.5, votes = 1_000, runtime = 90),
            item(4, rating = 9.5, votes = 1_000, runtime = 180),
        )

        assertEquals(listOf(3, 1), rankSuggestions(items, RuntimeFilter.UNDER_90).ids())
        assertEquals(listOf(2, 3, 1), rankSuggestions(items, RuntimeFilter.UNDER_120).ids())
    }

    @Test
    fun `suggests the same movies as To Watch`() {
        val today = LocalDate.of(2026, 6, 1)
        fun entry(id: Int, released: String?) = WatchlistMovie(
            movie = item(id, rating = 8.0, votes = 1_000).movie.copy(released = released),
        )
        val toWatch = buildToWatch(
            listOf(entry(1, "2010-01-01"), entry(2, "2026-12-01"), entry(3, null), entry(4, "2026-05-25")),
            overrides = emptyMap(),
            today = today,
        )

        val suggested = rankSuggestions(toWatch, RuntimeFilter.ALL)

        assertEquals(setOf(1, 4), suggested.ids().toSet())
        assertFalse(suggested.any { it.availability == Availability.UPCOMING })
    }
}
