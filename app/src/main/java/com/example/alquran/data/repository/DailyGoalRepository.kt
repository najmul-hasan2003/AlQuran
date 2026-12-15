package com.example.alquran.data.repository

import com.example.alquran.data.database.dao.DailyGoalDao
import com.example.alquran.data.database.entity.DailyGoalEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyGoalRepository(
    private val dailyGoalDao: DailyGoalDao
) {

    private fun getTodayDate(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).format(Date())
    }

    fun getTodayGoal(): Flow<DailyGoalEntity?> {
        return dailyGoalDao.getDailyGoal(getTodayDate())
    }

    fun getAllDailyGoals(): Flow<List<DailyGoalEntity>> {
        return dailyGoalDao.getAllDailyGoals()
    }

    suspend fun saveDailyGoal(targetCount: Int) {
        require(targetCount > 0) {
            "Daily goal must be greater than zero"
        }

        val today = getTodayDate()
        val existingGoal = dailyGoalDao.getDailyGoal(today).first()

        if (existingGoal == null) {
            dailyGoalDao.saveDailyGoal(
                DailyGoalEntity(
                    date = today,
                    targetAyahCount = targetCount
                )
            )
        } else {
            dailyGoalDao.updateTarget(
                date = today,
                targetCount = targetCount
            )
        }
    }

    suspend fun updateCompletedCount(completedCount: Int) {
        require(completedCount >= 0) {
            "Completed count cannot be negative"
        }

        dailyGoalDao.updateCompletedCount(
            date = getTodayDate(),
            completedCount = completedCount
        )
    }

    suspend fun deleteTodayGoal() {
        dailyGoalDao.deleteDailyGoal(getTodayDate())
    }
}