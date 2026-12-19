package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** نتيجة طلب الإنشاء (T11): نفس request_id يُعيد المرجع الأول ولا يُكرّر السجل. */
@Entity(tableName = "create_request_results")
data class CreateRequestResultsEntity(
    @PrimaryKey @ColumnInfo(name = "request_id") val requestId: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
)
