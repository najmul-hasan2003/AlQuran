package com.example.alquran

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.alquran.data.database.entity.BookmarkCollectionEntity
import com.example.alquran.databinding.ActivityBookmarksBinding
import com.example.alquran.ui.adapter.BookmarkAdapter
import com.example.alquran.ui.adapter.BookmarkCollectionAdapter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class BookmarksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookmarksBinding
    private lateinit var bookmarkAdapter: BookmarkAdapter
    private lateinit var collectionAdapter: BookmarkCollectionAdapter

    private val quranViewModel: QuranViewModel by viewModels()

    private val collectionCountJobs = mutableMapOf<Int, Job>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBookmarksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupCollectionRecyclerView()
        setupCreateCollectionButton()

        observeBookmarkedAyahs()
        observeCollections()
    }

    private fun setupRecyclerView() {
        bookmarkAdapter = BookmarkAdapter(emptyList()) { ayah ->
            removeBookmark(ayah.id)
        }

        binding.bookmarkRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@BookmarksActivity)
            adapter = bookmarkAdapter
            setHasFixedSize(false)
            isNestedScrollingEnabled = false
        }
    }

    private fun setupCollectionRecyclerView() {
        collectionAdapter = BookmarkCollectionAdapter(
            emptyList(),
            onCollectionClick = { collection ->
                openCollection(collection)
            },
            onMoreClick = { collection ->
                showCollectionOptions(collection)
            }
        )

        binding.collectionRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@BookmarksActivity)
            adapter = collectionAdapter
            setHasFixedSize(false)
            isNestedScrollingEnabled = false
        }
    }

    private fun setupCreateCollectionButton() {
        binding.btnCreateCollection.setOnClickListener {
            showCreateCollectionDialog()
        }
    }

    private fun observeBookmarkedAyahs() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.getBookmarkedAyahs()
                    .collectLatest { ayahs ->

                        binding.bookmarkLoading.visibility = View.GONE

                        bookmarkAdapter.updateList(ayahs)

                        binding.bookmarkCountText.text =
                            "সংরক্ষিত আয়াত: ${toBanglaNumber(ayahs.size)}"

                        if (ayahs.isEmpty()) {
                            binding.bookmarkEmptyContainer.visibility =
                                View.VISIBLE

                            binding.bookmarkEmptyMessage.visibility =
                                View.VISIBLE

                            binding.bookmarkRecyclerView.visibility =
                                View.GONE
                        } else {
                            binding.bookmarkEmptyContainer.visibility =
                                View.GONE

                            binding.bookmarkRecyclerView.visibility =
                                View.VISIBLE
                        }
                    }
            }
        }
    }

    private fun observeCollections() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.getAllBookmarkCollections()
                    .collectLatest { collections ->

                        collectionAdapter.updateList(collections)

                        binding.collectionEmptyContainer.visibility =
                            if (collections.isEmpty()) {
                                View.VISIBLE
                            } else {
                                View.GONE
                            }

                        observeCollectionCounts(collections)
                    }
            }
        }
    }

    private fun observeCollectionCounts(
        collections: List<BookmarkCollectionEntity>
    ) {
        val currentIds = collections.map { it.id }.toSet()

        val removedIds = collectionCountJobs.keys.filter {
            it !in currentIds
        }

        removedIds.forEach { id ->
            collectionCountJobs.remove(id)?.cancel()
        }

        collections.forEach { collection ->
            if (!collectionCountJobs.containsKey(collection.id)) {

                collectionCountJobs[collection.id] =
                    lifecycleScope.launch {
                        quranViewModel
                            .getBookmarkCollectionAyahCount(collection.id)
                            .collectLatest { count ->

                                collectionAdapter.updateCount(
                                    collection.id,
                                    count
                                )
                            }
                    }
            }
        }
    }

    private fun showCreateCollectionDialog() {
        val input = EditText(this).apply {
            hint = "যেমন: নামাজের আয়াত"
            setSingleLine(true)
            setPadding(40, 30, 40, 30)
        }

        AlertDialog.Builder(this)
            .setTitle("নতুন Collection")
            .setMessage("আপনার Collection-এর একটি নাম দিন")
            .setView(input)
            .setPositiveButton("তৈরি করুন") { _, _ ->

                val name = input.text.toString().trim()

                if (name.isBlank()) {
                    Toast.makeText(
                        this,
                        "Collection-এর নাম লিখুন",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    quranViewModel.createBookmarkCollection(name)

                    Toast.makeText(
                        this,
                        "Collection তৈরি করা হয়েছে",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun showCollectionOptions(
        collection: BookmarkCollectionEntity
    ) {
        val anchor = binding.collectionRecyclerView

        val popupMenu = PopupMenu(this, anchor)

        popupMenu.menu.add("নাম পরিবর্তন")
        popupMenu.menu.add("মুছে ফেলুন")

        popupMenu.setOnMenuItemClickListener { item ->

            when (item.title.toString()) {

                "নাম পরিবর্তন" -> {
                    showRenameCollectionDialog(collection)
                    true
                }

                "মুছে ফেলুন" -> {
                    confirmDeleteCollection(collection)
                    true
                }

                else -> false
            }
        }

        popupMenu.show()
    }

    private fun showRenameCollectionDialog(
        collection: BookmarkCollectionEntity
    ) {
        val input = EditText(this).apply {
            setText(collection.name)
            setSingleLine(true)
            setPadding(40, 30, 40, 30)
        }

        AlertDialog.Builder(this)
            .setTitle("Collection-এর নাম পরিবর্তন")
            .setView(input)
            .setPositiveButton("সংরক্ষণ") { _, _ ->

                val newName = input.text.toString().trim()

                if (newName.isBlank()) {
                    Toast.makeText(
                        this,
                        "নতুন নাম লিখুন",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    quranViewModel.renameBookmarkCollection(
                        collection.id,
                        newName
                    )

                    Toast.makeText(
                        this,
                        "নাম পরিবর্তন করা হয়েছে",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun confirmDeleteCollection(
        collection: BookmarkCollectionEntity
    ) {
        AlertDialog.Builder(this)
            .setTitle("Collection মুছে ফেলবেন?")
            .setMessage(
                "আপনি কি '${collection.name}' Collection মুছে ফেলতে চান?"
            )
            .setPositiveButton("মুছে ফেলুন") { _, _ ->

                quranViewModel.deleteBookmarkCollection(collection.id)

                Toast.makeText(
                    this,
                    "Collection মুছে ফেলা হয়েছে",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun openCollection(
        collection: BookmarkCollectionEntity
    ) {
        val intent = Intent().apply {
            setClassName(
                this@BookmarksActivity,
                "$packageName.BookmarkCollectionActivity"
            )

            putExtra("collection_id", collection.id)
            putExtra("collection_name", collection.name)
        }

        try {
            startActivity(intent)
        } catch (exception: Exception) {
            Toast.makeText(
                this,
                "Collection-এর বিস্তারিত পৃষ্ঠা এখনো তৈরি হয়নি",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun removeBookmark(ayahId: Int) {
        quranViewModel.removeBookmark(ayahId)

        Toast.makeText(
            this,
            "বুকমার্ক সরানো হয়েছে",
            Toast.LENGTH_SHORT
        ).show()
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

    override fun onDestroy() {
        collectionCountJobs.values.forEach { it.cancel() }
        collectionCountJobs.clear()
        super.onDestroy()
    }
}
