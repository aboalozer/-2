package com.alamer.bakery.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.alamer.bakery.data.db.AppDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuickSaleProductQueryTest {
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
    fun quickSaleProductQueryHandlesNullableFields() {
        val database = db.openHelper.writableDatabase
        database.execSQL("DROP TRIGGER IF EXISTS trg_units_audit_i")
        database.execSQL("DROP TRIGGER IF EXISTS trg_products_audit_i")
        database.execSQL("INSERT INTO units(id,name,is_active) VALUES(1,'قطعة',1)")
        database.execSQL(
            "INSERT INTO products(id,name,unit_id,wholesale_price,retail_price,last_sale_price,color,is_active) " +
                "VALUES(1,'خبز',1,120,150,NULL,NULL,1)",
        )

        database.query(
            "SELECT p.id AS product_id,p.name AS product_name,p.retail_price,p.wholesale_price,p.last_sale_price,p.category_id,p.color,u.name AS unit_name " +
                "FROM products p LEFT JOIN units u ON u.id=p.unit_id WHERE p.is_active=1 ORDER BY p.name",
        ).use { cursor ->
            assertEquals(8, cursor.columnCount)
            assertEquals(true, cursor.moveToFirst())

            fun stringColumn(name: String): String? {
                val index = cursor.getColumnIndex(name)
                return if (index >= 0 && !cursor.isNull(index)) cursor.getString(index) else null
            }

            fun longColumn(name: String): Long? {
                val index = cursor.getColumnIndex(name)
                return if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else null
            }

            assertEquals(1L, longColumn("product_id"))
            assertEquals("خبز", stringColumn("product_name"))
            assertEquals(150L, longColumn("retail_price"))
            assertEquals(120L, longColumn("wholesale_price"))
            assertNull(longColumn("last_sale_price"))
            assertNull(longColumn("category_id"))
            assertNull(stringColumn("color"))
            assertEquals("قطعة", stringColumn("unit_name"))
        }
    }
}
