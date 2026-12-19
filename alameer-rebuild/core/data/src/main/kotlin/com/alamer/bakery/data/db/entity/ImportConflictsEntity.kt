package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** تعارض استيراد يُعرض للمراجعة (لا يستبدل تعديلات التطبيق). */
@Entity(tableName = "import_conflicts")
data class ImportConflictsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "batch_id") val batchId: Long,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "external_id") val externalId: String,
    @ColumnInfo(name = "field") val field: String,
    @ColumnInfo(name = "existing_value") val existingValue: String?,
    @ColumnInfo(name = "imported_value") val importedValue: String?,
    @ColumnInfo(name = "resolution") val resolution: String = "pending",
    @ColumnInfo(name = "created_at") val createdAt: String,
)
