package com.alamer.bakery.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * حراسة القاعدة (C04/C05 وأخواتها) — مكافئ test_db01/db02 على مستوى القاعدة:
 * عدم حذف إيصالات التسديد والفواتير والمصروفات، تجميد الفاتورة وسطورها بعد الحفظ،
 * ثبات الجرد المعتمد، عدم تعديل حركات المخزون، ومنع حذف المستخدمين.
 */
class JdbcGuardsTest {

    private fun seeded(): java.sql.Connection {
        val conn = JdbcTestDb.open()
        JdbcTestDb.exec(conn, "INSERT INTO users (username) VALUES ('tester')")
        JdbcTestDb.exec(conn, "INSERT INTO customers (name) VALUES ('عميل اختبار')")
        JdbcTestDb.exec(conn, "INSERT INTO units (name) VALUES ('حبة')")
        JdbcTestDb.exec(conn, "INSERT INTO products (name, unit_id) VALUES ('منتج اختبار',1)")
        JdbcTestDb.exec(
            conn,
            "INSERT INTO invoices (invoice_no, invoice_date, invoice_type, payment_method, customer_id, total, created_by, created_at) " +
                "VALUES ('INV-1','2026-12-19','wholesale','cash',1,200,1,'2026-12-19 10:00:00')",
        )
        JdbcTestDb.exec(
            conn,
            "INSERT INTO invoice_lines (invoice_id, line_no, product_id, qty, unit_price, line_total) " +
                "VALUES (1,1,1,2,100,200)",
        )
        return conn
    }

    private fun assertBlocked(conn: java.sql.Connection, sql: String, keyword: String? = null) {
        val err = runCatching { JdbcTestDb.exec(conn, sql) }.exceptionOrNull()
        assertTrue("ينبغي أن يُمنع: $sql — خطأ=$err", err != null)
        if (keyword != null) {
            assertTrue("رسالة المنع تتضمن '$keyword': ${err?.message}", err!!.message.orEmpty().contains(keyword))
        }
    }

    @Test
    fun paymentsNeverDeleted() {
        seeded().use { conn ->
            JdbcTestDb.exec(
                conn,
                    "INSERT INTO payments (receipt_no, customer_id, pay_date, amount, created_by, created_at) " +
                    "VALUES ('R-1',1,'2026-12-19',50,1,'2026-12-19 10:00:00')",
            )
            assertBlocked(conn, "DELETE FROM payments WHERE id = 1", "الإيصالات لا تُحذف")
        }
    }

    @Test
    fun invoicesNeverDeleted() {
        seeded().use { conn ->
            assertBlocked(conn, "DELETE FROM invoices WHERE id = 1", "الفواتير لا تُحذف")
        }
    }

    @Test
    fun expensesNeverDeleted() {
        seeded().use { conn ->
            JdbcTestDb.exec(
                conn,
                "INSERT INTO expenses (expense_date, name, amount, created_by, created_at) " +
                    "VALUES ('2026-12-19','كهرباء',100,1,'2026-12-19 10:00:00')",
            )
            assertBlocked(conn, "DELETE FROM expenses WHERE id = 1", "المصروفات لا تُحذف")
        }
    }

    @Test
    fun usersNeverDeleted() {
        seeded().use { conn ->
            assertBlocked(conn, "DELETE FROM users WHERE id = 1", "المستخدمون يُعطّلون")
        }
    }

    @Test
    fun invoiceDateImmutable() {
        seeded().use { conn ->
            assertBlocked(conn, "UPDATE invoices SET invoice_date = '2020-01-01' WHERE id = 1", "الفاتورة محفوظة")
            // فتح العملية المراقّبة يسمح بالتعديل ثم يُعاد التجميد
            JdbcTestDb.exec(conn, "UPDATE invoices SET edit_open = 1 WHERE id = 1")
            JdbcTestDb.exec(conn, "UPDATE invoices SET invoice_date = '2020-01-01' WHERE id = 1")
            JdbcTestDb.exec(conn, "UPDATE invoices SET edit_open = 0 WHERE id = 1")
            assertEquals("2020-01-01", JdbcTestDb.scalar(conn, "SELECT invoice_date FROM invoices WHERE id = 1"))
            assertBlocked(conn, "UPDATE invoices SET invoice_date = '2021-01-01' WHERE id = 1")
        }
    }

    @Test
    fun invoiceLinesFrozenUnlessEditOpen() {
        seeded().use { conn ->
            assertBlocked(conn, "UPDATE invoice_lines SET qty = 9 WHERE id = 1", "مجمدة")
            assertBlocked(conn, "DELETE FROM invoice_lines WHERE id = 1", "مجمدة")
            JdbcTestDb.exec(conn, "UPDATE invoices SET edit_open = 1 WHERE id = 1")
            JdbcTestDb.exec(conn, "UPDATE invoice_lines SET qty = 9 WHERE id = 1")
            assertEquals("9", JdbcTestDb.scalar(conn, "SELECT qty FROM invoice_lines WHERE id = 1"))
        }
    }

    @Test
    fun voidedInvoiceIsTerminal() {
        seeded().use { conn ->
            JdbcTestDb.exec(conn, "UPDATE invoices SET edit_open = 1 WHERE id = 1")
            JdbcTestDb.exec(conn, "UPDATE invoices SET status = 'voided', void_reason = 'خطأ' WHERE id = 1")
            // الإلغاء نهائي: لا يُعاد فتحها ولا تُعدّل
            assertBlocked(conn, "UPDATE invoices SET status = 'active' WHERE id = 1")
            JdbcTestDb.exec(conn, "UPDATE invoices SET edit_open = 0 WHERE id = 1")
            assertBlocked(conn, "UPDATE invoices SET invoice_date = '2022-01-01' WHERE id = 1", "محفوظة")
        }
    }

    @Test
    fun approvedStocktakeFrozen() {
        seeded().use { conn ->
            JdbcTestDb.exec(
                conn,
                "INSERT INTO stocktakes (location_type, stocktake_date, status, created_by, created_at) " +
                    "VALUES ('main','2026-12-19','draft',1,'2026-12-19 10:00:00')",
            )
            JdbcTestDb.exec(conn, "UPDATE stocktakes SET status = 'approved' WHERE id = 1")
            assertBlocked(conn, "UPDATE stocktakes SET stocktake_date = '2020-01-01' WHERE id = 1", "الجرد المعتمد")
            assertBlocked(conn, "DELETE FROM stocktakes WHERE id = 1", "الجرد المعتمد")
        }
    }

    @Test
    fun inventoryMovementsImmutable() {
        seeded().use { conn ->
            JdbcTestDb.exec(
                conn,
                "INSERT INTO inventory_movements (movement_date, location_type, movement_type, source_type, source_id, product_id, qty, created_by, created_at) " +
                    "VALUES ('2026-12-19','main','sale','invoice',1,1,5,1,'2026-12-19 10:00:00')",
            )
            assertBlocked(conn, "UPDATE inventory_movements SET qty = 99 WHERE id = 1", "لا تُعدّل")
            assertBlocked(conn, "DELETE FROM inventory_movements WHERE id = 1", "لا تُحذف")
        }
    }

    @Test
    fun integrityCheckOkAfterGuards() {
        seeded().use { conn ->
            assertEquals("ok", JdbcTestDb.scalar(conn, "PRAGMA integrity_check"))
            assertTrue(JdbcTestDb.queryStrings(conn, "PRAGMA foreign_key_check").isEmpty())
        }
    }
}
