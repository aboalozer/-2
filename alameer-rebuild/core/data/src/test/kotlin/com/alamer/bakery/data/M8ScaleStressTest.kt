package com.alamer.bakery.data

import com.alamer.bakery.data.db.ReferenceSchemaSql
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureNanoTime

class M8ScaleStressTest {
    @Test
    fun scaleVolumeQueriesIndexesAndTotals() {
        JdbcTestDb.open().use { conn ->
            ReferenceSchemaSql.PERFORMANCE_INDEX_DDL.forEach { conn.createStatement().use { s -> s.execute(it) } }

            val insertElapsed = measureNanoTime {
                conn.autoCommit = false
                conn.createStatement().use { s ->
                    s.execute("INSERT INTO units(name) VALUES ('قطعة')")
                    repeat(3) { i -> s.execute("INSERT INTO products(name,unit_id) VALUES ('صنف ${i + 1}',1)") }
                }
                conn.prepareStatement(
                    "INSERT INTO invoices(invoice_no,invoice_type,payment_method,customer_id,invoice_date,total,paid,credit_used,debt_added,status,edit_open,created_by) " +
                        "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                ).use { ps ->
                    repeat(2_000) { i ->
                        ps.setString(1, "M8-${i + 1}")
                        ps.setString(2, "retail")
                        ps.setString(3, "cash")
                        ps.setLong(4, 1)
                        ps.setString(5, "2026-12-${((i % 28) + 1).toString().padStart(2, '0')}")
                        ps.setLong(6, i + 1L)
                        ps.setLong(7, i + 1L)
                        ps.setLong(8, 0)
                        ps.setLong(9, 0)
                        ps.setString(10, "active")
                        ps.setInt(11, 0)
                        ps.setLong(12, 1)
                        ps.addBatch()
                    }
                    ps.executeBatch()
                }
                conn.prepareStatement(
                    "INSERT INTO invoice_lines(invoice_id,line_no,product_id,qty,unit_price,line_total) VALUES(?,?,?,?,?,?)",
                ).use { ps ->
                    repeat(2_000) { invoiceIndex ->
                        repeat(3) { lineIndex ->
                            ps.setLong(1, (invoiceIndex + 1).toLong())
                            ps.setInt(2, lineIndex + 1)
                            ps.setLong(3, (lineIndex + 1).toLong())
                            ps.setInt(4, 1)
                            ps.setLong(5, (invoiceIndex + 1).toLong())
                            ps.setLong(6, (invoiceIndex + 1).toLong())
                            ps.addBatch()
                        }
                    }
                    ps.executeBatch()
                }
                conn.prepareStatement(
                    "INSERT INTO expenses(expense_date,name,amount,source_type,created_by) VALUES(?,?,?,?,?)",
                ).use { ps ->
                    repeat(1_000) { i ->
                        ps.setString(1, "2026-12-${((i % 28) + 1).toString().padStart(2, '0')}")
                        ps.setString(2, "مصروف $i")
                        ps.setLong(3, i + 1L)
                        ps.setString(4, "manual")
                        ps.setLong(5, 1)
                        ps.addBatch()
                    }
                    ps.executeBatch()
                }
                conn.prepareStatement(
                    "INSERT INTO payments(customer_id,amount,pay_date,created_by) VALUES(?,?,?,?)",
                ).use { ps ->
                    repeat(1_000) { i ->
                        ps.setLong(1, 1)
                        ps.setLong(2, i + 1L)
                        ps.setString(3, "2026-12-${((i % 28) + 1).toString().padStart(2, '0')}")
                        ps.setLong(4, 1)
                        ps.addBatch()
                    }
                    ps.executeBatch()
                }
                conn.commit()
                conn.autoCommit = true
            }

            fun sum(sql: String): Long = conn.createStatement().use { s ->
                s.executeQuery(sql).use { r -> r.next(); r.getLong(1) }
            }
            val queryElapsed = measureNanoTime {
                assertEquals(2_001_000L, sum("SELECT SUM(total) FROM invoices"))
                assertEquals(6_003_000L, sum("SELECT SUM(line_total) FROM invoice_lines"))
                assertEquals(500_500L, sum("SELECT SUM(amount) FROM expenses"))
                assertEquals(500_500L, sum("SELECT SUM(amount) FROM payments"))
            }

            fun plan(sql: String): String = conn.createStatement().use { s ->
                s.executeQuery("EXPLAIN QUERY PLAN $sql").use { r ->
                    buildString {
                        while (r.next()) append(r.getString(4)).append('|')
                    }
                }
            }
            val invoicePlan = plan("SELECT * FROM invoices WHERE invoice_date >= '2026-12-01' AND customer_id=1")
            val paymentPlan = plan("SELECT * FROM payments WHERE pay_date >= '2026-12-01' AND customer_id=1")
            val expensePlan = plan("SELECT * FROM expenses WHERE expense_date >= '2026-12-01' AND source_type='manual'")
            assertTrue("خطة الفواتير تستخدم فهرساً: $invoicePlan", invoicePlan.contains("ix_m8_invoices_date_customer"))
            assertTrue(
                "خطة المدفوعات تستخدم فهرساً: $paymentPlan",
                paymentPlan.contains("ix_m8_payments_date_customer") ||
                    paymentPlan.contains("ix_payments_cust"),
            )
            assertTrue(
                "خطة المصروفات تستخدم فهرساً: $expensePlan",
                expensePlan.contains("ix_m8_expenses_date_source") ||
                    expensePlan.contains("ix_expenses_date"),
            )

            println("M8_STRESS insert_ms=${insertElapsed / 1_000_000} exact_sum_query_ms=${queryElapsed / 1_000_000}")
            println("M8_STRESS volumes=invoices:2000 lines:6000 expenses:1000 payments:1000")
            println("M8_STRESS plans invoice=$invoicePlan payment=$paymentPlan expense=$expensePlan")
        }
    }
}
