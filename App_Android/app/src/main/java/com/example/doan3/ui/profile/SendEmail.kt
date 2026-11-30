package com.example.doan3.ui.profile

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.doan3.R
import com.google.android.material.card.MaterialCardView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class SendEmailActivity : AppCompatActivity() {

    private var selectedTopic: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.send_email)

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val btnSelectTopic = findViewById<MaterialCardView>(R.id.btnSelectTopic)
        val tvSelectedTopic = findViewById<TextView>(R.id.tvSelectedTopic)
        val edtSupportContent = findViewById<EditText>(R.id.edtSupportContent)
        val btnSubmitRequest = findViewById<MaterialCardView>(R.id.btnSubmitRequest)

        btnBack.setOnClickListener { finish() }

        intent.getStringExtra("PREFILL_TOPIC")?.let {
            selectedTopic = it
            tvSelectedTopic.text = it
        }
        intent.getStringExtra("PREFILL_CONTENT")?.let {
            edtSupportContent.setText(it)
        }

        val topics = arrayOf(
            "Tài khoản & Đăng nhập",
            "Lỗi kỹ thuật",
            "Lộ trình & Bài học",
            "Góp ý tính năng",
            "Vấn đề khác"
        )

        btnSelectTopic.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Chọn vấn đề cần hỗ trợ")
                .setItems(topics) { _, which ->
                    selectedTopic = topics[which]
                    tvSelectedTopic.text = selectedTopic
                }
                .show()
        }

        btnSubmitRequest.setOnClickListener {
            val content = edtSupportContent.text.toString().trim()
            if (selectedTopic.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn chủ đề cần hỗ trợ!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (content.length < 10) {
                Toast.makeText(this, "Vui lòng mô tả chi tiết vấn đề (tối thiểu 10 ký tự)!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSubmitRequest.isEnabled = false
            Toast.makeText(this, "Đang gửi yêu cầu tới Quản trị viên...", Toast.LENGTH_SHORT).show()

            RetrofitClient.getInstance(this)
                .submitSupportTicket(CreateSupportRequest(selectedTopic, content))
                .enqueue(object : Callback<CreateSupportResponse> {
                    override fun onResponse(
                        call: Call<CreateSupportResponse>,
                        response: Response<CreateSupportResponse>
                    ) {
                        if (isFinishing || isDestroyed) return
                        btnSubmitRequest.isEnabled = true
                        if (response.isSuccessful) {
                            AlertDialog.Builder(this@SendEmailActivity)
                                .setTitle("Đã gửi thành công ✅")
                                .setMessage("Yêu cầu hỗ trợ của bạn đã được chuyển thẳng tới Admin. Bạn sẽ nhận được phản hồi ngay tại mục Thông báo trên App!")
                                .setPositiveButton("Đóng") { _, _ -> finish() }
                                .setCancelable(false)
                                .show()
                        } else {
                            Toast.makeText(
                                this@SendEmailActivity,
                                "Không thể gửi yêu cầu (${response.code()}). Vui lòng thử lại!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(call: Call<CreateSupportResponse>, t: Throwable) {
                        if (isFinishing || isDestroyed) return
                        btnSubmitRequest.isEnabled = true
                        Toast.makeText(this@SendEmailActivity, "Lỗi kết nối máy chủ: ${t.message}", Toast.LENGTH_LONG).show()
                    }
                })
        }
    }
}
