package com.example.noticeboard

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Multipart
import retrofit2.http.Part

interface ApiService {

    // 1. Логін
    @POST("auth/login/")
    suspend fun login(@Body request: LoginRequest): Response<TokenResponse>

    // 2. Реєстрація
    @POST("auth/register/")
    suspend fun register(@Body request: RegisterRequest): Response<Void>

    // 3. Отримання стрічки оголошень
    @GET("announcements/")
    suspend fun getAnnouncements(
        @Header("Authorization") token: String? = null
    ): Response<List<Announcement>>

    // 4. Створення оголошення
    @Multipart
    @POST("announcements/")
    suspend fun createAnnouncement(
        @Header("Authorization") token: String,
        @Part("title") title: RequestBody,
        @Part("content") content: RequestBody,
        @Part image: MultipartBody.Part? // Може бути null, якщо картинку не обрали
    ): Response<Announcement>

    // 5. Поставити/зняти лайк
    @POST("likes/toggle/")
    suspend fun toggleLike(
        @Header("Authorization") token: String,
        @Body request: LikeRequest
    ): Response<LikeResponse>

    // 6. Написати коментар
    @POST("comments/")
    suspend fun createComment(
        @Header("Authorization") token: String,
        @Body request: CommentRequest
    ): Response<Comment>
}