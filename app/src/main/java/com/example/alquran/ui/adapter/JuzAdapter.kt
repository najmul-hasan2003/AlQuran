package com.example.alquran.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.model.Juz
import com.example.alquran.databinding.ItemJuzBinding

class JuzAdapter(
    private var juzList: List<Juz>,
    private val onJuzClick: (Juz) -> Unit
) : RecyclerView.Adapter<JuzAdapter.JuzViewHolder>() {

    inner class JuzViewHolder(
        val binding: ItemJuzBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): JuzViewHolder {

        val binding = ItemJuzBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return JuzViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: JuzViewHolder,
        position: Int
    ) {

        val juz = juzList[position]

        holder.binding.apply {

            // Juz number in Bangla
            juzNumberText.text =
                toBanglaNumber(juz.juzNumber)

            // Bangla Juz name
            juzNameText.text = juz.banglaName

            // English Juz name
            juzEnglishNameText.text = juz.englishName

            // Open Juz details
            root.setOnClickListener {
                onJuzClick(juz)
            }

            // Accessibility description
            root.contentDescription =
                "${juz.banglaName}, পারা ${toBanglaNumber(juz.juzNumber)}"
        }
    }

    override fun getItemCount(): Int {
        return juzList.size
    }

    // Update filtered Juz list
    fun updateList(newList: List<Juz>) {

        juzList = newList
        notifyDataSetChanged()
    }

    // Convert English numbers to Bangla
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
