package com.example.data.remote

import com.example.data.model.AdEventInsertPayload
import com.example.data.model.AdItem
import com.example.data.model.AppNotification
import com.example.data.model.AuthResponse
import com.example.data.model.AuthUser
import com.example.data.model.EpisodeItem
import com.example.data.model.FavoriteInsertPayload
import com.example.data.model.FavoriteRow
import com.example.data.model.GetActiveAdsRpcRequest
import com.example.data.model.LoginHistoryItem
import com.example.data.model.LoginRequest
import com.example.data.model.MovieItem
import com.example.data.model.RefreshRequest
import com.example.data.model.RegisterDeviceRpcRequest
import com.example.data.model.RegisterDeviceRpcResponse
import com.example.data.model.SeasonItem
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionRecord
import com.example.data.model.TrackAdEventRpcRequest
import com.example.data.model.UserProfile
import com.example.data.model.WatchProgressRecord
import com.example.data.model.WatchProgressUpsertPayload
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseAuthApi {
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(@Body request: RefreshRequest): Response<AuthResponse>

    @GET("auth/v1/user")
    suspend fun getCurrentUser(): Response<AuthUser>

    @POST("auth/v1/logout")
    suspend fun signOut(): Response<Unit>
}

interface SupabaseRestApi {
    // Profiles
    @GET("rest/v1/profiles")
    suspend fun getProfile(
        @Query("select") select: String = "*",
        @Query("id") idEq: String
    ): Response<List<UserProfile>>

    // Device session registration (server-side enforcement on login)
    @POST("rest/v1/rpc/register_device_session")
    suspend fun registerDeviceSession(
        @Body request: RegisterDeviceRpcRequest
    ): Response<RegisterDeviceRpcResponse>

    // Movies, Series, Seasons, Episodes
    @GET("rest/v1/movies")
    suspend fun getMovies(
        @Query("select") select: String = "*",
        @Query("content_type") contentTypeEq: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): Response<List<MovieItem>>

    @GET("rest/v1/movies")
    suspend fun getMovieById(
        @Query("select") select: String = "*",
        @Query("id") idEq: String
    ): Response<List<MovieItem>>

    @GET("rest/v1/movies")
    suspend fun searchMovies(
        @Query("select") select: String = "*",
        @Query("or") orFilter: String,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50
    ): Response<List<MovieItem>>

    @POST("rest/v1/rpc/increment_movie_views")
    suspend fun incrementMovieViews(@Body body: Map<String, String>): Response<Unit>

    @GET("rest/v1/seasons")
    suspend fun getSeasons(
        @Query("select") select: String = "*",
        @Query("movie_id") movieIdEq: String,
        @Query("order") order: String = "season_number.asc"
    ): Response<List<SeasonItem>>

    @GET("rest/v1/episodes")
    suspend fun getEpisodes(
        @Query("select") select: String = "*",
        @Query("season_id") seasonIdEq: String,
        @Query("order") order: String = "episode_number.asc"
    ): Response<List<EpisodeItem>>

    @GET("rest/v1/episodes")
    suspend fun searchEpisodes(
        @Query("select") select: String = "*",
        @Query("or") orFilter: String,
        @Query("limit") limit: Int = 25
    ): Response<List<EpisodeItem>>

    // Ads & Tracking
    @POST("rest/v1/rpc/get_active_ads")
    suspend fun getActiveAdsRpc(@Body request: GetActiveAdsRpcRequest): Response<List<AdItem>>

    @GET("rest/v1/ads")
    suspend fun getActiveAdsFallback(
        @Query("select") select: String = "*",
        @Query("is_active") isActiveEq: String = "eq.true",
        @Query("order") order: String = "priority.desc,created_at.desc"
    ): Response<List<AdItem>>

    @POST("rest/v1/rpc/track_ad_event")
    suspend fun trackAdEventRpc(@Body request: TrackAdEventRpcRequest): Response<Unit>

    @POST("rest/v1/ad_events")
    suspend fun insertAdEventFallback(@Body payload: AdEventInsertPayload): Response<Unit>

    // Subscriptions & Plans (for silent ad-free entitlement check)
    @GET("rest/v1/subscription_plans")
    suspend fun getSubscriptionPlans(
        @Query("select") select: String = "*",
        @Query("is_active") isActiveEq: String = "eq.true",
        @Query("order") order: String = "duration_days.asc"
    ): Response<List<SubscriptionPlan>>

    @GET("rest/v1/subscriptions")
    suspend fun getUserSubscriptions(
        @Query("select") select: String = "*",
        @Query("user_id") userIdEq: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<SubscriptionRecord>>

    // Notifications
    @GET("rest/v1/notifications")
    suspend fun getNotifications(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100
    ): Response<List<AppNotification>>

    // Favorites (viewer additive table)
    @GET("rest/v1/user_favorites")
    suspend fun getUserFavorites(
        @Query("select") select: String = "*",
        @Query("user_id") userIdEq: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<FavoriteRow>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/user_favorites")
    suspend fun addFavorite(@Body payload: FavoriteInsertPayload): Response<List<FavoriteRow>>

    @DELETE("rest/v1/user_favorites")
    suspend fun removeFavorite(
        @Query("user_id") userIdEq: String,
        @Query("movie_id") movieIdEq: String
    ): Response<Unit>

    // Watch Progress (viewer additive table)
    @GET("rest/v1/watch_progress")
    suspend fun getWatchProgress(
        @Query("select") select: String = "*",
        @Query("user_id") userIdEq: String,
        @Query("order") order: String = "updated_at.desc",
        @Query("limit") limit: Int = 30
    ): Response<List<WatchProgressRecord>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/watch_progress")
    suspend fun upsertWatchProgress(
        @Query("on_conflict") onConflict: String = "user_id,movie_id",
        @Body payload: WatchProgressUpsertPayload
    ): Response<List<WatchProgressRecord>>

    // Login History
    @POST("rest/v1/login_history")
    suspend fun insertLoginHistory(@Body item: LoginHistoryItem): Response<Unit>
}
