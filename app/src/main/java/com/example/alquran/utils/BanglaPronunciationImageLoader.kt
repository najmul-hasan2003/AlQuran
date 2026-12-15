package com.example.alquran.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.WeakHashMap

object BanglaPronunciationImageLoader {

    private const val BASE_URL =
        "https://quranapibn.sayed.app/images/bengaliP"

    private const val CONNECT_TIMEOUT = 15000
    private const val READ_TIMEOUT = 20000

    private val scope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val imageJobs = WeakHashMap<ImageView, Job>()

    fun load(
        context: Context,
        imageView: ImageView,
        statusText: TextView,
        surahNumber: Int,
        ayahNumber: Int
    ) {
        val imageKey = "$surahNumber-$ayahNumber"

        val imageAyahNumber =
            if (surahNumber == 1) {
                ayahNumber - 1
            } else {
                ayahNumber
            }

        imageJobs[imageView]?.cancel()

        imageView.tag = imageKey
        imageView.setImageDrawable(null)
        imageView.visibility = View.GONE

        statusText.text = "বাংলা উচ্চারণ লোড হচ্ছে..."
        statusText.visibility = View.VISIBLE

        imageJobs[imageView] = scope.launch {

            try {
                val bitmap = withContext(Dispatchers.IO) {
                    getPronunciationBitmap(
                        context = context.applicationContext,
                        surahNumber = surahNumber,
                        ayahNumber = imageAyahNumber
                    )
                }

                if (imageView.tag != imageKey) {
                    return@launch
                }

                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap)
                    imageView.visibility = View.VISIBLE
                    statusText.visibility = View.GONE
                } else {
                    statusText.text =
                        "উচ্চারণের ছবি ডাউনলোড করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।"

                    statusText.visibility = View.VISIBLE
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                if (imageView.tag == imageKey) {
                    imageView.visibility = View.GONE
                    statusText.text = "উচ্চারণের ছবি পাওয়া যায়নি।"
                    statusText.visibility = View.VISIBLE
                }
            }
        }
    }

    fun clear(imageView: ImageView) {
        imageJobs.remove(imageView)?.cancel()

        imageView.tag = null
        imageView.setImageDrawable(null)
        imageView.visibility = View.GONE
    }

    private fun getPronunciationBitmap(
        context: Context,
        surahNumber: Int,
        ayahNumber: Int
    ): Bitmap? {

        val directory = File(
            context.filesDir,
            "pronunciation_images"
        )

        if (!directory.exists()) {
            directory.mkdirs()
        }

        val imageFile = File(
            directory,
            "$surahNumber-$ayahNumber.png"
        )

        if (imageFile.exists() && imageFile.length() > 0) {
            val savedBitmap =
                BitmapFactory.decodeFile(imageFile.absolutePath)

            if (savedBitmap != null) {
                return savedBitmap
            }

            imageFile.delete()
        }

        val imageUrl =
            "$BASE_URL/$surahNumber/$surahNumber-$ayahNumber.png"

        val temporaryFile = File(
            directory,
            "$surahNumber-$ayahNumber.tmp"
        )

        var connection: HttpURLConnection? = null

        try {
            connection =
                URL(imageUrl).openConnection() as HttpURLConnection

            connection.connectTimeout = CONNECT_TIMEOUT
            connection.readTimeout = READ_TIMEOUT
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = true

            val responseCode = connection.responseCode

            if (responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }

            connection.inputStream.use { input ->
                FileOutputStream(temporaryFile).use { output ->
                    input.copyTo(output)
                }
            }

            val downloadedBitmap =
                BitmapFactory.decodeFile(temporaryFile.absolutePath)

            if (downloadedBitmap == null) {
                temporaryFile.delete()
                return null
            }

            if (imageFile.exists()) {
                imageFile.delete()
            }

            val saved = temporaryFile.renameTo(imageFile)

            if (!saved) {
                temporaryFile.copyTo(imageFile, overwrite = true)
                temporaryFile.delete()
            }

            return downloadedBitmap

        } catch (e: Exception) {
            temporaryFile.delete()
            return null

        } finally {
            connection?.disconnect()
        }
    }
}