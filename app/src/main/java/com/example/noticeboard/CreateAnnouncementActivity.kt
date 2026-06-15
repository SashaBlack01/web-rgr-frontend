package com.example.noticeboard

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MultipartBody

class CreateAnnouncementActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etContent: EditText
    private lateinit var ivImagePreview: ImageView
    private lateinit var btnPickImage: Button
    private lateinit var btnSubmit: Button
    private lateinit var pbLoading: ProgressBar
    private lateinit var tokenManager: TokenManager

    private var selectedImageUri: Uri? = null

    // Сучасний інструмент для відкриття галереї та отримання фото
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            ivImagePreview.visibility = View.VISIBLE
            // Показуємо прев'ю картинки за допомогою Glide
            Glide.with(this).load(uri).into(ivImagePreview)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_announcement)

        tokenManager = TokenManager(this)

        etTitle = findViewById(R.id.etAnnounceTitle)
        etContent = findViewById(R.id.etAnnounceContent)
        ivImagePreview = findViewById(R.id.ivImagePreview)
        btnPickImage = findViewById(R.id.btnPickImage)
        btnSubmit = findViewById(R.id.btnSubmitAnnouncement)
        pbLoading = findViewById(R.id.pbCreateLoading)

        // Клікнули "Обрати зображення" - відкриваємо вибір файлів типу "тільки картинки"
        btnPickImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnSubmit.setOnClickListener {
            val titleText = etTitle.text.toString().trim()
            val contentText = etContent.text.toString().trim()

            if (titleText.isEmpty() || contentText.isEmpty()) {
                Toast.makeText(this, "Заповніть заголовок та опис", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val token = tokenManager.getToken()
            if (token == null) {
                Toast.makeText(this, "Ви не авторизовані", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            createAnnouncement(titleText, contentText, "Token $token") // або "Bearer $token"
        }
    }

    private fun createAnnouncement(title: String, content: String, tokenHeader: String) {
        pbLoading.visibility = View.VISIBLE
        btnSubmit.isEnabled = false

        lifecycleScope.launch {
            try {
                // Перетворюємо текст у RequestBody
                val titleBody = title.toRequestBody("text/plain".toMediaTypeOrNull())
                val contentBody = content.toRequestBody("text/plain".toMediaTypeOrNull())

                var imagePart: MultipartBody.Part? = null

                // Якщо користувач обрав картинку, перетворюємо її у файл для відправки
                if (selectedImageUri != null) {
                    val file = getFileFromUri(selectedImageUri!!)
                    if (file != null) {
                        // Сучасний Kotlin-підхід для файлів
                        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                        imagePart = MultipartBody.Part.createFormData("image", file.name, requestFile)
                    }
                }

                val response = ApiClient.apiService.createAnnouncement(tokenHeader, titleBody, contentBody, imagePart)

                if (response.isSuccessful) {
                    Toast.makeText(this@CreateAnnouncementActivity, "Оголошення створено!", Toast.LENGTH_SHORT).show()
                    finish() // Закриваємо вікно і повертаємося на головну
                } else {
                    val error = response.errorBody()?.string()
                    android.util.Log.e("MyAppLog", "Помилка: $error")
                    Toast.makeText(this@CreateAnnouncementActivity, "Помилка на сервері", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.util.Log.e("MyAppLog", "Критична помилка", e)
                Toast.makeText(this@CreateAnnouncementActivity, "Помилка з'єднання", Toast.LENGTH_SHORT).show()
            } finally {
                pbLoading.visibility = View.GONE
                btnSubmit.isEnabled = true
            }
        }
    }

    // Допоміжна функція: копіює картинку з галереї у тимчасовий файл нашого додатку
    private fun getFileFromUri(uri: Uri): File? {
        return try {
            val inputStream = contentResolver.openInputStream(uri)
            val tempFile = File.createTempFile("upload_", ".jpg", cacheDir)
            val outputStream = FileOutputStream(tempFile)
            inputStream?.copyTo(outputStream)
            inputStream?.close()
            outputStream.close()
            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}