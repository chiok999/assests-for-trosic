package com.agon.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.playerStore by preferencesDataStore("player_library")
private val favoriteIds = stringSetPreferencesKey("favorites")
private val highContrastKey = booleanPreferencesKey("high_contrast")
private val staticBackgroundKey = booleanPreferencesKey("static_background")
private val hapticsKey = booleanPreferencesKey("haptics")
private const val ART_PREFIX = "art:"

/** Player-only library state: favourites and per-track artwork overrides. */
internal data class Library(
    val favorites: Set<String> = emptySet(),
    val overrides: Map<String, String> = emptyMap(),
    val loaded: Boolean = true,
) {
    fun keyFor(track: LyricTrack): ArtworkKey = ArtworkKey.of(track, overrides[track.id])
}

/**
 * Independent store for Player preferences. Nothing here is ever written to the lyrics settings,
 * so the Lyrics page keeps its own background, colours and styling untouched.
 */
internal class PlayerStore(private val context: Context) {

    val library: Flow<Library> = context.playerStore.data.map { prefs ->
        val overrides = prefs.asMap().mapNotNull { (key, value) ->
            if (key.name.startsWith(ART_PREFIX) && value is String) {
                key.name.removePrefix(ART_PREFIX) to value
            } else {
                null
            }
        }.toMap()
        Library(prefs[favoriteIds].orEmpty(), overrides)
    }.catch { error ->
        if (error !is IOException) throw error
        emit(Library())
    }

    val settings: Flow<PlayerSettings> = context.playerStore.data.map { prefs ->
        PlayerSettings(
            highContrast = prefs[highContrastKey] ?: false,
            staticBackground = prefs[staticBackgroundKey] ?: false,
            haptics = prefs[hapticsKey] ?: true,
        )
    }.catch { error ->
        if (error !is IOException) throw error
        emit(PlayerSettings())
    }

    suspend fun setFavorite(trackId: String, favorite: Boolean) {
        context.playerStore.edit { prefs ->
            val ids = prefs[favoriteIds].orEmpty()
            prefs[favoriteIds] = if (favorite) ids + trackId else ids - trackId
        }
    }

    suspend fun setArtworkOverride(trackId: String, uri: String?) {
        context.playerStore.edit { prefs ->
            val key = stringPreferencesKey(ART_PREFIX + trackId)
            if (uri == null) prefs.remove(key) else prefs[key] = uri
        }
    }

    suspend fun updateSettings(transform: (PlayerSettings) -> PlayerSettings) {
        context.playerStore.edit { prefs ->
            val current = PlayerSettings(
                highContrast = prefs[highContrastKey] ?: false,
                staticBackground = prefs[staticBackgroundKey] ?: false,
                haptics = prefs[hapticsKey] ?: true,
            )
            val next = transform(current)
            prefs[highContrastKey] = next.highContrast
            prefs[staticBackgroundKey] = next.staticBackground
            prefs[hapticsKey] = next.haptics
        }
    }
}
