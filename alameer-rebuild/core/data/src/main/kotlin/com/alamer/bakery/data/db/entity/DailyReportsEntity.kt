package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `daily_reports` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "daily_reports",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["computed_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = BranchesEntity::class, parentColumns = ["id"], childColumns = ["branch_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["report_date"], unique = false, name = "ix_daily_reports_date"),
        Index(value = ["computed_by"], unique = false, name = "ix_daily_reports_computed_by"),
        Index(value = ["branch_id"], unique = false, name = "ix_daily_reports_branch_id"),
    ],
)
data class DailyReportsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "report_date")
    val report_date: String,
    @ColumnInfo(name = "location_type")
    val location_type: String,
    @ColumnInfo(name = "branch_id")
    val branch_id: Long? = null,
    @ColumnInfo(name = "status", defaultValue = "'draft'")
    val status: String,
    @ColumnInfo(name = "equation_code")
    val equation_code: String? = null,
    @ColumnInfo(name = "inputs_json")
    val inputs_json: String,
    @ColumnInfo(name = "outputs_json")
    val outputs_json: String? = null,
    @ColumnInfo(name = "computed_by")
    val computed_by: Long? = null,
    @ColumnInfo(name = "computed_at", defaultValue = "(datetime('now','localtime'))")
    val computed_at: String,
)