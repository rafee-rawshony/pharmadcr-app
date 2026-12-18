package com.pharmadcr.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pharmadcr.app.data.remote.dto.UserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Creates a single DataStore file for saving login session
private val Context.sessionDataStore by preferencesDataStore(name = "pharmadcr_session")

// Holds logged-in user details for the UI
data class UserSession(
    val token: String,
    val mpoId: Int,
    val username: String,
    val fullName: String,
    val role: String,
    val mustChangePassword: Boolean,
    val territoryName: String,
    val areaName: String,
    val managerName: String,
    val sapEmployeeCode: String = "",
    val mobile: String = ""
)

class SessionManager(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("jwt_token")
        val MPO_ID = intPreferencesKey("mpo_id")
        val USERNAME = stringPreferencesKey("username")
        val FULL_NAME = stringPreferencesKey("full_name")
        val ROLE = stringPreferencesKey("role")
        val MUST_CHANGE_PASSWORD = booleanPreferencesKey("must_change_password")
        val TERRITORY_NAME = stringPreferencesKey("territory_name")
        val AREA_NAME = stringPreferencesKey("area_name")
        val MANAGER_NAME = stringPreferencesKey("manager_name")
        val SAP_EMPLOYEE_CODE = stringPreferencesKey("sap_employee_code")
        val MOBILE = stringPreferencesKey("mobile")
        val LAST_SYNCED_AT = stringPreferencesKey("last_synced_at")
    }

    // Emits current session whenever login state changes
    val userSessionFlow: Flow<UserSession?> = context.sessionDataStore.data.map { prefs ->
        val token = prefs[Keys.TOKEN]
        if (token.isNullOrBlank()) {
            null
        } else {
            UserSession(
                token = token,
                mpoId = prefs[Keys.MPO_ID] ?: 0,
                username = prefs[Keys.USERNAME] ?: "",
                fullName = prefs[Keys.FULL_NAME] ?: "",
                role = prefs[Keys.ROLE] ?: "MPO",
                mustChangePassword = prefs[Keys.MUST_CHANGE_PASSWORD] ?: false,
                territoryName = prefs[Keys.TERRITORY_NAME] ?: "",
                areaName = prefs[Keys.AREA_NAME] ?: "",
                managerName = prefs[Keys.MANAGER_NAME] ?: "",
                sapEmployeeCode = prefs[Keys.SAP_EMPLOYEE_CODE] ?: "",
                mobile = prefs[Keys.MOBILE] ?: ""
            )
        }
    }

    // Emits the last successful master-data sync time
    val lastSyncedAtFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNCED_AT]
    }

    // Reads JWT token directly when sending API requests
    suspend fun getToken(): String? {
        return context.sessionDataStore.data.map { it[Keys.TOKEN] }.first()
    }

    // Saves token and user profile after login
    suspend fun saveSession(token: String, user: UserDto) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.MPO_ID] = user.mpoId
            prefs[Keys.USERNAME] = user.username
            prefs[Keys.FULL_NAME] = user.fullName
            prefs[Keys.ROLE] = user.role
            prefs[Keys.MUST_CHANGE_PASSWORD] = user.mustChangePassword
            prefs[Keys.TERRITORY_NAME] = user.territoryName ?: ""
            prefs[Keys.AREA_NAME] = user.areaName ?: ""
            prefs[Keys.MANAGER_NAME] = user.managerName ?: ""
            prefs[Keys.SAP_EMPLOYEE_CODE] = user.sapEmployeeCode ?: ""
            prefs[Keys.MOBILE] = user.mobile ?: ""
        }
    }

    // Saves last sync timestamp after pulling master data
    suspend fun saveLastSyncedAt(timestamp: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestamp
        }
    }

    // Updates password reset flag once user sets a new password
    suspend fun updateMustChangePassword(mustChange: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.MUST_CHANGE_PASSWORD] = mustChange
        }
    }

    // Clears all saved session data on logout
    suspend fun clearSession() {
        context.sessionDataStore.edit { it.clear() }
    }
}
