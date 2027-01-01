package ca.gibert.movietracker.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RuntimeFilterTest {

    private fun matching(filter: RuntimeFilter) =
        listOf(89, 90, 91, 120, 121, 0, null).filter { runtime ->
            filter.matches(Movie("Movie", ids = TraktIds(trakt = 1), runtime = runtime))
        }

    @Test
    fun `bounds are inclusive and unknown runtimes only match all`() {
        assertEquals(listOf(89, 90), matching(RuntimeFilter.UNDER_90))
        assertEquals(listOf(89, 90, 91, 120), matching(RuntimeFilter.UNDER_120))
        assertEquals(listOf(89, 90, 91, 120, 121, 0, null), matching(RuntimeFilter.ALL))
    }
}
