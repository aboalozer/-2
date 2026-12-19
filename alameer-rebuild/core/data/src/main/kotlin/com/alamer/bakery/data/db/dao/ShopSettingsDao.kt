package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alamer.bakery.data.db.entity.ShopSettingsEntity

/** إعدادات المحل الموحّدة (قرار 4-10) — بديل التكرار القديم demo_shop/app_settings. */
@Dao
interface ShopSettingsDao {
    @Query("SELECT value FROM shop_settings WHERE `key` = :key")
    fun get(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(row: ShopSettingsEntity)

    @Query("SELECT count(*) FROM shop_settings")
    fun count(): Long
}
