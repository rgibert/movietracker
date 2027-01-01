package ca.gibert.movietracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TopRatedSortTest {

    private fun movie(id: Int, rating: Double? = null, votes: Int? = null, title: String = "Movie $id") =
        Movie(title = title, ids = TraktIds(trakt = id), rating = rating, votes = votes)

    private fun sortedIds(vararg movies: Movie) = movies
        .map { movie ->
            ToWatchItem(
                entry = WatchlistMovie(movie = movie),
                availability = Availability.STREAMING,
                service = null,
                nextHome = null,
            )
        }
        .sortedFor(WatchlistSort.TOP_RATED)
        .map { it.movie.ids.trakt }

    @Test
    fun `few votes pull a rating towards the prior`() {
        val niche = weightedRating(movie(1, rating = 9.8, votes = 10))!!
        val popular = weightedRating(movie(2, rating = 8.7, votes = 50_000))!!

        assertTrue(niche < popular)
        assertTrue(popular > 8.6)
        assertEquals(7.0, weightedRating(movie(3, rating = 9.0))!!, 0.0001)
        assertNull(weightedRating(movie(4)))
        assertNull(weightedRating(movie(5, rating = 0.0, votes = 0)))
    }

    @Test
    fun `best rated first and unrated last by title`() {
        assertEquals(
            listOf(3, 2, 5, 6, 4, 1),
            sortedIds(
                movie(1, title = "Zeta"),
                movie(2, rating = 7.5, votes = 2_000),
                movie(3, rating = 8.9, votes = 40_000),
                movie(4, title = "alpha"),
                movie(5, rating = 9.9, votes = 3),
                movie(6, rating = 4.0, votes = 9_000),
            ),
        )
    }

    @Test
    fun `equal scores go to the movie with more votes`() {
        assertEquals(
            listOf(2, 1),
            sortedIds(movie(1, rating = 7.0, votes = 10), movie(2, rating = 7.0, votes = 900)),
        )
    }
}
