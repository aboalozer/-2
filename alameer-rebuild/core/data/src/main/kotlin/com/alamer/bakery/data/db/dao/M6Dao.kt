package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alamer.bakery.data.db.entity.BranchesEntity
import com.alamer.bakery.data.db.entity.InventoryMovementsEntity
import com.alamer.bakery.data.db.entity.StocktakeLinesEntity
import com.alamer.bakery.data.db.entity.StocktakesEntity
import com.alamer.bakery.data.db.entity.TransferHeadersEntity
import com.alamer.bakery.data.db.entity.TransferLinesEntity
import com.alamer.bakery.data.db.entity.WasteEntity

@Dao
interface M6Dao {
    @Query("SELECT * FROM branches ORDER BY name")
    fun branches(): List<BranchesEntity>

    @Insert
    fun insertBranch(entity: BranchesEntity): Long

    @Update
    fun updateBranch(entity: BranchesEntity)

    @Insert
    fun insertTransferHeader(entity: TransferHeadersEntity): Long

    @Insert
    fun insertTransferLine(entity: TransferLinesEntity): Long

    @Insert
    fun insertMovement(entity: InventoryMovementsEntity): Long

    @Query("SELECT * FROM transfer_headers ORDER BY id DESC")
    fun transfers(): List<TransferHeadersEntity>

    @Insert
    fun insertWaste(entity: WasteEntity): Long

    @Query("SELECT * FROM waste WHERE status='active' ORDER BY waste_date DESC,id DESC")
    fun waste(): List<WasteEntity>

    @Insert
    fun insertStocktake(entity: StocktakesEntity): Long

    @Insert
    fun insertStocktakeLine(entity: StocktakeLinesEntity): Long

    @Query("SELECT * FROM stocktakes ORDER BY id DESC")
    fun stocktakes(): List<StocktakesEntity>

    @Query("SELECT * FROM stocktake_lines WHERE stocktake_id=:stocktakeId ORDER BY id")
    fun stocktakeLines(stocktakeId: Long): List<StocktakeLinesEntity>

    @Update
    fun updateStocktake(entity: StocktakesEntity)
}
