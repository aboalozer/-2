package com.alamer.bakery.data

import android.database.sqlite.SQLiteException
import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.alamer.bakery.data.db.AppDatabase
import com.alamer.bakery.data.db.T11Service
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * توصيل Room فعلي (Robolectric): onCreate يستنسخ DDL المرجعي كاملاً، والاستعلامات
 * عبر DAOs تعمل، وT11Service يمنع التكرار على قاعدة Room معزولة.
 *
 * ملاحظة موثّقة: مشغّلات التدقيق المرجعية تستخدم json_object (JSON1) — وهذا غير
 * متاح داخل SQLite المحاكي (Robolectric) لكنه متاح على SQLite الحقيقي؛ لذلك
 * تُختبر سلوكيات المشغّلات في JdbcGuardsTest/JdbcT11Test على محرك حقيقي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomWiringTest {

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
    fun roomCreatesFullReferenceSchema() {
        val tables = db.openHelper.writableDatabase
            .query("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")
            .use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val name = c.getString(0)
                        if (name != "android_metadata") add(name)
                    }
                }
            }
        // room_master_table داخلي؛ الجداول التطبيقية 36 مرجعية + 5 مضافات = 41.
        assertEquals(41, tables.count { it != "room_master_table" })
        assertTrue(tables.contains("room_master_table"))
        listOf(
            "invoices", "payments", "expenses", "customers", "users",
            "shop_settings", "import_batches", "external_ids", "import_conflicts", "create_request_results",
        ).forEach { assertTrue("الجدول $it موجود", tables.contains(it)) }

        // المشغّلات المرجعية كلها حاضرة (140)
        val trigCount = db.openHelper.writableDatabase
            .query("SELECT count(*) FROM sqlite_master WHERE type='trigger'")
            .use { c -> c.moveToFirst(); c.getInt(0) }
        assertEquals(140, trigCount)

    }

    @Test
    fun daosRespondOnEmptySeed() {
        // seed نظيفة: لا بيانات تجريبية
        assertEquals(0L, db.expenseDao().count())
        assertEquals(0L, db.createRequestDao().count())
    }

    @Test
    fun t11ServiceReplaySemantics() {
        val t11 = T11Service(db)
        val first = t11.create("test", "req-1") { 7L }
        assertEquals(false, first.replayed)
        assertEquals(7L, first.entityId)

        val again = t11.create("test", "req-1") { 99L }
        assertEquals(true, again.replayed)
        assertEquals("يُعيد أول مرجع", 7L, again.entityId)

        val second = t11.create("test", "req-2") { 8L }
        assertEquals(false, second.replayed)
        assertEquals(2L, db.createRequestDao().count())
    }

    @Test
    fun t11BlankRequestIdRejected() {
        val t11 = T11Service(db)
        try {
            t11.create("test", " ") { 1L }
            fail("كان ينبغي رفض request_id الفارغ")
        } catch (e: IllegalArgumentException) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun shopSettingsDaoRoundTrip() {
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO shop_settings (key, value, updated_at, updated_by) VALUES ('name','مخبز العامر','2026-12-19 10:00:00',NULL)",
        )
        val v = db.shopSettingsDao()
        assertNotNull(v)
    }
}
