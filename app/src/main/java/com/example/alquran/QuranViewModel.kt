package com.example.alquran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alquran.data.database.QuranDatabase
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.database.entity.BookmarkEntity
import com.example.alquran.data.database.entity.BookmarkCollectionEntity
import com.example.alquran.data.database.entity.DailyGoalEntity
import com.example.alquran.data.database.entity.LastReadEntity
import com.example.alquran.data.repository.BookmarkRepository
import com.example.alquran.data.repository.BookmarkCollectionRepository
import com.example.alquran.data.repository.DailyGoalRepository
import com.example.alquran.data.repository.LastReadRepository
import com.example.alquran.data.repository.QuranRepository
import com.example.alquran.data.repository.QuranTranslationRepository
import com.example.alquran.data.repository.QuranTafsirRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class QuranViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database =
        QuranDatabase.getDatabase(application)

    private val ayahDao = database.ayahDao()

    private val quranRepository = QuranRepository(
        application.applicationContext,
        ayahDao
    )

    private val translationRepository =
        QuranTranslationRepository(ayahDao)

    private val tafsirRepository =
        QuranTafsirRepository(ayahDao)

    private val bookmarkRepository =
        BookmarkRepository(database.bookmarkDao())

    private val bookmarkCollectionRepository =
        BookmarkCollectionRepository(database.bookmarkCollectionDao())

    private val lastReadRepository =
        LastReadRepository(database.lastReadDao())

    private val dailyGoalRepository =
        DailyGoalRepository(database.dailyGoalDao())

    private val _initializationState =
        MutableStateFlow<InitializationState>(
            InitializationState.Loading
        )

    val initializationState: StateFlow<InitializationState> =
        _initializationState.asStateFlow()

    private val _translationState =
        MutableStateFlow<TranslationState>(
            TranslationState.NotStarted
        )

    val translationState: StateFlow<TranslationState> =
        _translationState.asStateFlow()

    private val _tafsirState =
        MutableStateFlow<TafsirState>(
            TafsirState.NotStarted
        )

    val tafsirState: StateFlow<TafsirState> =
        _tafsirState.asStateFlow()

    init {
        initializeOfflineData()
    }

    private fun initializeOfflineData() {

        viewModelScope.launch {

            _initializationState.value =
                InitializationState.Loading

            try {

                quranRepository.initializeOfflineData()

                _initializationState.value =
                    InitializationState.Success

                importAllBanglaContent()

            } catch (exception: Exception) {

                _initializationState.value =
                    InitializationState.Error(
                        exception.message
                            ?: "কুরআনের তথ্য লোড করা সম্ভব হয়নি"
                    )
            }
        }
    }

    fun retryInitialization() {

        if (
            _initializationState.value ==
            InitializationState.Loading
        ) {
            return
        }

        initializeOfflineData()
    }

    private fun importAllBanglaContent() {

        viewModelScope.launch {
            performTranslationImport()
            performTafsirImport()
        }
    }

    fun importBanglaTranslations() {

        if (
            _initializationState.value !=
            InitializationState.Success
        ) {
            return
        }

        if (
            _translationState.value ==
            TranslationState.Downloading
        ) {
            return
        }

        viewModelScope.launch {
            performTranslationImport()
        }
    }

    private suspend fun performTranslationImport() {

        try {

            val existingCount =
                ayahDao.getBanglaTranslationCount()

            if (existingCount == 6236) {

                _translationState.value =
                    TranslationState.Success(
                        translatedCount = existingCount
                    )

                return
            }

            _translationState.value =
                TranslationState.Downloading

            val importedCount =
                translationRepository.importAllTranslations()

            _translationState.value =
                TranslationState.Success(
                    translatedCount = importedCount
                )

        } catch (exception: Exception) {

            _translationState.value =
                TranslationState.Error(
                    exception.message
                        ?: "বাংলা অনুবাদ সংগ্রহ করা সম্ভব হয়নি"
                )
        }
    }

    fun retryTranslationImport() {
        importBanglaTranslations()
    }

    fun importBanglaTafsir() {

        if (
            _initializationState.value !=
            InitializationState.Success
        ) {
            return
        }

        if (
            _tafsirState.value ==
            TafsirState.Downloading
        ) {
            return
        }

        viewModelScope.launch {
            performTafsirImport()
        }
    }

    private suspend fun performTafsirImport() {

        try {

            val existingCount =
                ayahDao.getBanglaSummaryCount()

            if (existingCount == 6236) {

                _tafsirState.value =
                    TafsirState.Success(
                        tafsirCount = existingCount
                    )

                return
            }

            _tafsirState.value =
                TafsirState.Downloading

            val importedCount =
                tafsirRepository.importAllTafsir()

            _tafsirState.value =
                TafsirState.Success(
                    tafsirCount = importedCount
                )

        } catch (exception: Exception) {

            _tafsirState.value =
                TafsirState.Error(
                    exception.message
                        ?: "বাংলা তাফসির সংগ্রহ করা সম্ভব হয়নি"
                )
        }
    }

    fun retryTafsirImport() {
        importBanglaTafsir()
    }

    // Quran functions

    fun getAyahsByJuz(
        juzNumber: Int
    ): Flow<List<AyahEntity>> {
        return quranRepository.getAyahsByJuz(juzNumber)
    }

    fun getAyahsBySurah(
        surahNumber: Int
    ): Flow<List<AyahEntity>> {
        return quranRepository.getAyahsBySurah(surahNumber)
    }

    fun searchAyahs(
        query: String
    ): Flow<List<AyahEntity>> {
        return quranRepository.searchAyahs(query)
    }

    fun searchAyahsAdvanced(
        query: String,
        category: String,
        juzNumber: Int,
        surahNumber: Int
    ): Flow<List<AyahEntity>> {
        return quranRepository.searchAyahsAdvanced(
            query = query,
            category = category,
            juzNumber = juzNumber,
            surahNumber = surahNumber
        )
    }

    fun getAllAyahs(): Flow<List<AyahEntity>> {
        return quranRepository.getAllAyahs()
    }

    suspend fun getAyahById(
        ayahId: Int
    ): AyahEntity? {
        return quranRepository.getAyahById(ayahId)
    }

    // Bookmark functions

    fun addBookmark(ayahId: Int) {

        viewModelScope.launch {
            bookmarkRepository.addBookmark(ayahId)
        }
    }

    fun removeBookmark(ayahId: Int) {

        viewModelScope.launch {
            bookmarkRepository.removeBookmark(ayahId)
        }
    }

    fun getAllBookmarks(): Flow<List<BookmarkEntity>> {
        return bookmarkRepository.getAllBookmarks()
    }

    fun isBookmarked(ayahId: Int): Flow<Boolean> {
        return bookmarkRepository.isBookmarked(ayahId)
    }

    fun getBookmarkedAyahs(): Flow<List<AyahEntity>> {
        return bookmarkRepository.getBookmarkedAyahs()
    }

    // Bookmark Collection functions

    fun getAllBookmarkCollections():
            Flow<List<BookmarkCollectionEntity>> {

        return bookmarkCollectionRepository.getAllCollections()
    }

    fun createBookmarkCollection(name: String) {

        viewModelScope.launch {

            try {
                bookmarkCollectionRepository.createCollection(name)
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    fun renameBookmarkCollection(
        collectionId: Int,
        newName: String
    ) {

        viewModelScope.launch {

            try {
                bookmarkCollectionRepository.renameCollection(
                    collectionId,
                    newName
                )
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    fun deleteBookmarkCollection(collectionId: Int) {

        viewModelScope.launch {

            try {
                bookmarkCollectionRepository.deleteCollection(
                    collectionId
                )
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    fun addAyahToBookmarkCollection(
        collectionId: Int,
        ayahId: Int
    ) {

        viewModelScope.launch {

            try {
                bookmarkCollectionRepository.addAyahToCollection(
                    collectionId,
                    ayahId
                )
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    fun removeAyahFromBookmarkCollection(
        collectionId: Int,
        ayahId: Int
    ) {

        viewModelScope.launch {

            try {
                bookmarkCollectionRepository.removeAyahFromCollection(
                    collectionId,
                    ayahId
                )
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    fun getBookmarkCollectionAyahs(
        collectionId: Int
    ): Flow<List<AyahEntity>> {

        return bookmarkCollectionRepository.getCollectionAyahs(
            collectionId
        )
    }

    fun getBookmarkCollectionAyahCount(
        collectionId: Int
    ): Flow<Int> {

        return bookmarkCollectionRepository.getCollectionAyahCount(
            collectionId
        )
    }

    // Last Read functions

    fun saveLastRead(
        ayahId: Int,
        surahNumber: Int,
        ayahNumber: Int
    ) {

        viewModelScope.launch {

            lastReadRepository.saveLastRead(
                ayahId = ayahId,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber
            )
        }
    }

    fun getLastRead(): Flow<LastReadEntity?> {
        return lastReadRepository.getLastRead()
    }

    fun clearLastRead() {

        viewModelScope.launch {
            lastReadRepository.clearLastRead()
        }
    }

    // Daily Quran Goal functions

    fun getTodayDailyGoal(): Flow<DailyGoalEntity?> {
        return dailyGoalRepository.getTodayGoal()
    }

    fun getAllDailyGoals(): Flow<List<DailyGoalEntity>> {
        return dailyGoalRepository.getAllDailyGoals()
    }

    fun saveDailyGoal(targetAyahCount: Int) {

        viewModelScope.launch {

            try {
                dailyGoalRepository.saveDailyGoal(targetAyahCount)
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    fun updateDailyGoalProgress(completedAyahCount: Int) {

        viewModelScope.launch {

            try {
                dailyGoalRepository.updateCompletedCount(
                    completedAyahCount
                )
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    fun deleteTodayDailyGoal() {

        viewModelScope.launch {

            try {
                dailyGoalRepository.deleteTodayGoal()
            } catch (exception: Exception) {
                exception.printStackTrace()
            }
        }
    }

    sealed class InitializationState {

        data object Loading : InitializationState()

        data object Success : InitializationState()

        data class Error(
            val message: String
        ) : InitializationState()
    }

    sealed class TranslationState {

        data object NotStarted : TranslationState()

        data object Downloading : TranslationState()

        data class Success(
            val translatedCount: Int
        ) : TranslationState()

        data class Error(
            val message: String
        ) : TranslationState()
    }

    sealed class TafsirState {

        data object NotStarted : TafsirState()

        data object Downloading : TafsirState()

        data class Success(
            val tafsirCount: Int
        ) : TafsirState()

        data class Error(
            val message: String
        ) : TafsirState()
    }
}