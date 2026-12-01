package com.example.di

import android.content.Context
import com.example.data.local.AppPreferences
import com.example.data.repository.AccountRepository
import com.example.data.repository.AdRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.FavoritesRepository
import com.example.data.repository.WatchProgressRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val preferences = AppPreferences(appContext)
    val authRepository = AuthRepository(preferences)
    val catalogRepository = CatalogRepository()
    val adRepository = AdRepository(preferences)
    val favoritesRepository = FavoritesRepository(preferences)
    val watchProgressRepository = WatchProgressRepository(preferences)
    val accountRepository = AccountRepository(preferences)
}
