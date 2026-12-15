package com.example.alquran.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.databinding.ItemSearchResultBinding

class SearchResultAdapter(
    private var ayahList: List<AyahEntity>,
    private val onAyahClick: (AyahEntity) -> Unit
) : RecyclerView.Adapter<SearchResultAdapter.SearchResultViewHolder>() {

    inner class SearchResultViewHolder(
        val binding: ItemSearchResultBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): SearchResultViewHolder {
        val binding = ItemSearchResultBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SearchResultViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: SearchResultViewHolder,
        position: Int
    ) {
        val ayah = ayahList[position]
        val binding = holder.binding

        binding.searchResultReference.text =
            "সূরা ${toBanglaNumber(ayah.surahNumber)} • আয়াত ${toBanglaNumber(ayah.ayahNumber)} • পারা ${toBanglaNumber(ayah.juzNumber)}"

        binding.searchResultArabic.text = ayah.arabicText

        binding.searchResultPronunciation.text =
            ayah.banglaPronunciation.ifBlank {
                "বাংলা উচ্চারণ এখনো পাওয়া যায়নি।"
            }

        binding.searchResultTranslation.text =
            ayah.banglaTranslation.ifBlank {
                "বাংলা অনুবাদ এখনো পাওয়া যায়নি।"
            }

        binding.searchResultTafsir.text =
            ayah.banglaSummary.ifBlank {
                "বাংলা তাফসির এখনো পাওয়া যায়নি।"
            }

        binding.root.setOnClickListener {
            onAyahClick(ayah)
        }
    }

    override fun getItemCount(): Int = ayahList.size

    fun updateList(newList: List<AyahEntity>) {
        ayahList = newList
        notifyDataSetChanged()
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