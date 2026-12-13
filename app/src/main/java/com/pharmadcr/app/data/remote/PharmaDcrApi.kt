package com.pharmadcr.app.data.remote

import com.pharmadcr.app.data.remote.dto.ChangePasswordRequest
import com.pharmadcr.app.data.remote.dto.ChangePasswordResponse
import com.pharmadcr.app.data.remote.dto.HealthResponse
import com.pharmadcr.app.data.remote.dto.LoginRequest
import com.pharmadcr.app.data.remote.dto.LoginResponse
import com.pharmadcr.app.data.remote.dto.MasterDataResponse
import com.pharmadcr.app.data.remote.dto.VisitSyncRequest
import com.pharmadcr.app.data.remote.dto.VisitSyncResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface PharmaDcrApi {

    // Checks if backend server and Oracle DB are reachable
    @GET("health")
    suspend fun checkHealth(): Response<HealthResponse>

    // Authenticates MPO, Manager, or Admin and returns JWT token
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    // Updates password on first login or user request
    @POST("auth/change-password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): Response<ChangePasswordResponse>

    // Downloads doctors, products, stocks, gifts, tour plan, and tasks for offline use
    @GET("sync/master-data")
    suspend fun getMasterData(): Response<MasterDataResponse>

    // Uploads live or queued doctor call visits to backend
    @POST("sync/visits")
    suspend fun syncVisits(
        @Body request: VisitSyncRequest
    ): Response<VisitSyncResponse>
}
