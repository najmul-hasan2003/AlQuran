package com.example.alquran

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.databinding.ActivityJuzDetailBinding
import com.example.alquran.ui.adapter.AyahAdapter
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JuzDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityJuzDetailBinding
    private lateinit var ayahAdapter: AyahAdapter

    private val quranViewModel: QuranViewModel by viewModels()
    private val progressViewModel: ReadingProgressViewModel by viewModels()

    private var juzNumber = 1
    private var juzName = ""
    private var surahNumber = -1
    private var surahName = ""
    private var isSurahMode = false
    private var lastSavedAyahId = -1
    private var isRestoringPosition = false
    private var pendingRestoreAyahId = -1
    private var isInitializationSuccessful = false
    private var hasReceivedAyahData = false
    private var currentAyahs: List<AyahEntity> = emptyList()

    private var hasShownTranslationSuccessToast = false
    private var hasShownTafsirSuccessToast = false

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var repeatCurrentAyah = false
    private var pendingPlayAyah: AyahEntity? = null

    private var currentReadingTextSize = DEFAULT_ARABIC_TEXT_SIZE
    private var isReadingModeEnabled = false

    private var previousHeaderVisibility = View.VISIBLE
    private var previousHeadingVisibility = View.VISIBLE
    private var previousToolbarVisibility = View.VISIBLE
    private var previousTranslationStatusVisibility = View.GONE
    private var previousTafsirStatusVisibility = View.GONE
    private var previousProgressVisibility = View.VISIBLE

    private val readingPreferences by lazy {
        getSharedPreferences(READING_PREFERENCES, Context.MODE_PRIVATE)
    }

    private val dailyGoalPreferences by lazy {
        getSharedPreferences(DAILY_GOAL_READING_PREFERENCES, Context.MODE_PRIVATE)
    }

    private val dailyGoalMutex = Mutex()

    private val progressScopeType: String
        get() = if (isSurahMode) {
            ReadingProgressViewModel.SCOPE_SURAH
        } else {
            ReadingProgressViewModel.SCOPE_JUZ
        }

    private val progressScopeNumber: Int
        get() = if (isSurahMode) surahNumber else juzNumber

    private val playerListener = object : Player.Listener {

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlayPauseButton(isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updateAudioProgress()

            if (playbackState == Player.STATE_READY) {
                binding.audioPlayerCard.visibility = View.VISIBLE
                binding.audioDuration.text =
                    formatDuration(mediaController?.duration ?: 0L)
            }

            if (playbackState == Player.STATE_ENDED) {
                updatePlayPauseButton(false)
            }
        }

        override fun onMediaItemTransition(
            mediaItem: MediaItem?,
            reason: Int
        ) {
            updateCurrentAudioInfo()
        }

        override fun onPlayerError(error: PlaybackException) {
            updatePlayPauseButton(false)

            Toast.makeText(
                this@JuzDetailActivity,
                "অডিও চালানো যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityJuzDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        surahNumber = intent.getIntExtra(EXTRA_SURAH_NUMBER, -1)
        surahName = intent.getStringExtra(EXTRA_SURAH_NAME) ?: ""
        isSurahMode = surahNumber in 1..114

        if (!isSurahMode) {
            juzNumber = intent.getIntExtra(EXTRA_JUZ_NUMBER, 1)
            juzName = intent.getStringExtra(EXTRA_JUZ_NAME) ?: "প্রথম পারা"
        }

        pendingRestoreAyahId =
            intent.getIntExtra(EXTRA_LAST_READ_AYAH_ID, -1)

        isRestoringPosition = pendingRestoreAyahId != -1

        setupHeader()
        setupRecyclerView()
        setupReadingMode()
        setupProgressTracker()
        setupTranslationRetry()
        setupTafsirRetry()
        setupAudioControls()
        connectAudioService()

        observeInitialization()
        observeAyahs()
        observeBookmarks()
        observeTranslationState()
        observeTafsirState()
    }

    private fun connectAudioService() {
        val sessionToken = SessionToken(
            this,
            ComponentName(this, QuranAudioService::class.java)
        )

        controllerFuture = MediaController.Builder(
            this,
            sessionToken
        ).buildAsync()

        controllerFuture?.addListener(
            {
                try {
                    mediaController = controllerFuture?.get()
                    mediaController?.addListener(playerListener)

                    pendingPlayAyah?.let { ayah ->
                        pendingPlayAyah = null
                        playAyah(ayah)
                    }

                } catch (exception: Exception) {
                    Toast.makeText(
                        this,
                        "অডিও সার্ভিস চালু করা যায়নি।",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

    private fun setupHeader() {
        if (isSurahMode) {
            binding.detailJuzName.text = surahName
            binding.detailJuzSubtitle.text =
                "সূরা ${toBanglaNumber(surahNumber)}"
        } else {
            binding.detailJuzName.text = juzName
            binding.detailJuzSubtitle.text =
                "আল-কুরআনের ${toBanglaNumber(juzNumber)} নম্বর পারা"
        }
    }

    private fun setupRecyclerView() {

        ayahAdapter = AyahAdapter(
            emptyList(),

            { ayah, shouldBookmark ->
                handleBookmarkClick(ayah, shouldBookmark)
            },

            { ayah ->
                playAyah(ayah)
            },

            { ayah ->
                showAddToCollectionDialog(ayah)
            }
        )

        binding.ayahRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@JuzDetailActivity)
            adapter = ayahAdapter
            setHasFixedSize(false)

            addOnScrollListener(object : RecyclerView.OnScrollListener() {

                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int
                ) {
                    super.onScrolled(recyclerView, dx, dy)

                    applyReadingTextSizeToVisibleAyahs()

                    if (!isInitializationSuccessful || isRestoringPosition) return

                    val manager =
                        recyclerView.layoutManager as? LinearLayoutManager
                            ?: return

                    val position = manager.findFirstVisibleItemPosition()
                    if (position == RecyclerView.NO_POSITION) return

                    val ayah = ayahAdapter.getAyahAt(position) ?: return

                    saveLastRead(ayah)
                    saveReadingProgress(ayah)
                    trackDailyGoalAyah(ayah)
                }
            })
        }
    }

    // Daily Quran Goal

    private fun trackDailyGoalAyah(ayah: AyahEntity) {
        lifecycleScope.launch {

            dailyGoalMutex.withLock {

                try {
                    val todayGoal = quranViewModel
                        .getTodayDailyGoal()
                        .first()

                    // লক্ষ্য নির্ধারণ করা না থাকলে গণনা হবে না।
                    if (todayGoal == null) return@withLock

                    val today = SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                    ).format(Date())

                    val preferenceKey = "${DAILY_READ_AYAH_KEY}_$today"

                    val savedIds = dailyGoalPreferences
                        .getStringSet(preferenceKey, emptySet())
                        ?.toMutableSet()
                        ?: mutableSetOf()

                    val ayahId = ayah.id.toString()

                    // একই আয়াত দ্বিতীয়বার গণনা হবে না।
                    if (savedIds.add(ayahId)) {

                        dailyGoalPreferences.edit()
                            .putStringSet(
                                preferenceKey,
                                savedIds.toSet()
                            )
                            .apply()

                        quranViewModel.updateDailyGoalProgress(
                            savedIds.size
                        )
                    }

                } catch (exception: Exception) {
                    exception.printStackTrace()
                }
            }
        }
    }

    // Smart Bookmark Collections

    private fun showAddToCollectionDialog(ayah: AyahEntity) {

        lifecycleScope.launch {

            try {
                val collections = quranViewModel
                    .getAllBookmarkCollections()
                    .first()

                if (collections.isEmpty()) {
                    Toast.makeText(
                        this@JuzDetailActivity,
                        "প্রথমে Bookmarks স্ক্রিন থেকে একটি Collection তৈরি করুন।",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                val collectionNames = collections.map {
                    it.name
                }.toTypedArray()

                AlertDialog.Builder(this@JuzDetailActivity)
                    .setTitle("Collection নির্বাচন করুন")
                    .setItems(collectionNames) { _, selectedPosition ->

                        val selectedCollection =
                            collections[selectedPosition]

                        quranViewModel.addAyahToBookmarkCollection(
                            selectedCollection.id,
                            ayah.id
                        )

                        Toast.makeText(
                            this@JuzDetailActivity,
                            "আয়াতটি '${selectedCollection.name}' Collection-এ যোগ করা হয়েছে।",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .setNegativeButton("বাতিল", null)
                    .show()

            } catch (exception: Exception) {

                Toast.makeText(
                    this@JuzDetailActivity,
                    "Collection লোড করা যায়নি। আবার চেষ্টা করুন।",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun setupReadingMode() {
        currentReadingTextSize = readingPreferences.getFloat(
            KEY_READING_TEXT_SIZE,
            DEFAULT_ARABIC_TEXT_SIZE
        ).coerceIn(MIN_ARABIC_TEXT_SIZE, MAX_ARABIC_TEXT_SIZE)

        updateReadingTextSizeLabel()

        binding.decreaseTextButton.setOnClickListener {
            changeReadingTextSize(-TEXT_SIZE_STEP)
        }

        binding.increaseTextButton.setOnClickListener {
            changeReadingTextSize(TEXT_SIZE_STEP)
        }

        binding.readingModeButton.setOnClickListener {
            toggleReadingMode()
        }

        binding.ayahRecyclerView.post {
            applyReadingTextSizeToVisibleAyahs()
        }
    }

    private fun setupProgressTracker() {
        observeReadingProgress()
    }

    private fun observeReadingProgress() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                progressViewModel.getProgress(
                    progressScopeType,
                    progressScopeNumber
                ).collectLatest { progress ->

                    if (progress == null) {
                        updateProgressUI(0, currentAyahs.size)
                    } else {
                        updateProgressUI(
                            progress.readAyahCount,
                            progress.totalAyahCount
                        )
                    }
                }
            }
        }
    }

    private fun saveReadingProgress(ayah: AyahEntity) {
        if (currentAyahs.isEmpty()) return

        val position = currentAyahs.indexOfFirst {
            it.id == ayah.id
        }

        if (position == -1) return

        val readCount = position + 1
        val totalCount = currentAyahs.size

        progressViewModel.saveProgress(
            scopeType = progressScopeType,
            scopeNumber = progressScopeNumber,
            lastAyahId = ayah.id,
            readAyahCount = readCount,
            totalAyahCount = totalCount
        )
    }

    private fun updateProgressUI(
        readCount: Int,
        totalCount: Int
    ) {
        val safeTotal = totalCount.coerceAtLeast(0)
        val safeRead = readCount.coerceIn(0, safeTotal)
        val remaining = safeTotal - safeRead

        val percentage = if (safeTotal > 0) {
            (safeRead * 100) / safeTotal
        } else {
            0
        }

        binding.readingProgressBar.max = 100
        binding.readingProgressBar.progress = percentage

        binding.readingProgressPercentage.text =
            "${toBanglaNumber(percentage)}%"

        binding.readingProgressCount.text =
            "পড়া হয়েছে: ${toBanglaNumber(safeRead)} / ${toBanglaNumber(safeTotal)} আয়াত"

        binding.readingProgressRemaining.text =
            "বাকি: ${toBanglaNumber(remaining)}"
    }

    private fun changeReadingTextSize(change: Float) {
        currentReadingTextSize = (
                currentReadingTextSize + change
                ).coerceIn(
                MIN_ARABIC_TEXT_SIZE,
                MAX_ARABIC_TEXT_SIZE
            )

        readingPreferences.edit()
            .putFloat(KEY_READING_TEXT_SIZE, currentReadingTextSize)
            .apply()

        updateReadingTextSizeLabel()
        applyReadingTextSizeToVisibleAyahs()
    }

    private fun updateReadingTextSizeLabel() {
        binding.readingTextSizeLabel.text =
            toBanglaNumber(currentReadingTextSize.toInt())
    }

    private fun applyReadingTextSizeToVisibleAyahs() {
        val difference = currentReadingTextSize - DEFAULT_ARABIC_TEXT_SIZE

        for (index in 0 until binding.ayahRecyclerView.childCount) {
            val itemView = binding.ayahRecyclerView.getChildAt(index)

            itemView.findViewById<TextView>(R.id.arabicText)?.textSize =
                currentReadingTextSize

            itemView.findViewById<TextView>(
                R.id.banglaPronunciationText
            )?.textSize = (16f + difference).coerceIn(12f, 28f)

            itemView.findViewById<TextView>(
                R.id.banglaTranslationText
            )?.textSize = (17f + difference).coerceIn(13f, 29f)

            itemView.findViewById<TextView>(
                R.id.banglaSummaryText
            )?.textSize = (15f + difference).coerceIn(12f, 27f)
        }
    }

    private fun toggleReadingMode() {
        if (!isReadingModeEnabled) {
            previousHeaderVisibility = binding.detailHeader.visibility
            previousHeadingVisibility = binding.ayahSectionHeading.visibility
            previousToolbarVisibility = binding.readingModeBar.visibility
            previousProgressVisibility = binding.readingProgressCard.visibility
            previousTranslationStatusVisibility =
                binding.translationStatusCard.visibility
            previousTafsirStatusVisibility =
                binding.tafsirStatusCard.visibility

            binding.detailHeader.visibility = View.GONE
            binding.ayahSectionHeading.visibility = View.GONE
            binding.readingModeBar.visibility = View.GONE
            binding.readingProgressCard.visibility = View.GONE
            binding.translationStatusCard.visibility = View.GONE
            binding.tafsirStatusCard.visibility = View.GONE

            isReadingModeEnabled = true
            binding.readingModeButton.isSelected = true

            Toast.makeText(
                this,
                "Premium Reading Mode চালু হয়েছে",
                Toast.LENGTH_SHORT
            ).show()

        } else {
            binding.detailHeader.visibility = previousHeaderVisibility
            binding.ayahSectionHeading.visibility = previousHeadingVisibility
            binding.readingModeBar.visibility = previousToolbarVisibility
            binding.readingProgressCard.visibility = previousProgressVisibility
            binding.translationStatusCard.visibility =
                previousTranslationStatusVisibility
            binding.tafsirStatusCard.visibility =
                previousTafsirStatusVisibility

            isReadingModeEnabled = false
            binding.readingModeButton.isSelected = false

            Toast.makeText(
                this,
                "Reading Mode বন্ধ হয়েছে",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupAudioControls() {
        binding.audioPlayerCard.visibility = View.GONE
        binding.audioExpandedControls.visibility = View.GONE

        binding.audioExpandButton.setOnClickListener {
            expandAudioPlayer()
        }

        binding.audioCollapseButton.setOnClickListener {
            collapseAudioPlayer()
        }

        binding.audioPlayPauseButton.setOnClickListener {
            val player = mediaController ?: return@setOnClickListener

            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.mediaItemCount > 0) {
                    player.play()
                } else {
                    currentAyahs.firstOrNull()?.let { playAyah(it) }
                }
            }
        }

        binding.audioPreviousButton.setOnClickListener {
            mediaController?.seekToPreviousMediaItem()
        }

        binding.audioNextButton.setOnClickListener {
            mediaController?.seekToNextMediaItem()
        }

        binding.audioRepeatButton.setOnClickListener {
            repeatCurrentAyah = !repeatCurrentAyah

            mediaController?.repeatMode = if (repeatCurrentAyah) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }

            binding.audioRepeatButton.isSelected = repeatCurrentAyah

            Toast.makeText(
                this,
                if (repeatCurrentAyah) {
                    "এই আয়াতটি বারবার চলবে"
                } else {
                    "Repeat বন্ধ করা হয়েছে"
                },
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.audioSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser) {
                        binding.audioCurrentTime.text =
                            formatDuration(progress.toLong())
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    seekBar?.let {
                        mediaController?.seekTo(it.progress.toLong())
                    }
                }
            }
        )

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    updateAudioProgress()
                    delay(500)
                }
            }
        }
    }

    private fun expandAudioPlayer() {
        binding.audioExpandedControls.visibility = View.VISIBLE
        binding.audioExpandButton.visibility = View.GONE
        binding.audioCollapseButton.visibility = View.VISIBLE
    }

    private fun collapseAudioPlayer() {
        binding.audioExpandedControls.visibility = View.GONE
        binding.audioExpandButton.visibility = View.VISIBLE
        binding.audioCollapseButton.visibility = View.GONE
    }

    private fun playAyah(ayah: AyahEntity) {
        val player = mediaController

        if (player == null) {
            pendingPlayAyah = ayah

            Toast.makeText(
                this,
                "অডিও প্রস্তুত হচ্ছে...",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val startIndex = currentAyahs.indexOfFirst {
            it.id == ayah.id
        }

        if (startIndex == -1) return

        val mediaItems = currentAyahs.map { item ->

            val audioUrl = String.format(
                Locale.US,
                "https://everyayah.com/data/Alafasy_128kbps/%03d%03d.mp3",
                item.surahNumber,
                item.ayahNumber
            )

            val metadata = MediaMetadata.Builder()
                .setTitle(
                    "${surahDisplayName(item.surahNumber)} - আয়াত ${toBanglaNumber(item.ayahNumber)}"
                )
                .setArtist("মিশারি রাশিদ আল-আফাসি")
                .build()

            MediaItem.Builder()
                .setMediaId("${item.surahNumber}:${item.ayahNumber}")
                .setUri(audioUrl)
                .setMediaMetadata(metadata)
                .build()
        }

        binding.audioPlayerCard.visibility = View.VISIBLE
        binding.audioPlayerTitle.text = "মিশারি রাশিদ আল-আফাসি"
        binding.audioPlayerSubtitle.text =
            "${surahDisplayName(ayah.surahNumber)} • আয়াত ${toBanglaNumber(ayah.ayahNumber)}"

        player.setMediaItems(mediaItems, startIndex, 0L)
        player.prepare()
        player.play()
    }

    private fun updateCurrentAudioInfo() {
        val player = mediaController ?: return
        val index = player.currentMediaItemIndex
        val ayah = currentAyahs.getOrNull(index) ?: return

        binding.audioPlayerCard.visibility = View.VISIBLE
        binding.audioPlayerTitle.text = "মিশারি রাশিদ আল-আফাসি"
        binding.audioPlayerSubtitle.text =
            "${surahDisplayName(ayah.surahNumber)} • আয়াত ${toBanglaNumber(ayah.ayahNumber)}"

        updateAudioProgress()
    }

    private fun updateAudioProgress() {
        val player = mediaController ?: return

        if (player.mediaItemCount == 0) return

        val duration = player.duration.coerceAtLeast(0L)
        val position = player.currentPosition.coerceAtLeast(0L)

        binding.audioSeekBar.max = duration
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

        binding.audioSeekBar.progress = position
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

        binding.audioCurrentTime.text = formatDuration(position)
        binding.audioDuration.text = formatDuration(duration)
    }

    private fun updatePlayPauseButton(isPlaying: Boolean) {
        binding.audioPlayPauseButton.setImageResource(
            if (isPlaying) {
                android.R.drawable.ic_media_pause
            } else {
                android.R.drawable.ic_media_play
            }
        )
    }

    private fun formatDuration(milliseconds: Long): String {
        if (milliseconds < 0L) return "00:00"

        val totalSeconds = milliseconds / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return String.format(
            Locale.US,
            "%02d:%02d",
            minutes,
            seconds
        )
    }

    private fun surahDisplayName(number: Int): String {
        return if (isSurahMode && number == surahNumber) {
            surahName
        } else {
            "সূরা ${toBanglaNumber(number)}"
        }
    }

    private fun setupTranslationRetry() {
        binding.translationRetryButton.setOnClickListener {
            binding.translationRetryButton.isEnabled = false
            quranViewModel.retryTranslationImport()
        }
    }

    private fun setupTafsirRetry() {
        binding.tafsirRetryButton.setOnClickListener {
            binding.tafsirRetryButton.isEnabled = false
            quranViewModel.retryTafsirImport()
        }
    }

    private fun observeInitialization() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.initializationState.collectLatest { state ->

                    when (state) {
                        is QuranViewModel.InitializationState.Loading -> {
                            isInitializationSuccessful = false
                            binding.ayahLoading.visibility = View.VISIBLE
                            binding.ayahRecyclerView.visibility = View.GONE
                            binding.ayahEmptyMessage.visibility = View.GONE
                        }

                        is QuranViewModel.InitializationState.Success -> {
                            isInitializationSuccessful = true
                            binding.ayahLoading.visibility = View.GONE

                            if (hasReceivedAyahData) {
                                showAyahs(currentAyahs)
                            }
                        }

                        is QuranViewModel.InitializationState.Error -> {
                            isInitializationSuccessful = false
                            binding.ayahLoading.visibility = View.GONE
                            binding.ayahRecyclerView.visibility = View.GONE
                            binding.ayahEmptyMessage.visibility = View.VISIBLE

                            binding.ayahEmptyMessage.text =
                                "কুরআনের তথ্য লোড করা যায়নি।\n\n" +
                                        "কারণ:\n${state.message}\n\n" +
                                        "পুনরায় চেষ্টা করতে অ্যাপটি আবার খুলুন।"
                        }
                    }
                }
            }
        }
    }

    private fun observeAyahs() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                val ayahFlow = if (isSurahMode) {
                    quranViewModel.getAyahsBySurah(surahNumber)
                } else {
                    quranViewModel.getAyahsByJuz(juzNumber)
                }

                ayahFlow.collectLatest { ayahs ->

                    hasReceivedAyahData = true
                    currentAyahs = ayahs

                    if (isInitializationSuccessful) {
                        showAyahs(ayahs)
                    } else {
                        ayahAdapter.updateList(emptyList())
                    }
                }
            }
        }
    }

    private fun observeBookmarks() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.getAllBookmarks().collectLatest { bookmarks ->

                    val bookmarkedIds = bookmarks.map {
                        it.ayahId
                    }.toSet()

                    ayahAdapter.updateBookmarks(bookmarkedIds)
                }
            }
        }
    }

    private fun observeTranslationState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.translationState.collectLatest { state ->

                    when (state) {
                        is QuranViewModel.TranslationState.NotStarted -> {
                            binding.translationStatusCard.visibility = View.GONE
                            binding.translationRetryButton.isEnabled = true
                        }

                        is QuranViewModel.TranslationState.Downloading -> {
                            binding.translationStatusCard.visibility = View.VISIBLE
                            binding.translationProgress.visibility = View.VISIBLE

                            binding.translationStatusText.text =
                                "বাংলা অনুবাদ ডাউনলোড হচ্ছে।\n" +
                                        "অনুগ্রহ করে ইন্টারনেট সংযোগ চালু রাখুন।"

                            binding.translationRetryButton.visibility = View.GONE
                        }

                        is QuranViewModel.TranslationState.Success -> {
                            binding.translationStatusCard.visibility = View.GONE
                            binding.translationProgress.visibility = View.GONE
                            binding.translationRetryButton.visibility = View.GONE
                            binding.translationRetryButton.isEnabled = true

                            if (!hasShownTranslationSuccessToast) {
                                hasShownTranslationSuccessToast = true

                                Toast.makeText(
                                    this@JuzDetailActivity,
                                    "✓ বাংলা অনুবাদ সফলভাবে সংরক্ষিত হয়েছে",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        is QuranViewModel.TranslationState.Error -> {
                            binding.translationStatusCard.visibility = View.VISIBLE
                            binding.translationProgress.visibility = View.GONE

                            binding.translationStatusText.text =
                                "বাংলা অনুবাদ ডাউনলোড করা যায়নি।\n" +
                                        "কারণ: ${state.message}"

                            binding.translationRetryButton.visibility = View.VISIBLE
                            binding.translationRetryButton.isEnabled = true
                        }
                    }
                }
            }
        }
    }

    private fun observeTafsirState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                quranViewModel.tafsirState.collectLatest { state ->

                    when (state) {
                        is QuranViewModel.TafsirState.NotStarted -> {
                            binding.tafsirStatusCard.visibility = View.GONE
                            binding.tafsirRetryButton.isEnabled = true
                        }

                        is QuranViewModel.TafsirState.Downloading -> {
                            binding.tafsirStatusCard.visibility = View.VISIBLE
                            binding.tafsirProgress.visibility = View.VISIBLE

                            binding.tafsirStatusText.text =
                                "বাংলা তাফসির ডাউনলোড হচ্ছে।\n" +
                                        "অনুগ্রহ করে ইন্টারনেট সংযোগ চালু রাখুন।"

                            binding.tafsirRetryButton.visibility = View.GONE
                        }

                        is QuranViewModel.TafsirState.Success -> {
                            binding.tafsirStatusCard.visibility = View.GONE
                            binding.tafsirProgress.visibility = View.GONE
                            binding.tafsirRetryButton.visibility = View.GONE
                            binding.tafsirRetryButton.isEnabled = true

                            if (!hasShownTafsirSuccessToast) {
                                hasShownTafsirSuccessToast = true

                                Toast.makeText(
                                    this@JuzDetailActivity,
                                    "✓ বাংলা তাফসির সফলভাবে সংরক্ষিত হয়েছে",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        is QuranViewModel.TafsirState.Error -> {
                            binding.tafsirStatusCard.visibility = View.VISIBLE
                            binding.tafsirProgress.visibility = View.GONE

                            binding.tafsirStatusText.text =
                                "বাংলা তাফসির ডাউনলোড করা যায়নি।\n" +
                                        "কারণ: ${state.message}"

                            binding.tafsirRetryButton.visibility = View.VISIBLE
                            binding.tafsirRetryButton.isEnabled = true
                        }
                    }
                }
            }
        }
    }

    private fun showAyahs(ayahs: List<AyahEntity>) {
        binding.ayahLoading.visibility = View.GONE
        ayahAdapter.updateList(ayahs)

        if (ayahs.isEmpty()) {
            binding.ayahEmptyMessage.visibility = View.VISIBLE
            binding.ayahRecyclerView.visibility = View.GONE

            binding.ayahEmptyMessage.text = if (isSurahMode) {
                "এই সূরার কোনো আয়াত পাওয়া যায়নি।"
            } else {
                "এই পারার কোনো আয়াত পাওয়া যায়নি।"
            }

            updateProgressUI(0, 0)
            isRestoringPosition = false
            return
        }

        binding.ayahEmptyMessage.visibility = View.GONE
        binding.ayahRecyclerView.visibility = View.VISIBLE

        binding.ayahRecyclerView.post {
            applyReadingTextSizeToVisibleAyahs()
        }

        if (pendingRestoreAyahId != -1) {
            restoreLastReadPosition(ayahs)

        } else if (!isRestoringPosition) {

            binding.ayahRecyclerView.post {
                val manager =
                    binding.ayahRecyclerView.layoutManager as? LinearLayoutManager
                        ?: return@post

                val position = manager.findFirstVisibleItemPosition()
                if (position != RecyclerView.NO_POSITION) {
                    val ayah = ayahs.getOrNull(position) ?: return@post

                    saveLastRead(ayah)
                    saveReadingProgress(ayah)
                    trackDailyGoalAyah(ayah)
                }
            }
        }
    }

    private fun handleBookmarkClick(
        ayah: AyahEntity,
        shouldBookmark: Boolean
    ) {
        if (shouldBookmark) {
            quranViewModel.addBookmark(ayah.id)

            Toast.makeText(
                this,
                "আয়াতটি Bookmark করা হয়েছে",
                Toast.LENGTH_SHORT
            ).show()

        } else {
            quranViewModel.removeBookmark(ayah.id)

            Toast.makeText(
                this,
                "Bookmark সরানো হয়েছে",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun saveLastRead(ayah: AyahEntity) {
        if (lastSavedAyahId == ayah.id) return

        lastSavedAyahId = ayah.id

        quranViewModel.saveLastRead(
            ayahId = ayah.id,
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber
        )
    }

    private fun restoreLastReadPosition(ayahs: List<AyahEntity>) {
        val targetPosition = ayahs.indexOfFirst {
            it.id == pendingRestoreAyahId
        }

        if (targetPosition == -1) {
            isRestoringPosition = false
            pendingRestoreAyahId = -1
            return
        }

        val targetAyah = ayahs[targetPosition]
        lastSavedAyahId = targetAyah.id

        binding.ayahRecyclerView.post {
            val manager =
                binding.ayahRecyclerView.layoutManager as? LinearLayoutManager
                    ?: return@post

            manager.scrollToPositionWithOffset(targetPosition, 0)
            pendingRestoreAyahId = -1

            binding.ayahRecyclerView.post {
                isRestoringPosition = false
                saveLastRead(targetAyah)
                saveReadingProgress(targetAyah)
                trackDailyGoalAyah(targetAyah)
                applyReadingTextSizeToVisibleAyahs()
            }
        }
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

    override fun onDestroy() {
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        controllerFuture?.cancel(false)

        mediaController = null
        controllerFuture = null

        super.onDestroy()
    }

    companion object {
        const val EXTRA_JUZ_NUMBER = "extra_juz_number"
        const val EXTRA_JUZ_NAME = "extra_juz_name"
        const val EXTRA_SURAH_NUMBER = "extra_surah_number"
        const val EXTRA_SURAH_NAME = "extra_surah_name"
        const val EXTRA_LAST_READ_AYAH_ID = "extra_last_read_ayah_id"

        private const val READING_PREFERENCES = "QURAN_READING_SETTINGS"
        private const val KEY_READING_TEXT_SIZE = "reading_text_size"

        private const val DAILY_GOAL_READING_PREFERENCES =
            "QURAN_DAILY_GOAL_READING"

        private const val DAILY_READ_AYAH_KEY = "daily_read_ayah_ids"

        private const val DEFAULT_ARABIC_TEXT_SIZE = 32f
        private const val MIN_ARABIC_TEXT_SIZE = 24f
        private const val MAX_ARABIC_TEXT_SIZE = 44f
        private const val TEXT_SIZE_STEP = 2f
    }
}