package ca.gibert.movietracker.ui.suggest

import ca.gibert.movietracker.data.Movie
import ca.gibert.movietracker.data.TraktIds
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

class RatingLabelTest {

    private val originalLocale = Locale.getDefault()

    @Before
    fun setUp() = Locale.setDefault(Locale.US)

    @After
    fun tearDown() = Locale.setDefault(originalLocale)

    private fun movie(rating: Double? = null, votes: Int? = null, runtime: Int? = null) =
        Movie("Movie", ids = TraktIds(trakt = 1), rating = rating, votes = votes, runtime = runtime)

    @Test
    fun `shows rating, votes and runtime when known`() {
        assertEquals("8.4 (52k votes) · 118 min", ratingLabel(movie(8.43, 52_300, 118)))
        assertEquals("8.4", ratingLabel(movie(8.4, 0, 0)))
        assertEquals("Not rated yet · 95 min", ratingLabel(movie(0.0, 0, 95)))
        assertEquals("Not rated yet", ratingLabel(movie()))
    }

    @Test
    fun `compacts large counts`() {
        assertEquals("999", compactCount(999))
        assertEquals("1.5k", compactCount(1_500))
        assertEquals("12k", compactCount(12_900))
        assertEquals("1.2M", compactCount(1_200_000))
    }
}
