package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * كيان الجدول `workers` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "workers",
)
data class WorkersEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "daily_wage", defaultValue = "0")
    val daily_wage: Long,
    @ColumnInfo(name = "monthly_salary")
    val monthly_salary: Long? = null,
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val is_active: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
)