# Top rated sort and length filter: design

Status: approved.

**Intent.** Help pick tonight's film from a long watchlist, the way TV
Tracker's Suggested tab does for shows.

**Goals**
- A "Top rated" option in the To Watch sort menu: Trakt rating weighted by
  votes (prior: 500 votes at 7.0), unrated last by title. Newest first stays
  the default, and the chosen sort is remembered as before.
- A length filter under the To Watch header: All, Under 90m, Under 2h. It works
  with any sort. Bounds are inclusive; movies with no runtime appear only under
  All.
- To Watch cards show the rating and vote count.

**Non-goals.** Suggesting movies that aren't on the watchlist; genres and rank
numbers on the cards.

**Constraints.** No new kinds of Trakt request. Sentry setup is unchanged.

**Approaches**
- *Sort and filter on To Watch* (chosen): one list, three tabs.
- *A separate Suggested tab*, as in TV Tracker: built first, then dropped. TV
  Tracker's two tabs hold different shows, but here both would list exactly the
  same movies.
- *Trakt's personal recommendations*: finds new films, but needs new requests,
  add / not-interested actions and its own cache.
