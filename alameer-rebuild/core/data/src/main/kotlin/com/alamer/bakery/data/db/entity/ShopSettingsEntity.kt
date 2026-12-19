package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** إعدادات المحل الموحّدة (قرار 4-10) — بديل التكرار القديم demo_shop/app_settings. */
@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "value") val value: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: String?,
    @ColumnInfo(name = "updated_by") val updatedBy: Long?,
)
