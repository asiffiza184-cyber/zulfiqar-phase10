package com.zulfiqaresports.app.settings

import android.content.Context

/** Small, offline-only display preferences. No network or account state is stored here. */
class AppPreferenceStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var startDestination: String
        get() = preferences.getString(KEY_START_DESTINATION, DEFAULT_START_DESTINATION)
            ?.takeIf { it in ALLOWED_START_DESTINATIONS } ?: DEFAULT_START_DESTINATION
        set(value) {
            require(value in ALLOWED_START_DESTINATIONS) { "Unsupported start destination" }
            preferences.edit().putString(KEY_START_DESTINATION, value).apply()
        }

    var showPlayerUids: Boolean
        get() = preferences.getBoolean(KEY_SHOW_PLAYER_UIDS, true)
        set(value) {
            preferences.edit().putBoolean(KEY_SHOW_PLAYER_UIDS, value).apply()
        }


    companion object {
        private const val PREFERENCES_NAME = "zfq_local_app_preferences_v1"
        private const val KEY_START_DESTINATION = "start_destination"
        private const val KEY_SHOW_PLAYER_UIDS = "show_player_uids"
        const val DEFAULT_START_DESTINATION = "HOME"
        val ALLOWED_START_DESTINATIONS = setOf("HOME", "RECORDS", "PLAYERS", "RESULTS")
    }
}
