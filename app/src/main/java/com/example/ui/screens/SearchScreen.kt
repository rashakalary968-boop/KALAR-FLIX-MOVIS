package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.UiState
import com.example.ui.components.CinemaEmptyView
import com.example.ui.components.CinemaErrorView
import com.example.ui.components.CinemaLoadingView
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.MoviePosterCard
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.SearchViewModel

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onOpenMovie: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Cinematic3DBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("search_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.cancel,
                        tint = PureWhite
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::onQueryChanged,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_search_input"),
                    singleLine = true,
                    placeholder = { Text(strings.searchHint, color = MutedGray) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = LuxuryGold) },
                    trailingIcon = if (query.isNotBlank()) {
                        {
                            IconButton(
                                onClick = viewModel::clearQuery,
                                modifier = Modifier.testTag("search_clear_button")
                            ) {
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
            }

            if (query.isBlank()) {
                CinemaEmptyView(
                    title = strings.searchPromptTitle,
                    subtitle = strings.searchPromptSubtitle,
                    icon = Icons.Default.Search
                )
            } else {
                when (val s = state) {
                    is UiState.Loading -> CinemaLoadingView()
                    is UiState.Error -> CinemaErrorView(
                        message = s.message,
                        isNoInternet = s.isNoInternet,
                        onRetry = viewModel::retry
                    )
                    is UiState.Success -> {
                        val movies = s.data.movies
                        val episodes = s.data.episodes
                        if (movies.isEmpty() && episodes.isEmpty()) {
                            CinemaEmptyView(
                                title = strings.searchEmptyTitle,
                                icon = Icons.Default.Search
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 118.dp),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(movies, key = { it.id }) { movie ->
                                    MoviePosterCard(
                                        movie = movie,
                                        onClick = { onOpenMovie(movie.id) },
                                        showTitleBelow = true
                                    )
                                }
                            }
                            if (episodes.isNotEmpty() && movies.isEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = episodes.joinToString(" • ") { "E${it.episodeNumber}: ${it.title}" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedGray,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
