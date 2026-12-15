package com.example.alquran

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.alquran.databinding.ActivityDailyGoalBinding
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class DailyGoalActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDailyGoalBinding

    private val quranViewModel: QuranViewModel by viewModels()

    private val banglaNumberFormat =
        NumberFormat.getInstance(Locale("bn", "BD"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDailyGoalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupSaveButton()
        observeDailyGoal()
    }

    private fun setupToolbar() {
        binding.dailyGoalBackButton.setOnClickListener {
            finish()
        }
    }

    private fun setupSaveButton() {
        binding.saveDailyGoalButton.setOnClickListener {

            val targetCount = binding.dailyGoalInput.text
                .toString()
                .trim()
                .toIntOrNull()

            if (targetCount == null || targetCount <= 0) {
                binding.dailyGoalInput.error =
                    "সঠিক আয়াত সংখ্যা লিখুন"
                return@setOnClickListener
            }

            quranViewModel.saveDailyGoal(targetCount)

            binding.dailyGoalInput.text?.clear()

            Toast.makeText(
                this,
                "দৈনিক লক্ষ্য সংরক্ষণ করা হয়েছে",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun observeDailyGoal() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                quranViewModel.getTodayDailyGoal()
                    .collect { goal ->

                        if (goal == null) {
                            showEmptyGoal()
                        } else {
                            showGoalProgress(
                                target = goal.targetAyahCount,
                                completed = goal.completedAyahCount
                            )
                        }
                    }
            }
        }
    }

    private fun showEmptyGoal() {
        binding.dailyGoalTargetText.text = "লক্ষ্য নির্ধারণ করুন"
        binding.dailyGoalCompletedText.text = "পড়া হয়েছে: ০ আয়াত"
        binding.dailyGoalProgressBar.setProgressCompat(0, true)
        binding.dailyGoalPercentageText.text = "০% সম্পন্ন"
        binding.dailyGoalRemainingText.text =
            "আজকের জন্য এখনো কোনো লক্ষ্য নির্ধারণ করা হয়নি"

        binding.dailyGoalSuccessText.visibility = View.GONE
    }

    private fun showGoalProgress(
        target: Int,
        completed: Int
    ) {
        val safeCompleted = completed.coerceAtLeast(0)
        val percentage = (
                safeCompleted.toFloat() / target * 100
                ).toInt().coerceIn(0, 100)

        val remaining = (target - safeCompleted).coerceAtLeast(0)

        binding.dailyGoalTargetText.text =
            "${formatNumber(target)} আয়াত"

        binding.dailyGoalCompletedText.text =
            "পড়া হয়েছে: ${formatNumber(safeCompleted)} আয়াত"

        binding.dailyGoalProgressBar.setProgressCompat(
            percentage,
            true
        )

        binding.dailyGoalPercentageText.text =
            "${formatNumber(percentage)}% সম্পন্ন"

        binding.dailyGoalRemainingText.text =
            if (remaining > 0) {
                "বাকি: ${formatNumber(remaining)} আয়াত"
            } else {
                "আজকের লক্ষ্য সম্পূর্ণ হয়েছে"
            }

        binding.dailyGoalSuccessText.visibility =
            if (safeCompleted >= target) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    private fun formatNumber(number: Int): String {
        return banglaNumberFormat.format(number)
    }
}