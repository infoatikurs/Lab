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
import com.example.model.SavedReportTemplate
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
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
    private val templatesListType = Types.newParameterizedType(
        List::class.java,
        SavedReportTemplate::class.java
    )
    private val templatesAdapter = moshi.adapter<List<SavedReportTemplate>>(templatesListType)

    private object Keys {
        val LAST_REPORT_JSON = stringPreferencesKey("last_report_json")
        val GLOBAL_SETTINGS_JSON = stringPreferencesKey("global_settings_json")
        val SAVED_TEMPLATES_JSON = stringPreferencesKey("saved_templates_json")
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

    val savedTemplatesFlow: Flow<List<SavedReportTemplate>> = context.reportDataStore.data.map { prefs ->
        val json = prefs[Keys.SAVED_TEMPLATES_JSON]
        if (json.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { templatesAdapter.fromJson(json) }.getOrNull() ?: emptyList()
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

    suspend fun saveTemplates(templates: List<SavedReportTemplate>) {
        val json = templatesAdapter.toJson(templates)
        context.reportDataStore.edit { prefs ->
            prefs[Keys.SAVED_TEMPLATES_JSON] = json
        }
    }
}
