package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alamer.bakery.data.db.entity.CreateRequestResultsEntity

/** سجل نتائج طلبات الإنشاء (T11) — نفس الطلب لا يُكرّر السجل. */
@Dao
interface CreateRequestDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insert(result: CreateRequestResultsEntity)

    @Query("SELECT * FROM create_request_results WHERE request_id = :requestId")
    fun find(requestId: String): CreateRequestResultsEntity?

    @Query("SELECT count(*) FROM create_request_results")
    fun count(): Long
}
