package com.example.doan3.ui.home

import android.app.Dialog
import android.content.Context
import android.view.Window
import android.graphics.drawable.ColorDrawable
import android.content.SharedPreferences
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.doan3.MainActivity
import com.example.doan3.R
import android.widget.RelativeLayout
import android.widget.ImageView
import android.content.res.ColorStateList
import com.example.doan3.databinding.FragmentHomeBinding
import com.example.doan3.ui.profile.KhamPhaActivity
import com.example.doan3.ui.profile.PredictForgettingResponse
import com.example.doan3.ui.profile.PredictiveFlashcard
import com.example.doan3.ui.profile.RetrofitClient
import android.widget.Toast
import com.example.doan3.ui.profile.MyNotificationsResponse
import com.example.doan3.ui.profile.SendEmailActivity
import com.example.doan3.ui.roadmap.IeltsQuizActivity
import com.example.doan3.ui.roadmap.QuizQuestion
import com.example.doan3.ui.vocabulary.Vocabulary
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import androidx.appcompat.app.AlertDialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.doan3.ui.profile.SupportTicketItem
import com.example.doan3.ui.profile.AppNotificationItem
import kotlin.math.roundToInt

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.userName.observe(viewLifecycleOwner) { name -> binding.tvUserName.text = name }
        viewModel.userLevel.observe(viewLifecycleOwner) { level -> binding.tvUserLevel.text = level }
        viewModel.streakDays.observe(viewLifecycleOwner) { days ->
            binding.tvStreakDays.text = "$days ngày"
            renderWeeklyStreakStrip(days)
        }
        viewModel.progressPercent.observe(viewLifecycleOwner) { percent ->
            binding.progressBar.progress = percent
            binding.tvTaskPercent.text = "$percent% Hoàn thành"
        }
        viewModel.taskTargetText.observe(viewLifecycleOwner) { targetText -> binding.tvTaskTarget.text = targetText }
        viewModel.wordsCount.observe(viewLifecycleOwner) { count -> binding.tvWordsCount.text = count.toString() }
        viewModel.timeLearned.observe(viewLifecycleOwner) { time -> binding.tvTimeLearned.text = time }
        viewModel.nextLessonName.observe(viewLifecycleOwner) { lessonName -> binding.tvLessonName.text = lessonName }
        viewModel.nextLessonXp.observe(viewLifecycleOwner) { xpText -> binding.tvXp.text = xpText }

        binding.btnStartLearning.setOnClickListener {
            (activity as? MainActivity)?.openLearningTab()
        }

        binding.cardNextLesson.setOnClickListener {
            val fallbackCat = viewModel.fallbackCategory.value
            if (viewModel.hasRoadmapStep.value == true || fallbackCat.isNullOrBlank()) {
                (activity as? MainActivity)?.openRoadmapScreen()
            } else {
                val intent = Intent(requireContext(), KhamPhaActivity::class.java).apply {
                    putExtra("CATEGORY_NAME", fallbackCat)
                }
                startActivity(intent)
            }
        }

        binding.ivAvatar.setOnClickListener {
            (activity as? MainActivity)?.openProfileTab()
        }

        binding.btnViewPro.setOnClickListener {
            (activity as? MainActivity)?.openRoadmapScreen()
        }

        binding.cardLearnedVocab.setOnClickListener {
            (activity as? MainActivity)?.openVocabularyScreen()
        }

        binding.cardTimeLearned.setOnClickListener {
            (activity as? MainActivity)?.openStatisticsScreen()
        }

        binding.tvStreakDays.setOnClickListener {
            (activity as? MainActivity)?.openStatisticsScreen()
        }

        binding.btnRetryHome.setOnClickListener {
            binding.layoutHomeError.visibility = View.GONE
            refreshAllData()
        }

        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#EF4444"))
        }
        binding.tvNotifBadge.background = badgeBg
        binding.btnHomeNotifications.setOnClickListener {
            openNotificationsInbox()
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.doan3.ui.profile.AvatarHelper.applyAvatarToImageView(requireContext(), binding.ivAvatar)
        refreshAllData()
    }

    private fun refreshAllData() {
        val ctx = context ?: return
        viewModel.fetchUserData(ctx)
        syncDailyVocabProgress()
        renderDailyGoalCard()
        checkPredictiveFlashcards()
        fetchUnreadNotificationsBadge()
    }

    private fun renderWeeklyStreakStrip(streakDays: Int) {
        if (_binding == null) return
        val dots = listOf(
            binding.dayDotMon,
            binding.dayDotTue,
            binding.dayDotWed,
            binding.dayDotThu,
            binding.dayDotFri,
            binding.dayDotSat,
            binding.dayDotSun
        )
        val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

        // Calendar.MONDAY = 2 ... Calendar.SUNDAY = 1 -> map to 0..6
        val calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val todayIdx = if (calDay == Calendar.SUNDAY) 6 else calDay - 2

        val activeCount = streakDays.coerceIn(0, 7)
        val activeIndices = mutableSetOf<Int>()
        for (k in 0 until activeCount) {
            val idx = todayIdx - k
            if (idx >= 0) activeIndices.add(idx)
        }

        val density = resources.displayMetrics.density
        dots.forEachIndexed { idx, tv ->
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 15f * density
            }
            if (activeIndices.contains(idx)) {
                bg.setColor(Color.parseColor("#2563EB"))
                tv.text = "✓"
                tv.setTextColor(Color.WHITE)
            } else if (idx == todayIdx) {
                bg.setColor(Color.parseColor("#EFF6FF"))
                bg.setStroke((1.5f * density).toInt(), Color.parseColor("#2563EB"))
                tv.text = labels[idx]
                tv.setTextColor(Color.parseColor("#2563EB"))
            } else {
                bg.setColor(Color.parseColor("#F1F5F9"))
                tv.text = labels[idx]
                tv.setTextColor(Color.parseColor("#94A3B8"))
            }
            tv.background = bg
        }
    }

    private fun renderDailyGoalCard() {
        val ctx = context ?: return
        if (_binding == null) return
        val prefs = ctx.getSharedPreferences("DoAn3Prefs", Context.MODE_PRIVATE)
        val goalMins = prefs.getInt("DAILY_GOAL_MINUTES", 10).coerceAtLeast(5)
        val todayKey = "TODAY_STUDY_MINS_" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val doneMins = prefs.getInt(todayKey, 0).coerceAtLeast(0)
        val pct = ((doneMins * 100) / goalMins).coerceIn(0, 100)

        binding.progressDailyGoal.progress = pct
        if (doneMins >= goalMins) {
            binding.tvDailyGoalLabel.text = "Hoàn thành mục tiêu hôm nay!"
            binding.tvDailyGoalValue.text = "$doneMins / $goalMins phút ✓"
            binding.tvDailyGoalValue.setTextColor(Color.parseColor("#059669"))
        } else {
            binding.tvDailyGoalLabel.text = "Mục tiêu hôm nay"
            binding.tvDailyGoalValue.text = "$doneMins / $goalMins phút ▾"
            binding.tvDailyGoalValue.setTextColor(Color.parseColor("#2563EB"))
        }

        binding.layoutDailyGoal.setOnClickListener {
            showDailyGoalDialog(ctx, prefs, goalMins)
        }
    }

    private fun showDailyGoalDialog(ctx: Context, prefs: SharedPreferences, currentGoal: Int) {
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).roundToInt()

        val dialog = Dialog(ctx)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(20))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(24).toFloat()
            }
        }

        // Header: icon tròn xanh nhạt + tiêu đề + phụ đề
        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(18) }
        }
        val iconBox = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_clock)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(12) }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EFF6FF"))
                cornerRadius = dp(14).toFloat()
            }
        }
        header.addView(iconBox)

        val titleCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(ctx).apply {
            text = "Mục tiêu học mỗi ngày"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        })
        titleCol.addView(TextView(ctx).apply {
            text = "Chọn nhịp học phù hợp để giữ chuỗi Streak"
            textSize = 12.5f
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, dp(2), 0, 0)
        })
        header.addView(titleCol)
        card.addView(header)

        // 4 thẻ chọn mục tiêu đồng bộ LexiVT
        data class GoalOption(val minutes: Int, val title: String, val subtitle: String, val badge: String? = null)
        val options = listOf(
            GoalOption(5, "5 phút / ngày", "Nhẹ nhàng • Duy trì thói quen"),
            GoalOption(10, "10 phút / ngày", "Tiêu chuẩn • Hiệu quả ổn định", "Khuyên dùng"),
            GoalOption(15, "15 phút / ngày", "Tăng tốc • Cải thiện nhanh"),
            GoalOption(30, "30 phút / ngày", "Chuyên sâu • Bứt phá từ vựng")
        )

        var selectedMinutes = if (options.any { it.minutes == currentGoal }) currentGoal else 10
        val optionRows = mutableListOf<Triple<Int, LinearLayout, TextView>>()

        fun refreshSelectionUI() {
            optionRows.forEach { (mins, rowView, checkView) ->
                val active = mins == selectedMinutes
                rowView.background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (active) "#EFF6FF" else "#FFFFFF"))
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(if (active) 2 else 1), Color.parseColor(if (active) "#2563EB" else "#E2E8F0"))
                }
                checkView.text = if (active) "✓" else ""
                checkView.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    if (active) {
                        setColor(Color.parseColor("#2563EB"))
                    } else {
                        setColor(Color.TRANSPARENT)
                        setStroke(dp(2), Color.parseColor("#CBD5E1"))
                    }
                }
            }
        }

        options.forEach { opt ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }

            val textCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val titleLine = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            titleLine.addView(TextView(ctx).apply {
                text = opt.title
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
            })
            if (opt.badge != null) {
                titleLine.addView(TextView(ctx).apply {
                    text = opt.badge
                    textSize = 10.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#2563EB"))
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginStart = dp(8) }
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#DBEAFE"))
                        cornerRadius = dp(10).toFloat()
                    }
                })
            }
            textCol.addView(titleLine)

            textCol.addView(TextView(ctx).apply {
                text = opt.subtitle
                textSize = 12.5f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(0, dp(2), 0, 0)
            })
            row.addView(textCol)

            val checkCircle = TextView(ctx).apply {
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginStart = dp(10) }
            }
            row.addView(checkCircle)

            row.setOnClickListener {
                selectedMinutes = opt.minutes
                refreshSelectionUI()
            }

            optionRows.add(Triple(opt.minutes, row, checkCircle))
            card.addView(row)
        }
        refreshSelectionUI()

        // Hàng nút Đóng & Lưu mục tiêu
        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        val btnCancel = TextView(ctx).apply {
            text = "Đóng"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#475569"))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(8) }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F1F5F9"))
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener { dialog.dismiss() }
        }

        val btnSave = TextView(ctx).apply {
            text = "Lưu mục tiêu"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1.4f)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2563EB"))
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener {
                prefs.edit().putInt("DAILY_GOAL_MINUTES", selectedMinutes).apply()
                renderDailyGoalCard()
                Toast.makeText(ctx, "Đã đặt mục tiêu $selectedMinutes phút / ngày", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        btnRow.addView(btnCancel)
        btnRow.addView(btnSave)
        card.addView(btnRow)

        dialog.setContentView(card)
        val widthPx = (resources.displayMetrics.widthPixels * 0.90f).roundToInt()
        dialog.window?.setLayout(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.show()
    }

    private fun checkPredictiveFlashcards() {
        val ctx = context ?: return
        val apiService = RetrofitClient.getInstance(ctx)

        apiService.getPredictiveFlashcards().enqueue(object : Callback<PredictForgettingResponse> {
            override fun onResponse(call: Call<PredictForgettingResponse>, response: Response<PredictForgettingResponse>) {
                if (_binding == null || !isAdded) return
                binding.layoutHomeError.visibility = View.GONE

                if (response.isSuccessful && response.body() != null) {
                    val data = response.body()!!
                    val flashcards = data.predictiveFlashcards ?: emptyList()

                    if (flashcards.isNotEmpty()) {
                        binding.cardPredictiveWarning.visibility = View.VISIBLE
                        binding.tvPredictiveDesc.text =
                            "Sổ tay Tiên tri XAI phát hiện ${flashcards.size} từ vựng có nguy cơ quên cao. Hãy ôn lại ngay!"
                        binding.btnReviewNow.setOnClickListener {
                            showPredictiveBottomSheet(flashcards)
                        }
                    } else {
                        binding.cardPredictiveWarning.visibility = View.GONE
                    }
                }
            }

            override fun onFailure(call: Call<PredictForgettingResponse>, t: Throwable) {
                if (_binding == null || !isAdded) return
                Log.e("HomeFragment", "Lỗi tải XAI predict-forgetting: ${t.message}")
                binding.layoutHomeError.visibility = View.VISIBLE
            }
        })
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private fun addShapMiniBar(
        parent: LinearLayout,
        label: String,
        percent: Int,
        barColorHex: String
    ) {
        val ctx = parent.context
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 6.dp() }
        }

        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val tvLabel = TextView(ctx).apply {
            text = label
            textSize = 11.5f
            setTextColor(Color.parseColor("#475569"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvVal = TextView(ctx).apply {
            text = "$percent%"
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(barColorHex))
        }
        header.addView(tvLabel)
        header.addView(tvVal)
        row.addView(header)

        val track = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                6.dp()
            ).apply { topMargin = 3.dp() }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E2E8F0"))
                cornerRadius = 3.dp().toFloat()
            }
        }
        val safePercent = percent.coerceIn(5, 100)
        val fill = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, safePercent.toFloat())
            background = GradientDrawable().apply {
                setColor(Color.parseColor(barColorHex))
                cornerRadius = 3.dp().toFloat()
            }
        }
        val rest = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, (100 - safePercent).toFloat())
        }
        track.addView(fill)
        track.addView(rest)
        row.addView(track)
        parent.addView(row)
    }

    private fun showPredictiveBottomSheet(flashcards: List<PredictiveFlashcard>) {
        val ctx = context ?: return
        val bottomSheet = BottomSheetDialog(ctx)
        val maxScrollHeight = (resources.displayMetrics.heightPixels * 0.56f).toInt()

        val rootLayout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp(), 14.dp(), 20.dp(), 20.dp())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadii = floatArrayOf(
                    24.dp().toFloat(), 24.dp().toFloat(),
                    24.dp().toFloat(), 24.dp().toFloat(),
                    0f, 0f, 0f, 0f
                )
            }
        }

        val handle = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(42.dp(), 4.dp()).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = 14.dp()
            }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CBD5E1"))
                cornerRadius = 2.dp().toFloat()
            }
        }
        rootLayout.addView(handle)

        val tvTitle = TextView(ctx).apply {
            text = "Sổ tay Tiên tri XAI (${flashcards.size} từ)"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
        }
        rootLayout.addView(tvTitle)

        val tvSub = TextView(ctx).apply {
            text = "Các từ vựng AI gợi ý ôn lại sớm để ghi nhớ lâu hơn"
            textSize = 12.5f
            setTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            setPadding(0, 4.dp(), 0, 12.dp())
        }
        rootLayout.addView(tvSub)

        val scrollView = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                maxScrollHeight
            )
        }

        val listContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 6.dp())
        }

        flashcards.forEach { card ->
            val forgetRisk = ((1.0 - card.predicted_accuracy.coerceIn(0.0, 1.0)) * 100).roundToInt().coerceIn(5, 99)
            val retentionPct = (100 - forgetRisk).coerceIn(1, 95)
            val decayImpact = (forgetRisk * 0.72 + 18).roundToInt().coerceIn(15, 95)

            val itemBox = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14.dp(), 12.dp(), 14.dp(), 12.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F8FAFC"))
                    cornerRadius = 16.dp().toFloat()
                    setStroke(1.dp(), Color.parseColor("#E2E8F0"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 10.dp() }
            }

            val topRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val tvWord = TextView(ctx).apply {
                val phoneticPart = if (card.phonetic.isNotBlank()) " ${card.phonetic}" else ""
                text = "${card.wordText}$phoneticPart"
                textSize = 15.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val riskBgColor = if (forgetRisk >= 50) "#FEE2E2" else "#FEF3C7"
            val riskTextColor = if (forgetRisk >= 50) "#DC2626" else "#D97706"
            val tvBadge = TextView(ctx).apply {
                text = if (forgetRisk >= 50) "Ôn gấp • $forgetRisk%" else "Nên ôn • $forgetRisk%"
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(riskTextColor))
                setPadding(9.dp(), 4.dp(), 9.dp(), 4.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(riskBgColor))
                    cornerRadius = 10.dp().toFloat()
                }
            }
            topRow.addView(tvWord)
            topRow.addView(tvBadge)
            itemBox.addView(topRow)

            val tvMeaning = TextView(ctx).apply {
                text = "Nghĩa: ${card.meaning}"
                textSize = 13.5f
                setTextColor(Color.parseColor("#334155"))
                setPadding(0, 4.dp(), 0, 4.dp())
            }
            itemBox.addView(tvMeaning)

            // 1 thanh trực quan duy nhất, dễ hiểu cho người học phổ thông
            val barColor = when {
                retentionPct >= 70 -> "#059669"
                retentionPct >= 45 -> "#D97706"
                else -> "#DC2626"
            }
            addShapMiniBar(itemBox, "Mức độ ghi nhớ hiện tại", retentionPct, barColor)

            val rawReason = card.xai_reason?.trim().orEmpty()
            val friendlyReason = if (rawReason.contains("vì ", ignoreCase = true)) {
                "Lý do: " + rawReason.substringAfter("vì ").replaceFirstChar { it.uppercase() }
            } else if (rawReason.isNotBlank()) {
                rawReason
            } else {
                "Nên ôn lại sớm để duy trì trí nhớ dài hạn."
            }
            val tvReason = TextView(ctx).apply {
                text = friendlyReason
                textSize = 12.5f
                setTextColor(Color.parseColor("#475569"))
                setPadding(0, 8.dp(), 0, 0)
            }
            itemBox.addView(tvReason)

            listContainer.addView(itemBox)
        }

        scrollView.addView(listContainer)
        rootLayout.addView(scrollView)

        // Hàng nút hành động: Ôn Flashcard trực tiếp + Làm Quiz nhanh đúng các từ dễ quên
        val actionRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14.dp() }
        }

        val btnFlashcard = MaterialButton(ctx).apply {
            text = "Ôn Flashcard (${flashcards.size})"
            isAllCaps = false
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            cornerRadius = 14.dp()
            setBackgroundColor(Color.parseColor("#DC2626"))
            layoutParams = LinearLayout.LayoutParams(0, 50.dp(), 1f).apply { marginEnd = 6.dp() }
            setOnClickListener {
                bottomSheet.dismiss()
                val intent = Intent(ctx, KhamPhaActivity::class.java).apply {
                    putStringArrayListExtra("PREDICTIVE_WORDS", ArrayList(flashcards.map { it.wordText }))
                    putExtra("CATEGORY_NAME", "AI Ôn Tập (${flashcards.size} từ)")
                }
                startActivity(intent)
            }
        }

        val btnQuickQuiz = MaterialButton(ctx).apply {
            text = "Quiz nhanh"
            isAllCaps = false
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            cornerRadius = 14.dp()
            setBackgroundColor(Color.parseColor("#2563EB"))
            layoutParams = LinearLayout.LayoutParams(0, 50.dp(), 1f).apply { marginStart = 6.dp() }
            setOnClickListener {
                bottomSheet.dismiss()
                val questions = buildPredictiveQuizQuestions(flashcards)
                val intent = Intent(ctx, IeltsQuizActivity::class.java).apply {
                    putExtra("STEP_TITLE", "Ôn tập XAI (${flashcards.size} từ dễ quên)")
                    putExtra("QUIZ_QUESTIONS_JSON", Gson().toJson(questions))
                }
                startActivity(intent)
            }
        }

        actionRow.addView(btnFlashcard)
        actionRow.addView(btnQuickQuiz)
        rootLayout.addView(actionRow)

        bottomSheet.setContentView(rootLayout)
        bottomSheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        bottomSheet.behavior.skipCollapsed = true
        bottomSheet.show()
    }

    private fun buildPredictiveQuizQuestions(flashcards: List<PredictiveFlashcard>): List<QuizQuestion> {
        val fallbackPool = listOf("Hợp đồng", "Đồng nghiệp", "Cuộc họp", "Thỏa thuận", "Đàm phán", "Ngân sách", "Chiến lược")
        val allMeanings = flashcards.map { it.meaning }.filter { it.isNotBlank() }.distinct()
        return flashcards.map { card ->
            val distractors = (allMeanings.filter { it != card.meaning } + fallbackPool)
                .distinct()
                .filter { it != card.meaning }
                .shuffled()
                .take(3)
            val options = (distractors + card.meaning).shuffled()
            val phoneticPart = if (card.phonetic.isNotBlank()) " (${card.phonetic})" else ""
            QuizQuestion(
                question = "Nghĩa của từ '${card.wordText}'$phoneticPart là gì?",
                options = options,
                correctAnswer = card.meaning,
                pronounceText = card.wordText,
                hint = card.xai_reason ?: "Từ vựng này đang có nguy cơ quên cao, hãy ghi nhớ kỹ nhé!"
            )
        }
    }

    private fun syncDailyVocabProgress() {
        val ctx = context ?: return
        RetrofitClient.getInstance(ctx).getAllVocabularies().enqueue(object : Callback<List<Vocabulary>> {
            override fun onResponse(call: Call<List<Vocabulary>>, response: Response<List<Vocabulary>>) {
                if (_binding == null || !isAdded) return
                if (response.isSuccessful) {
                    binding.layoutHomeError.visibility = View.GONE
                    val allWords = response.body() ?: emptyList()
                    val masteredCount = allWords.count { it.proficiency >= 80 }
                    viewModel.updateDailyVocabularyProgress(masteredCount)
                    val nextCategoryEntry = allWords
                        .filter { it.proficiency < 80 && it.category.isNotBlank() }
                        .groupBy { it.category }
                        .maxByOrNull { it.value.size }
                    if (nextCategoryEntry != null) {
                        viewModel.updateNextLessonFallback(nextCategoryEntry.key, nextCategoryEntry.value.size)
                    }
                }
            }

            override fun onFailure(call: Call<List<Vocabulary>>, t: Throwable) {
                if (_binding == null || !isAdded) return
                Log.e("HomeFragment", "Lỗi tải dữ liệu từ vựng: ${t.message}")
                binding.layoutHomeError.visibility = View.VISIBLE
            }
        })
    }


    private fun fetchUnreadNotificationsBadge() {
        val ctx = context ?: return
        RetrofitClient.getInstance(ctx).getMyNotifications()
            .enqueue(object : Callback<MyNotificationsResponse> {
                override fun onResponse(
                    call: Call<MyNotificationsResponse>,
                    response: Response<MyNotificationsResponse>
                ) {
                    if (_binding == null || !isAdded) return
                    val unread = response.body()?.unreadCount ?: 0
                    if (unread > 0) {
                        binding.tvNotifBadge.visibility = View.VISIBLE
                        binding.tvNotifBadge.text = if (unread > 9) "9+" else unread.toString()
                    } else {
                        binding.tvNotifBadge.visibility = View.GONE
                    }
                }

                override fun onFailure(call: Call<MyNotificationsResponse>, t: Throwable) {
                    // Bỏ qua im lặng khi mạng yếu
                }
            })
    }

    private fun openNotificationsInbox() {
        val ctx = context ?: return
        RetrofitClient.getInstance(ctx).getMyNotifications()
            .enqueue(object : Callback<MyNotificationsResponse> {
                override fun onResponse(
                    call: Call<MyNotificationsResponse>,
                    response: Response<MyNotificationsResponse>
                ) {
                    if (_binding == null || !isAdded) return
                    val body = response.body()
                    val list = body?.notifications ?: emptyList()
                    val tickets = body?.myTickets ?: emptyList()
                    val unreadCount = body?.unreadCount ?: 0

                    list.filter { !it.isRead && it.id.isNotBlank() }.forEach { item ->
                        RetrofitClient.getInstance(ctx).markNotificationRead(item.id)
                            .enqueue(object : Callback<Any> {
                                override fun onResponse(c: Call<Any>, r: Response<Any>) {}
                                override fun onFailure(c: Call<Any>, t: Throwable) {}
                            })
                    }
                    binding.tvNotifBadge.visibility = View.GONE
                    showNotificationsBottomSheet(ctx, list, tickets, unreadCount)
                }

                override fun onFailure(call: Call<MyNotificationsResponse>, t: Throwable) {
                    if (_binding == null || !isAdded) return
                    Toast.makeText(ctx, "Không thể tải thông báo lúc này", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun formatIsoTime(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val clean = iso.substringBefore(".").substringBefore("Z")
            val date = parser.parse(clean) ?: return ""
            SimpleDateFormat("HH:mm • dd/MM", Locale.getDefault()).format(date)
        } catch (_: Exception) {
            ""
        }
    }

    private fun showNotificationsBottomSheet(
        ctx: Context,
        notifications: List<AppNotificationItem>,
        tickets: List<SupportTicketItem>,
        unreadCount: Int
    ) {
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).roundToInt()

        val dialog = Dialog(ctx, android.R.style.Theme_Material_Light_NoActionBar)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F6F8FC"))
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 1. Header đồng bộ 100% với Kho từ vựng (icon ic_arrow_back + tiêu đề giữa + nút xanh bo tròn)
        val header = RelativeLayout(ctx).apply {
            setPadding(dp(12), dp(10), dp(16), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val btnBack = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_arrow_back)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#0F172A"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = RelativeLayout.LayoutParams(dp(48), dp(48)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_START)
                addRule(RelativeLayout.CENTER_VERTICAL)
            }
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(btnBack)

        val tvHeaderTitle = TextView(ctx).apply {
            text = "Thông báo"
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(RelativeLayout.CENTER_IN_PARENT)
            }
        }
        header.addView(tvHeaderTitle)

        val btnSupportTop = TextView(ctx).apply {
            text = "+ Gửi hỗ trợ"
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
                startActivity(Intent(ctx, SendEmailActivity::class.java))
            }
        }
        header.addView(btnSupportTop)
        root.addView(header)

        // 2. Hai thẻ thống kê nhanh đồng bộ thiết kế Kho từ vựng (Gradient xanh + Mint xanh ngọc)
        val summaryRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(16), dp(6), dp(16), dp(14))
            }
        }

        val leftCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            elevation = dp(2).toFloat()
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#3B82F6"), Color.parseColor("#1D4ED8"))
            ).apply { cornerRadius = dp(20).toFloat() }
        }
        leftCard.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.ic_bell_outline)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { bottomMargin = dp(8) }
        })
        leftCard.addView(TextView(ctx).apply {
            text = if (unreadCount > 0) "Thông báo ($unreadCount mới)" else "Thông báo"
            textSize = 12.5f
            setTextColor(Color.parseColor("#DBEAFE"))
        })
        leftCard.addView(TextView(ctx).apply {
            text = notifications.size.toString()
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        summaryRow.addView(leftCard)

        val rightCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            elevation = dp(1).toFloat()
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#ECFDF5"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#A7F3D0"))
            }
        }
        rightCard.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.ic_check_badge)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#059669"))
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { bottomMargin = dp(8) }
        })
        rightCard.addView(TextView(ctx).apply {
            text = "Hỗ trợ đã gửi"
            textSize = 12.5f
            setTextColor(Color.parseColor("#047857"))
        })
        rightCard.addView(TextView(ctx).apply {
            text = tickets.size.toString()
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#065F46"))
        })
        summaryRow.addView(rightCard)
        root.addView(summaryRow)

        // 3. Thanh Tab gạch chân xanh dương đồng bộ Kho từ vựng (ĐÃ THUỘC / ĐANG HỌC)
        val tabBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(16), 0, dp(16), 0)
            }
        }

        fun createTabColumn(label: String): Pair<LinearLayout, Pair<TextView, View>> {
            val col = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tv = TextView(ctx).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(10), dp(4), dp(10))
            }
            val bar = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3))
            }
            col.addView(tv)
            col.addView(bar)
            return Pair(col, Pair(tv, bar))
        }

        val (colNotif, pairNotif) = createTabColumn("TỪ ADMIN (${notifications.size})")
        val (colTickets, pairTickets) = createTabColumn("HỖ TRỢ ĐÃ GỬI (${tickets.size})")
        tabBar.addView(colNotif)
        tabBar.addView(colTickets)
        root.addView(tabBar)

        root.addView(View(ctx).apply {
            setBackgroundColor(Color.parseColor("#E2E8F0"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        })

        // 4. Danh sách thẻ cuộn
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
            setPadding(dp(16), dp(14), dp(16), dp(28))
        }
        scroll.addView(listBox)
        root.addView(scroll)

        fun setTabActive(pair: Pair<TextView, View>, active: Boolean) {
            pair.first.setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
            pair.first.setTextColor(Color.parseColor(if (active) "#2563EB" else "#64748B"))
            pair.second.setBackgroundColor(if (active) Color.parseColor("#2563EB") else Color.TRANSPARENT)
        }

        fun renderNotificationsTab() {
            setTabActive(pairNotif, true)
            setTabActive(pairTickets, false)
            listBox.removeAllViews()

            if (notifications.isEmpty()) {
                val emptyCard = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(24), dp(36), dp(24), dp(36))
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(20).toFloat()
                        setStroke(dp(1), Color.parseColor("#E2E8F0"))
                    }
                }
                emptyCard.addView(ImageView(ctx).apply {
                    setImageResource(R.drawable.ic_bell_outline)
                    imageTintList = ColorStateList.valueOf(Color.parseColor("#94A3B8"))
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { bottomMargin = dp(10) }
                })
                emptyCard.addView(TextView(ctx).apply {
                    text = "Chưa có thông báo mới"
                    textSize = 15.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#0F172A"))
                })
                emptyCard.addView(TextView(ctx).apply {
                    text = "Thông báo nhắc học và phản hồi từ Quản trị viên sẽ hiển thị tại đây."
                    textSize = 13.5f
                    setTextColor(Color.parseColor("#64748B"))
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, 0)
                })
                listBox.addView(emptyCard)
                return
            }

            notifications.forEach { n ->
                val isNew = !n.isRead
                val (tagLabel, tagBgHex, tagFgHex) = when (n.type) {
                    "XAI_WARNING" -> Triple("Cảnh báo XAI", "#FEF3C7", "#B45309")
                    "SUPPORT_REPLY" -> Triple("Phản hồi Admin", "#D1FAE5", "#047857")
                    "REMINDER" -> Triple("Nhắc học", "#EFF6FF", "#2563EB")
                    else -> Triple("Thông báo", "#EFF6FF", "#2563EB")
                }

                val card = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                    setPadding(dp(14), dp(14), dp(14), dp(14))
                    elevation = dp(1).toFloat()
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(12) }
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(20).toFloat()
                        setStroke(dp(1), Color.parseColor(if (isNew) "#93C5FD" else "#E2E8F0"))
                    }
                }

                // Icon vuông bo góc trái đồng bộ thẻ Trang chủ
                val iconBox = ImageView(ctx).apply {
                    setImageResource(if (n.type == "SUPPORT_REPLY") R.drawable.ic_check_badge else R.drawable.ic_bell_outline)
                    imageTintList = ColorStateList.valueOf(Color.parseColor(tagFgHex))
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) }
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(tagBgHex))
                        cornerRadius = dp(14).toFloat()
                    }
                }
                card.addView(iconBox)

                val contentCol = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val topRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(4) }
                }
                topRow.addView(TextView(ctx).apply {
                    text = if (isNew) "• $tagLabel" else tagLabel
                    textSize = 11f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor(tagFgHex))
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(tagBgHex))
                        cornerRadius = dp(10).toFloat()
                    }
                })
                topRow.addView(TextView(ctx).apply {
                    text = formatIsoTime(n.createdAt)
                    textSize = 11f
                    setTextColor(Color.parseColor("#94A3B8"))
                    gravity = Gravity.END
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                contentCol.addView(topRow)

                contentCol.addView(TextView(ctx).apply {
                    text = n.title
                    textSize = 15.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#0F172A"))
                })
                contentCol.addView(TextView(ctx).apply {
                    text = n.message
                    textSize = 13.5f
                    setLineSpacing(dp(2).toFloat(), 1f)
                    setTextColor(Color.parseColor("#475569"))
                    setPadding(0, dp(3), 0, 0)
                })
                card.addView(contentCol)
                listBox.addView(card)
            }
        }

        fun renderTicketsTab() {
            setTabActive(pairNotif, false)
            setTabActive(pairTickets, true)
            listBox.removeAllViews()

            if (tickets.isEmpty()) {
                val emptyCard = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(24), dp(36), dp(24), dp(36))
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(20).toFloat()
                        setStroke(dp(1), Color.parseColor("#E2E8F0"))
                    }
                }
                emptyCard.addView(ImageView(ctx).apply {
                    setImageResource(R.drawable.ic_customer)
                    imageTintList = ColorStateList.valueOf(Color.parseColor("#94A3B8"))
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { bottomMargin = dp(10) }
                })
                emptyCard.addView(TextView(ctx).apply {
                    text = "Chưa có yêu cầu hỗ trợ nào"
                    textSize = 15.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#0F172A"))
                })
                emptyCard.addView(TextView(ctx).apply {
                    text = "Bấm '+ Gửi hỗ trợ' ở góc trên phải để báo lỗi hoặc góp ý cho Admin."
                    textSize = 13.5f
                    setTextColor(Color.parseColor("#64748B"))
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, 0)
                })
                listBox.addView(emptyCard)
                return
            }

            tickets.forEach { tk ->
                val resolved = tk.status == "RESOLVED"
                val card = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                    setPadding(dp(14), dp(14), dp(14), dp(14))
                    elevation = dp(1).toFloat()
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(12) }
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(20).toFloat()
                        setStroke(dp(1), Color.parseColor("#E2E8F0"))
                    }
                }

                val iconBox = ImageView(ctx).apply {
                    setImageResource(if (resolved) R.drawable.ic_check_badge else R.drawable.ic_customer)
                    imageTintList = ColorStateList.valueOf(Color.parseColor(if (resolved) "#059669" else "#D97706"))
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) }
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(if (resolved) "#ECFDF5" else "#FFFBEB"))
                        cornerRadius = dp(14).toFloat()
                    }
                }
                card.addView(iconBox)

                val col = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val topRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(4) }
                }
                topRow.addView(TextView(ctx).apply {
                    text = tk.topic
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#0F172A"))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                topRow.addView(TextView(ctx).apply {
                    text = if (resolved) "Đã phản hồi" else "Đang chờ"
                    textSize = 11f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor(if (resolved) "#047857" else "#B45309"))
                    setPadding(dp(8), dp(3), dp(8), dp(3))
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(if (resolved) "#D1FAE5" else "#FEF3C7"))
                        cornerRadius = dp(10).toFloat()
                    }
                })
                col.addView(topRow)

                col.addView(TextView(ctx).apply {
                    text = tk.content
                    textSize = 13.5f
                    setTextColor(Color.parseColor("#475569"))
                })
                if (tk.adminReply.isNotBlank()) {
                    col.addView(TextView(ctx).apply {
                        text = "Admin phản hồi: ${tk.adminReply}"
                        textSize = 13f
                        setTextColor(Color.parseColor("#1D4ED8"))
                        setPadding(dp(12), dp(9), dp(12), dp(9))
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = dp(8) }
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor("#EFF6FF"))
                            cornerRadius = dp(12).toFloat()
                        }
                    })
                }
                card.addView(col)
                listBox.addView(card)
            }
        }

        colNotif.setOnClickListener { renderNotificationsTab() }
        colTickets.setOnClickListener { renderTicketsTab() }
        leftCard.setOnClickListener { renderNotificationsTab() }
        rightCard.setOnClickListener { renderTicketsTab() }
        renderNotificationsTab()

        dialog.setContentView(root)
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
