package ca.gibert.movietracker.ui.suggest

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ca.gibert.movietracker.data.AppContainer
import ca.gibert.movietracker.data.Availability
import ca.gibert.movietracker.data.Movie
import ca.gibert.movietracker.data.RuntimeFilter
import ca.gibert.movietracker.data.ToWatchItem
import ca.gibert.movietracker.data.buildToWatch
import ca.gibert.movietracker.data.rankSuggestions
import ca.gibert.movietracker.ui.components.CachedBanner
import ca.gibert.movietracker.ui.components.EmptyState
import ca.gibert.movietracker.ui.components.ErrorState
import ca.gibert.movietracker.ui.components.LastUpdatedFooter
import ca.gibert.movietracker.ui.components.Pill
import ca.gibert.movietracker.ui.components.PosterImage
import ca.gibert.movietracker.ui.components.ScreenHeader
import ca.gibert.movietracker.ui.components.ServiceLine
import ca.gibert.movietracker.ui.theme.GlassSurface
import ca.gibert.movietracker.ui.theme.LocalZenColors
import ca.gibert.movietracker.ui.watch.WatchlistEvent
import ca.gibert.movietracker.ui.watch.WatchlistViewModel
import java.time.LocalDate
import java.util.Locale

/** The To Watch movies again, ranked by rating and filtered by length. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestScreen(
    container: AppContainer,
    onOpenMovie: (Int) -> Unit,
    onAddMovie: () -> Unit,
    viewModel: WatchlistViewModel = viewModel(factory = WatchlistViewModel.factory(container)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var filter by rememberSaveable { mutableStateOf(RuntimeFilter.ALL) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResume()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            // Movies can't be removed from this tab, so only messages arrive.
            if (event is WatchlistEvent.Message) snackbarHostState.showSnackbar(event.text)
        }
    }

    val today = remember { LocalDate.now() }
    val available = remember(state.items, state.serviceOverrides, today) {
        buildToWatch(items = state.items, overrides = state.serviceOverrides, today = today)
    }
    val visible = remember(available, filter) { rankSuggestions(available, filter) }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.isLoading && available.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                available.isEmpty() && state.errorMessage != null -> {
                    ErrorState(
                        message = state.errorMessage.orEmpty(),
                        onRetry = viewModel::refresh,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "header") {
                            ScreenHeader(eyebrow = "From your watchlist", title = "Suggested") {
                                Text(
                                    text = "Ranked by Trakt rating, weighted by number of votes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(10.dp))
                                RuntimeFilterToggle(selected = filter, onSelect = { filter = it })
                            }
                        }

                        if (state.showingCached) {
                            item(key = "cached-banner") {
                                CachedBanner(lastUpdated = state.lastUpdated)
                            }
                        }

                        if (visible.isEmpty()) {
                            item(key = "empty") {
                                SuggestEmpty(
                                    // With nothing to watch at all, clearing the
                                    // filter wouldn't help.
                                    filter = if (available.isEmpty()) RuntimeFilter.ALL else filter,
                                    onShowAll = { filter = RuntimeFilter.ALL },
                                    onAddMovie = onAddMovie,
                                )
                            }
                        }

                        itemsIndexed(
                            items = visible,
                            key = { _, item -> "suggest_${item.movie.ids.trakt}" },
                        ) { index, item ->
                            SuggestCard(
                                rank = index + 1,
                                item = item,
                                onClick = { onOpenMovie(item.movie.ids.trakt) },
                                modifier = Modifier.animateItem(),
                            )
                        }

                        item(key = "footer") {
                            LastUpdatedFooter(state.lastUpdated)
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
private fun RuntimeFilterToggle(
    selected: RuntimeFilter,
    onSelect: (RuntimeFilter) -> Unit,
) {
    val zen = LocalZenColors.current
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(zen.mutedFill)
            .border(1.dp, zen.glassBorder, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RuntimeFilter.entries.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .then(
                        if (isSelected) Modifier.background(zen.iridescentBrush) else Modifier,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { onSelect(option) },
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) zen.onAccent else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SuggestEmpty(
    filter: RuntimeFilter,
    onShowAll: () -> Unit,
    onAddMovie: () -> Unit,
) {
    if (filter == RuntimeFilter.ALL) {
        EmptyState(
            icon = Icons.Outlined.AutoAwesome,
            title = "Nothing to suggest yet",
            message = "Movies on your Trakt watchlist that are out now will be " +
                "suggested here, best rated first.",
            action = { Button(onClick = onAddMovie) { Text("Add a movie") } },
        )
    } else {
        EmptyState(
            icon = Icons.Outlined.AutoAwesome,
            title = "Nothing ${filter.label.lowercase(Locale.getDefault())}",
            message = "No movie you can watch now is this short.",
            action = { Button(onClick = onShowAll) { Text("Show all") } },
        )
    }
}

@Composable
private fun SuggestCard(
    rank: Int,
    item: ToWatchItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val movie = item.movie
    val colors = MaterialTheme.colorScheme

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            PosterImage(
                movie = movie,
                modifier = Modifier
                    .width(64.dp)
                    .height(96.dp),
                cornerRadius = 14.dp,
            )

            Spacer(Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "#$rank  ${movie.title}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                RatingLine(movie)
                ServiceLine(network = item.service, prefix = movie.year?.toString())
                if (movie.genres.isNotEmpty()) {
                    Text(
                        text = movie.genres.take(3).joinToString(" · ") { genre ->
                            genre.replace('-', ' ')
                                .replaceFirstChar { it.titlecase(Locale.getDefault()) }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (item.availability == Availability.THEATERS) {
                    Pill("In theatres", emphasis = true)
                }
            }
        }
    }
}

@Composable
private fun RatingLine(movie: Movie) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Outlined.Star,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = ratingLabel(movie),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
        )
    }
}

internal fun ratingLabel(movie: Movie): String {
    val parts = mutableListOf<String>()
    val rating = movie.rating?.takeIf { it > 0.0 }
    parts += if (rating != null) {
        String.format(Locale.getDefault(), "%.1f", rating) +
            (movie.votes?.takeIf { it > 0 }?.let { " (${compactCount(it)} votes)" } ?: "")
    } else {
        "Not rated yet"
    }
    movie.runtime?.takeIf { it > 0 }?.let { parts += "$it min" }
    return parts.joinToString(" · ")
}

internal fun compactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fM", count / 1_000_000.0)
    count >= 10_000 -> "${count / 1_000}k"
    count >= 1_000 -> String.format(Locale.getDefault(), "%.1fk", count / 1_000.0)
    else -> count.toString()
}
