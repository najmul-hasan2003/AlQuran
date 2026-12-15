package com.example.alquran.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.model.Surah
import com.example.alquran.databinding.ItemSurahBinding

class SurahAdapter(
    private var surahList: List<Surah>,
    private val onSurahClick: (Surah) -> Unit
) : RecyclerView.Adapter<SurahAdapter.SurahViewHolder>() {

    inner class SurahViewHolder(
        val binding: ItemSurahBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): SurahViewHolder {

        val binding = ItemSurahBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return SurahViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: SurahViewHolder,
        position: Int
    ) {
        val surah = surahList[position]

        holder.binding.apply {

            surahNumberText.text =
                toBanglaNumber(surah.surahNumber)

            surahNameText.text =
                surah.banglaName

            surahEnglishNameText.text =
                surah.englishName

            root.setOnClickListener {
                onSurahClick(surah)
            }
        }
    }

    override fun getItemCount(): Int {
        return surahList.size
    }

    fun updateList(newList: List<Surah>) {
        surahList = newList
        notifyDataSetChanged()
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
