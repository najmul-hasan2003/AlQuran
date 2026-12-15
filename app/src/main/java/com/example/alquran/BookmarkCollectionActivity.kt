package com.example.alquran

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.alquran.databinding.ActivityBookmarkCollectionBinding
import com.example.alquran.ui.adapter.BookmarkAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class BookmarkCollectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookmarkCollectionBinding
    private lateinit var bookmarkAdapter: BookmarkAdapter

    private val quranViewModel: QuranViewModel by viewModels()

    private var collectionId: Int = -1
    private var collectionName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBookmarkCollectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        collectionId = intent.getIntExtra("collection_id", -1)
        collectionName = intent.getStringExtra("collection_name") ?: "Collection"

        if (collectionId == -1) {
            Toast.makeText(
                this,
                "Collection পাওয়া যায়নি",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        setupHeader()
        setupRecyclerView()
        observeCollectionAyahs()
    }

    private fun setupHeader() {
        binding.collectionTitleText.text = collectionName

        binding.collectionBackButton.setOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        bookmarkAdapter = BookmarkAdapter(emptyList()) { ayah ->
            showRemoveConfirmation(ayah.id)
        }

        binding.collectionAyahRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@BookmarkCollectionActivity)
            adapter = bookmarkAdapter
            setHasFixedSize(false)
        }
    }

    private fun observeCollectionAyahs() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel
                    .getBookmarkCollectionAyahs(collectionId)
                    .collectLatest { ayahs ->

                        binding.collectionLoading.visibility = View.GONE

                        bookmarkAdapter.updateList(ayahs)

                        binding.collectionAyahCountText.text =
                            "মোট আয়াত: ${toBanglaNumber(ayahs.size)}"

                        if (ayahs.isEmpty()) {
                            binding.collectionEmptyContainer.visibility =
                                View.VISIBLE

                            binding.collectionAyahRecyclerView.visibility =
                                View.GONE
                        } else {
                            binding.collectionEmptyContainer.visibility =
                                View.GONE

                            binding.collectionAyahRecyclerView.visibility =
                                View.VISIBLE
                        }
                    }
            }
        }
    }

    private fun showRemoveConfirmation(ayahId: Int) {
        AlertDialog.Builder(this)
            .setTitle("Collection থেকে সরাবেন?")
            .setMessage("এই আয়াতটি কি Collection থেকে সরাতে চান?")
            .setPositiveButton("সরিয়ে ফেলুন") { _, _ ->

                quranViewModel.removeAyahFromBookmarkCollection(
                    collectionId,
                    ayahId
                )

                Toast.makeText(
                    this,
                    "Collection থেকে আয়াত সরানো হয়েছে",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun toBanglaNumber(number: Int): String {
        val englishNumbers = "0123456789"
        val banglaNumbers = "০১২৩৪৫৬৭৮৯"

        return number.toString().map { digit ->
            val index = englishNumbers.indexOf(digit)

            if (index >= 0) {
                banglaNumbers[index]
            } else {
                digit
            }
        }.joinToString("")
    }
}
