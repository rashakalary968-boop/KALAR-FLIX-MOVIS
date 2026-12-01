package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ContentType
import com.example.data.model.MovieItem
import com.example.domain.UiState
import com.example.ui.components.CategoryFilterPill
import com.example.ui.components.CinemaEmptyView
import com.example.ui.components.CinemaErrorView
import com.example.ui.components.CinemaLoadingView
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.GlassCard3D
import com.example.ui.components.MoviePosterCard
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.GlassElevatedSurface
import com.example.ui.theme.GoldBorderGlow
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.CatalogSortOrder
import com.example.ui.viewmodel.HomeViewModel

@Composable
fun MoviesScreen(
    viewModel: HomeViewModel,
    onOpenMovie: (String) -> Unit,
    onPlayMovie: (String) -> Unit,
    bottomBarContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val strings = LocalAppStrings.current
    val state by viewModel.catalogState.collectAsStateWithLifecycle()

    CatalogBrowserScaffold(
        title = strings.navMovies,
        state = state,
        isSeriesOnly = false,
        onRetry = { viewModel.loadHomeData(forceRefresh = true) },
        onOpenMovie = onOpenMovie,
        onPlayMovie = onPlayMovie,
        bottomBarContentPadding = bottomBarContentPadding
    )
}

@Composable
fun SeriesScreen(
    viewModel: HomeViewModel,
    onOpenMovie: (String) -> Unit,
    onPlayMovie: (String) -> Unit,
    bottomBarContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val strings = LocalAppStrings.current
    val state by viewModel.catalogState.collectAsStateWithLifecycle()

    CatalogBrowserScaffold(
        title = strings.navSeries,
        state = state,
        isSeriesOnly = true,
        onRetry = { viewModel.loadHomeData(forceRefresh = true) },
        onOpenMovie = onOpenMovie,
        onPlayMovie = onPlayMovie,
        bottomBarContentPadding = bottomBarContentPadding
    )
}

@Composable
fun FavoritesScreen(
    viewModel: HomeViewModel,
    onOpenMovie: (String) -> Unit,
    bottomBarContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val strings = LocalAppStrings.current
    val state by viewModel.catalogState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    Cinematic3DBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Text(
                text = strings.navFavorites,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
            )

            when (val s = state) {
                is UiState.Loading -> CinemaLoadingView()
                is UiState.Error -> CinemaErrorView(
                    message = s.message,
                    isNoInternet = s.isNoInternet,
                    onRetry = { viewModel.loadHomeData(forceRefresh = true) }
                )
                is UiState.Success -> {
                    val favorites = remember(s.data.allItems, favoriteIds) {
                        s.data.allItems.filter { favoriteIds.contains(it.id) }
                    }
                    if (favorites.isEmpty()) {
                        CinemaEmptyView(
                            title = strings.favoritesEmptyTitle,
                            subtitle = strings.favoritesEmptySubtitle,
                            icon = Icons.Default.FavoriteBorder
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 118.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = bottomBarContentPadding.calculateBottomPadding() + 18.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(favorites, key = { it.id }) { movie ->
                                Box {
                                    MoviePosterCard(
                                        movie = movie,
                                        onClick = { onOpenMovie(movie.id) },
                                        showTitleBelow = true
                                    )
                                    IconButton(
                                        onClick = { viewModel.toggleFavorite(movie) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(ObsidianBlack.copy(alpha = 0.72f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = strings.removeFromFavorites,
                                            tint = CinemaRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogBrowserScaffold(
    title: String,
    state: UiState<com.example.ui.viewmodel.HomeDataBundle>,
    isSeriesOnly: Boolean,
    onRetry: () -> Unit,
    onOpenMovie: (String) -> Unit,
    onPlayMovie: (String) -> Unit,
    bottomBarContentPadding: PaddingValues
) {
    val strings = LocalAppStrings.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedGenre by rememberSaveable { mutableStateOf<String?>(null) }
    var sortOrder by rememberSaveable { mutableStateOf(CatalogSortOrder.NEWEST) }
    var isGridView by rememberSaveable { mutableStateOf(true) }
    var showSortMenu by remember { mutableStateOf(false) }

    Cinematic3DBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header + Grid/List + Sort
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(12.dp),
                            color = GlassElevatedSurface,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sort,
                                    contentDescription = null,
                                    tint = LuxuryGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (sortOrder) {
                                        CatalogSortOrder.NEWEST -> strings.sortNewest
                                        CatalogSortOrder.POPULAR -> strings.sortPopular
                                        CatalogSortOrder.TITLE -> strings.sortTitle
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = GlassElevatedSurface
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.sortNewest, color = PureWhite) },
                                onClick = {
                                    sortOrder = CatalogSortOrder.NEWEST
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.sortPopular, color = PureWhite) },
                                onClick = {
                                    sortOrder = CatalogSortOrder.POPULAR
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.sortTitle, color = PureWhite) },
                                onClick = {
                                    sortOrder = CatalogSortOrder.TITLE
                                    showSortMenu = false
                                }
                            )
                        }
                    }

                    Surface(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = GlassElevatedSurface,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = if (isGridView) strings.listView else strings.gridView,
                                tint = LuxuryGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Inline Search Filter
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("catalog_search_input"),
                singleLine = true,
                placeholder = { Text(strings.searchHint, color = MutedGray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = LuxuryGold) },
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = strings.clearSearch, tint = MutedGray)
                        }
                    }
                } else null,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LuxuryGold,
                    unfocusedBorderColor = SubtleBorder,
                    focusedContainerColor = GlassDarkSurface,
                    unfocusedContainerColor = GlassDarkSurface,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            when (state) {
                is UiState.Loading -> CinemaLoadingView()
                is UiState.Error -> CinemaErrorView(
                    message = state.message,
                    isNoInternet = state.isNoInternet,
                    onRetry = onRetry
                )
                is UiState.Success -> {
                    val baseItems = remember(state.data.allItems, isSeriesOnly) {
                        if (isSeriesOnly) {
                            state.data.allItems.filter { it.parsedType == ContentType.SERIES }
                        } else {
                            state.data.allItems.filter { it.parsedType != ContentType.SERIES }
                        }
                    }

                    val genres = remember(baseItems) {
                        baseItems.mapNotNull { it.genre?.trim()?.takeIf { g -> g.isNotBlank() } }
                            .distinct()
                            .sorted()
                    }

                    if (genres.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                CategoryFilterPill(
                                    label = strings.allGenres,
                                    selected = selectedGenre == null,
                                    onClick = { selectedGenre = null }
                                )
                            }
                            items(genres) { genre ->
                                CategoryFilterPill(
                                    label = genre,
                                    selected = selectedGenre == genre,
                                    onClick = { selectedGenre = genre }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    val displayed = remember(baseItems, searchQuery, selectedGenre, sortOrder) {
                        val q = searchQuery.trim()
                        val filtered = baseItems.filter { item ->
                            val matchesGenre = selectedGenre == null || item.genre.equals(selectedGenre, ignoreCase = true)
                            val matchesQuery = q.isBlank() ||
                                item.title.contains(q, ignoreCase = true) ||
                                (item.description?.contains(q, ignoreCase = true) == true) ||
                                (item.genre?.contains(q, ignoreCase = true) == true)
                            matchesGenre && matchesQuery
                        }
                        when (sortOrder) {
                            CatalogSortOrder.NEWEST -> filtered.sortedByDescending { it.releaseYear ?: 0 }
                            CatalogSortOrder.POPULAR -> filtered.sortedByDescending { it.viewsCount ?: 0L }
                            CatalogSortOrder.TITLE -> filtered.sortedBy { it.title }
                        }
                    }

                    if (displayed.isEmpty()) {
                        CinemaEmptyView(
                            title = strings.noContentFound,
                            icon = Icons.Default.LiveTv
                        )
                    } else if (isGridView) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 118.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomBarContentPadding.calculateBottomPadding() + 18.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(displayed, key = { it.id }) { item ->
                                MoviePosterCard(
                                    movie = item,
                                    onClick = { onOpenMovie(item.id) },
                                    showTitleBelow = true
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomBarContentPadding.calculateBottomPadding() + 18.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(displayed, key = { it.id }) { item ->
                                CatalogListRowCard(
                                    movie = item,
                                    onOpen = { onOpenMovie(item.id) },
                                    onPlay = { onPlayMovie(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogListRowCard(
    movie: MovieItem,
    onOpen: () -> Unit,
    onPlay: () -> Unit
) {
    GlassCard3D(
        cornerRadius = 18.dp,
        onClick = onOpen,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 86.dp, height = 118.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, GoldBorderGlow.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val meta = listOfNotNull(
                    movie.releaseYear?.toString(),
                    movie.genre?.takeIf { it.isNotBlank() },
                    movie.qualities?.lastOrNull()
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = LuxuryGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!movie.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = movie.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onPlay,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(50))
                    .background(CinemaRed)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = movie.title,
                    tint = PureWhite
                )
            }
        }
    }
}
