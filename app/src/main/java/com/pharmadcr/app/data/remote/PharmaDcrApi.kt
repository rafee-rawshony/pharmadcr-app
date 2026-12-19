package com.pharmadcr.app.data.remote

import com.pharmadcr.app.data.remote.dto.BasicApiResponse
import com.pharmadcr.app.data.remote.dto.ChangePasswordRequest
import com.pharmadcr.app.data.remote.dto.ChangePasswordResponse
import com.pharmadcr.app.data.remote.dto.DoctorSearchResponse
import com.pharmadcr.app.data.remote.dto.ImageUploadResponse
import com.pharmadcr.app.data.remote.dto.LoginRequest
import com.pharmadcr.app.data.remote.dto.LoginResponse
import com.pharmadcr.app.data.remote.dto.MasterReferenceResponse
import com.pharmadcr.app.data.remote.dto.MpoCallsResponse
import com.pharmadcr.app.data.remote.dto.PrescriptionSyncRequest
import com.pharmadcr.app.data.remote.dto.PrescriptionSyncResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query

interface PharmaDcrApi {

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

    // Uploads nameplate, gift, or prescription image to Cloudinary via backend
    @Multipart
    @POST("sync/upload-image")
    suspend fun uploadImage(
        @Part image: MultipartBody.Part,
        @Part("type") type: RequestBody
    ): Response<ImageUploadResponse>

    // Uploads live or queued prescription captures to backend
    @POST("sync/prescriptions")
    suspend fun syncPrescriptions(
        @Body request: PrescriptionSyncRequest
    ): Response<PrescriptionSyncResponse>

    @GET("/api/v1/doctors/pending")
    suspend fun getPendingDoctorRequests(): Response<com.pharmadcr.app.data.remote.dto.PendingDoctorsResponse>

    @POST("/api/v1/doctors/verify")
    suspend fun verifyDoctorRequest(
        @Body request: com.pharmadcr.app.data.remote.dto.DoctorApprovalRequest
    ): Response<com.pharmadcr.app.data.remote.dto.BasicApiResponse>

    @POST("/api/v1/doctors/chambers/verify")
    suspend fun verifyChamberRequest(
        @Body request: com.pharmadcr.app.data.remote.dto.ChamberApprovalRequest
    ): Response<com.pharmadcr.app.data.remote.dto.BasicApiResponse>

    @GET("/api/v1/logs")
    suspend fun getActivityLogs(
        @retrofit2.http.Query("source_platform") sourcePlatform: String? = null,
        @retrofit2.http.Query("search") search: String? = null,
        @retrofit2.http.Query("page") page: Int = 1,
        @retrofit2.http.Query("limit") limit: Int = 40
    ): Response<com.pharmadcr.app.data.remote.dto.ActivityLogsResponse>

    // --- Simplified Flow Endpoints ---

    @GET("/api/v1/master/reference")
    suspend fun getMasterReference(): Response<MasterReferenceResponse>

    @GET("/api/v1/doctors/search")
    suspend fun searchDoctors(
        @Query("q") q: String? = null,
        @Query("phone") phone: String? = null,
        @Query("bmdc") bmdc: String? = null,
        @Query("approved_only") approvedOnly: Boolean? = null
    ): Response<DoctorSearchResponse>

    @Multipart
    @POST("/api/v1/doctors")
    suspend fun createDoctorProposal(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part nameplatePhoto: MultipartBody.Part,
        @Part visitingCardPhoto: MultipartBody.Part? = null
    ): Response<BasicApiResponse>

    @Multipart
    @POST("/api/v1/doctors/{doctorId}/chambers")
    suspend fun createDoctorChamber(
        @Path("doctorId") doctorId: Int,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part nameplatePhoto: MultipartBody.Part
    ): Response<BasicApiResponse>

    @Multipart
    @POST("/api/v1/visits")
    suspend fun submitDirectCall(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part prescriptionPhoto: MultipartBody.Part? = null
    ): Response<BasicApiResponse>

    @GET("/api/v1/mpo/visits")
    suspend fun getMpoCalls(
        @Query("today_only") todayOnly: Boolean = true
    ): Response<MpoCallsResponse>
}
