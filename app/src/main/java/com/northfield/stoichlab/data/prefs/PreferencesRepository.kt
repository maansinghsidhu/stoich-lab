package com.northfield.stoichlab.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.stoichDataStore: DataStore<Preferences> by preferencesDataStore(name = "stoichlab_prefs")

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val debugProPreview: Boolean = false,
    val billingProEntitled: Boolean = false,
    val latestFormula: String = "CuSO4·5H2O",
    val latestMolarMass: Double = 249.685,
    val latestEqVolumeMl: Double = 25.0,
    val latestEqPh: Double = 7.0,
) {
    val isProActive: Boolean
        get() = billingProEntitled || debugProPreview
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DEBUG_PRO_PREVIEW = booleanPreferencesKey("debug_pro_preview")
        val BILLING_PRO_ENTITLED = booleanPreferencesKey("billing_pro_entitled")
        val LATEST_FORMULA = stringPreferencesKey("latest_formula")
        val LATEST_MOLAR_MASS = doublePreferencesKey("latest_molar_mass")
        val LATEST_EQ_VOLUME = doublePreferencesKey("latest_eq_volume")
        val LATEST_EQ_PH = doublePreferencesKey("latest_eq_ph")
    }

    val preferencesFlow: Flow<AppPreferences> = context.stoichDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            debugProPreview = prefs[Keys.DEBUG_PRO_PREVIEW] ?: false,
            billingProEntitled = prefs[Keys.BILLING_PRO_ENTITLED] ?: false,
            latestFormula = prefs[Keys.LATEST_FORMULA] ?: "CuSO4·5H2O",
            latestMolarMass = prefs[Keys.LATEST_MOLAR_MASS] ?: 249.685,
            latestEqVolumeMl = prefs[Keys.LATEST_EQ_VOLUME] ?: 25.0,
            latestEqPh = prefs[Keys.LATEST_EQ_PH] ?: 7.0,
        )
    }

    suspend fun getSnapshot(): AppPreferences = withContext(Dispatchers.IO) {
        preferencesFlow.first()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        withContext(Dispatchers.IO) {
            context.stoichDataStore.edit { it[Keys.THEME_MODE] = mode.key }
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.stoichDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setDebugProPreview(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.stoichDataStore.edit { it[Keys.DEBUG_PRO_PREVIEW] = enabled }
        }
    }

    suspend fun setBillingProEntitled(entitled: Boolean) {
        withContext(Dispatchers.IO) {
            context.stoichDataStore.edit { it[Keys.BILLING_PRO_ENTITLED] = entitled }
        }
    }

    suspend fun updateLatestStoichMetric(formula: String, molarMass: Double) {
        withContext(Dispatchers.IO) {
            context.stoichDataStore.edit {
                it[Keys.LATEST_FORMULA] = formula
                it[Keys.LATEST_MOLAR_MASS] = molarMass
            }
        }
    }

    suspend fun updateLatestTitrationMetric(eqVolumeMl: Double, eqPh: Double) {
        withContext(Dispatchers.IO) {
            context.stoichDataStore.edit {
                it[Keys.LATEST_EQ_VOLUME] = eqVolumeMl
                it[Keys.LATEST_EQ_PH] = eqPh
            }
        }
    }
}
