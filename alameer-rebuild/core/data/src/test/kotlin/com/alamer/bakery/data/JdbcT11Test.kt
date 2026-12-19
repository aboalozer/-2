package com.alamer.bakery.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T11 على قاعدة معزولة — نفس منطق [com.alamer.bakery.data.db.T11Service] حرفياً
 * (استعلام المرجع ← إدراج السجل ← تسجيل النتيجة) في معاملة ذرية واحدة:
 * - نفس request_id مرتين → لا تكرار وإعادة أول مرجع (replayed).
 * - معرّف جديد → عملية جديدة.
 * - الفهرس الفريد ux_<t>_request_id يمنع التكرار حتى بتجاوز الخدمة.
 */
class JdbcT11Test {

    /** يطابق T11Service.create خطوة بخطوة (موثّق في docs/مخطط-القاعدة.md). */
    private data class CreateResult(val entityId: Long, val replayed: Boolean)

    private fun createExpenseViaSql(
        conn: java.sql.Connection,
        requestId: String,
        name: String,
    ): CreateResult {
        require(requestId.isNotBlank()) { "request_id فارغ مرفوض" }
        conn.autoCommit = false
        try {
            val existing = JdbcTestDb.queryStrings(
                conn,
                "SELECT entity_id FROM create_request_results WHERE request_id = '$requestId'",
            ).firstOrNull()?.firstOrNull()?.toLong()
            if (existing != null) {
                conn.autoCommit = true
                return CreateResult(existing, true)
            }
            JdbcTestDb.exec(
                conn,
                "INSERT INTO expenses (expense_date, name, amount, created_by, created_at, request_id) " +
                    "VALUES ('2026-12-19','$name',100,1,'2026-12-19 10:00:00','$requestId')",
            )
            val id = JdbcTestDb.scalar(conn, "SELECT last_insert_rowid()")!!.toLong()
            JdbcTestDb.exec(
                conn,
                "INSERT INTO create_request_results (request_id, entity_type, entity_id, created_at) " +
                    "VALUES ('$requestId','expenses','$id','2026-12-19 10:00:00')",
            )
            conn.autoCommit = true
            return CreateResult(id, false)
        } catch (e: Exception) {
            conn.rollback(); conn.autoCommit = true; throw e
        }
    }

    private fun openWithUser() = JdbcTestDb.open().also {
        JdbcTestDb.exec(it, "INSERT INTO users (username) VALUES ('tester')")
    }

    @Test
    fun firstRequestCreates() {
        openWithUser().use { conn ->
            val r = createExpenseViaSql(conn, "req-1", "مصروف أول")
            assertEquals(false, r.replayed)
            assertTrue(r.entityId > 0)
            assertEquals("1", JdbcTestDb.scalar(conn, "SELECT count(*) FROM expenses"))
            assertEquals("1", JdbcTestDb.scalar(conn, "SELECT count(*) FROM create_request_results"))
        }
    }

    @Test
    fun replaySameRequestIdDoesNotDuplicate() {
        openWithUser().use { conn ->
            val first = createExpenseViaSql(conn, "req-1", "مصروف")
            val again = createExpenseViaSql(conn, "req-1", "مصروف مكرر")
            assertEquals(true, again.replayed)
            assertEquals("يُعيد أول مرجع", first.entityId, again.entityId)
            assertEquals("لا تكرار في expenses", "1", JdbcTestDb.scalar(conn, "SELECT count(*) FROM expenses"))
            assertEquals("1", JdbcTestDb.scalar(conn, "SELECT count(*) FROM create_request_results"))
        }
    }

    @Test
    fun newRequestIdAllowsNewOperation() {
        openWithUser().use { conn ->
            createExpenseViaSql(conn, "req-1", "أول")
            val r2 = createExpenseViaSql(conn, "req-2", "ثاني")
            assertEquals(false, r2.replayed)
            assertEquals("2", JdbcTestDb.scalar(conn, "SELECT count(*) FROM expenses"))
        }
    }

    @Test
    fun uniqueIndexBackstopBlocksDuplicateRequestId() {
        openWithUser().use { conn ->
            createExpenseViaSql(conn, "req-1", "أول")
            val err = runCatching {
                JdbcTestDb.exec(
                    conn,
                    "INSERT INTO create_request_results (request_id, entity_type, entity_id, created_at) " +
                        "VALUES ('req-1','expenses','999','2026-12-19 10:00:00')",
                )
            }.exceptionOrNull()
            assertTrue("الفهرس الفريد يمنع التكرار المباشر", err != null)
        }
    }

    @Test
    fun blankRequestIdRejected() {
        openWithUser().use { conn ->
            val err = runCatching { createExpenseViaSql(conn, "  ", "م") }.exceptionOrNull()
            assertTrue("request_id فارغ مرفوض", err is IllegalArgumentException)
        }
    }

    @Test
    fun requestIdScopedPerTable() {
        openWithUser().use { conn ->
            // نفس المعرّف في جدولين مختلفين مسموح (التفرد لكل جدول على حدة)
            createExpenseViaSql(conn, "req-x", "مصروف")
            JdbcTestDb.exec(
                conn,
                "INSERT INTO payments (customer_id, pay_date, amount, created_by, created_at, request_id) " +
                    "VALUES (1,'2026-12-19',50,1,'2026-12-19 10:00:00','req-x')",
            )
            assertEquals("1", JdbcTestDb.scalar(conn, "SELECT count(*) FROM payments WHERE request_id='req-x'"))
        }
    }
}
