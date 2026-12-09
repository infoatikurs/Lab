package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CbcTemplates
import com.example.model.GlobalSettings
import com.example.model.LabReportData
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reportDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lab_report_storage"
)

class ReportPreferencesRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val reportAdapter = moshi.adapter(LabReportData::class.java)
    private val settingsAdapter = moshi.adapter(GlobalSettings::class.java)

    private object Keys {
        val LAST_REPORT_JSON = stringPreferencesKey("last_report_json")
        val GLOBAL_SETTINGS_JSON = stringPreferencesKey("global_settings_json")
    }

    val lastReportFlow: Flow<LabReportData> = context.reportDataStore.data.map { prefs ->
        val json = prefs[Keys.LAST_REPORT_JSON]
        if (json.isNullOrBlank()) {
            CbcTemplates.defaultReport()
        } else {
            runCatching { reportAdapter.fromJson(json) }.getOrNull()
                ?: CbcTemplates.defaultReport()
        }
    }

    val globalSettingsFlow: Flow<GlobalSettings> = context.reportDataStore.data.map { prefs ->
        val json = prefs[Keys.GLOBAL_SETTINGS_JSON]
        if (json.isNullOrBlank()) {
            GlobalSettings()
        } else {
            runCatching { settingsAdapter.fromJson(json) }.getOrNull() ?: GlobalSettings()
        }
    }

    suspend fun saveLastReport(report: LabReportData) {
        val json = reportAdapter.toJson(report)
        context.reportDataStore.edit { prefs ->
            prefs[Keys.LAST_REPORT_JSON] = json
        }
    }

    suspend fun saveGlobalSettings(settings: GlobalSettings) {
        val json = settingsAdapter.toJson(settings)
        context.reportDataStore.edit { prefs ->
            prefs[Keys.GLOBAL_SETTINGS_JSON] = json
        }
    }
}
