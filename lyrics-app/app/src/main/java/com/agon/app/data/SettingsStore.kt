package com.agon.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.amllDataStore by preferencesDataStore(name = "amll_lyric_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val RENDERER_MODE = stringPreferencesKey("renderer_mode")
        val USE_CUSTOM_PALETTE = booleanPreferencesKey("use_custom_palette")
        val PALETTE_PRESET_ID = stringPreferencesKey("palette_preset_id")
        val ENABLE_LIGHT_WAVE = booleanPreferencesKey("enable_light_wave")
        val ENABLE_DITHERING = booleanPreferencesKey("enable_dithering")
        val TITANIUM_GRAIN = floatPreferencesKey("titanium_grain")
        val TITANIUM_SPARKLE = floatPreferencesKey("titanium_sparkle")
        val TITANIUM_SHEEN = floatPreferencesKey("titanium_sheen")
        val TITANIUM_METALNESS = floatPreferencesKey("titanium_metalness")
        val FLOW_SPEED = floatPreferencesKey("flow_speed")
        val ENABLE_BLUR = booleanPreferencesKey("enable_blur")
        val ENABLE_SCALE = booleanPreferencesKey("enable_scale")
        val ENABLE_SPRING = booleanPreferencesKey("enable_spring")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
        val SHOW_ROMANIZATION = booleanPreferencesKey("show_romanization")
        val HIDE_PASSED_LINES = booleanPreferencesKey("hide_passed_lines")
        val ALWAYS_POSTPOSITION_BG = booleanPreferencesKey("always_postposition_bg")
        val WORD_FADE_WIDTH = floatPreferencesKey("word_fade_width")
        val ALIGN_POSITION = floatPreferencesKey("align_position")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
    }

    val settingsFlow: Flow<LyricSettings> = context.amllDataStore.data.map { prefs ->
        val modeName = prefs[Keys.RENDERER_MODE] ?: BackgroundRendererMode.ISOLATION.name
        val mode = BackgroundRendererMode.entries.firstOrNull { it.name == modeName }
            ?: BackgroundRendererMode.ISOLATION

        LyricSettings(
            rendererMode = mode,
            useCustomPalette = prefs[Keys.USE_CUSTOM_PALETTE] ?: false,
            selectedPalettePresetId = prefs[Keys.PALETTE_PRESET_ID] ?: "album",
            enableLightWave = prefs[Keys.ENABLE_LIGHT_WAVE] ?: false,
            enableDithering = prefs[Keys.ENABLE_DITHERING] ?: true,
            titaniumGrain = prefs[Keys.TITANIUM_GRAIN] ?: 0.70f,
            titaniumSparkle = prefs[Keys.TITANIUM_SPARKLE] ?: 0.75f,
            titaniumSheen = prefs[Keys.TITANIUM_SHEEN] ?: 0.50f,
            titaniumMetalness = prefs[Keys.TITANIUM_METALNESS] ?: 0.35f,
            flowSpeed = prefs[Keys.FLOW_SPEED] ?: 1.0f,
            enableBlur = prefs[Keys.ENABLE_BLUR] ?: true,
            enableScale = prefs[Keys.ENABLE_SCALE] ?: true,
            enableSpring = prefs[Keys.ENABLE_SPRING] ?: true,
            showTranslation = prefs[Keys.SHOW_TRANSLATION] ?: true,
            showRomanization = prefs[Keys.SHOW_ROMANIZATION] ?: true,
            hidePassedLines = prefs[Keys.HIDE_PASSED_LINES] ?: false,
            alwaysPostpositionBg = prefs[Keys.ALWAYS_POSTPOSITION_BG] ?: false,
            wordFadeWidth = prefs[Keys.WORD_FADE_WIDTH] ?: 0.5f,
            alignPosition = prefs[Keys.ALIGN_POSITION] ?: 0.35f,
            fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 32f,
        )
    }

    suspend fun save(settings: LyricSettings) {
        context.amllDataStore.edit { prefs ->
            prefs[Keys.RENDERER_MODE] = settings.rendererMode.name
            prefs[Keys.USE_CUSTOM_PALETTE] = settings.useCustomPalette
            prefs[Keys.PALETTE_PRESET_ID] = settings.selectedPalettePresetId
            prefs[Keys.ENABLE_LIGHT_WAVE] = settings.enableLightWave
            prefs[Keys.ENABLE_DITHERING] = settings.enableDithering
            prefs[Keys.TITANIUM_GRAIN] = settings.titaniumGrain
            prefs[Keys.TITANIUM_SPARKLE] = settings.titaniumSparkle
            prefs[Keys.TITANIUM_SHEEN] = settings.titaniumSheen
            prefs[Keys.TITANIUM_METALNESS] = settings.titaniumMetalness
            prefs[Keys.FLOW_SPEED] = settings.flowSpeed
            prefs[Keys.ENABLE_BLUR] = settings.enableBlur
            prefs[Keys.ENABLE_SCALE] = settings.enableScale
            prefs[Keys.ENABLE_SPRING] = settings.enableSpring
            prefs[Keys.SHOW_TRANSLATION] = settings.showTranslation
            prefs[Keys.SHOW_ROMANIZATION] = settings.showRomanization
            prefs[Keys.HIDE_PASSED_LINES] = settings.hidePassedLines
            prefs[Keys.ALWAYS_POSTPOSITION_BG] = settings.alwaysPostpositionBg
            prefs[Keys.WORD_FADE_WIDTH] = settings.wordFadeWidth
            prefs[Keys.ALIGN_POSITION] = settings.alignPosition
            prefs[Keys.FONT_SIZE_SP] = settings.fontSizeSp
        }
    }
}
