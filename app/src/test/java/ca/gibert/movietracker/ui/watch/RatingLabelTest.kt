package ca.gibert.movietracker.ui.watch

import ca.gibert.movietracker.data.Movie
import ca.gibert.movietracker.data.TraktIds
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Locale

class RatingLabelTest {

    private val originalLocale = Locale.getDefault()

    @Before
    fun setUp() = Locale.setDefault(Locale.US)

    @After
    fun tearDown() = Locale.setDefault(originalLocale)

    private fun movie(rating: Double? = null, votes: Int? = null) =
        Movie("Movie", ids = TraktIds(trakt = 1), rating = rating, votes = votes)

    @Test
    fun `shows rating and votes when known`() {
        assertEquals("8.4 (52k votes)", ratingLabel(movie(8.43, 52_300)))
        assertEquals("8.4", ratingLabel(movie(8.4, 0)))
        assertNull(ratingLabel(movie(0.0, 0)))
        assertNull(ratingLabel(movie()))
    }

    @Test
    fun `compacts large counts`() {
        assertEquals("999", compactCount(999))
        assertEquals("1.5k", compactCount(1_500))
        assertEquals("12k", compactCount(12_900))
        assertEquals("1.2M", compactCount(1_200_000))
    }
}
