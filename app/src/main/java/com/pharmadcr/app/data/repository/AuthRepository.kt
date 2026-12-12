package com.pharmadcr.app.data.repository

import com.google.gson.Gson
import com.pharmadcr.app.data.local.SessionManager
import com.pharmadcr.app.data.local.UserSession
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ApiErrorResponse
import com.pharmadcr.app.data.remote.dto.ChangePasswordRequest
import com.pharmadcr.app.data.remote.dto.LoginRequest
import kotlinx.coroutines.flow.Flow
import java.io.IOException

// Handles login, password change, and session persistence
class AuthRepository(
    private val api: PharmaDcrApi,
    private val sessionManager: SessionManager
) {
    private val gson = Gson()

    val userSessionFlow: Flow<UserSession?> = sessionManager.userSessionFlow

    suspend fun login(username: String, password: String): Result<Unit> {
        return try {
            val response = api.login(
                LoginRequest(
                    username = username.trim(),
                    password = password
                )
            )
            val body = response.body()

            if (response.isSuccessful && body?.success == true && !body.token.isNullOrBlank() && body.user != null) {
                sessionManager.saveSession(body.token, body.user)
                Result.success(Unit)
            } else {
                val message = body?.message
                    ?: parseError(response.errorBody()?.string(), "Invalid username or password")
                Result.failure(Exception(message))
            }
        } catch (_: IOException) {
            Result.failure(Exception("Cannot reach server. Check your internet connection."))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Login failed"))
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> {
        return try {
            val response = api.changePassword(
                ChangePasswordRequest(
                    currentPassword = currentPassword,
                    newPassword = newPassword
                )
            )
            val body = response.body()

            if (response.isSuccessful && body?.success == true) {
                // Unlock app access once backend confirms password update
                sessionManager.updateMustChangePassword(body.mustChangePassword ?: false)
                Result.success(body.message ?: "Password changed successfully")
            } else {
                val message = body?.message
                    ?: parseError(response.errorBody()?.string(), "Failed to change password")
                Result.failure(Exception(message))
            }
        } catch (_: IOException) {
            Result.failure(Exception("Cannot reach server. Check your internet connection."))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to change password"))
        }
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }

    // Reads human-readable error message from backend JSON error response
    private fun parseError(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        return try {
            gson.fromJson(errorBody, ApiErrorResponse::class.java)
                ?.message
                ?.takeIf { it.isNotBlank() }
                ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }
}
