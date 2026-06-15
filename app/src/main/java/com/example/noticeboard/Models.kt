package com.example.noticeboard

import com.google.gson.annotations.SerializedName

// --- АВТОРИЗАЦІЯ ---
data class LoginRequest(
    val email: String,
    val password: String
)

data class TokenResponse(
    val token: String
)

// --- РЕЄСТРАЦІЯ ---
data class RegisterRequest(
    val first_name: String,
    val last_name: String,
    val email: String,
    val gender: String,
    val birth_date: String,
    val password: String,
    @SerializedName("password_confirm") val passwordConfirm: String,
    val username: String
)

// --- СТРІЧКА ОГОЛОШЕНЬ ---

// Дані про автора
data class Author(
    val id: Int,
    val username: String?,
    val first_name: String?,
    val last_name: String?,
    val full_name: String?
)

// Модель одного коментаря
data class Comment(
    val id: Int,
    val announcement: Int,
    val author: Author?,
    val content: String,
    val created_at: String
)

// Оновлена модель оголошення
data class Announcement(
    val id: Int,
    val title: String,
    val content: String,
    val image: String?,
    val author: Author?,

    var likes_count: Int,
    var is_liked_by_user: Boolean,
    var comments_count: Int,

    val created_at: String,
    val updated_at: String,
    var comments: MutableList<Comment>?
)

// Запити для нових функцій
data class LikeRequest(
    val announcement: Int
)

data class LikeResponse(
    val message: String
)

data class CommentRequest(
    val announcement: Int,
    val content: String
)