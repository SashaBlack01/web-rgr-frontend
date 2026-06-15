package com.example.noticeboard

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnSubmitLogin: Button
    private lateinit var pbLoginLoading: ProgressBar
    private lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        tokenManager = TokenManager(this)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnSubmitLogin = findViewById(R.id.btnSubmitLogin)
        pbLoginLoading = findViewById(R.id.pbLoginLoading)

        btnSubmitLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                performLogin(email, password)
            } else {
                Toast.makeText(this, "Будь ласка, заповніть всі поля", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun performLogin(email: String, password: String) {
        pbLoginLoading.visibility = View.VISIBLE
        btnSubmitLogin.isEnabled = false // Блокуємо кнопку від подвійного кліку

        lifecycleScope.launch {
            try {
                val request = LoginRequest(email, password)
                val response = ApiClient.apiService.login(request)

                if (response.isSuccessful && response.body() != null) {
                    // Зберігаємо токен у SharedPreferences
                    val token = response.body()!!.token
                    tokenManager.saveToken(token)

                    Toast.makeText(this@LoginActivity, "Успішний вхід!", Toast.LENGTH_SHORT).show()

                    // Закриваємо екран логіну.
                    // Користувач автоматично повернеться на Головний екран (MainActivity)
                    finish()
                } else {
                    Toast.makeText(this@LoginActivity, "Невірний логін або пароль", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                android.util.Log.e("MyAppLog", "Помилка входу", e)
                Toast.makeText(this@LoginActivity, "Помилка підключення", Toast.LENGTH_LONG).show()
            } finally {
                pbLoginLoading.visibility = View.GONE
                btnSubmitLogin.isEnabled = true
            }
        }
    }
}