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
import java.util.Calendar
import android.app.DatePickerDialog
import android.app.AlertDialog

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val btnSubmit = findViewById<Button>(R.id.btnSubmitRegister)
        val pbLoading = findViewById<ProgressBar>(R.id.pbRegLoading)
        val etBirthDate = findViewById<EditText>(R.id.etRegBirthDate)
        val etGender = findViewById<EditText>(R.id.etRegGender)

        etGender.setOnClickListener {
            val options = arrayOf("Чоловіча", "Жіноча") // Варіанти для відображення

            AlertDialog.Builder(this)
                .setTitle("Оберіть стать")
                .setItems(options) { _, which ->
                    // which - це індекс обраного пункту (0 або 1)
                    etGender.setText(options[which])
                }
                .show()
        }

        // ЛОГІКА КАЛЕНДАРЯ
        etBirthDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            // Відкриваємо діалог вибору дати
            val datePickerDialog = DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
                // Місяці в Java починаються з 0, тому додаємо 1
                // String.format додає нулі спереду, щоб було 05, а не просто 5
                val formattedDate = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
                etBirthDate.setText(formattedDate)
            }, year, month, day)

            datePickerDialog.show()
        }

        btnSubmit.setOnClickListener {
            // Збираємо дані з полів
            val firstName = findViewById<EditText>(R.id.etRegFirstName).text.toString().trim()
            val lastName = findViewById<EditText>(R.id.etRegLastName).text.toString().trim()
            val email = findViewById<EditText>(R.id.etRegEmail).text.toString().trim()
            val birthDate = etBirthDate.text.toString().trim()
            val password = findViewById<EditText>(R.id.etRegPassword).text.toString().trim()
            val passwordConfirm = findViewById<EditText>(R.id.etRegPasswordConfirm).text.toString().trim()
            val generatedUsername = email.substringBefore("@")

            val selectedGenderText = etGender.text.toString().trim()

            // Якщо поле порожнє - просимо обрати
            if (selectedGenderText.isEmpty()) {
                Toast.makeText(this, "Будь ласка, оберіть стать!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val genderForBackend = if (selectedGenderText == "Чоловіча") "M" else "F"

            // Базова валідація
            if (password != passwordConfirm) {
                Toast.makeText(this, "Паролі не співпадають!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            pbLoading.visibility = View.VISIBLE
            btnSubmit.isEnabled = false

            lifecycleScope.launch {
                try {
                    val request = RegisterRequest(firstName, lastName, email, genderForBackend, birthDate, password, passwordConfirm, generatedUsername)
                    val response = ApiClient.apiService.register(request)

                    if (response.isSuccessful) {
                        Toast.makeText(this@RegisterActivity, "Реєстрація успішна! Тепер увійдіть.", Toast.LENGTH_LONG).show()
                        finish() // Закриваємо вікно реєстрації
                    } else {
                        val errorBody = response.errorBody()?.string()
                        android.util.Log.e("MyAppLog", "Помилка реєстрації: $errorBody")
                        Toast.makeText(this@RegisterActivity, "Помилка: перевірте правильність даних", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@RegisterActivity, "Помилка підключення", Toast.LENGTH_SHORT).show()
                } finally {
                    pbLoading.visibility = View.GONE
                    btnSubmit.isEnabled = true
                }
            }
        }
    }
}