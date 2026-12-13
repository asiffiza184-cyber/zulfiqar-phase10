package com.zulfiqaresports.app.settings

import android.content.Context

enum class OptionalFeature {
    SERVER_MANAGEMENT,
    CSV_TOOLS,
    AUTOMATIC_BACKUPS
}

data class OptionalFeatureFlags(
    val serverManagementEnabled: Boolean = true,
    val csvToolsEnabled: Boolean = true,
    val automaticBackupsEnabled: Boolean = true
) {
    fun isEnabled(feature: OptionalFeature): Boolean = when (feature) {
        OptionalFeature.SERVER_MANAGEMENT -> serverManagementEnabled
        OptionalFeature.CSV_TOOLS -> csvToolsEnabled
        OptionalFeature.AUTOMATIC_BACKUPS -> automaticBackupsEnabled
    }
}

/**
 * Stores only visibility/availability choices for optional app modules.
 * Disabling a module never deletes database records or backup files.
 */
class OptionalFeatureStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun snapshot(): OptionalFeatureFlags = OptionalFeatureFlags(
        serverManagementEnabled = preferences.getBoolean(KEY_SERVER_MANAGEMENT, true),
        csvToolsEnabled = preferences.getBoolean(KEY_CSV_TOOLS, true),
        automaticBackupsEnabled = preferences.getBoolean(KEY_AUTOMATIC_BACKUPS, true)
    )

    fun setEnabled(feature: OptionalFeature, enabled: Boolean) {
        val key = when (feature) {
            OptionalFeature.SERVER_MANAGEMENT -> KEY_SERVER_MANAGEMENT
            OptionalFeature.CSV_TOOLS -> KEY_CSV_TOOLS
            OptionalFeature.AUTOMATIC_BACKUPS -> KEY_AUTOMATIC_BACKUPS
        }
        check(preferences.edit().putBoolean(key, enabled).commit()) {
            "Could not save optional feature preference"
        }
    }

    fun restoreDefaults() {
        check(preferences.edit()
            .putBoolean(KEY_SERVER_MANAGEMENT, true)
            .putBoolean(KEY_CSV_TOOLS, true)
            .putBoolean(KEY_AUTOMATIC_BACKUPS, true)
            .commit()) { "Could not restore optional feature defaults" }
    }

    companion object {
        private const val PREFERENCES_NAME = "zfq_optional_features_v1"
        private const val KEY_SERVER_MANAGEMENT = "server_management_enabled"
        private const val KEY_CSV_TOOLS = "csv_tools_enabled"
        private const val KEY_AUTOMATIC_BACKUPS = "automatic_backups_enabled"
    }
}
