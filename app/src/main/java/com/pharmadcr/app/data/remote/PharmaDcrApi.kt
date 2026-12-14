package com.pharmadcr.app.data.remote

import com.pharmadcr.app.data.remote.dto.ChangePasswordRequest
import com.pharmadcr.app.data.remote.dto.ChangePasswordResponse
import com.pharmadcr.app.data.remote.dto.CreateDoctorRequest
import com.pharmadcr.app.data.remote.dto.CreateDoctorResponse
import com.pharmadcr.app.data.remote.dto.HealthResponse
import com.pharmadcr.app.data.remote.dto.ImageUploadResponse
import com.pharmadcr.app.data.remote.dto.LoginRequest
import com.pharmadcr.app.data.remote.dto.LoginResponse
import com.pharmadcr.app.data.remote.dto.MasterDataResponse
import com.pharmadcr.app.data.remote.dto.PrescriptionSyncRequest
import com.pharmadcr.app.data.remote.dto.PrescriptionSyncResponse
import com.pharmadcr.app.data.remote.dto.VisitSyncRequest
import com.pharmadcr.app.data.remote.dto.VisitSyncResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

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

    // Uploads nameplate, gift, or prescription image to Cloudinary via backend
    @Multipart
    @POST("sync/upload-image")
    suspend fun uploadImage(
        @Part image: MultipartBody.Part,
        @Part("type") type: RequestBody
    ): Response<ImageUploadResponse>

    // Submits a new doctor request for Manager/Admin approval
    @POST("mpo/doctors")
    suspend fun createDoctor(
        @Body request: CreateDoctorRequest
    ): Response<CreateDoctorResponse>

    // Uploads live or queued prescription captures to backend
    @POST("sync/prescriptions")
    suspend fun syncPrescriptions(
        @Body request: PrescriptionSyncRequest
    ): Response<PrescriptionSyncResponse>

    @GET("/api/v1/manager/dashboard")
    suspend fun getManagerDashboard(): Response<com.pharmadcr.app.data.remote.dto.ManagerDashboardResponse>

    @GET("/api/v1/doctors/pending")
    suspend fun getPendingDoctorRequests(): Response<com.pharmadcr.app.data.remote.dto.PendingDoctorsResponse>

    @POST("/api/v1/doctors/verify")
    suspend fun verifyDoctorRequest(
        @Body request: com.pharmadcr.app.data.remote.dto.DoctorApprovalRequest
    ): Response<com.pharmadcr.app.data.remote.dto.BasicApiResponse>

    @POST("/api/v1/manager/call-plans")
    suspend fun assignTourPlan(
        @Body request: com.pharmadcr.app.data.remote.dto.AssignTourPlanRequest
    ): Response<com.pharmadcr.app.data.remote.dto.BasicApiResponse>

    @GET("/api/v1/manager/mpo/{mpoId}/call-plan")
    suspend fun getMpoChamberProgress(
        @retrofit2.http.Path("mpoId") mpoId: Int
    ): Response<com.pharmadcr.app.data.remote.dto.MpoChambersResponse>

    @GET("/api/v1/logs")
    suspend fun getActivityLogs(
        @retrofit2.http.Query("source_platform") sourcePlatform: String? = null,
        @retrofit2.http.Query("search") search: String? = null,
        @retrofit2.http.Query("page") page: Int = 1,
        @retrofit2.http.Query("limit") limit: Int = 40
    ): Response<com.pharmadcr.app.data.remote.dto.ActivityLogsResponse>
}
