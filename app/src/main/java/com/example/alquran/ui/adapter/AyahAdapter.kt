package com.example.alquran.ui.adapter

import android.content.Context
import android.text.TextUtils
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.databinding.ItemAyahBinding
import com.example.alquran.utils.BanglaPronunciationImageLoader

class AyahAdapter(
    private var ayahList: List<AyahEntity>,
    private val onBookmarkClick: (AyahEntity, Boolean) -> Unit,
    private val onAudioClick: ((AyahEntity) -> Unit)? = null,
    private val onCollectionClick: ((AyahEntity) -> Unit)? = null
) : RecyclerView.Adapter<AyahAdapter.AyahViewHolder>() {

    private var bookmarkedIds: Set<Int> = emptySet()

    private val expandedTranslationIds = mutableSetOf<Int>()
    private val expandedTafsirIds = mutableSetOf<Int>()

    companion object {
        private const val PREFS_NAME = "QURAN_SETTINGS"

        private const val KEY_ARABIC_FONT_SIZE = "arabic_font_size"
        private const val KEY_PRONUNCIATION_FONT_SIZE = "pronunciation_font_size"
        private const val KEY_TRANSLATION_FONT_SIZE = "translation_font_size"
        private const val KEY_TAFSIR_FONT_SIZE = "tafsir_font_size"

        private const val KEY_SHOW_PRONUNCIATION = "show_pronunciation"
        private const val KEY_SHOW_TRANSLATION = "show_translation"
        private const val KEY_SHOW_TAFSIR = "show_tafsir"
    }

    inner class AyahViewHolder(
        val binding: ItemAyahBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): AyahViewHolder {

        val binding = ItemAyahBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return AyahViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: AyahViewHolder,
        position: Int
    ) {
        val ayah = ayahList[position]
        val binding = holder.binding
        val context = binding.root.context

        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        // Reading font sizes
        val arabicSize = preferences.getInt(
            KEY_ARABIC_FONT_SIZE,
            30
        )

        val pronunciationSize = preferences.getInt(
            KEY_PRONUNCIATION_FONT_SIZE,
            16
        )

        val translationSize = preferences.getInt(
            KEY_TRANSLATION_FONT_SIZE,
            16
        )

        val tafsirSize = preferences.getInt(
            KEY_TAFSIR_FONT_SIZE,
            16
        )

        // Visibility settings
        val showPronunciation = preferences.getBoolean(
            KEY_SHOW_PRONUNCIATION,
            true
        )

        val showTranslation = preferences.getBoolean(
            KEY_SHOW_TRANSLATION,
            true
        )

        val showTafsir = preferences.getBoolean(
            KEY_SHOW_TAFSIR,
            true
        )

        // Apply font sizes
        binding.arabicText.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            arabicSize.toFloat()
        )

        binding.banglaPronunciationText.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            pronunciationSize.toFloat()
        )

        binding.banglaTranslationText.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            translationSize.toFloat()
        )

        binding.banglaSummaryText.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            tafsirSize.toFloat()
        )

        // Ayah number
        binding.ayahNumberText.text =
            "আয়াত ${toBanglaNumber(ayah.ayahNumber)}"

        // Arabic text
        binding.arabicText.text = ayah.arabicText

        // Pronunciation
        BanglaPronunciationImageLoader.clear(
            binding.banglaPronunciationImage
        )

        if (showPronunciation) {

            if (ayah.banglaPronunciation.isNotBlank()) {

                binding.banglaPronunciationImage.visibility = View.GONE
                binding.banglaPronunciationText.visibility = View.VISIBLE

                binding.banglaPronunciationText.text =
                    ayah.banglaPronunciation

            } else {

                binding.banglaPronunciationImage.visibility = View.VISIBLE
                binding.banglaPronunciationText.visibility = View.VISIBLE

                BanglaPronunciationImageLoader.load(
                    context = context,
                    imageView = binding.banglaPronunciationImage,
                    statusText = binding.banglaPronunciationText,
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber
                )
            }

        } else {

            binding.banglaPronunciationImage.visibility = View.GONE
            binding.banglaPronunciationText.visibility = View.GONE
        }

        // Audio button
        binding.ayahPlayButton.visibility =
            if (onAudioClick != null) View.VISIBLE else View.GONE

        binding.ayahPlayButton.setOnClickListener {
            onAudioClick?.invoke(ayah)
        }

        // Collection button
        binding.ayahCollectionButton.visibility =
            if (onCollectionClick != null) View.VISIBLE else View.GONE

        binding.ayahCollectionButton.setOnClickListener {
            onCollectionClick?.invoke(ayah)
        }

        // Translation
        if (showTranslation) {

            binding.banglaTranslationText.visibility = View.VISIBLE

            val translation = if (ayah.banglaTranslation.isNotBlank()) {
                ayah.banglaTranslation
            } else {
                "বাংলা অনুবাদ এখনো পাওয়া যায়নি।"
            }

            binding.banglaTranslationText.text = translation

            val isTranslationExpanded =
                expandedTranslationIds.contains(ayah.id)

            binding.banglaTranslationText.maxLines =
                if (isTranslationExpanded) Int.MAX_VALUE else 1

            binding.banglaTranslationText.ellipsize =
                if (isTranslationExpanded) null
                else TextUtils.TruncateAt.END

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

        } else {

            binding.banglaTranslationText.visibility = View.GONE
            binding.banglaTranslationText.setOnClickListener(null)
        }

        // Tafsir
        if (showTafsir) {

            binding.banglaSummaryText.visibility = View.VISIBLE

            val tafsir = if (ayah.banglaSummary.isNotBlank()) {
                ayah.banglaSummary
            } else {
                "বাংলা তাফসির এখনো পাওয়া যায়নি।"
            }

            binding.banglaSummaryText.text = tafsir

            val isTafsirExpanded =
                expandedTafsirIds.contains(ayah.id)

            binding.banglaSummaryText.maxLines =
                if (isTafsirExpanded) Int.MAX_VALUE else 1

            binding.banglaSummaryText.ellipsize =
                if (isTafsirExpanded) null
                else TextUtils.TruncateAt.END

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

        } else {

            binding.banglaSummaryText.visibility = View.GONE
            binding.banglaSummaryText.setOnClickListener(null)
        }

        // Bookmark
        val isBookmarked = bookmarkedIds.contains(ayah.id)

        binding.bookmarkButton.setImageResource(
            if (isBookmarked) {
                android.R.drawable.btn_star_big_on
            } else {
                android.R.drawable.btn_star_big_off
            }
        )

        binding.bookmarkButton.contentDescription =
            if (isBookmarked) {
                "Bookmark সরান"
            } else {
                "আয়াত বুকমার্ক করুন"
            }

        binding.bookmarkButton.setOnClickListener {
            val newBookmarkState = !bookmarkedIds.contains(ayah.id)
            onBookmarkClick(ayah, newBookmarkState)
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

    fun updateBookmarks(newBookmarkedIds: Set<Int>) {
        bookmarkedIds = newBookmarkedIds
        notifyDataSetChanged()
    }

    fun getAyahAt(position: Int): AyahEntity? {
        return ayahList.getOrNull(position)
    }

    override fun onViewRecycled(holder: AyahViewHolder) {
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

            if (index >= 0) {
                banglaNumbers[index]
            } else {
                digit
            }

        }.joinToString("")
    }
}
