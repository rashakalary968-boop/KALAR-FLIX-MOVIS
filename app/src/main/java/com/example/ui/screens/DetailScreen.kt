package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.EpisodeItem
import com.example.domain.UiState
import com.example.ui.components.AdBannerCard
import com.example.ui.components.CategoryFilterPill
import com.example.ui.components.CinemaErrorView
import com.example.ui.components.CinemaLoadingView
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.GlassCard3D
import com.example.ui.components.MoviePosterCard
import com.example.ui.components.PrimaryCinemaButton
import com.example.ui.components.SecondaryGlassButton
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
import com.example.ui.viewmodel.DetailBundle
import com.example.ui.viewmodel.DetailViewModel

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    onPlay: (movieId: String, episodeId: String?, isTrailer: Boolean) -> Unit,
    onOpenRelated: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    Cinematic3DBackground {
        when (val s = state) {
            is UiState.Loading -> CinemaLoadingView()
            is UiState.Error -> CinemaErrorView(
                message = s.message,
                isNoInternet = s.isNoInternet,
                onRetry = viewModel::loadDetails
            )
            is UiState.Success -> {
                DetailContent(
                    bundle = s.data,
                    isFavorite = favoriteIds.contains(s.data.movie.id),
                    onBack = onBack,
                    onToggleFavorite = { viewModel.toggleFavorite(s.data.movie) },
                    onPlay = onPlay,
                    onOpenRelated = onOpenRelated,
                    onTrackAdImpression = viewModel::trackAdImpression,
                    onTrackAdClick = viewModel::trackAdClick
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    bundle: DetailBundle,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlay: (String, String?, Boolean) -> Unit,
    onOpenRelated: (String) -> Unit,
    onTrackAdImpression: (com.example.data.model.AdItem) -> Unit,
    onTrackAdClick: (com.example.data.model.AdItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val movie = bundle.movie
    var selectedSeasonIndex by remember(movie.id) { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Poster Backdrop Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            ) {
                if (!movie.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = movie.posterUrl,
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GlassDarkSurface)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.5f),
                                    Color.Transparent,
                                    ObsidianBlack.copy(alpha = 0.96f),
                                    ObsidianBlack
                                )
                            )
                        )
                )

                // Top Bar: Back + Favorite Icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.65f))
                            .border(1.dp, SubtleBorder, CircleShape)
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.cancel,
                            tint = PureWhite
                        )
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.65f))
                            .border(1.dp, if (isFavorite) CinemaRed else GoldBorderGlow, CircleShape)
                            .testTag("detail_favorite_icon")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = strings.addToFavorites,
                            tint = if (isFavorite) CinemaRed else LuxuryGold
                        )
                    }
                }

                // Title & Quick Meta
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = movie.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        movie.releaseYear?.let {
                            Text(text = "$it", style = MaterialTheme.typography.labelLarge, color = LuxuryGold)
                        }
                        movie.genre?.takeIf { it.isNotBlank() }?.let {
                            Text(text = "• $it", style = MaterialTheme.typography.labelLarge, color = SilverText)
                        }
                        val views = movie.viewsCount ?: 0L
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = strings.views,
                                tint = MutedGray,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$views",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedGray
                            )
                        }
                    }
                }
            }
        }

        // 2. Primary Play, Trailer, and Favorite Actions
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val firstEpisodeId = bundle.seasons.firstOrNull()?.episodes?.firstOrNull()?.id
                PrimaryCinemaButton(
                    text = strings.playMovie,
                    icon = Icons.Default.PlayArrow,
                    onClick = { onPlay(movie.id, firstEpisodeId, false) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "detail_play_button"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!movie.trailerUrl.isNullOrBlank()) {
                        SecondaryGlassButton(
                            text = strings.watchTrailer,
                            icon = Icons.Default.Theaters,
                            onClick = { onPlay(movie.id, null, true) },
                            modifier = Modifier.weight(1f),
                            testTag = "detail_trailer_button"
                        )
                    }
                    SecondaryGlassButton(
                        text = if (isFavorite) strings.removeFromFavorites else strings.addToFavorites,
                        icon = if (isFavorite) Icons.Default.Check else Icons.Default.FavoriteBorder,
                        onClick = onToggleFavorite,
                        highlighted = isFavorite,
                        modifier = Modifier.weight(1f),
                        testTag = "detail_favorite_button"
                    )
                }
            }
        }

        // 3. Description & Metadata Chips
        item {
            GlassCard3D(
                modifier = Modifier.padding(horizontal = 18.dp),
                cornerRadius = 20.dp
            ) {
                if (!movie.description.isNullOrBlank()) {
                    Text(
                        text = movie.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverText
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    movie.qualities?.forEach { q ->
                        DetailMetaBadge("${strings.quality}: $q", LuxuryGold)
                    }
                    movie.audioLanguages?.forEach { a ->
                        DetailMetaBadge("${strings.audioLanguage}: $a", SilverText)
                    }
                    movie.subtitles?.forEach { sub ->
                        DetailMetaBadge("${strings.subtitles}: $sub", SilverText)
                    }
                }
            }
        }

        // 4. Movie Detail Banner Ad
        if (bundle.detailBannerAd != null) {
            item {
                AdBannerCard(
                    ad = bundle.detailBannerAd,
                    onImpression = onTrackAdImpression,
                    onClickAd = onTrackAdClick,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        // 5. Seasons & Episodes (if series or seasons exist)
        if (bundle.seasons.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    Text(
                        text = strings.seasons,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bundle.seasons.indices.toList()) { idx ->
                            val s = bundle.seasons[idx].season
                            val label = s.title?.takeIf { it.isNotBlank() }
                                ?: "${strings.seasonNumber} ${s.seasonNumber}"
                            CategoryFilterPill(
                                label = label,
                                selected = idx == selectedSeasonIndex,
                                onClick = { selectedSeasonIndex = idx }
                            )
                        }
                    }
                }
            }

            val episodes = bundle.seasons.getOrNull(selectedSeasonIndex)?.episodes.orEmpty()
            items(episodes, key = { it.id }) { ep ->
                EpisodeRowCard(
                    episode = ep,
                    onPlayEpisode = { onPlay(movie.id, ep.id, false) },
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        // 6. Related Content
        if (bundle.related.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = strings.relatedContent,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bundle.related, key = { it.id }) { rel ->
                            MoviePosterCard(
                                movie = rel,
                                onClick = { onOpenRelated(rel.id) },
                                modifier = Modifier.width(122.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetaBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = GlassElevatedSurface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun EpisodeRowCard(
    episode: EpisodeItem,
    onPlayEpisode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    GlassCard3D(
        modifier = modifier.testTag("episode_card_${episode.id}"),
        cornerRadius = 16.dp,
        onClick = onPlayEpisode,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CinemaRed.copy(alpha = 0.2f))
                    .border(1.dp, CinemaRed.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${episode.episodeNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!episode.description.isNullOrBlank()) {
                    Text(
                        text = episode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (episode.durationMinutes != null) {
                    Text(
                        text = "${episode.durationMinutes} ${strings.minutesShort}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuxuryGold
                    )
                }
            }
            IconButton(
                onClick = onPlayEpisode,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CinemaRed)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = strings.playMovie,
                    tint = PureWhite
                )
            }
        }
    }
}
