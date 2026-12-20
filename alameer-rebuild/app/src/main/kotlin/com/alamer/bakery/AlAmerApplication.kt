package com.alamer.bakery

import android.app.Application
import androidx.room.Room
import androidx.room.RoomDatabase
import com.alamer.bakery.data.db.AppDatabase
import com.alamer.bakery.data.repository.RoomProductionRepository
import com.alamer.bakery.data.repository.RoomSaleRepository
import com.alamer.bakery.data.repository.RoomShopSettingsRepository
import com.alamer.bakery.data.repository.RoomWorkerLedgerRepository
import com.alamer.bakery.data.repository.RoomMasterDataRepository
import com.alamer.bakery.data.repository.RoomM6Repository

class AlAmerApplication : Application() {
    lateinit var container: AlAmerContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AlAmerContainer(this)
    }
}

class AlAmerContainer(context: android.content.Context) {
    val database: AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
        .addCallback(AppDatabase.SCHEMA_CALLBACK)
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .allowMainThreadQueries()
        .build()

    val shopSettingsRepository = RoomShopSettingsRepository(database)
    val saleRepository = RoomSaleRepository(database)
    val productionRepository = RoomProductionRepository(database)
    val workerLedgerRepository = RoomWorkerLedgerRepository(database)
    val masterDataRepository = RoomMasterDataRepository(database)
    val m6Repository = RoomM6Repository(database)
    val m7Repository = com.alamer.bakery.data.repository.RoomM7Repository(database)
}
