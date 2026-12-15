package com.example.alquran

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.databinding.ActivityAdvancedSearchBinding
import com.example.alquran.ui.adapter.SearchResultAdapter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AdvancedSearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdvancedSearchBinding
    private lateinit var searchAdapter: SearchResultAdapter

    private val quranViewModel: QuranViewModel by viewModels()

    private var searchJob: Job? = null
    private var isInitializationSuccessful = false

    private val categories = listOf(
        "সব ধরনের লেখা",
        "আরবি",
        "বাংলা উচ্চারণ",
        "বাংলা অনুবাদ",
        "তাফসির"
    )

    private val categoryValues = listOf(
        "all",
        "arabic",
        "pronunciation",
        "translation",
        "tafsir"
    )

    private val juzOptions = mutableListOf("সব পারা").apply {
        addAll((1..30).map { "পারা ${toBanglaNumber(it)}" })
    }

    private val surahNames = listOf(
        "আল-ফাতিহা", "আল-বাকারা", "আলে ইমরান", "আন-নিসা",
        "আল-মায়িদা", "আল-আনআম", "আল-আরাফ", "আল-আনফাল",
        "আত-তাওবা", "ইউনুস", "হুদ", "ইউসুফ",
        "আর-রাদ", "ইবরাহিম", "আল-হিজর", "আন-নাহল",
        "আল-ইসরা", "আল-কাহফ", "মারইয়াম", "ত্বা-হা",
        "আল-আম্বিয়া", "আল-হজ্জ", "আল-মুমিনুন", "আন-নূর",
        "আল-ফুরকান", "আশ-শুআরা", "আন-নামল", "আল-কাসাস",
        "আল-আনকাবুত", "আর-রূম", "লুকমান", "আস-সাজদা",
        "আল-আহযাব", "সাবা", "ফাতির", "ইয়াসিন",
        "আস-সাফফাত", "সোয়াদ", "আয-যুমার", "গাফির",
        "ফুসসিলাত", "আশ-শূরা", "আয-যুখরুফ", "আদ-দুখান",
        "আল-জাসিয়া", "আল-আহকাফ", "মুহাম্মদ", "আল-ফাতহ",
        "আল-হুজুরাত", "কাফ", "আয-যারিয়াত", "আত-তূর",
        "আন-নাজম", "আল-কামার", "আর-রহমান", "আল-ওয়াকিয়া",
        "আল-হাদিদ", "আল-মুজাদিলা", "আল-হাশর", "আল-মুমতাহিনা",
        "আস-সাফ", "আল-জুমুআ", "আল-মুনাফিকুন", "আত-তাগাবুন",
        "আত-তালাক", "আত-তাহরিম", "আল-মুলক", "আল-কলম",
        "আল-হাক্কাহ", "আল-মাআরিজ", "নূহ", "আল-জিন",
        "আল-মুযযাম্মিল", "আল-মুদ্দাসসির", "আল-কিয়ামাহ",
        "আল-ইনসান", "আল-মুরসালাত", "আন-নাবা", "আন-নাযিআত",
        "আবাসা", "আত-তাকভির", "আল-ইনফিতার", "আল-মুতাফফিফিন",
        "আল-ইনশিকাক", "আল-বুরুজ", "আত-তারিক", "আল-আলা",
        "আল-গাশিয়াহ", "আল-ফজর", "আল-বালাদ", "আশ-শামস",
        "আল-লাইল", "আদ-দুহা", "আশ-শারহ", "আত-তিন",
        "আল-আলাক", "আল-কদর", "আল-বাইয়্যিনাহ", "আয-যিলযাল",
        "আল-আদিয়াত", "আল-কারিআহ", "আত-তাকাসুর", "আল-আসর",
        "আল-হুমাযাহ", "আল-ফিল", "কুরাইশ", "আল-মাউন",
        "আল-কাউসার", "আল-কাফিরুন", "আন-নাসর", "আল-মাসাদ",
        "আল-ইখলাস", "আল-ফালাক", "আন-নাস"
    )

    private val surahOptions = mutableListOf("সব সূরা").apply {
        addAll(
            surahNames.mapIndexed { index, name ->
                "${toBanglaNumber(index + 1)}. $name"
            }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdvancedSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupHeader()
        setupSpinners()
        setupRecyclerView()
        setupSearch()
        observeInitialization()
    }

    private fun setupHeader() {
        binding.backButton.setOnClickListener {
            finish()
        }
    }

    private fun setupSpinners() {

        binding.searchCategorySpinner.adapter =
            createSpinnerAdapter(categories)

        binding.juzFilterSpinner.adapter =
            createSpinnerAdapter(juzOptions)

        binding.surahFilterSpinner.adapter =
            createSpinnerAdapter(surahOptions)
    }

    private fun createSpinnerAdapter(
        items: List<String>
    ): ArrayAdapter<String> {
        return ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            items
        ).apply {
            setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun setupRecyclerView() {

        searchAdapter = SearchResultAdapter(
            emptyList()
        ) { ayah ->
            openAyah(ayah)
        }

        binding.searchResultsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@AdvancedSearchActivity)
            adapter = searchAdapter
            setHasFixedSize(false)
        }

        showEmptyMessage("সার্চ করার জন্য কিছু লিখুন।")
    }

    private fun setupSearch() {

        binding.searchQueryEditText.setOnEditorActionListener { _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else {
                false
            }
        }

        binding.searchQueryEditText.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.searchQueryEditText.hint =
                    "আরবি, উচ্চারণ, অনুবাদ বা তাফসির লিখুন"
            }
        }
    }

    private fun observeInitialization() {

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                quranViewModel.initializationState.collectLatest { state ->

                    when (state) {

                        is QuranViewModel.InitializationState.Loading -> {
                            isInitializationSuccessful = false
                            binding.searchEmptyText.visibility = View.VISIBLE
                            binding.searchResultsRecyclerView.visibility = View.GONE
                            binding.searchEmptyText.text =
                                "কুরআনের তথ্য প্রস্তুত হচ্ছে..."
                        }

                        is QuranViewModel.InitializationState.Success -> {
                            isInitializationSuccessful = true
                            binding.searchEmptyText.visibility = View.VISIBLE

                            if (binding.searchQueryEditText.text.toString().isNotBlank()) {
                                performSearch()
                            } else {
                                showEmptyMessage("সার্চ করার জন্য কিছু লিখুন।")
                            }
                        }

                        is QuranViewModel.InitializationState.Error -> {
                            isInitializationSuccessful = false
                            searchAdapter.updateList(emptyList())
                            binding.searchResultsRecyclerView.visibility = View.GONE
                            binding.searchEmptyText.visibility = View.VISIBLE
                            binding.searchEmptyText.text =
                                "কুরআনের তথ্য লোড করা যায়নি।\n${state.message}"
                        }
                    }
                }
            }
        }
    }

    private fun performSearch() {

        if (!isInitializationSuccessful) {
            Toast.makeText(
                this,
                "কুরআনের তথ্য প্রস্তুত হচ্ছে। একটু অপেক্ষা করুন।",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val query = binding.searchQueryEditText.text
            .toString()
            .trim()

        if (query.isBlank()) {
            searchJob?.cancel()
            searchAdapter.updateList(emptyList())
            binding.searchResultCount.text = "০টি ফলাফল"
            showEmptyMessage("সার্চ করার জন্য কিছু লিখুন।")
            return
        }

        val categoryPosition =
            binding.searchCategorySpinner.selectedItemPosition
                .coerceIn(categoryValues.indices)

        val category = categoryValues[categoryPosition]

        val juzNumber =
            binding.juzFilterSpinner.selectedItemPosition

        val surahNumber =
            binding.surahFilterSpinner.selectedItemPosition

        searchJob?.cancel()

        searchJob = lifecycleScope.launch {

            binding.searchEmptyText.visibility = View.VISIBLE
            binding.searchEmptyText.text = "খোঁজা হচ্ছে..."
            binding.searchResultsRecyclerView.visibility = View.GONE

            try {

                quranViewModel.searchAyahsAdvanced(
                    query = query,
                    category = category,
                    juzNumber = juzNumber,
                    surahNumber = surahNumber
                ).collectLatest { results ->

                    displayResults(results)
                }

            } catch (exception: Exception) {

                searchAdapter.updateList(emptyList())
                binding.searchResultCount.text = "০টি ফলাফল"
                showEmptyMessage(
                    "সার্চ করা যায়নি।\n${exception.message ?: "আবার চেষ্টা করুন।"}"
                )
            }
        }
    }

    private fun displayResults(
        results: List<AyahEntity>
    ) {

        searchAdapter.updateList(results)

        binding.searchResultCount.text =
            "${toBanglaNumber(results.size)}টি ফলাফল"

        if (results.isEmpty()) {
            showEmptyMessage("কোনো আয়াত পাওয়া যায়নি।")
        } else {
            binding.searchEmptyText.visibility = View.GONE
            binding.searchResultsRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun showEmptyMessage(message: String) {
        binding.searchEmptyText.text = message
        binding.searchEmptyText.visibility = View.VISIBLE
        binding.searchResultsRecyclerView.visibility = View.GONE
    }

    private fun openAyah(ayah: AyahEntity) {

        val surahName = surahNames.getOrNull(
            ayah.surahNumber - 1
        ) ?: "সূরা ${toBanglaNumber(ayah.surahNumber)}"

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

    private fun toBanglaNumber(number: Int): String {
        val englishNumbers = "0123456789"
        val banglaNumbers = "০১২৩৪৫৬৭৮৯"

        return number.toString().map { digit ->
            val index = englishNumbers.indexOf(digit)
            if (index >= 0) banglaNumbers[index] else digit
        }.joinToString("")
    }

    override fun onDestroy() {
        searchJob?.cancel()
        super.onDestroy()
    }
}