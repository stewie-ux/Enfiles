package com.enfiles.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Follow system"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ColorTheme(val label: String, val primaryHex: Long) {
    PIXEL_BLUE("Pixel Blue", 0xFF00639BL),
    OCEAN_TEAL("Ocean Teal", 0xFF006874L),
    EMERALD_SAGE("Emerald Sage", 0xFF2E6B38L),
    CORAL_SUNSET("Sunset Coral", 0xFFA03B2EL),
    LAVENDER_VIOLET("Deep Violet", 0xFF6750A4L)
}

enum class ChipShapeStyle(val label: String, val cornerDp: Int) {
    SOFT_SQUARE("Soft Square (6dp)", 6),
    ROUNDED("Rounded (10dp)", 10),
    SOFT("Soft (14dp)", 14),
    PILL("Pill", 50)
}

/** How long the app may stay in the background before it locks. */
enum class AutoLockTimeout(val label: String, val millis: Long) {
    IMMEDIATELY("Immediately", 0L),
    SECONDS_30("After 30 seconds", 30_000L),
    MINUTE_1("After 1 minute", 60_000L),
    MINUTES_5("After 5 minutes", 300_000L),
    NEVER("Never", -1L)
}

/**
 * Remembers the user's preferences and exposes them as StateFlows
 * so the UI updates the moment a value changes.
 */
class AppSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readTheme())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dynamicColor = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC_COLOR, true))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _colorTheme = MutableStateFlow(readColorTheme())
    val colorTheme: StateFlow<ColorTheme> = _colorTheme.asStateFlow()

    private val _chipShapeStyle = MutableStateFlow(readChipShapeStyle())
    val chipShapeStyle: StateFlow<ChipShapeStyle> = _chipShapeStyle.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC, true))
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _autoLockTimeout = MutableStateFlow(readTimeout())
    val autoLockTimeout: StateFlow<AutoLockTimeout> = _autoLockTimeout.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _dynamicColor.value = enabled
    }

    fun setColorTheme(theme: ColorTheme) {
        prefs.edit().putString(KEY_COLOR_THEME, theme.name).apply()
        _colorTheme.value = theme
    }

    fun setChipShapeStyle(style: ChipShapeStyle) {
        prefs.edit().putString(KEY_CHIP_SHAPE, style.name).apply()
        _chipShapeStyle.value = style
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
        _biometricEnabled.value = enabled
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        prefs.edit().putString(KEY_AUTO_LOCK, timeout.name).apply()
        _autoLockTimeout.value = timeout
    }

    private fun readTheme(): ThemeMode =
        ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) }
            ?: ThemeMode.SYSTEM

    private fun readColorTheme(): ColorTheme =
        ColorTheme.entries.firstOrNull { it.name == prefs.getString(KEY_COLOR_THEME, null) }
            ?: ColorTheme.PIXEL_BLUE

    private fun readChipShapeStyle(): ChipShapeStyle =
        ChipShapeStyle.entries.firstOrNull { it.name == prefs.getString(KEY_CHIP_SHAPE, null) }
            ?: ChipShapeStyle.ROUNDED

    private fun readTimeout(): AutoLockTimeout =
        AutoLockTimeout.entries.firstOrNull { it.name == prefs.getString(KEY_AUTO_LOCK, null) }
            ?: AutoLockTimeout.MINUTE_1

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_COLOR_THEME = "color_theme"
        const val KEY_CHIP_SHAPE = "chip_shape_style"
        const val KEY_BIOMETRIC = "biometric_enabled"
        const val KEY_AUTO_LOCK = "auto_lock_timeout"
    }
}
