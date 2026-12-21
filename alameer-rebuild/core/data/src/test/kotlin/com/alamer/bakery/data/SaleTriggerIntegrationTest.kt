package com.alamer.bakery.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.alamer.bakery.data.db.AppDatabase
import com.alamer.bakery.data.db.entity.CategoriesEntity
import com.alamer.bakery.data.db.entity.CustomersEntity
import com.alamer.bakery.data.db.entity.ProductsEntity
import com.alamer.bakery.data.db.entity.UnitsEntity
import com.alamer.bakery.data.repository.RoomSaleRepository
import com.alamer.bakery.data.repository.SaleLineRequest
import com.alamer.bakery.data.repository.SaleRequest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SaleTriggerIntegrationTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).addCallback(AppDatabase.SCHEMA_CALLBACK).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun createSaleSucceedsForCashCreditAndPartial() {
        db.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type='trigger' AND name='trg_perm_0_invoice_create'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst() && cursor.getLong(0) == 1L)
        }
        db.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM app_session s JOIN users u ON u.id=s.user_id WHERE s.id=1 AND u.is_owner=1 AND u.is_active=1",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst() && cursor.getLong(0) == 1L)
        }
        val now = LocalDateTime.now().toString()
        val dao = db.masterDataDao()
        val unitId = dao.insertUnit(UnitsEntity(name = "قطعة", is_active = 1, created_at = now))
        val categoryId = dao.insertCategory(CategoriesEntity(name = "عام", sort_order = 1, is_active = 1, created_at = now))
        val productId = dao.insertProduct(
            ProductsEntity(
                name = "خبز",
                category_id = categoryId,
                unit_id = unitId,
                wholesale_price = 100,
                retail_price = 120,
                last_sale_price = 120,
                is_active = 1,
                created_at = now,
            )
        )
        val customerId = dao.insertCustomer(CustomersEntity(name = "عميل", is_active = 1, created_at = now))
        val repository = RoomSaleRepository(db)

        listOf(
            Triple("cash", 120L, "نقد"),
            Triple("debt", 0L, "آجل"),
            Triple("partial", 50L, "جزئي"),
        ).forEachIndexed { index, (method, paid, _) ->
            val request = SaleRequest(
                requestId = UUID.randomUUID().toString(),
                invoiceNo = "INV-$index",
                invoiceType = "retail",
                paymentMethod = method,
                creditLabel = if (method == "debt") "آجل" else null,
                customerId = customerId,
                invoiceDate = LocalDate.now().toString(),
                createdBy = 999,
                createdAt = now,
                paid = paid,
                creditUsed = 0,
                lines = listOf(SaleLineRequest(1, productId, 1, 120, 0)),
            )
            assertTrue(repository.create(request).entityId > 0)
        }
    }
}
