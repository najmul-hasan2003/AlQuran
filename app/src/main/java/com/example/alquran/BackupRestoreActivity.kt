package com.example.alquran

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.alquran.data.database.QuranDatabase
import com.example.alquran.databinding.ActivityBackupRestoreBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupRestoreActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupRestoreBinding

    private val database by lazy {
        QuranDatabase.getDatabase(applicationContext)
    }

    private val createBackupLauncher =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                exportBackup(uri)
            }
        }

    private val restoreBackupLauncher =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                readBackupFile(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBackupRestoreBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBackButton()
        setupBackupButton()
        setupRestoreButton()
    }

    private fun setupBackButton() {
        binding.tvBack.setOnClickListener {
            finish()
        }
    }

    private fun setupBackupButton() {
        binding.btnBackup.setOnClickListener {
            createBackupLauncher.launch(
                "AlQuran_Backup_${System.currentTimeMillis()}.json"
            )
        }
    }

    private fun setupRestoreButton() {
        binding.btnRestore.setOnClickListener {
            restoreBackupLauncher.launch(
                arrayOf("application/json", "text/json", "*/*")
            )
        }
    }

    // ---------------- BACKUP ----------------

    private fun exportBackup(uri: Uri) {
        lifecycleScope.launch {
            setButtonsEnabled(false)

            try {
                val backupJson = withContext(Dispatchers.IO) {
                    createBackupJson()
                }

                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(
                            backupJson.toString(2).toByteArray(Charsets.UTF_8)
                        )
                    } ?: throw Exception("Backup file তৈরি করা যায়নি")
                }

                Toast.makeText(
                    this@BackupRestoreActivity,
                    "Backup সফলভাবে তৈরি হয়েছে",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                showError("Backup তৈরি করা যায়নি: ${e.message}")
            } finally {
                setButtonsEnabled(true)
            }
        }
    }

    private fun createBackupJson(): JSONObject {
        val db = database.openHelper.readableDatabase

        val backup = JSONObject()

        backup.put("app", "AlQuran")
        backup.put("backupVersion", 1)
        backup.put("createdAt", System.currentTimeMillis())

        backup.put(
            "bookmarks",
            readTable(
                db,
                """
                SELECT ayahId, savedAt
                FROM bookmarks
                ORDER BY savedAt DESC
                """.trimIndent()
            ) { cursor ->
                JSONObject().apply {
                    put("ayahId", cursor.getInt(0))
                    put("savedAt", cursor.getLong(1))
                }
            }
        )

        backup.put(
            "lastRead",
            readTable(
                db,
                """
                SELECT id, ayahId, surahNumber, ayahNumber, updatedAt
                FROM last_read
                """.trimIndent()
            ) { cursor ->
                JSONObject().apply {
                    put("id", cursor.getInt(0))
                    put("ayahId", cursor.getInt(1))
                    put("surahNumber", cursor.getInt(2))
                    put("ayahNumber", cursor.getInt(3))
                    put("updatedAt", cursor.getLong(4))
                }
            }
        )

        backup.put(
            "readingProgress",
            readTable(
                db,
                """
                SELECT scopeType, scopeNumber, lastAyahId,
                       readAyahCount, totalAyahCount, updatedAt
                FROM reading_progress
                """.trimIndent()
            ) { cursor ->
                JSONObject().apply {
                    put("scopeType", cursor.getString(0))
                    put("scopeNumber", cursor.getInt(1))
                    put("lastAyahId", cursor.getInt(2))
                    put("readAyahCount", cursor.getInt(3))
                    put("totalAyahCount", cursor.getInt(4))
                    put("updatedAt", cursor.getLong(5))
                }
            }
        )

        backup.put(
            "collections",
            readTable(
                db,
                """
                SELECT id, name, createdAt
                FROM bookmark_collections
                ORDER BY createdAt DESC
                """.trimIndent()
            ) { cursor ->
                JSONObject().apply {
                    put("id", cursor.getInt(0))
                    put("name", cursor.getString(1))
                    put("createdAt", cursor.getLong(2))
                }
            }
        )

        backup.put(
            "collectionAyahs",
            readTable(
                db,
                """
                SELECT collectionId, ayahId, addedAt
                FROM bookmark_collection_cross_ref
                """.trimIndent()
            ) { cursor ->
                JSONObject().apply {
                    put("collectionId", cursor.getInt(0))
                    put("ayahId", cursor.getInt(1))
                    put("addedAt", cursor.getLong(2))
                }
            }
        )

        backup.put(
            "dailyGoals",
            readTable(
                db,
                """
                SELECT date, targetAyahCount,
                       completedAyahCount, updatedAt
                FROM daily_goals
                ORDER BY date DESC
                """.trimIndent()
            ) { cursor ->
                JSONObject().apply {
                    put("date", cursor.getString(0))
                    put("targetAyahCount", cursor.getInt(1))
                    put("completedAyahCount", cursor.getInt(2))
                    put("updatedAt", cursor.getLong(3))
                }
            }
        )

        return backup
    }

    private fun readTable(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        sql: String,
        mapper: (Cursor) -> JSONObject
    ): JSONArray {
        val array = JSONArray()

        db.query(sql).use { cursor ->
            while (cursor.moveToNext()) {
                array.put(mapper(cursor))
            }
        }

        return array
    }

    // ---------------- RESTORE ----------------

    private fun readBackupFile(uri: Uri) {
        lifecycleScope.launch {
            setButtonsEnabled(false)

            try {
                val json = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.bufferedReader()
                        ?.use { it.readText() }
                        ?: throw Exception("Backup ফাইল পড়া যায়নি")
                }

                val backup = JSONObject(json)

                validateBackup(backup)

                AlertDialog.Builder(this@BackupRestoreActivity)
                    .setTitle("Restore Backup")
                    .setMessage(
                        "আপনার বর্তমান Bookmarks, Collections, " +
                                "Last Read, Reading Progress এবং Daily Goals " +
                                "Backup ফাইলের তথ্য দিয়ে প্রতিস্থাপিত হবে।\n\n" +
                                "আপনি কি নিশ্চিত?"
                    )
                    .setNegativeButton("Cancel") { dialog, _ ->
                        dialog.dismiss()
                        setButtonsEnabled(true)
                    }
                    .setPositiveButton("Restore") { _, _ ->
                        performRestore(backup)
                    }
                    .setOnCancelListener {
                        setButtonsEnabled(true)
                    }
                    .show()

            } catch (e: Exception) {
                showError("Backup ফাইলটি সঠিক নয়: ${e.message}")
                setButtonsEnabled(true)
            }
        }
    }

    private fun validateBackup(backup: JSONObject) {
        if (backup.getString("app") != "AlQuran") {
            throw Exception("এটি AlQuran অ্যাপের Backup নয়")
        }

        if (backup.getInt("backupVersion") != 1) {
            throw Exception("Backup Version সমর্থিত নয়")
        }

        val requiredArrays = listOf(
            "bookmarks",
            "lastRead",
            "readingProgress",
            "collections",
            "collectionAyahs",
            "dailyGoals"
        )

        requiredArrays.forEach { key ->
            if (!backup.has(key) || backup.isNull(key)) {
                throw Exception("Backup-এ $key তথ্য পাওয়া যায়নি")
            }

            backup.getJSONArray(key)
        }
    }

    private fun performRestore(backup: JSONObject) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    restoreDatabase(backup)
                }

                Toast.makeText(
                    this@BackupRestoreActivity,
                    "Restore সফলভাবে সম্পন্ন হয়েছে",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                showError("Restore করা যায়নি: ${e.message}")
            } finally {
                setButtonsEnabled(true)
            }
        }
    }

    private fun restoreDatabase(backup: JSONObject) {
        val db = database.openHelper.writableDatabase

        val bookmarks = backup.getJSONArray("bookmarks")
        val lastRead = backup.getJSONArray("lastRead")
        val progress = backup.getJSONArray("readingProgress")
        val collections = backup.getJSONArray("collections")
        val collectionAyahs = backup.getJSONArray("collectionAyahs")
        val dailyGoals = backup.getJSONArray("dailyGoals")

        // Restore-এর আগে সব Ayah ID যাচাই করা হবে।
        val validAyahIds = mutableSetOf<Int>()

        db.query("SELECT id FROM ayahs").use { cursor ->
            while (cursor.moveToNext()) {
                validAyahIds.add(cursor.getInt(0))
            }
        }

        db.beginTransaction()

        try {
            // পুরোনো ব্যক্তিগত তথ্য মুছে ফেলা।
            // Cross-reference আগে মুছতে হবে।
            db.execSQL("DELETE FROM bookmark_collection_cross_ref")
            db.execSQL("DELETE FROM bookmarks")
            db.execSQL("DELETE FROM last_read")
            db.execSQL("DELETE FROM reading_progress")
            db.execSQL("DELETE FROM daily_goals")
            db.execSQL("DELETE FROM bookmark_collections")

            // Bookmarks Restore
            for (i in 0 until bookmarks.length()) {
                val item = bookmarks.getJSONObject(i)
                val ayahId = item.getInt("ayahId")

                if (ayahId !in validAyahIds) continue

                val values = ContentValues().apply {
                    put("ayahId", ayahId)
                    put("savedAt", item.getLong("savedAt"))
                }

                db.insert(
                    "bookmarks",
                    SQLiteDatabase.CONFLICT_REPLACE,
                    values
                )
            }

            // Last Read Restore
            if (lastRead.length() > 0) {
                val item = lastRead.getJSONObject(0)
                val ayahId = item.getInt("ayahId")

                if (ayahId in validAyahIds) {
                    val values = ContentValues().apply {
                        put("id", item.getInt("id"))
                        put("ayahId", ayahId)
                        put("surahNumber", item.getInt("surahNumber"))
                        put("ayahNumber", item.getInt("ayahNumber"))
                        put("updatedAt", item.getLong("updatedAt"))
                    }

                    db.insert(
                        "last_read",
                        SQLiteDatabase.CONFLICT_REPLACE,
                        values
                    )
                }
            }

            // Reading Progress Restore
            for (i in 0 until progress.length()) {
                val item = progress.getJSONObject(i)

                val values = ContentValues().apply {
                    put("scopeType", item.getString("scopeType"))
                    put("scopeNumber", item.getInt("scopeNumber"))
                    put("lastAyahId", item.getInt("lastAyahId"))
                    put("readAyahCount", item.getInt("readAyahCount"))
                    put("totalAyahCount", item.getInt("totalAyahCount"))
                    put("updatedAt", item.getLong("updatedAt"))
                }

                db.insert(
                    "reading_progress",
                    SQLiteDatabase.CONFLICT_REPLACE,
                    values
                )
            }

            // Collections Restore
            for (i in 0 until collections.length()) {
                val item = collections.getJSONObject(i)

                val values = ContentValues().apply {
                    put("id", item.getInt("id"))
                    put("name", item.getString("name"))
                    put("createdAt", item.getLong("createdAt"))
                }

                db.insert(
                    "bookmark_collections",
                    SQLiteDatabase.CONFLICT_REPLACE,
                    values
                )
            }

            // Collection Ayahs Restore
            for (i in 0 until collectionAyahs.length()) {
                val item = collectionAyahs.getJSONObject(i)
                val collectionId = item.getInt("collectionId")
                val ayahId = item.getInt("ayahId")

                if (ayahId !in validAyahIds) continue

                val values = ContentValues().apply {
                    put("collectionId", collectionId)
                    put("ayahId", ayahId)
                    put("addedAt", item.getLong("addedAt"))
                }

                db.insert(
                    "bookmark_collection_cross_ref",
                    SQLiteDatabase.CONFLICT_IGNORE,
                    values
                )
            }

            // Daily Goals Restore
            for (i in 0 until dailyGoals.length()) {
                val item = dailyGoals.getJSONObject(i)

                val values = ContentValues().apply {
                    put("date", item.getString("date"))
                    put("targetAyahCount", item.getInt("targetAyahCount"))
                    put(
                        "completedAyahCount",
                        item.getInt("completedAyahCount")
                    )
                    put("updatedAt", item.getLong("updatedAt"))
                }

                db.insert(
                    "daily_goals",
                    SQLiteDatabase.CONFLICT_REPLACE,
                    values
                )
            }

            db.setTransactionSuccessful()

        } finally {
            db.endTransaction()
        }
    }

    // ---------------- HELPERS ----------------

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.btnBackup.isEnabled = enabled
        binding.btnRestore.isEnabled = enabled
    }

    private fun showError(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
