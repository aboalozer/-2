package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** هوية السجل الخارجي (منع التكرار في الاستيراد المتكرر). */
@Entity(tableName = "external_ids")
data class ExternalIdsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "batch_id") val batchId: Long,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "external_id") val externalId: String,
    @ColumnInfo(name = "local_id") val localId: Long,
    @ColumnInfo(name = "created_at") val createdAt: String,
)
