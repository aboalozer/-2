package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import com.alamer.bakery.data.db.entity.AuditEventsEntity

@Dao
interface AuditDao {
    @Insert
    fun insert(event: AuditEventsEntity): Long
}
