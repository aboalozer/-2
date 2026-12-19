package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alamer.bakery.data.db.entity.ProductionEntriesEntity

@Dao
interface ProductionDao {
    @Insert
    fun insert(entry: ProductionEntriesEntity): Long

    @Query("SELECT * FROM production_entries WHERE id = :id")
    fun findById(id: Long): ProductionEntriesEntity?
}
