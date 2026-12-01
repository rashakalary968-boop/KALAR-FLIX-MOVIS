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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.AdItem
import com.example.data.model.ContentType
import com.example.data.model.ContinueWatchingItem
import com.example.data.model.MovieItem
import com.example.domain.UiState
import com.example.ui.components.AdBannerCard
import com.example.ui.components.CategoryFilterPill
import com.example.ui.components.CinemaEmptyView
import com.example.ui.components.CinemaErrorView
import com.example.ui.components.CinemaLoadingView
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.KalarFlixLogo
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
import com.example.ui.viewmodel.HomeCategoryFilter
import com.example.ui.viewmodel.HomeDataBundle
import com.example.ui.viewmodel.HomeViewModel

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenMovie: (String) -> Unit,
    onPlayMovie: (String, String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccount: () -> Unit,
    onSeeAllMovies: () -> Unit,
    onSeeAllSeries: () -> Unit,
    bottomBarContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val strings = LocalAppStrings.current
    val state by viewModel.catalogState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val parallaxOffset by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex * 180f + listState.firstVisibleItemScrollOffset
        }
    }

    Cinematic3DBackground(parallaxOffsetPx = parallaxOffset) {
        when (val s = state) {
            is UiState.Loading -> CinemaLoadingView()
            is UiState.Error -> CinemaErrorView(
                message = s.message,
                isNoInternet = s.isNoInternet,
                onRetry = { viewModel.loadHomeData(forceRefresh = true) }
            )
            is UiState.Success -> {
                val data = s.data
                HomeContentList(
                    data = data,
                    selectedCategory = selectedCategory,
                    favoriteIds = favoriteIds,
                    continueWatching = continueWatching,
                    listState = listState,
                    onSelectCategory = viewModel::selectCategory,
                    onOpenMovie = onOpenMovie,
                    onPlayMovie = onPlayMovie,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenSearch = onOpenSearch,
                    onOpenNotifications = onOpenNotifications,
                    onOpenAccount = onOpenAccount,
                    onSeeAllMovies = onSeeAllMovies,
                    onSeeAllSeries = onSeeAllSeries,
                    onTrackImpression = viewModel::trackAdImpression,
                    onTrackClick = viewModel::trackAdClick,
                    bottomBarContentPadding = bottomBarContentPadding
                )
            }
        }
    }
}

@Composable
private fun HomeContentList(
    data: HomeDataBundle,
    selectedCategory: HomeCategoryFilter,
    favoriteIds: Set<String>,
    continueWatching: List<ContinueWatchingItem>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSelectCategory: (HomeCategoryFilter) -> Unit,
    onOpenMovie: (String) -> Unit,
    onPlayMovie: (String, String?) -> Unit,
    onToggleFavorite: (MovieItem) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccount: () -> Unit,
    onSeeAllMovies: () -> Unit,
    onSeeAllSeries: () -> Unit,
    onTrackImpression: (AdItem) -> Unit,
    onTrackClick: (AdItem) -> Unit,
    bottomBarContentPadding: PaddingValues
) {
    val strings = LocalAppStrings.current

    val filteredCatalog = remember(data.allItems, selectedCategory) {
        when (selectedCategory) {
            HomeCategoryFilter.ALL -> data.allItems
            HomeCategoryFilter.MOVIE -> data.latestMovies
            HomeCategoryFilter.SERIES -> data.topSeries
            HomeCategoryFilter.ANIMATION -> data.animations
            HomeCategoryFilter.DOCUMENTARY -> data.documentaries
        }
    }

    val heroMovie = remember(filteredCatalog, data.heroItems, selectedCategory) {
        if (selectedCategory == HomeCategoryFilter.ALL) {
            data.heroItems.firstOrNull() ?: data.allItems.firstOrNull()
        } else {
            filteredCatalog.firstOrNull { it.isFeatured == true } ?: filteredCatalog.firstOrNull()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            top = 10.dp,
            bottom = bottomBarContentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Top Bar: Brand Logo + Search + Notifications + Profile Ring
        item {
            HomeTopHeader(
                onOpenSearch = onOpenSearch,
                onOpenNotifications = onOpenNotifications,
                onOpenAccount = onOpenAccount
            )
        }

        // 2. Category Pills Row (matching Image 3)
        item {
            val pills = listOf(
                HomeCategoryFilter.ALL to strings.catAll,
                HomeCategoryFilter.MOVIE to strings.catMovies,
                HomeCategoryFilter.SERIES to strings.catSeries,
                HomeCategoryFilter.ANIMATION to strings.catAnimation,
                HomeCategoryFilter.DOCUMENTARY to strings.catDocumentary
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(pills, key = { it.first.name }) { (cat, label) ->
                    CategoryFilterPill(
                        label = label,
                        selected = cat == selectedCategory,
                        onClick = { onSelectCategory(cat) },
                        testTag = "home_cat_${cat.name.lowercase()}"
                    )
                }
            }
        }

        // 3. Hero Banner Card (matching Image 3)
        if (heroMovie != null) {
            item {
                HeroBannerCard(
                    movie = heroMovie,
                    isFavorite = favoriteIds.contains(heroMovie.id),
                    onPlay = { onPlayMovie(heroMovie.id, null) },
                    onDetails = { onOpenMovie(heroMovie.id) },
                    onToggleFavorite = { onToggleFavorite(heroMovie) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            item {
                Box(modifier = Modifier.height(220.dp)) {
                    CinemaEmptyView(title = strings.noContentFound)
                }
            }
        }

        // 4. Home Banner Ad (if active & not ad-free)
        if (!data.isAdFree && data.homeBannerAds.isNotEmpty()) {
            item {
                AdBannerCard(
                    ad = data.homeBannerAds.first(),
                    onImpression = onTrackImpression,
                    onClickAd = onTrackClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 5. Continue Watching Carousel
        if (continueWatching.isNotEmpty()) {
            item {
                ContinueWatchingCarousel(
                    items = continueWatching,
                    onResume = { item -> onPlayMovie(item.movie.id, item.episodeId) }
                )
            }
        }

        // 6. Latest Movies Carousel
        val showMovies = selectedCategory == HomeCategoryFilter.ALL || selectedCategory == HomeCategoryFilter.MOVIE
        if (showMovies && data.latestMovies.isNotEmpty()) {
            item {
                MovieHorizontalSection(
                    title = strings.latestMovies,
                    items = data.latestMovies.take(15),
                    onSeeAll = onSeeAllMovies,
                    onClickMovie = onOpenMovie
                )
            }
        }

        // 7. In-Feed Card Ad (if active & not ad-free)
        if (!data.isAdFree && data.inFeedAds.isNotEmpty()) {
            item {
                AdBannerCard(
                    ad = data.inFeedAds.first(),
                    onImpression = onTrackImpression,
                    onClickAd = onTrackClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 8. Most Viewed Carousel
        if (selectedCategory == HomeCategoryFilter.ALL && data.mostViewed.isNotEmpty()) {
            item {
                MovieHorizontalSection(
                    title = strings.mostViewedSection,
                    items = data.mostViewed,
                    onSeeAll = null,
                    onClickMovie = onOpenMovie
                )
            }
        }

        // 9. Popular Series Carousel
        val showSeries = selectedCategory == HomeCategoryFilter.ALL || selectedCategory == HomeCategoryFilter.SERIES
        if (showSeries && data.topSeries.isNotEmpty()) {
            item {
                MovieHorizontalSection(
                    title = strings.topSeries,
                    items = data.topSeries.take(15),
                    onSeeAll = onSeeAllSeries,
                    onClickMovie = onOpenMovie
                )
            }
        }

        // 9. Recommended Carousel
        if (selectedCategory == HomeCategoryFilter.ALL && data.recommended.isNotEmpty()) {
            item {
                MovieHorizontalSection(
                    title = strings.recommendedForYou,
                    items = data.recommended.take(15),
                    onSeeAll = null,
                    onClickMovie = onOpenMovie
                )
            }
        }

        // 10. Animation Carousel
        val showAnim = selectedCategory == HomeCategoryFilter.ALL || selectedCategory == HomeCategoryFilter.ANIMATION
        if (showAnim && data.animations.isNotEmpty()) {
            item {
                MovieHorizontalSection(
                    title = strings.animationSection,
                    items = data.animations.take(15),
                    onSeeAll = null,
                    onClickMovie = onOpenMovie
                )
            }
        }

        // 11. Documentary Carousel
        val showDoc = selectedCategory == HomeCategoryFilter.ALL || selectedCategory == HomeCategoryFilter.DOCUMENTARY
        if (showDoc && data.documentaries.isNotEmpty()) {
            item {
                MovieHorizontalSection(
                    title = strings.documentarySection,
                    items = data.documentaries.take(15),
                    onSeeAll = null,
                    onClickMovie = onOpenMovie
                )
            }
        }

        // 12. Sponsors Section Ads (if active & not ad-free)
        if (!data.isAdFree && data.sponsorAds.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = strings.sponsorsSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LuxuryGold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    data.sponsorAds.take(2).forEach { sponsorAd ->
                        AdBannerCard(
                            ad = sponsorAd,
                            onImpression = onTrackImpression,
                            onClickAd = onTrackClick
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Brand Logo + Name (borderless emblem matching cinema aesthetic)
        Row(verticalAlignment = Alignment.CenterVertically) {
            KalarFlixLogo(
                size = 48.dp,
                contentDescription = strings.appName
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "KALAR",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
                Text(
                    text = "FLIX MOVIS",
                    style = MaterialTheme.typography.labelSmall,
                    color = LuxuryGold,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Action icons: Search + Bell + Golden Ring Profile
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onOpenSearch,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_search_button"),
                shape = RoundedCornerShape(14.dp),
                color = GlassElevatedSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.searchHint,
                        tint = PureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_notifications_button"),
                shape = RoundedCornerShape(14.dp),
                color = GlassElevatedSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = strings.notificationsTitle,
                        tint = PureWhite,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenAccount,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_profile_button"),
                shape = CircleShape,
                color = GlassDarkSurface,
                border = BorderStroke(1.6.dp, LuxuryGold)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = strings.navAccount,
                        tint = LuxuryGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    movie: MovieItem,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(310.dp)
            .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = CinemaRed.copy(alpha = 0.3f))
            .clip(shape)
            .background(GlassDarkSurface)
            .border(1.2.dp, GoldBorderGlow.copy(alpha = 0.65f), shape)
            .clickable(onClick = onDetails)
            .testTag("hero_banner_card")
    ) {
        if (!movie.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Cinematic bottom-heavy gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ObsidianBlack.copy(alpha = 0.45f),
                            ObsidianBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // Featured badge top-start
        if (movie.isFeatured == true) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                shape = RoundedCornerShape(50),
                color = ObsidianBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.7f))
            ) {
                Text(
                    text = strings.featuredBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = LuxuryGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Title, Metadata Pills & Buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Metadata pills row (type, year, genre)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val typeLabel = when (movie.parsedType) {
                    ContentType.MOVIE -> strings.catMovies
                    ContentType.SERIES -> strings.catSeries
                    ContentType.ANIMATION -> strings.catAnimation
                    ContentType.DOCUMENTARY -> strings.catDocumentary
                }
                HeroMetaChip(typeLabel)
                movie.releaseYear?.let { HeroMetaChip(it.toString()) }
                movie.genre?.takeIf { it.isNotBlank() }?.let { HeroMetaChip(it) }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryCinemaButton(
                    text = strings.watchNow,
                    icon = Icons.Default.PlayArrow,
                    onClick = onPlay,
                    modifier = Modifier.weight(1f),
                    testTag = "hero_watch_button"
                )
                SecondaryGlassButton(
                    text = if (isFavorite) strings.addedToList else strings.myList,
                    icon = if (isFavorite) Icons.Default.Check else Icons.Default.Add,
                    onClick = onToggleFavorite,
                    highlighted = isFavorite,
                    modifier = Modifier.weight(1f),
                    testTag = "hero_mylist_button"
                )
            }
        }
    }
}

@Composable
private fun HeroMetaChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = GlassElevatedSurface.copy(alpha = 0.78f),
        border = BorderStroke(0.8.dp, SubtleBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = SilverText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ContinueWatchingCarousel(
    items: List<ContinueWatchingItem>,
    onResume: (ContinueWatchingItem) -> Unit
) {
    val strings = LocalAppStrings.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.continueWatching,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PureWhite
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.movie.id }) { item ->
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .width(156.dp)
                        .clip(shape)
                        .background(GlassDarkSurface)
                        .border(1.dp, GoldBorderGlow.copy(alpha = 0.4f), shape)
                        .clickable { onResume(item) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(94.dp)
                    ) {
                        if (!item.movie.posterUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = item.movie.posterUrl,
                                contentDescription = item.movie.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianBlack.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(CinemaRed.copy(alpha = 0.9f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = strings.watchNow,
                                    tint = PureWhite
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        color = CinemaRed,
                        trackColor = SubtleBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                    Text(
                        text = item.movie.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MovieHorizontalSection(
    title: String,
    items: List<MovieItem>,
    onSeeAll: (() -> Unit)?,
    onClickMovie: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PureWhite
            )
            if (onSeeAll != null) {
                TextButton(
                    onClick = onSeeAll,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = strings.seeAll,
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.id }) { movie ->
                MoviePosterCard(
                    movie = movie,
                    onClick = { onClickMovie(movie.id) },
                    modifier = Modifier.width(126.dp)
                )
            }
        }
    }
}
