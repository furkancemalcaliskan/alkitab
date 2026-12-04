@file:OptIn(ExperimentalCoroutinesApi::class)

package com.furkancemalcaliskan.alkitab.compose.utils.preferences

import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.ExperimentalCoroutinesApi

object AppPreferences {
    private val KEY_DEVELOPER_MODE = PrefKey(booleanPreferencesKey("developer_mode"), false)

    fun getDeveloperModeEnabled(): Boolean {
        return DataStoreManager.read(KEY_DEVELOPER_MODE)
    }

    suspend fun setDeveloperModeEnabled(enabled: Boolean) {
        DataStoreManager.write(KEY_DEVELOPER_MODE, enabled)
    }

    @Composable
    fun observeDeveloperModeEnabled(): Boolean {
        return DataStoreManager.observe(KEY_DEVELOPER_MODE)
    }
}
