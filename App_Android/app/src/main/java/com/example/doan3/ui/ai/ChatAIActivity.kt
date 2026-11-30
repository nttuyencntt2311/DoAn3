package com.example.doan3.ui.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.doan3.ui.profile.UpdateChatSessionRequest
import com.example.doan3.ui.profile.ChatSessionItem
import android.widget.HorizontalScrollView
import android.view.Window
import android.graphics.drawable.ColorDrawable
import kotlin.math.roundToInt
import android.widget.ScrollView
import android.widget.RelativeLayout
import android.view.ViewGroup
import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import android.graphics.Typeface
import android.graphics.Color
import android.content.res.ColorStateList
import android.app.Dialog
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doan3.MainActivity
import com.example.doan3.R
import com.example.doan3.ui.profile.ChatHistoryResponse
import com.example.doan3.ui.profile.ChatRequest
import com.example.doan3.ui.profile.ChatResponse
import com.example.doan3.ui.profile.CreateSessionRequest
import com.example.doan3.ui.profile.CreateSessionResponse
import com.example.doan3.ui.profile.RetrofitClient
import com.example.doan3.ui.profile.UserSessionsResponse
import com.google.android.material.bottomsheet.BottomSheetDialog
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChatAIActivity : AppCompatActivity() {

    companion object {
        var activeSessionId: String? = null
        var activeSessionUserId: String? = null

        fun clearActiveSession() {
            activeSessionId = null
            activeSessionUserId = null
        }
    }

    private lateinit var rvChatMessages: RecyclerView
    private lateinit var edtChatInput: EditText
    private lateinit var btnSendMessage: View
    private lateinit var btnBack: ImageView
    private lateinit var btnHistoryChat: ImageView
    private lateinit var btnNewChat: ImageView

    private lateinit var chatAdapter: ChatAdapter
    private val messageList = ArrayList<ChatMessage>()

    private var currentSessionId: String? = null
    private var isSending = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_chat_ai)

        rvChatMessages = findViewById(R.id.rvChatMessages)
        edtChatInput = findViewById(R.id.edtChatInput)
        btnSendMessage = findViewById(R.id.btnSendMessage)
        btnBack = findViewById(R.id.btnBack)
        btnHistoryChat = findViewById(R.id.btnHistoryChat)
        btnNewChat = findViewById(R.id.btnNewChat)

        btnBack.setOnClickListener { finish() }
        setupBottomNavigation()

        // Cô lập activeSessionId theo userId để không lộ phòng chat giữa các tài khoản
        val sharedPrefs = getSharedPreferences("DoAn3Prefs", Context.MODE_PRIVATE)
        val currentUserId = sharedPrefs.getString("USER_ID", "") ?: ""
        if (activeSessionUserId != currentUserId) {
            clearActiveSession()
            activeSessionUserId = currentUserId
        }

        val intentSessionId = intent.getStringExtra("SESSION_ID")
        val initialMessage = intent.getStringExtra("INITIAL_MESSAGE")

        if (intentSessionId != null) {
            currentSessionId = intentSessionId
            activeSessionId = currentSessionId
            activeSessionUserId = currentUserId
        } else if (initialMessage.isNullOrBlank()) {
            currentSessionId = activeSessionId
        } else {
            // Câu hỏi nhanh từ TroLyAIFragment -> bắt đầu đoạn chat mới
            currentSessionId = null
            activeSessionId = null
        }

        chatAdapter = ChatAdapter(messageList)
        rvChatMessages.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        rvChatMessages.adapter = chatAdapter

        if (currentSessionId != null) {
            loadChatHistory(currentSessionId!!)
        } else {
            sendWelcomeMessage()
        }

        btnSendMessage.setOnClickListener {
            handleUserSendMessage()
        }

        btnNewChat.setOnClickListener {
            currentSessionId = null
            activeSessionId = null
            messageList.clear()
            chatAdapter.notifyDataSetChanged()
            sendWelcomeMessage()
            Toast.makeText(this, "Đã bắt đầu đoạn chat mới!", Toast.LENGTH_SHORT).show()
        }

        btnHistoryChat.setOnClickListener {
            fetchAndShowHistory()
        }

        if (!initialMessage.isNullOrBlank()) {
            edtChatInput.setText(initialMessage)
            handleUserSendMessage()
        }
    }

    private fun navigateToMainTab(tabName: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("OPEN_FRAGMENT", tabName)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        overridePendingTransition(0, 0)
        finish()
    }

    private fun setupBottomNavigation() {
        findViewById<View>(R.id.btnTrangChu)?.setOnClickListener { navigateToMainTab("HOME") }
        findViewById<View>(R.id.btnKhamPha)?.setOnClickListener { navigateToMainTab("LEARNING") }
        findViewById<View>(R.id.btnTroLyAI)?.setOnClickListener { navigateToMainTab("AI_ASSISTANT") }
        findViewById<View>(R.id.btnHoSo)?.setOnClickListener { navigateToMainTab("PROFILE") }
        findViewById<View>(R.id.btnTuVung)?.setOnClickListener { navigateToMainTab("VOCABULARY") }
    }

    private fun fetchAndShowHistory() {
        val sharedPrefs = getSharedPreferences("DoAn3Prefs", Context.MODE_PRIVATE)
        val userId = sharedPrefs.getString("USER_ID", "") ?: ""

        if (userId.isEmpty()) {
            Toast.makeText(this, "Chưa xác định được tài khoản!", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.getInstance(this).getUserSessions(userId)
            .enqueue(object : Callback<UserSessionsResponse> {
                override fun onResponse(call: Call<UserSessionsResponse>, response: Response<UserSessionsResponse>) {
                    if (isFinishing || isDestroyed) return
                    if (response.isSuccessful && response.body() != null) {
                        val sessions = response.body()!!.sessions
                        if (sessions.isEmpty()) {
                            Toast.makeText(this@ChatAIActivity, "Bạn chưa có lịch sử trò chuyện nào.", Toast.LENGTH_SHORT).show()
                            return
                        }

                        openChatHistoryScreen(sessions.toMutableList(), userId)
                    }
                }

                override fun onFailure(call: Call<UserSessionsResponse>, t: Throwable) {
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(this@ChatAIActivity, "Lỗi kết nối máy chủ!", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun setSendingState(sending: Boolean) {
        isSending = sending
        btnSendMessage.isEnabled = !sending
        btnSendMessage.alpha = if (sending) 0.5f else 1.0f
    }

    private fun handleUserSendMessage() {
        if (isSending) return
        val userText = edtChatInput.text.toString().trim()
        if (userText.isEmpty()) return

        setSendingState(true)
        chatAdapter.addMessage(ChatMessage(text = userText, isUser = true))
        edtChatInput.setText("")
        chatAdapter.showTypingIndicator()
        rvChatMessages.scrollToPosition(chatAdapter.itemCount - 1)

        if (currentSessionId == null) {
            createSessionAndSendMessage(userText)
        } else {
            sendChatToBackend(userText, currentSessionId!!)
        }
    }

    private fun createSessionAndSendMessage(firstMessage: String) {
        val sharedPrefs = getSharedPreferences("DoAn3Prefs", Context.MODE_PRIVATE)
        val userId = sharedPrefs.getString("USER_ID", "unknown_user") ?: "unknown_user"
        val request = CreateSessionRequest(userId, "AI_ASSISTANT", firstMessage)

        RetrofitClient.getInstance(this).createChatSession(request)
            .enqueue(object : Callback<CreateSessionResponse> {
                override fun onResponse(call: Call<CreateSessionResponse>, response: Response<CreateSessionResponse>) {
                    if (isFinishing || isDestroyed) return
                    if (response.isSuccessful && response.body() != null) {
                        currentSessionId = response.body()!!.sessionId
                        activeSessionId = currentSessionId
                        activeSessionUserId = userId
                        sendChatToBackend(firstMessage, currentSessionId!!)
                    } else {
                        chatAdapter.hideTypingIndicator()
                        setSendingState(false)
                        Toast.makeText(this@ChatAIActivity, "Lỗi tạo phòng chat!", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<CreateSessionResponse>, t: Throwable) {
                    if (isFinishing || isDestroyed) return
                    chatAdapter.hideTypingIndicator()
                    setSendingState(false)
                    Toast.makeText(this@ChatAIActivity, "Mất kết nối mạng!", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun sendChatToBackend(userMessage: String, sessionId: String) {
        val request = ChatRequest(message = userMessage, sessionId = sessionId)

        RetrofitClient.getInstance(this).sendChatMessage(request)
            .enqueue(object : Callback<ChatResponse> {
                override fun onResponse(call: Call<ChatResponse>, response: Response<ChatResponse>) {
                    chatAdapter.hideTypingIndicator()
                    setSendingState(false)
                    if (isFinishing || isDestroyed) return
                    if (response.isSuccessful && response.body() != null) {
                        val aiReplyText = response.body()!!.reply
                        chatAdapter.addMessage(ChatMessage(text = aiReplyText, isUser = false))
                        rvChatMessages.smoothScrollToPosition(chatAdapter.itemCount - 1)
                    } else {
                        Toast.makeText(this@ChatAIActivity, "Lỗi từ AI!", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ChatResponse>, t: Throwable) {
                    chatAdapter.hideTypingIndicator()
                    setSendingState(false)
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(this@ChatAIActivity, "Mất kết nối máy chủ!", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun loadChatHistory(sessionId: String) {
        RetrofitClient.getInstance(this).getChatHistory(sessionId)
            .enqueue(object : Callback<ChatHistoryResponse> {
                override fun onResponse(call: Call<ChatHistoryResponse>, response: Response<ChatHistoryResponse>) {
                    if (isFinishing || isDestroyed) return
                    if (response.isSuccessful && response.body() != null) {
                        val historyMessages = response.body()!!.messages
                        for (msg in historyMessages) {
                            val isUser = msg.role == "user"
                            chatAdapter.addMessage(ChatMessage(text = msg.text, isUser = isUser))
                        }
                        if (chatAdapter.itemCount > 0) {
                            rvChatMessages.scrollToPosition(chatAdapter.itemCount - 1)
                        }
                    }
                }

                override fun onFailure(call: Call<ChatHistoryResponse>, t: Throwable) {
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(this@ChatAIActivity, "Không thể tải lịch sử chat", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun sendWelcomeMessage() {
        val welcomeText = "Chào bạn! Mình có thể trò chuyện và giúp bạn luyện tập tiếng Anh bất cứ lúc nào! \uD83D\uDCAC"
        chatAdapter.addMessage(ChatMessage(welcomeText, isUser = false))
    }

    private fun openChatHistoryScreen(initialSessions: MutableList<ChatSessionItem>, userId: String) {
        val ctx = this@ChatAIActivity
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).roundToInt()

        val dialog = Dialog(ctx, android.R.style.Theme_Material_Light_NoActionBar)
        val sessions = initialSessions
        var selectedFilter = "Tất cả"

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F6F8FC"))
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 1. Header đồng bộ LexiVT
        val header = RelativeLayout(ctx).apply {
            setPadding(dp(12), dp(10), dp(16), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val btnBackHist = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_arrow_back)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#0F172A"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = RelativeLayout.LayoutParams(dp(48), dp(48)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_START)
                addRule(RelativeLayout.CENTER_VERTICAL)
            }
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(btnBackHist)

        header.addView(TextView(ctx).apply {
            text = "Lịch sử trò chuyện"
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply { addRule(RelativeLayout.CENTER_IN_PARENT) }
        })

        val btnNewChatTop = TextView(ctx).apply {
            text = "+ Chat mới"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(14), 0, dp(14), 0)
            setBackgroundResource(R.drawable.bg_button_selected)
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                dp(36)
            ).apply {
                addRule(RelativeLayout.ALIGN_PARENT_END)
                addRule(RelativeLayout.CENTER_VERTICAL)
            }
            setOnClickListener {
                dialog.dismiss()
                currentSessionId = null
                activeSessionId = null
                messageList.clear()
                chatAdapter.notifyDataSetChanged()
                Toast.makeText(ctx, "Đã mở cuộc trò chuyện mới", Toast.LENGTH_SHORT).show()
            }
        }
        header.addView(btnNewChatTop)
        root.addView(header)

        // 2. Thanh chip lọc theo nhóm (Tất cả / Đã ghim / Các thư mục nhóm)
        val filterScroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dp(4), 0, dp(8))
            }
        }
        val filterRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(16), 0, dp(16), 0)
        }
        filterScroll.addView(filterRow)
        root.addView(filterScroll)

        val tvSubtitle = TextView(ctx).apply {
            textSize = 12.5f
            setTextColor(Color.parseColor("#64748B"))
            setPadding(dp(20), 0, dp(20), dp(8))
        }
        root.addView(tvSubtitle)

        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val listBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(2), dp(16), dp(28))
        }
        scroll.addView(listBox)
        root.addView(scroll)

        fun normalizeFolder(raw: String?): String = if (raw.isNullOrBlank()) "Chung" else raw.trim()

        lateinit var renderAll: () -> Unit

        fun reloadSessionsFromServer() {
            RetrofitClient.getInstance(ctx).getUserSessions(userId)
                .enqueue(object : Callback<UserSessionsResponse> {
                    override fun onResponse(call: Call<UserSessionsResponse>, response: Response<UserSessionsResponse>) {
                        if (isFinishing || isDestroyed) return
                        if (response.isSuccessful && response.body() != null) {
                            sessions.clear()
                            sessions.addAll(response.body()!!.sessions)
                            renderAll()
                        }
                    }
                    override fun onFailure(call: Call<UserSessionsResponse>, t: Throwable) {}
                })
        }

        fun showRenameDialog(session: ChatSessionItem) {
            val d = Dialog(ctx)
            d.requestWindowFeature(Window.FEATURE_NO_TITLE)
            d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(22), dp(20), dp(20))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(24).toFloat()
                }
            }
            card.addView(TextView(ctx).apply {
                text = "Đổi tên cuộc trò chuyện"
                textSize = 17.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            })
            val edt = EditText(ctx).apply {
                setText(session.title)
                setSelection(session.title.length)
                hint = "Nhập tên mới..."
                textSize = 14.5f
                isSingleLine = true
                setTextColor(Color.parseColor("#0F172A"))
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F8FAFC"))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#CBD5E1"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(16) }
            }
            card.addView(edt)

            val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            btnRow.addView(TextView(ctx).apply {
                text = "Hủy"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#475569"))
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(8) }
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F1F5F9"))
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener { d.dismiss() }
            })
            btnRow.addView(TextView(ctx).apply {
                text = "Lưu tên"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1.3f)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2563EB"))
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener {
                    val newTitle = edt.text.toString().trim()
                    if (newTitle.isEmpty()) {
                        Toast.makeText(ctx, "Tên không được để trống", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    d.dismiss()
                    RetrofitClient.getInstance(ctx)
                        .updateChatSession(session._id, UpdateChatSessionRequest(title = newTitle))
                        .enqueue(object : Callback<Any> {
                            override fun onResponse(c: Call<Any>, r: Response<Any>) {
                                if (r.isSuccessful) {
                                    Toast.makeText(ctx, "Đã đổi tên cuộc trò chuyện", Toast.LENGTH_SHORT).show()
                                    reloadSessionsFromServer()
                                }
                            }
                            override fun onFailure(c: Call<Any>, t: Throwable) {
                                Toast.makeText(ctx, "Lỗi đổi tên: ${t.message}", Toast.LENGTH_SHORT).show()
                            }
                        })
                }
            })
            card.addView(btnRow)
            d.setContentView(card)
            d.window?.setLayout((resources.displayMetrics.widthPixels * 0.88f).roundToInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            d.show()
        }

        fun showFolderDialog(session: ChatSessionItem) {
            val d = Dialog(ctx)
            d.requestWindowFeature(Window.FEATURE_NO_TITLE)
            d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(22), dp(20), dp(20))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(24).toFloat()
                }
            }
            card.addView(TextView(ctx).apply {
                text = "Gom nhóm cuộc trò chuyện"
                textSize = 17.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
            })
            card.addView(TextView(ctx).apply {
                text = "Chọn nhóm có sẵn hoặc nhập tên nhóm mới"
                textSize = 12.5f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(0, dp(2), 0, dp(14))
            })

            val presetFolders = linkedSetOf("Chung", "Ngữ pháp", "Từ vựng", "Ôn thi XAI", "IELTS")
            sessions.forEach { presetFolders.add(normalizeFolder(it.folder)) }
            val currentFolder = normalizeFolder(session.folder)

            val edtFolder = EditText(ctx).apply {
                setText(currentFolder)
                hint = "Tên nhóm (VD: Ngữ pháp, IELTS...)"
                textSize = 14f
                isSingleLine = true
                setTextColor(Color.parseColor("#0F172A"))
                setPadding(dp(14), dp(11), dp(14), dp(11))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F8FAFC"))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#CBD5E1"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }
            card.addView(edtFolder)

            // Quick preset chips
            val chipsScroll = HorizontalScrollView(ctx).apply {
                isHorizontalScrollBarEnabled = false
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(16) }
            }
            val chipsRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            presetFolders.forEach { fname ->
                chipsRow.addView(TextView(ctx).apply {
                    text = fname
                    textSize = 12.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor(if (fname == currentFolder) "#FFFFFF" else "#2563EB"))
                    setPadding(dp(12), dp(7), dp(12), dp(7))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(8) }
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(if (fname == currentFolder) "#2563EB" else "#EFF6FF"))
                        cornerRadius = dp(12).toFloat()
                    }
                    setOnClickListener {
                        edtFolder.setText(fname)
                        edtFolder.setSelection(fname.length)
                    }
                })
            }
            chipsScroll.addView(chipsRow)
            card.addView(chipsScroll)

            val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            btnRow.addView(TextView(ctx).apply {
                text = "Hủy"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#475569"))
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(8) }
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F1F5F9"))
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener { d.dismiss() }
            })
            btnRow.addView(TextView(ctx).apply {
                text = "Lưu nhóm"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1.3f)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2563EB"))
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener {
                    val chosen = edtFolder.text.toString().trim().ifBlank { "Chung" }
                    d.dismiss()
                    RetrofitClient.getInstance(ctx)
                        .updateChatSession(session._id, UpdateChatSessionRequest(folder = chosen))
                        .enqueue(object : Callback<Any> {
                            override fun onResponse(c: Call<Any>, r: Response<Any>) {
                                if (r.isSuccessful) {
                                    Toast.makeText(ctx, "Đã chuyển vào nhóm '$chosen'", Toast.LENGTH_SHORT).show()
                                    reloadSessionsFromServer()
                                }
                            }
                            override fun onFailure(c: Call<Any>, t: Throwable) {
                                Toast.makeText(ctx, "Lỗi đổi nhóm: ${t.message}", Toast.LENGTH_SHORT).show()
                            }
                        })
                }
            })
            card.addView(btnRow)
            d.setContentView(card)
            d.window?.setLayout((resources.displayMetrics.widthPixels * 0.88f).roundToInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            d.show()
        }

        fun showDeleteConfirmDialog(session: ChatSessionItem) {
            val d = Dialog(ctx)
            d.requestWindowFeature(Window.FEATURE_NO_TITLE)
            d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(22), dp(20), dp(20))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(24).toFloat()
                }
            }
            card.addView(TextView(ctx).apply {
                text = "Xóa cuộc trò chuyện?"
                textSize = 17.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
            })
            card.addView(TextView(ctx).apply {
                text = "Toàn bộ tin nhắn trong '${session.title}' sẽ bị xóa vĩnh viễn và không thể khôi phục."
                textSize = 13.5f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(0, dp(6), 0, dp(18))
            })
            val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            btnRow.addView(TextView(ctx).apply {
                text = "Hủy"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#475569"))
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(8) }
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F1F5F9"))
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener { d.dismiss() }
            })
            btnRow.addView(TextView(ctx).apply {
                text = "Xóa vĩnh viễn"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1.3f)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#DC2626"))
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener {
                    d.dismiss()
                    RetrofitClient.getInstance(ctx).deleteChatSession(session._id)
                        .enqueue(object : Callback<Any> {
                            override fun onResponse(c: Call<Any>, r: Response<Any>) {
                                if (r.isSuccessful) {
                                    if (currentSessionId == session._id) {
                                        currentSessionId = null
                                        activeSessionId = null
                                        messageList.clear()
                                        chatAdapter.notifyDataSetChanged()
                                    }
                                    Toast.makeText(ctx, "Đã xóa cuộc trò chuyện", Toast.LENGTH_SHORT).show()
                                    reloadSessionsFromServer()
                                }
                            }
                            override fun onFailure(c: Call<Any>, t: Throwable) {
                                Toast.makeText(ctx, "Lỗi xóa: ${t.message}", Toast.LENGTH_SHORT).show()
                            }
                        })
                }
            })
            card.addView(btnRow)
            d.setContentView(card)
            d.window?.setLayout((resources.displayMetrics.widthPixels * 0.88f).roundToInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            d.show()
        }

        fun showSessionActionsMenu(session: ChatSessionItem) {
            val d = Dialog(ctx)
            d.requestWindowFeature(Window.FEATURE_NO_TITLE)
            d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(20), dp(18), dp(16))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(24).toFloat()
                }
            }
            card.addView(TextView(ctx).apply {
                text = session.title
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
                maxLines = 2
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(4) }
            })
            card.addView(TextView(ctx).apply {
                text = "Nhóm: ${normalizeFolder(session.folder)}" + if (session.isPinned) " • Đang ghim" else ""
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(14) }
            })

            fun addActionItem(iconRes: Int, label: String, textColorHex: String, bgHex: String, onClick: () -> Unit) {
                val row = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(14), dp(13), dp(14), dp(13))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(bgHex))
                        cornerRadius = dp(14).toFloat()
                    }
                    setOnClickListener {
                        d.dismiss()
                        onClick()
                    }
                }
                row.addView(ImageView(ctx).apply {
                    setImageResource(iconRes)
                    imageTintList = ColorStateList.valueOf(Color.parseColor(textColorHex))
                    layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(12) }
                })
                row.addView(TextView(ctx).apply {
                    text = label
                    textSize = 14.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor(textColorHex))
                })
                card.addView(row)
            }

            addActionItem(
                R.drawable.ic_pin_outline,
                if (session.isPinned) "Bỏ ghim cuộc trò chuyện" else "Ghim lên đầu danh sách",
                "#1D4ED8", "#EFF6FF"
            ) {
                RetrofitClient.getInstance(ctx)
                    .updateChatSession(session._id, UpdateChatSessionRequest(isPinned = !session.isPinned))
                    .enqueue(object : Callback<Any> {
                        override fun onResponse(c: Call<Any>, r: Response<Any>) {
                            if (r.isSuccessful) {
                                Toast.makeText(
                                    ctx,
                                    if (!session.isPinned) "Đã ghim cuộc trò chuyện" else "Đã bỏ ghim",
                                    Toast.LENGTH_SHORT
                                ).show()
                                reloadSessionsFromServer()
                            }
                        }
                        override fun onFailure(c: Call<Any>, t: Throwable) {}
                    })
            }

            addActionItem(R.drawable.ic_edit_outline, "Đổi tên cuộc trò chuyện", "#0F172A", "#F8FAFC") {
                showRenameDialog(session)
            }

            addActionItem(R.drawable.ic_folder_outline, "Chuyển nhóm (Gom nhóm)", "#0F172A", "#F8FAFC") {
                showFolderDialog(session)
            }

            addActionItem(R.drawable.ic_trash_outline, "Xóa cuộc trò chuyện", "#DC2626", "#FEF2F2") {
                showDeleteConfirmDialog(session)
            }

            d.setContentView(card)
            d.window?.setLayout((resources.displayMetrics.widthPixels * 0.86f).roundToInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            d.show()
        }

        fun addSectionTitle(iconRes: Int, title: String, tintHex: String = "#64748B") {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(10), dp(4), dp(6))
            }
            row.addView(ImageView(ctx).apply {
                setImageResource(iconRes)
                imageTintList = ColorStateList.valueOf(Color.parseColor(tintHex))
                layoutParams = LinearLayout.LayoutParams(dp(15), dp(15)).apply { marginEnd = dp(6) }
            })
            row.addView(TextView(ctx).apply {
                text = title
                textSize = 12.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(tintHex))
            })
            listBox.addView(row)
        }

        fun addSessionCard(session: ChatSessionItem) {
            val isCurrent = session._id == currentSessionId
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(8), dp(12))
                elevation = dp(1).toFloat()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
                background = GradientDrawable().apply {
                    setColor(if (isCurrent) Color.parseColor("#EFF6FF") else Color.WHITE)
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.parseColor(if (isCurrent) "#93C5FD" else "#E2E8F0"))
                }
                setOnClickListener {
                    dialog.dismiss()
                    currentSessionId = session._id
                    activeSessionId = currentSessionId
                    activeSessionUserId = userId
                    messageList.clear()
                    chatAdapter.notifyDataSetChanged()
                    loadChatHistory(currentSessionId!!)
                }
                setOnLongClickListener {
                    showSessionActionsMenu(session)
                    true
                }
            }

            val iconBox = ImageView(ctx).apply {
                setImageResource(if (session.isPinned) R.drawable.ic_pin_outline else R.drawable.ic_clock)
                imageTintList = ColorStateList.valueOf(Color.parseColor(if (session.isPinned) "#D97706" else "#2563EB"))
                setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) }
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (session.isPinned) "#FEF3C7" else "#EFF6FF"))
                    cornerRadius = dp(14).toFloat()
                }
            }
            card.addView(iconBox)

            val textCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(TextView(ctx).apply {
                text = session.title
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
                maxLines = 2
            })

            val metaLine = buildString {
                append(normalizeFolder(session.folder))
                if (isCurrent) append("  •  Đang mở")
            }
            textCol.addView(TextView(ctx).apply {
                text = metaLine
                textSize = 11.5f
                setTextColor(Color.parseColor(if (isCurrent) "#2563EB" else "#64748B"))
                setPadding(0, dp(3), 0, 0)
            })
            card.addView(textCol)

            // Nút 3 chấm mở menu Ghim / Đổi tên / Gom nhóm / Xóa
            val btnMore = TextView(ctx).apply {
                text = "⋮"
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#64748B"))
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
                setOnClickListener { showSessionActionsMenu(session) }
            }
            card.addView(btnMore)
            listBox.addView(card)
        }

        renderAll = {
            // Rebuild filter chips
            filterRow.removeAllViews()
            val folderNames = linkedSetOf("Tất cả", "Đã ghim")
            sessions.forEach { folderNames.add(normalizeFolder(it.folder)) }
            if (selectedFilter !in folderNames) selectedFilter = "Tất cả"

            folderNames.forEach { fname ->
                val active = fname == selectedFilter
                filterRow.addView(TextView(ctx).apply {
                    text = fname
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor(if (active) "#FFFFFF" else "#475569"))
                    setPadding(dp(14), dp(8), dp(14), dp(8))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(8) }
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(if (active) "#2563EB" else "#E2E8F0"))
                        cornerRadius = dp(18).toFloat()
                    }
                    setOnClickListener {
                        selectedFilter = fname
                        renderAll()
                    }
                })
            }

            // Filter sessions
            val filtered = when (selectedFilter) {
                "Tất cả" -> sessions
                "Đã ghim" -> sessions.filter { it.isPinned }
                else -> sessions.filter { normalizeFolder(it.folder) == selectedFilter }
            }

            tvSubtitle.text = "${filtered.size} cuộc trò chuyện • Bấm ⋮ để ghim, đổi tên, gom nhóm hoặc xóa"
            listBox.removeAllViews()

            if (filtered.isEmpty()) {
                val empty = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(24), dp(40), dp(24), dp(40))
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(20).toFloat()
                        setStroke(dp(1), Color.parseColor("#E2E8F0"))
                    }
                }
                empty.addView(TextView(ctx).apply {
                    text = "Chưa có cuộc trò chuyện nào trong mục này"
                    textSize = 14.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#64748B"))
                    gravity = Gravity.CENTER
                })
                listBox.addView(empty)
            } else if (selectedFilter == "Tất cả") {
                val pinned = filtered.filter { it.isPinned }
                val unpinned = filtered.filter { !it.isPinned }

                if (pinned.isNotEmpty()) {
                    addSectionTitle(R.drawable.ic_pin_outline, "ĐÃ GHIM (${pinned.size})", "#D97706")
                    pinned.forEach { addSessionCard(it) }
                }

                val grouped = unpinned.groupBy { normalizeFolder(it.folder) }
                grouped.forEach { (folderName, items) ->
                    addSectionTitle(R.drawable.ic_folder_outline, "$folderName (${items.size})", "#64748B")
                    items.forEach { addSessionCard(it) }
                }
            } else {
                filtered.forEach { addSessionCard(it) }
            }
        }

        renderAll()
        dialog.setContentView(root)
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        dialog.show()
    }

}
