package com.example.alquran.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.database.entity.BookmarkCollectionEntity
import com.example.alquran.databinding.ItemBookmarkCollectionBinding

class BookmarkCollectionAdapter(
    private var collectionList: List<BookmarkCollectionEntity>,
    private val onCollectionClick: (BookmarkCollectionEntity) -> Unit,
    private val onMoreClick: (BookmarkCollectionEntity) -> Unit
) : RecyclerView.Adapter<BookmarkCollectionAdapter.CollectionViewHolder>() {

    private val collectionCounts = mutableMapOf<Int, Int>()

    inner class CollectionViewHolder(
        private val binding: ItemBookmarkCollectionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(collection: BookmarkCollectionEntity) {
            binding.collectionNameText.text = collection.name

            val count = collectionCounts[collection.id] ?: 0
            binding.collectionAyahCountText.text =
                "${toBanglaNumber(count)} টি আয়াত"

            binding.collectionCard.setOnClickListener {
                onCollectionClick(collection)
            }

            binding.collectionMoreButton.setOnClickListener {
                onMoreClick(collection)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CollectionViewHolder {
        val binding = ItemBookmarkCollectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CollectionViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: CollectionViewHolder,
        position: Int
    ) {
        holder.bind(collectionList[position])
    }

    override fun getItemCount(): Int = collectionList.size

    fun updateList(newList: List<BookmarkCollectionEntity>) {
        collectionList = newList
        notifyDataSetChanged()
    }

    fun updateCount(collectionId: Int, count: Int) {
        collectionCounts[collectionId] = count

        val position = collectionList.indexOfFirst {
            it.id == collectionId
        }

        if (position != -1) {
            notifyItemChanged(position)
        }
    }

    private fun toBanglaNumber(number: Int): String {
        val englishNumbers = "0123456789"
        val banglaNumbers = "০১২৩৪৫৬৭৮৯"

        return number.toString().map { digit ->
            val index = englishNumbers.indexOf(digit)
            if (index >= 0) banglaNumbers[index] else digit
        }.joinToString("")
    }
}
