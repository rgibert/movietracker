# Suggested tab: design

Status: approved.

**Intent.** Help pick tonight's film from a long watchlist, the way TV
Tracker's Suggested tab does for shows.

**Goals**
- A fourth tab, Suggested, after Coming Up.
- Same movies as To Watch (out now, including in theatres, labelled as such).
- Ranked by Trakt rating weighted by votes (prior: 500 votes at 7.0), unrated
  last by title.
- Length filter: All, Under 90m, Under 2h. Bounds are inclusive; movies with no
  runtime appear only under All.
- Cards show rank, title, rating, votes, runtime, year, service and genres.
- Pull to refresh, saved-data banner, pinned services and empty states behave
  as on the other tabs.

**Non-goals.** Suggesting movies that aren't on the watchlist; hiding movies
already watched (they stay while they are on the watchlist, as on To Watch).

**Constraints.** No new kinds of Trakt request. Sentry setup is unchanged.

**Approaches**
- *Rank the existing watchlist snapshot* (chosen): matches TV Tracker, works
  offline, reuses `WatchlistViewModel` and `buildToWatch`.
- *Trakt's personal recommendations*: finds new films, but needs new requests,
  add / not-interested actions and its own cache.

**Left to the builder.** Layout details, following the existing components.
