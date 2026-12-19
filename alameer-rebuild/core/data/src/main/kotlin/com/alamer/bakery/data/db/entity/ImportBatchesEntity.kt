package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** دفعة استيراد (البنية الأساسية — تُفصَّل في M9 بعد فحص ملف Excel). */
@Entity(tableName = "import_batches")
data class ImportBatchesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "source_file") val sourceFile: String,
    @ColumnInfo(name = "status") val status: String = "pending",
    @ColumnInfo(name = "started_at") val startedAt: String?,
    @ColumnInfo(name = "finished_at") val finishedAt: String?,
    @ColumnInfo(name = "summary") val summary: String?,
)
