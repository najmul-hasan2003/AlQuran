package com.example.alquran

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.alquran.databinding.ActivityDigitalTasbihBinding

class DigitalTasbihActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDigitalTasbihBinding

    private val preferences by lazy {
        getSharedPreferences("DIGITAL_TASBIH_SETTINGS", MODE_PRIVATE)
    }

    private var tasbihCount = 0
    private var tasbihGoal = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDigitalTasbihBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadTasbihData()
        setupClickListeners()
        updateTasbihUI()
    }

    private fun loadTasbihData() {
        tasbihCount = preferences.getInt("count", 0)
        tasbihGoal = preferences.getInt("goal", 100)
    }

    private fun setupClickListeners() {

        binding.backButton.setOnClickListener {
            finish()
        }

        binding.countButton.setOnClickListener {
            tasbihCount++

            saveTasbihData()
            updateTasbihUI()

            if (tasbihCount == tasbihGoal) {
                Toast.makeText(
                    this,
                    "আলহামদুলিল্লাহ! আপনার লক্ষ্য পূর্ণ হয়েছে।",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        binding.setGoalButton.setOnClickListener {
            setTasbihGoal()
        }

        binding.resetButton.setOnClickListener {
            resetTasbihCount()
        }
    }

    private fun setTasbihGoal() {

        val goalText = binding.goalEditText.text.toString().trim()
        val newGoal = goalText.toIntOrNull()

        if (newGoal == null || newGoal <= 0) {
            binding.goalEditText.error = "সঠিক লক্ষ্য লিখুন"
            return
        }

        tasbihGoal = newGoal

        saveTasbihData()
        updateTasbihUI()

        binding.goalEditText.text?.clear()

        Toast.makeText(
            this,
            "তাসবিহের লক্ষ্য নির্ধারণ করা হয়েছে",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun resetTasbihCount() {

        tasbihCount = 0

        saveTasbihData()
        updateTasbihUI()

        Toast.makeText(
            this,
            "তাসবিহ কাউন্ট রিসেট হয়েছে",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateTasbihUI() {

        binding.tasbihCountText.text = toBanglaNumber(tasbihCount)

        binding.tasbihGoalText.text =
            "লক্ষ্য: ${toBanglaNumber(tasbihGoal)}"

        val remaining = (tasbihGoal - tasbihCount).coerceAtLeast(0)

        binding.tasbihRemainingText.text =
            "বাকি: ${toBanglaNumber(remaining)}"

        binding.countButton.text =
            if (tasbihCount >= tasbihGoal) {
                "লক্ষ্য পূর্ণ হয়েছে"
            } else {
                "তাসবিহ গণনা করুন"
            }
    }

    private fun saveTasbihData() {

        preferences.edit()
            .putInt("count", tasbihCount)
            .putInt("goal", tasbihGoal)
            .apply()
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