package com.example.navigation

import android.net.Uri

enum class MainTab(val route: String) {
    HOME("home"),
    MOVIES("movies"),
    SERIES("series"),
    FAVORITES("favorites"),
    ACCOUNT("account")
}

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val MAIN = "main"
    const val SEARCH = "search"
    const val DETAILS = "details/{movieId}"
    const val PLAYER = "player/{movieId}?episodeId={episodeId}&trailer={trailer}"
    const val NOTIFICATIONS = "notifications"

    fun details(movieId: String): String = "details/${Uri.encode(movieId)}"

    fun player(
        movieId: String,
        episodeId: String? = null,
        isTrailer: Boolean = false
    ): String {
        val epPart = episodeId?.let { Uri.encode(it) } ?: ""
        return "player/${Uri.encode(movieId)}?episodeId=$epPart&trailer=$isTrailer"
    }
}
