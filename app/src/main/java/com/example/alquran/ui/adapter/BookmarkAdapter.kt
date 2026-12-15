package com.example.alquran.ui.adapter

import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.databinding.ItemAyahBinding
import com.example.alquran.utils.BanglaPronunciationImageLoader

class BookmarkAdapter(
    private var ayahList: List<AyahEntity>,
    private val onRemoveBookmark: (AyahEntity) -> Unit
) : RecyclerView.Adapter<BookmarkAdapter.BookmarkViewHolder>() {

    private val expandedTranslationIds = mutableSetOf<Int>()
    private val expandedTafsirIds = mutableSetOf<Int>()

    inner class BookmarkViewHolder(
        val binding: ItemAyahBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): BookmarkViewHolder {
        val binding = ItemAyahBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BookmarkViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: BookmarkViewHolder,
        position: Int
    ) {
        val ayah = ayahList[position]
        val binding = holder.binding

        binding.ayahNumberText.text =
            "আয়াত ${toBanglaNumber(ayah.ayahNumber)}"

        binding.arabicText.text = ayah.arabicText

        BanglaPronunciationImageLoader.clear(binding.banglaPronunciationImage)

        if (ayah.banglaPronunciation.isNotBlank()) {
            binding.banglaPronunciationImage.visibility = View.GONE
            binding.banglaPronunciationText.visibility = View.VISIBLE
            binding.banglaPronunciationText.text = ayah.banglaPronunciation
        } else {
            binding.banglaPronunciationImage.visibility = View.VISIBLE
            binding.banglaPronunciationText.visibility = View.VISIBLE

            BanglaPronunciationImageLoader.load(
                context = binding.root.context,
                imageView = binding.banglaPronunciationImage,
                statusText = binding.banglaPronunciationText,
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber
            )
        }

        binding.banglaTranslationText.text =
            ayah.banglaTranslation.ifBlank {
                "বাংলা অনুবাদ এখনো পাওয়া যায়নি।"
            }

        val isTranslationExpanded =
            expandedTranslationIds.contains(ayah.id)

        binding.banglaTranslationText.maxLines =
            if (isTranslationExpanded) Int.MAX_VALUE else 1

        binding.banglaTranslationText.ellipsize =
            if (isTranslationExpanded) {
                null
            } else {
                TextUtils.TruncateAt.END
            }

        binding.banglaTranslationText.setOnClickListener {
            if (expandedTranslationIds.contains(ayah.id)) {
                expandedTranslationIds.remove(ayah.id)
            } else {
                expandedTranslationIds.add(ayah.id)
            }

            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                notifyItemChanged(currentPosition)
            }
        }

        binding.banglaSummaryText.text =
            ayah.banglaSummary.ifBlank {
                "বাংলা তাফসির এখনো পাওয়া যায়নি।"
            }

        val isTafsirExpanded =
            expandedTafsirIds.contains(ayah.id)

        binding.banglaSummaryText.maxLines =
            if (isTafsirExpanded) Int.MAX_VALUE else 1

        binding.banglaSummaryText.ellipsize =
            if (isTafsirExpanded) {
                null
            } else {
                TextUtils.TruncateAt.END
            }

        binding.banglaSummaryText.setOnClickListener {
            if (expandedTafsirIds.contains(ayah.id)) {
                expandedTafsirIds.remove(ayah.id)
            } else {
                expandedTafsirIds.add(ayah.id)
            }

            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                notifyItemChanged(currentPosition)
            }
        }

        binding.bookmarkButton.setImageResource(
            android.R.drawable.btn_star_big_on
        )

        binding.bookmarkButton.contentDescription = "বুকমার্ক সরান"

        binding.bookmarkButton.setOnClickListener {
            onRemoveBookmark(ayah)
        }
    }

    override fun getItemCount(): Int = ayahList.size

    fun updateList(newList: List<AyahEntity>) {
        val validIds = newList.map { it.id }.toSet()

        expandedTranslationIds.retainAll(validIds)
        expandedTafsirIds.retainAll(validIds)

        ayahList = newList
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: BookmarkViewHolder) {
        super.onViewRecycled(holder)

        BanglaPronunciationImageLoader.clear(
            holder.binding.banglaPronunciationImage
        )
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