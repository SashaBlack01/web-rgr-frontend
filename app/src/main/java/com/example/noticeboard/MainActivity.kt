package com.example.noticeboard

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var swipeRefreshLayout: androidx.swiperefreshlayout.widget.SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var adapter: AnnouncementAdapter

    private lateinit var btnLogin: Button
    private lateinit var btnRegister: Button
    private lateinit var btnAdd: Button
    private lateinit var btnLogout: Button
    private lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Ініціалізація Токен Менеджера
        tokenManager = TokenManager(this)

        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)

        btnLogin = findViewById(R.id.btnLogin)
        btnLogin.setOnClickListener {
            val intent = android.content.Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }
        btnRegister = findViewById(R.id.btnRegister)
        btnRegister.setOnClickListener {
            startActivity(android.content.Intent(this, RegisterActivity::class.java))
        }
        btnAdd = findViewById(R.id.btnAdd)
        btnAdd.setOnClickListener {
            startActivity(android.content.Intent(this, CreateAnnouncementActivity::class.java))
        }
        btnLogout = findViewById(R.id.btnLogout)

        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            fetchAnnouncements()
        }

        recyclerView.layoutManager = LinearLayoutManager(this)

        val isAuth = tokenManager.getToken() != null

        adapter = AnnouncementAdapter(
            emptyList(),
            isAuth,
            onLikeClick = { announcement, position ->
                handleLikeClick(announcement, position)
            },
            onSendCommentClick = { announcement, commentText, position ->
                handleSendComment(announcement, commentText, position) // Викликаємо нову функцію
            }
        )
        recyclerView.adapter = adapter

        btnLogout.setOnClickListener {
            tokenManager.clearToken()
            updateUI() // Оновлюємо інтерфейс
            Toast.makeText(this, "Ви вийшли з акаунта", Toast.LENGTH_SHORT).show()
        }

        fetchAnnouncements()
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    // Перевіряємо токен і показуємо потрібні кнопки
    private fun updateUI() {
        val token = tokenManager.getToken()
        if (token != null) {
            // Користувач АВТОРИЗОВАНИЙ
            btnLogin.visibility = View.GONE
            btnRegister.visibility = View.GONE
            btnAdd.visibility = View.VISIBLE
            btnLogout.visibility = View.VISIBLE
        } else {
            // Користувач ГІСТЬ
            btnLogin.visibility = View.VISIBLE
            btnRegister.visibility = View.VISIBLE
            btnAdd.visibility = View.GONE
            btnLogout.visibility = View.GONE
        }
    }

    private fun fetchAnnouncements() {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                // Передаємо токен у запит (якщо він є, сервер його отримає, якщо немає - передасть null)
                val token = tokenManager.getToken()
                val tokenHeader = if (token != null) "Token $token" else null

                val response = ApiClient.apiService.getAnnouncements(tokenHeader)

                if (response.isSuccessful && response.body() != null) {
                    val announcementsList = response.body()!!
                    val isAuth = tokenManager.getToken() != null
                    adapter.updateData(announcementsList, isAuth)
                } else {
                    val errorBody = response.errorBody()?.string()
                    android.util.Log.e("MyAppLog", "Помилка API: ${response.code()}. Деталі: $errorBody")
                    Toast.makeText(this@MainActivity, "Помилка: ${response.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                android.util.Log.e("MyAppLog", "Критична помилка в catch: ", e)
                Toast.makeText(this@MainActivity, "Помилка завантаження", Toast.LENGTH_LONG).show()
            } finally {
                progressBar.visibility = View.GONE
                swipeRefreshLayout.isRefreshing = false
            }
        }
    }

    private fun handleLikeClick(announcement: Announcement, position: Int) {
        val token = tokenManager.getToken()
        if (token == null) {
            Toast.makeText(this, "Тільки авторизовані користувачі можуть ставити лайки!", Toast.LENGTH_SHORT).show()
            return
        }

        // Оптимістичний UI: міняємо стан лайку в пам'яті СРАЗУ, щоб користувач не чекав відповіді сервера
        if (announcement.is_liked_by_user) {
            announcement.is_liked_by_user = false
            announcement.likes_count -= 1
        } else {
            announcement.is_liked_by_user = true
            announcement.likes_count += 1
        }
        // Оновлюємо лише одну картку на екрані
        adapter.notifyItemChangedAt(position)

        // Відправляємо запит на бекенд у фоні
        lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.toggleLike("Token $token", LikeRequest(announcement.id))
                if (!response.isSuccessful) {
                    // Якщо сервер повернув помилку, відкочуємо зміни назад
                    announcement.is_liked_by_user = !announcement.is_liked_by_user
                    announcement.likes_count = if (announcement.is_liked_by_user) announcement.likes_count + 1 else announcement.likes_count - 1
                    adapter.notifyItemChangedAt(position)
                    Toast.makeText(this@MainActivity, "Помилка синхронізації лайку", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                // Якщо зник інтернет, теж відкочуємо назад
                announcement.is_liked_by_user = !announcement.is_liked_by_user
                announcement.likes_count = if (announcement.is_liked_by_user) announcement.likes_count + 1 else announcement.likes_count - 1
                adapter.notifyItemChangedAt(position)
                Toast.makeText(this@MainActivity, "Мережева помилка", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleSendComment(announcement: Announcement, commentText: String, position: Int) {
        val token = tokenManager.getToken() ?: return

        lifecycleScope.launch {
            try {
                val request = CommentRequest(announcement.id, commentText)
                val response = ApiClient.apiService.createComment("Token $token", request)

                if (response.isSuccessful && response.body() != null) {
                    val newComment = response.body()!!

                    Toast.makeText(this@MainActivity, "Коментар додано!", Toast.LENGTH_SHORT).show()

                    announcement.comments_count += 1

                    // Додаємо новий коментар у список
                    if (announcement.comments == null) {
                        announcement.comments = mutableListOf() // Якщо список був пустий, створюємо його
                    }
                    announcement.comments!!.add(newComment)

                    adapter.notifyItemChangedAt(position)
                } else {
                    Toast.makeText(this@MainActivity, "Помилка відправки", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Мережева помилка", Toast.LENGTH_SHORT).show()
            }
        }
    }
}