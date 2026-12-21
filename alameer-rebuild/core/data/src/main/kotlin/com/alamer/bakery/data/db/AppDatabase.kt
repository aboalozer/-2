package com.alamer.bakery.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.alamer.bakery.data.db.dao.CreateRequestDao
import com.alamer.bakery.data.db.dao.ExpenseDao
import com.alamer.bakery.data.db.dao.PaymentDao
import com.alamer.bakery.data.db.dao.ShopSettingsDao
import com.alamer.bakery.data.db.dao.InvoiceDao
import com.alamer.bakery.data.db.dao.ProductionDao
import com.alamer.bakery.data.db.dao.AuditDao
import com.alamer.bakery.data.db.dao.WorkerLedgerDao
import com.alamer.bakery.data.db.dao.CustomerBalanceDao
import com.alamer.bakery.data.db.dao.M7Dao
import com.alamer.bakery.data.db.entity.AdjustmentsEntity
import com.alamer.bakery.data.db.entity.AppSessionEntity
import com.alamer.bakery.data.db.entity.AttendanceEntity
import com.alamer.bakery.data.db.entity.AuditEventsEntity
import com.alamer.bakery.data.db.entity.BranchesEntity
import com.alamer.bakery.data.db.entity.CashActualEntity
import com.alamer.bakery.data.db.entity.CategoriesEntity
import com.alamer.bakery.data.db.entity.ConversionRulesEntity
import com.alamer.bakery.data.db.entity.CustomerTransactionsEntity
import com.alamer.bakery.data.db.entity.CustomersEntity
import com.alamer.bakery.data.db.entity.DailyReportsEntity
import com.alamer.bakery.data.db.entity.DeletedItemsEntity
import com.alamer.bakery.data.db.entity.ExpensesEntity
import com.alamer.bakery.data.db.entity.InventoryMovementsEntity
import com.alamer.bakery.data.db.entity.InvoiceLinesEntity
import com.alamer.bakery.data.db.entity.InvoicesEntity
import com.alamer.bakery.data.db.entity.OtherIncomeEntity
import com.alamer.bakery.data.db.entity.PaymentsEntity
import com.alamer.bakery.data.db.entity.PermissionsEntity
import com.alamer.bakery.data.db.entity.ProductionEntriesEntity
import com.alamer.bakery.data.db.entity.ProductsEntity
import com.alamer.bakery.data.db.entity.ReturnsEntity
import com.alamer.bakery.data.db.entity.SettlementDaysEntity
import com.alamer.bakery.data.db.entity.StocktakeLinesEntity
import com.alamer.bakery.data.db.entity.StocktakesEntity
import com.alamer.bakery.data.db.entity.SubstitutionsEntity
import com.alamer.bakery.data.db.entity.TransferHeadersEntity
import com.alamer.bakery.data.db.entity.TransferLinesEntity
import com.alamer.bakery.data.db.entity.UnitsEntity
import com.alamer.bakery.data.db.entity.UsersEntity
import com.alamer.bakery.data.db.entity.WasteEntity
import com.alamer.bakery.data.db.entity.WorkerAdjustmentsEntity
import com.alamer.bakery.data.db.entity.WorkerAdvancesEntity
import com.alamer.bakery.data.db.entity.WorkerPaymentsEntity
import com.alamer.bakery.data.db.entity.WorkerSettlementsEntity
import com.alamer.bakery.data.db.entity.WorkersEntity
import com.alamer.bakery.data.db.entity.ShopSettingsEntity
import com.alamer.bakery.data.db.entity.ImportBatchesEntity
import com.alamer.bakery.data.db.entity.ExternalIdsEntity
import com.alamer.bakery.data.db.entity.ImportConflictsEntity
import com.alamer.bakery.data.db.entity.CreateRequestResultsEntity

/**
 * قاعدة بيانات التطبيق — Room/SQLite (اسم الملف alamer.db).
 *
 * التصميم (موثّق في docs/مخطط-القاعدة.md): Room تُنشئ جداولها ثم يُعاد بناء المخطط
 * فوراً في onCreate بالمخطط المرجعي الحرفي (36 جدولاً من قاعدة بيانات العامر المعدله.db
 * مع كل CHECK/UNIQUE/فهرس/مشغّل — 140 مشغّلاً — والعرض v_stock_balance) بالإضافة إلى
 * الإضافات المقصودة الموثّقة (shop_settings، جداول الاستيراد الثلاثة، create_request_results،
 * وأعمدة request_id لجداول الإنشاء). بهذا لا يُسقط أي حقل أو قيد سلامة.
 */
@Database(
    entities = [
        AdjustmentsEntity::class,
        AppSessionEntity::class,
        AttendanceEntity::class,
        AuditEventsEntity::class,
        BranchesEntity::class,
        CashActualEntity::class,
        CategoriesEntity::class,
        ConversionRulesEntity::class,
        CustomerTransactionsEntity::class,
        CustomersEntity::class,
        DailyReportsEntity::class,
        DeletedItemsEntity::class,
        ExpensesEntity::class,
        InventoryMovementsEntity::class,
        InvoiceLinesEntity::class,
        InvoicesEntity::class,
        OtherIncomeEntity::class,
        PaymentsEntity::class,
        PermissionsEntity::class,
        ProductionEntriesEntity::class,
        ProductsEntity::class,
        ReturnsEntity::class,
        SettlementDaysEntity::class,
        StocktakeLinesEntity::class,
        StocktakesEntity::class,
        SubstitutionsEntity::class,
        TransferHeadersEntity::class,
        TransferLinesEntity::class,
        UnitsEntity::class,
        UsersEntity::class,
        WasteEntity::class,
        WorkerAdjustmentsEntity::class,
        WorkerAdvancesEntity::class,
        WorkerPaymentsEntity::class,
        WorkerSettlementsEntity::class,
        WorkersEntity::class,
        ShopSettingsEntity::class,
        ImportBatchesEntity::class,
        ExternalIdsEntity::class,
        ImportConflictsEntity::class,
        CreateRequestResultsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun createRequestDao(): CreateRequestDao
    abstract fun paymentDao(): PaymentDao
    abstract fun shopSettingsDao(): ShopSettingsDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun productionDao(): ProductionDao
    abstract fun auditDao(): AuditDao
    abstract fun workerLedgerDao(): WorkerLedgerDao
    abstract fun customerBalanceDao(): CustomerBalanceDao
    abstract fun masterDataDao(): com.alamer.bakery.data.db.dao.MasterDataDao
    abstract fun m6Dao(): com.alamer.bakery.data.db.dao.M6Dao
    abstract fun m7Dao(): M7Dao

    companion object {
        const val NAME = "alamer.db"

        /** يُضاف عبر Room.databaseBuilder(...) — يستبدل جداول Room بالمخطط المرجعي الدقيق. */
        val SCHEMA_CALLBACK: Callback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                for (table in ReferenceSchemaSql.DROP_TABLES) {
                    db.execSQL("DROP TABLE IF EXISTS \"$table\"")
                }
                for (sql in ReferenceSchemaSql.REFERENCE_DDL) {
                    db.execSQL(sql)
                }
                for (sql in ReferenceSchemaSql.ADDITIONS_DDL) {
                    db.execSQL(sql)
                }
                createPerformanceIndexes(db)
                ensureDefaultOwnerSession(db)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                createPerformanceIndexes(db)
                ensureDefaultOwnerSession(db)
            }

            private fun ensureDefaultOwnerSession(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT OR IGNORE INTO users (id, username, is_owner, is_active, created_at) " +
                        "VALUES (1,'owner',1,1,datetime('now','localtime'))"
                )
                db.execSQL("INSERT OR REPLACE INTO app_session (id,user_id) VALUES (1,1)")
            }

            private fun createPerformanceIndexes(db: SupportSQLiteDatabase) {
                for (sql in ReferenceSchemaSql.PERFORMANCE_INDEX_DDL) {
                    db.execSQL(sql)
                }
            }
        }
    }
}
