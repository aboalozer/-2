package com.alamer.bakery.ui.screens

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.alamer.bakery.data.db.AppDatabase
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupRestore {
    fun createBackup(context: Context, database: AppDatabase): File {
        database.openHelper.writableDatabase.execSQL("PRAGMA wal_checkpoint(FULL)")
        val liveDb = context.getDatabasePath(AppDatabase.NAME)
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val zip = File(dir, "alamer-backup-${System.currentTimeMillis()}.zip")
        ZipOutputStream(FileOutputStream(zip)).use { out ->
            out.putNextEntry(ZipEntry(AppDatabase.NAME))
            liveDb.inputStream().use { it.copyTo(out) }
            out.closeEntry()
        }
        return zip
    }

    fun copyToUri(context: Context, source: File, uri: Uri) {
        context.contentResolver.openOutputStream(uri)?.use { output ->
            source.inputStream().use { input -> input.copyTo(output) }
        } ?: throw IllegalStateException("تعذر فتح وجهة النسخة")
    }

    fun extractAndValidate(context: Context, source: Uri): File {
        val dir = File(context.cacheDir, "restore").apply {
            deleteRecursively()
            mkdirs()
        }
        val extracted = File(dir, AppDatabase.NAME)
        context.contentResolver.openInputStream(source)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == AppDatabase.NAME) {
                        extracted.outputStream().use { output -> zip.copyTo(output) }
                        break
                    }
                    entry = zip.nextEntry
                }
            }
        } ?: throw IllegalStateException("تعذر قراءة ملف النسخة")
        if (!extracted.isFile || extracted.length() == 0L) throw IllegalArgumentException("ملف النسخة لا يحتوي قاعدة البيانات")

        val db = SQLiteDatabase.openDatabase(extracted.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
            val resultIndex = cursor.getColumnIndex("integrity_check")
            if (!cursor.moveToFirst() || resultIndex < 0 || cursor.isNull(resultIndex) ||
                cursor.getString(resultIndex) != "ok"
            ) {
                db.close()
                throw IllegalArgumentException("فشل فحص سلامة النسخة")
            }
        }
        db.close()
        return extracted
    }

    fun replaceLiveDatabase(context: Context, validatedDb: File) {
        val liveDb = context.getDatabasePath(AppDatabase.NAME)
        liveDb.parentFile?.mkdirs()
        liveDb.delete()
        listOf("$liveDb-wal", "$liveDb-shm").forEach { File(it).delete() }
        validatedDb.copyTo(liveDb, overwrite = true)
    }

    fun restartApp(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        } ?: return
        context.startActivity(intent)
    }
}
