package com.example.doan3.ui.vocabulary

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import kotlin.math.roundToInt
import android.widget.ScrollView
import android.widget.ImageView
import android.view.Window
import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.content.res.ColorStateList
import android.app.Dialog
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.doan3.R
import com.example.doan3.databinding.FragmentVocabularyBinding
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import com.example.doan3.ui.profile.PersonalVocabRequest
import com.example.doan3.ui.profile.PersonalVocabResponse
import android.content.Intent
import com.example.doan3.ui.profile.KhamPhaActivity
import com.example.doan3.ui.profile.MyNotificationsResponse
import com.example.doan3.ui.profile.SendEmailActivity
import com.example.doan3.ui.profile.PredictForgettingResponse
import com.example.doan3.ui.profile.RetrofitClient
import com.example.doan3.ui.profile.SoundHapticHelper
import com.google.android.material.tabs.TabLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

class VocabularyFragment : Fragment(), TextToSpeech.OnInitListener {

    private var _binding: FragmentVocabularyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: VocabularyViewModel by viewModels()
    private lateinit var adapter: VocabularyAdapter

    private lateinit var tts: TextToSpeech
    private var isTtsReady = false

    private var fullVocabularyList: List<Vocabulary> = emptyList()
    private var currentCategoryFilter = "Tất cả"
    private var currentStatusFilter = 0
    private var currentSearchQuery = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVocabularyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tts = TextToSpeech(requireContext(), this)

        setupRecyclerView()
        setupFilterListeners()
        setupSearchListener()
        observeViewModel()

        binding.btnBack.setOnClickListener {
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                (activity as? com.example.doan3.MainActivity)?.openHomeTab()
            }
        }
        binding.btnRetryVocab.setOnClickListener {
            binding.btnRetryVocab.visibility = View.GONE
            viewModel.fetchVocabularyList()
            viewModel.fetchStats()
        }

        binding.btnAddPersonalWord.setOnClickListener { showAddPersonalWordDialog() }

        binding.btnNotification.setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            Toast.makeText(ctx, "Đang tải hộp thư thông báo...", Toast.LENGTH_SHORT).show()
            RetrofitClient.getInstance(ctx).getMyNotifications()
                .enqueue(object : Callback<MyNotificationsResponse> {
                    override fun onResponse(
                        call: Call<MyNotificationsResponse>,
                        response: Response<MyNotificationsResponse>
                    ) {
                        if (!isAdded) return
                        val body = response.body()
                        val list = body?.notifications ?: emptyList()

                        // Đánh dấu đã đọc các thông báo chưa đọc
                        list.filter { !it.isRead && it.id.isNotBlank() }.forEach { item ->
                            RetrofitClient.getInstance(ctx).markNotificationRead(item.id)
                                .enqueue(object : Callback<Any> {
                                    override fun onResponse(c: Call<Any>, r: Response<Any>) {}
                                    override fun onFailure(c: Call<Any>, t: Throwable) {}
                                })
                        }

                        val contentText = if (list.isEmpty()) {
                            "Hiện chưa có thông báo mới từ Quản trị viên.\n\nNếu bạn gặp lỗi hoặc muốn góp ý bài học, hãy bấm 'Gửi báo lỗi / Góp ý' bên dưới nhé!"
                        } else {
                            list.take(6).joinToString("\n\n") { n ->
                                val tag = if (!n.isRead) "🆕 " else ""
                                "$tag${n.title}\n${n.message}"
                            }
                        }

                        AlertDialog.Builder(ctx)
                            .setTitle("Thông báo từ LexiVT Admin (${body?.unreadCount ?: 0} mới)")
                            .setMessage(contentText)
                            .setNeutralButton("Gửi báo lỗi / Góp ý") { _, _ ->
                                startActivity(Intent(ctx, SendEmailActivity::class.java))
                            }
                            .setPositiveButton("Đóng", null)
                            .show()
                    }

                    override fun onFailure(call: Call<MyNotificationsResponse>, t: Throwable) {
                        if (!isAdded) return
                        Toast.makeText(ctx, "Không thể tải thông báo lúc này", Toast.LENGTH_SHORT).show()
                    }
                })
        }

        // Khởi tạo màu chip ban đầu đồng bộ
        updateChipUI(binding.tvFilterAll)
    }

    override fun onResume() {
        super.onResume()
        viewModel.fetchVocabularyList()
        viewModel.fetchStats()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            isTtsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        } else {
            Log.e("TTS_DEBUG", "Khởi tạo TextToSpeech thất bại!")
        }
    }

    private fun setupRecyclerView() {
        adapter = VocabularyAdapter(
            onItemClick = { clickedVocab ->
                openWordDetailFragment(clickedVocab)
            },
            onSpeakClick = { wordText ->
                if (isTtsReady && wordText.isNotEmpty()) {
                    tts.speak(wordText, TextToSpeech.QUEUE_FLUSH, null, "")
                }
            }
        )
        binding.rvVocabulary.layoutManager = LinearLayoutManager(requireContext())
        binding.rvVocabulary.adapter = adapter
    }

    private fun openWordDetailFragment(vocab: Vocabulary) {
        val detailFragment = WordDetailFragment.newInstance(vocab)
        requireActivity().supportFragmentManager.beginTransaction()
            .replace((requireView().parent as ViewGroup).id, detailFragment)
            .addToBackStack(null)
            .commit()
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressLoading.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.vocabularyList.observe(viewLifecycleOwner) { list ->
            fullVocabularyList = list

            val totalWords = list.size
            val masteredCount = list.count { it.proficiency >= 80 }
            val learningCount = list.count { it.proficiency in 1..79 }
            val newCount = list.count { it.proficiency == 0 }
            val masteryPercent = if (totalWords > 0) (masteredCount * 100 / totalWords) else 0

            binding.tvTotalWords.text = totalWords.toString()
            binding.tvMasteryPercent.text = "$masteryPercent%"

            binding.tabLayout.getTabAt(0)?.text = "Đã thuộc\n($masteredCount)"
            binding.tabLayout.getTabAt(1)?.text = "Đang học\n($learningCount)"
            binding.tabLayout.getTabAt(2)?.text = "Từ mới\n($newCount)"

            applyFilters()
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        viewModel.vocabStats.observe(viewLifecycleOwner) { stats ->
            stats?.let {
                if (fullVocabularyList.isEmpty()) {
                    binding.tvTotalWords.text = it.totalWords.toString()
                    binding.tvMasteryPercent.text = "${it.masteryPercentage}%"
                    binding.tabLayout.getTabAt(0)?.text = "Đã thuộc\n(${it.masteredWords})"
                    binding.tabLayout.getTabAt(1)?.text = "Đang học\n(${it.learningWords})"
                    binding.tabLayout.getTabAt(2)?.text = "Từ mới\n(${it.newWords})"
                }
            }
        }
    }

    private fun setupSearchListener() {
        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s.toString().trim()
                applyFilters()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun setupFilterListeners() {
        binding.tvFilterAll.setOnClickListener {
            currentCategoryFilter = "Tất cả"
            updateChipUI(binding.tvFilterAll)
            applyFilters()
        }
        binding.tvFilterWork.setOnClickListener {
            currentCategoryFilter = "Công việc"
            updateChipUI(binding.tvFilterWork)
            applyFilters()
        }
        binding.tvFilterTravel.setOnClickListener {
            currentCategoryFilter = "Du lịch"
            updateChipUI(binding.tvFilterTravel)
            applyFilters()
        }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentStatusFilter = tab?.position ?: 0
                applyFilters()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun applyFilters() {
        var filteredList = fullVocabularyList

        filteredList = when (currentStatusFilter) {
            0 -> filteredList.filter { it.proficiency >= 80 }
            1 -> filteredList.filter { it.proficiency in 1..79 }
            2 -> filteredList.filter { it.proficiency == 0 }
            else -> filteredList
        }

        if (currentCategoryFilter != "Tất cả") {
            filteredList = filteredList.filter { it.category.contains(currentCategoryFilter, ignoreCase = true) }
        }

        if (currentSearchQuery.isNotEmpty()) {
            filteredList = filteredList.filter {
                it.word.contains(currentSearchQuery, ignoreCase = true) ||
                    it.meaning.contains(currentSearchQuery, ignoreCase = true)
            }
        }

        if (filteredList.isEmpty()) {
            binding.rvVocabulary.visibility = View.GONE
            binding.tvEmptyMessage.visibility = View.VISIBLE
            binding.btnRetryVocab.visibility = View.VISIBLE
        } else {
            binding.rvVocabulary.visibility = View.VISIBLE
            binding.tvEmptyMessage.visibility = View.GONE
            binding.btnRetryVocab.visibility = View.GONE
        }

        adapter.updateData(filteredList)
    }

    /** Cập nhật cả màu nền lẫn màu chữ & độ đậm khi chuyển chip lọc */
    private fun updateChipUI(selectedTextView: TextView) {
        val inactiveTextColor = ContextCompat.getColor(requireContext(), R.color.text_primary)
        val chips = listOf(binding.tvFilterAll, binding.tvFilterWork, binding.tvFilterTravel)

        chips.forEach { chip ->
            chip.setBackgroundResource(R.drawable.bg_chip_inactive)
            chip.setTextColor(inactiveTextColor)
            chip.setTypeface(null, Typeface.NORMAL)
        }

        selectedTextView.setBackgroundResource(R.drawable.bg_chip_active)
        selectedTextView.setTextColor(Color.WHITE)
        selectedTextView.setTypeface(null, Typeface.BOLD)
    }

    override fun onDestroyView() {
        if (this::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroyView()
        _binding = null
    }

    private fun showAddPersonalWordDialog() {
        val ctx = requireContext()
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

        // Header đồng bộ LexiVT
        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(16) }
        }
        val iconBox = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_book)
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
            text = "Thêm từ vựng cá nhân"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        })
        titleCol.addView(TextView(ctx).apply {
            text = "Đưa thẳng vào Sổ tay Tiên tri XAI để nhắc ôn"
            textSize = 12.5f
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, dp(2), 0, 0)
        })
        header.addView(titleCol)
        card.addView(header)

        fun buildInputField(labelText: String, hintText: String, defaultVal: String = ""): EditText {
            card.addView(TextView(ctx).apply {
                text = labelText
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#475569"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(5) }
            })
            val edt = EditText(ctx).apply {
                hint = hintText
                setText(defaultVal)
                textSize = 14f
                setTextColor(Color.parseColor("#0F172A"))
                setHintTextColor(Color.parseColor("#94A3B8"))
                isSingleLine = true
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F8FAFC"))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#E2E8F0"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }
            card.addView(edt)
            return edt
        }

        val edtWord = buildInputField("TỪ TIẾNG ANH *", "VD: resilient")
        val edtIpa = buildInputField("PHIÊN ÂM IPA (ĐỂ TRỐNG = TỰ LẤY)", "VD: /rɪˈzɪl.jənt/")
        val edtMeaning = buildInputField("NGHĨA TIẾNG VIỆT (ĐỂ TRỐNG = TỰ DỊCH)", "Để trống để tự dịch nghĩa tiếng Việt")
        val edtCat = buildInputField("CHỦ ĐỀ", "VD: Công việc, IELTS, Du lịch", "Cá nhân")

        // Hàng nút Hủy & Lưu từ mới
        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }

        val btnCancel = TextView(ctx).apply {
            text = "Hủy"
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
            text = "Lưu từ mới"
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
                val word = edtWord.text.toString().trim()
                val ipa = edtIpa.text.toString().trim()
                val meaning = edtMeaning.text.toString().trim()
                val cat = edtCat.text.toString().trim().ifBlank { "Cá nhân" }
                if (word.isEmpty()) {
                    Toast.makeText(ctx, "Vui lòng nhập từ tiếng Anh!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                dialog.dismiss()
                if (meaning.isEmpty()) {
                    Toast.makeText(ctx, "Đang tự dịch nghĩa & lấy phiên âm cho '$word'...", Toast.LENGTH_SHORT).show()
                }
                RetrofitClient.getInstance(ctx)
                    .addPersonalVocab(PersonalVocabRequest(word, ipa, meaning, cat))
                    .enqueue(object : Callback<PersonalVocabResponse> {
                        override fun onResponse(call: Call<PersonalVocabResponse>, response: Response<PersonalVocabResponse>) {
                            if (!isAdded) return
                            if (response.isSuccessful) {
                                SoundHapticHelper.playCorrect(view)
                                Toast.makeText(ctx, "✅ Đã thêm '$word' vào kho từ & vòng lặp XAI!", Toast.LENGTH_SHORT).show()
                                viewModel.fetchVocabularyList()
                                viewModel.fetchStats()
                            } else {
                                Toast.makeText(ctx, "Không thể thêm từ (${response.code()})", Toast.LENGTH_SHORT).show()
                            }
                        }

                        override fun onFailure(call: Call<PersonalVocabResponse>, t: Throwable) {
                            if (!isAdded) return
                            Toast.makeText(ctx, "Lỗi mạng: ${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
            }
        }

        btnRow.addView(btnCancel)
        btnRow.addView(btnSave)
        card.addView(btnRow)

        val scrollWrap = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            addView(card)
        }
        dialog.setContentView(scrollWrap)
        val widthPx = (resources.displayMetrics.widthPixels * 0.90f).roundToInt()
        dialog.window?.setLayout(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.show()
    }
}
