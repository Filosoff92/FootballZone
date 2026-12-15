package com.example.footballzone.favorites

import android.content.Context

class FavoritesManager(context: Context) {

    private val preferences = context.getSharedPreferences(
        "football_favorites",
        Context.MODE_PRIVATE
    )

    fun getFavorites(): Set<Int> {
        return preferences.getStringSet("teams", emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    fun isFavorite(teamId: Int): Boolean {
        return getFavorites().contains(teamId)
    }

    fun toggleFavorite(teamId: Int): Boolean {
        val favorites = getFavorites().toMutableSet()

        val isNowFavorite = if (favorites.contains(teamId)) {
            favorites.remove(teamId)
            false
        } else {
            favorites.add(teamId)
            true
        }

        preferences.edit()
            .putStringSet("teams", favorites.map { it.toString() }.toSet())
            .apply()

        return isNowFavorite
    }
}
