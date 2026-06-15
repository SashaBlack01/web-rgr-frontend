package com.example.noticeboard

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class AnnouncementAdapter(
    private var announcements: List<Announcement>,
    private var isAuthenticated: Boolean, // Додали статус авторизації
    private val onLikeClick: (Announcement, Int) -> Unit,
    private val onSendCommentClick: (Announcement, String, Int) -> Unit // Новий слухач для відправки коментаря
) : RecyclerView.Adapter<AnnouncementAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvContent: TextView = itemView.findViewById(R.id.tvContent)
        val ivImage: ImageView = itemView.findViewById(R.id.ivImage)
        val tvLikes: TextView = itemView.findViewById(R.id.tvLikes)
        val tvCommentsCount: TextView = itemView.findViewById(R.id.tvCommentsCount)

        // Нові елементи
        val layoutCommentInput: LinearLayout = itemView.findViewById(R.id.layoutCommentInput)
        val etComment: EditText = itemView.findViewById(R.id.etComment)
        val btnSendComment: Button = itemView.findViewById(R.id.btnSendComment)

        val llCommentsContainer: LinearLayout = itemView.findViewById(R.id.llCommentsContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_announcement, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val announcement = announcements[position]

        holder.tvTitle.text = announcement.title
        holder.tvContent.text = announcement.content

        if (!announcement.image.isNullOrEmpty()) {
            holder.ivImage.visibility = View.VISIBLE
            Glide.with(holder.itemView.context).load(announcement.image).into(holder.ivImage)
        } else {
            holder.ivImage.visibility = View.GONE
        }

        holder.tvLikes.text = "❤ ${announcement.likes_count}"
        holder.tvLikes.setTextColor(if (announcement.is_liked_by_user) Color.parseColor("#dc3545") else Color.parseColor("#666666"))

        holder.tvCommentsCount.text = "💬 ${announcement.comments_count} коментарів"

        holder.llCommentsContainer.removeAllViews()

        // Якщо коментарі є, проходимося по кожному і створюємо для нього текст
        announcement.comments?.forEach { comment ->
            val commentView = TextView(holder.itemView.context).apply {

                // .takeIf { it.isNotBlank() } гарантує, що ми не виведемо порожній рядок "", якщо користувач не заповнив ім'я
                val authorName = comment.author?.full_name?.takeIf { it.isNotBlank() }
                    ?: comment.author?.first_name?.takeIf { it.isNotBlank() }
                    ?: "Анонім"

                // Використовуємо HTML для виділення імені автора жирним шрифтом
                text = android.text.Html.fromHtml("<b>$authorName:</b> ${comment.content}", android.text.Html.FROM_HTML_MODE_COMPACT)
                textSize = 14f
                setTextColor(Color.parseColor("#444444"))
                setPadding(0, 4, 0, 4) // Відступи між коментарями
            }
            holder.llCommentsContainer.addView(commentView)
        }

        // --- ЛОГІКА ПОКАЗУ ПОЛЯ КОМЕНТАРІВ ---
        if (isAuthenticated) {
            holder.layoutCommentInput.visibility = View.VISIBLE
        } else {
            holder.layoutCommentInput.visibility = View.GONE
        }

        // Обробка кліків
        holder.tvLikes.setOnClickListener { onLikeClick(announcement, position) }

        // Обробка відправки коментаря
        holder.btnSendComment.setOnClickListener {
            val commentText = holder.etComment.text.toString().trim()
            if (commentText.isNotEmpty()) {
                onSendCommentClick(announcement, commentText, position)
                holder.etComment.text.clear() // Очищаємо поле після натискання
            } else {
                Toast.makeText(holder.itemView.context, "Коментар не може бути порожнім", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun getItemCount(): Int = announcements.size

    // Тепер оновлення приймає ще й статус авторизації (щоб поле зникало, якщо ми вийшли з акаунта)
    fun updateData(newAnnouncements: List<Announcement>, isAuth: Boolean) {
        this.announcements = newAnnouncements
        this.isAuthenticated = isAuth
        notifyDataSetChanged()
    }

    fun notifyItemChangedAt(position: Int) {
        notifyItemChanged(position)
    }
}