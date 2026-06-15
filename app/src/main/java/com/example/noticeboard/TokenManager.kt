package com.example.noticeboard

import android.content.Context
import android.content.SharedPreferences

class TokenManager(context: Context) {
    // Створюємо "файл" налаштувань (Context.MODE_PRIVATE означає, що інші додатки не матимуть до нього доступу)
    private val prefs: SharedPreferences = context.getSharedPreferences("NoticeBoardPrefs", Context.MODE_PRIVATE)

    // Зберегти токен
    fun saveToken(token: String) {
        prefs.edit().putString("USER_TOKEN", token).apply()
    }

    // Отримати токен (повертає null, якщо токена немає)
    fun getToken(): String? {
        return prefs.getString("USER_TOKEN", null)
    }

    // Видалити токен (для кнопки "Вийти")
    fun clearToken() {
        prefs.edit().remove("USER_TOKEN").apply()
    }
}