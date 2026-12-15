package com.example.alquran

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.model.Juz
import com.example.alquran.data.model.JuzData
import com.example.alquran.data.model.Surah
import com.example.alquran.data.model.SurahData
import com.example.alquran.databinding.ActivityMainBinding
import com.example.alquran.ui.adapter.JuzAdapter
import com.example.alquran.ui.adapter.SurahAdapter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val quranViewModel: QuranViewModel by viewModels()

    private lateinit var juzAdapter: JuzAdapter
    private lateinit var surahAdapter: SurahAdapter

    private val allJuzList = JuzData.juzList
    private val allSurahList = SurahData.surahList

    private var isLastReadCardHidden = false
    private var dailyAyah: AyahEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedTheme()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        setupSettingsButton()
        setupBookmarksButton()
        setupAdvancedSearchButton()
        setupDigitalTasbihButton()
        setupDailyGoalButton()
        setupRecyclerViews()
        setupSearch()
        observeLastRead()
        setupLastReadClick()
        setupDailyAyah()
    }

    private fun applySavedTheme() {
        val preferences = getSharedPreferences(
            "QURAN_SETTINGS",
            MODE_PRIVATE
        )

        val savedTheme = preferences.getString(
            SettingsActivity.KEY_THEME_MODE,
            SettingsActivity.THEME_SYSTEM
        )

        val nightMode = when (savedTheme) {
            SettingsActivity.THEME_DARK ->
                AppCompatDelegate.MODE_NIGHT_YES

            SettingsActivity.THEME_LIGHT ->
                AppCompatDelegate.MODE_NIGHT_NO

            else ->
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }

        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }
    }

    private fun setupSettingsButton() {
        binding.settingsButton.setOnClickListener {
            startActivity(
                Intent(this, SettingsActivity::class.java)
            )
        }
    }

    private fun setupBookmarksButton() {
        binding.bookmarkCard.setOnClickListener {
            startActivity(
                Intent(this, BookmarksActivity::class.java)
            )
        }
    }

    private fun setupAdvancedSearchButton() {
        binding.advancedSearchButton.setOnClickListener {
            startActivity(
                Intent(this, AdvancedSearchActivity::class.java)
            )
        }
    }

    private fun setupDigitalTasbihButton() {
        binding.digitalTasbihCard.setOnClickListener {
            startActivity(
                Intent(this, DigitalTasbihActivity::class.java)
            )
        }
    }

    private fun setupDailyGoalButton() {
        binding.dailyGoalCard.setOnClickListener {
            startActivity(
                Intent(this, DailyGoalActivity::class.java)
            )
        }
    }

    private fun setupRecyclerViews() {

        juzAdapter = JuzAdapter(allJuzList) { juz ->
            openJuzDetails(juz)
        }

        surahAdapter = SurahAdapter(allSurahList) { surah ->
            openSurahDetails(surah)
        }

        binding.juzRecyclerView.apply {
            layoutManager = LinearLayoutManager(
                this@MainActivity,
                LinearLayoutManager.VERTICAL,
                false
            )

            adapter = juzAdapter
            setHasFixedSize(true)
            isNestedScrollingEnabled = false
        }

        binding.surahRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = surahAdapter
            setHasFixedSize(true)
            isNestedScrollingEnabled = false
            addOnScrollListener(lastReadScrollListener)
        }

        showJuzList()
    }

    private fun setupSearch() {
        binding.searchEditText.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) = Unit

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    filterLists(s.toString())
                }

                override fun afterTextChanged(s: Editable?) = Unit
            }
        )
    }

    private fun filterLists(query: String) {
        val searchText = query.trim()

        if (searchText.isEmpty()) {
            showJuzList()
            return
        }

        val matchedSurahs = allSurahList.filter { surah ->
            surah.banglaName.contains(searchText, ignoreCase = true) ||
                    surah.englishName.contains(searchText, ignoreCase = true) ||
                    surah.surahNumber.toString() == searchText
        }

        val matchedJuz = allJuzList.filter { juz ->
            juz.banglaName.contains(searchText, ignoreCase = true) ||
                    juz.englishName.contains(searchText, ignoreCase = true) ||
                    juz.juzNumber.toString() == searchText
        }

        when {
            matchedSurahs.isNotEmpty() -> {
                surahAdapter.updateList(matchedSurahs)

                binding.juzRecyclerView.visibility = View.GONE
                binding.surahRecyclerView.visibility = View.VISIBLE
                binding.emptySearchText.visibility = View.GONE

                binding.sectionTitle.text = "সূরার ফলাফল"

                binding.sectionSubtitle.text =
                    "মোট ${toBanglaNumber(matchedSurahs.size)}টি সূরা পাওয়া গেছে"

                binding.surahRecyclerView.scrollToPosition(0)
            }

            matchedJuz.isNotEmpty() -> {
                juzAdapter.updateList(matchedJuz)

                binding.surahRecyclerView.visibility = View.GONE
                binding.juzRecyclerView.visibility = View.VISIBLE
                binding.emptySearchText.visibility = View.GONE

                binding.sectionTitle.text = "পারা অনুসন্ধান"

                binding.sectionSubtitle.text =
                    "মোট ${toBanglaNumber(matchedJuz.size)}টি পারা পাওয়া গেছে"

                binding.juzRecyclerView.scrollToPosition(0)
            }

            else -> {
                binding.juzRecyclerView.visibility = View.GONE
                binding.surahRecyclerView.visibility = View.GONE
                binding.emptySearchText.visibility = View.VISIBLE

                binding.sectionTitle.text = "অনুসন্ধানের ফলাফল"

                binding.sectionSubtitle.text =
                    "আপনার অনুসন্ধানের সঙ্গে কোনো ফলাফল মেলেনি"
            }
        }

        showLastReadCard()
    }

    private fun showJuzList() {
        juzAdapter.updateList(allJuzList)

        binding.juzRecyclerView.visibility = View.VISIBLE
        binding.surahRecyclerView.visibility = View.GONE
        binding.emptySearchText.visibility = View.GONE

        binding.sectionTitle.text = "৩০ পারা"

        binding.sectionSubtitle.text =
            "আপনার পছন্দের পারা নির্বাচন করুন"

        binding.juzRecyclerView.scrollToPosition(0)

        showLastReadCard()
    }

    private fun openJuzDetails(juz: Juz) {
        val intent = Intent(
            this,
            JuzDetailActivity::class.java
        ).apply {
            putExtra(
                JuzDetailActivity.EXTRA_JUZ_NUMBER,
                juz.juzNumber
            )

            putExtra(
                JuzDetailActivity.EXTRA_JUZ_NAME,
                juz.banglaName
            )
        }

        startActivity(intent)
    }

    private fun openSurahDetails(surah: Surah) {
        val intent = Intent(
            this,
            JuzDetailActivity::class.java
        ).apply {
            putExtra(
                JuzDetailActivity.EXTRA_SURAH_NUMBER,
                surah.surahNumber
            )

            putExtra(
                JuzDetailActivity.EXTRA_SURAH_NAME,
                surah.banglaName
            )
        }

        startActivity(intent)
    }

    private fun observeLastRead() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.getLastRead().collect { lastRead ->

                    if (lastRead == null) {
                        binding.lastReadDetails.text =
                            "এখনো কোনো আয়াত পড়া হয়নি"
                    } else {
                        val surah = allSurahList.find {
                            it.surahNumber == lastRead.surahNumber
                        }

                        val surahName = surah?.banglaName
                            ?: "সূরা ${toBanglaNumber(lastRead.surahNumber)}"

                        binding.lastReadDetails.text =
                            "$surahName | আয়াত ${toBanglaNumber(lastRead.ayahNumber)}"
                    }
                }
            }
        }
    }

    private fun setupLastReadClick() {
        binding.lastReadCard.setOnClickListener {
            lifecycleScope.launch {
                val lastRead = quranViewModel.getLastRead().first()

                if (lastRead != null) {
                    val surah = allSurahList.find {
                        it.surahNumber == lastRead.surahNumber
                    }

                    val surahName = surah?.banglaName
                        ?: "সূরা ${toBanglaNumber(lastRead.surahNumber)}"

                    val intent = Intent(
                        this@MainActivity,
                        JuzDetailActivity::class.java
                    ).apply {
                        putExtra(
                            JuzDetailActivity.EXTRA_SURAH_NUMBER,
                            lastRead.surahNumber
                        )

                        putExtra(
                            JuzDetailActivity.EXTRA_SURAH_NAME,
                            surahName
                        )

                        putExtra(
                            JuzDetailActivity.EXTRA_LAST_READ_AYAH_ID,
                            lastRead.ayahId
                        )
                    }

                    startActivity(intent)
                }
            }
        }
    }

    private fun setupDailyAyah() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.getAllAyahs().collect { ayahs ->

                    if (ayahs.isEmpty()) {
                        binding.dailyAyahCard.visibility = View.GONE
                        return@collect
                    }

                    val calendar = Calendar.getInstance()

                    val dateKey =
                        calendar.get(Calendar.YEAR) * 366L +
                                calendar.get(Calendar.DAY_OF_YEAR)

                    val dailyIndex = (dateKey % ayahs.size).toInt()

                    dailyAyah = ayahs[dailyIndex]

                    displayDailyAyah(ayahs[dailyIndex])
                }
            }
        }

        binding.dailyAyahCard.setOnClickListener {
            dailyAyah?.let { ayah ->

                val surah = allSurahList.find {
                    it.surahNumber == ayah.surahNumber
                }

                val surahName = surah?.banglaName
                    ?: "সূরা ${toBanglaNumber(ayah.surahNumber)}"

                val intent = Intent(
                    this,
                    JuzDetailActivity::class.java
                ).apply {
                    putExtra(
                        JuzDetailActivity.EXTRA_SURAH_NUMBER,
                        ayah.surahNumber
                    )

                    putExtra(
                        JuzDetailActivity.EXTRA_SURAH_NAME,
                        surahName
                    )

                    putExtra(
                        JuzDetailActivity.EXTRA_LAST_READ_AYAH_ID,
                        ayah.id
                    )
                }

                startActivity(intent)
            }
        }
    }

    private fun displayDailyAyah(ayah: AyahEntity) {
        val surah = allSurahList.find {
            it.surahNumber == ayah.surahNumber
        }

        val surahName = surah?.banglaName
            ?: "সূরা ${toBanglaNumber(ayah.surahNumber)}"

        binding.dailyAyahReference.text =
            "$surahName | আয়াত ${toBanglaNumber(ayah.ayahNumber)}"

        binding.dailyAyahArabic.text = ayah.arabicText
        binding.dailyAyahTranslation.text = ayah.banglaTranslation

        binding.dailyAyahPronunciation.visibility = View.GONE
        binding.dailyAyahTafsir.visibility = View.GONE

        binding.dailyAyahTranslation.visibility =
            if (ayah.banglaTranslation.isBlank()) {
                View.GONE
            } else {
                View.VISIBLE
            }

        binding.dailyAyahCard.visibility = View.VISIBLE
    }

    private val lastReadScrollListener =
        object : RecyclerView.OnScrollListener() {

            override fun onScrolled(
                recyclerView: RecyclerView,
                dx: Int,
                dy: Int
            ) {
                super.onScrolled(recyclerView, dx, dy)

                if (recyclerView.layoutManager !is LinearLayoutManager) {
                    return
                }

                if (dy > 0) {
                    hideLastReadCard()
                } else if (dy < 0) {
                    showLastReadCard()
                }
            }
        }

    private fun hideLastReadCard() {
        if (isLastReadCardHidden) return

        isLastReadCardHidden = true

        binding.lastReadCard.animate().cancel()

        binding.lastReadCard.animate()
            .translationY(-binding.lastReadCard.height.toFloat())
            .alpha(0f)
            .setDuration(200)
            .withEndAction {
                if (isLastReadCardHidden) {
                    binding.lastReadCard.visibility = View.GONE
                }
            }
            .start()
    }

    private fun showLastReadCard() {
        if (!isLastReadCardHidden) return

        isLastReadCardHidden = false

        binding.lastReadCard.animate().cancel()

        binding.lastReadCard.visibility = View.VISIBLE
        binding.lastReadCard.alpha = 0f

        binding.lastReadCard.translationY =
            -binding.lastReadCard.height.toFloat()

        binding.lastReadCard.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(200)
            .start()
    }

    private fun toBanglaNumber(number: Int): String {
        val banglaDigits = arrayOf(
            '০', '১', '২', '৩', '৪',
            '৫', '৬', '৭', '৮', '৯'
        )

        return number.toString().map { digit ->
            if (digit.isDigit()) {
                banglaDigits[digit.digitToInt()]
            } else {
                digit
            }
        }.joinToString("")
    }
}
