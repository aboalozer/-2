package com.alamer.bakery.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * المطابقة الكاملة مع `قاعدة بيانات العامر المعدله.db` على SQLite حقيقي:
 * الجداول/الأعمدة/القيود/الفهارس/المشغّلات + الإضافات المقصودة الموثّقة صراحةً.
 */
class JdbcSchemaMatchTest {

    private val ref: Map<String, Any> by lazy {
        val text = checkNotNull(javaClass.classLoader.getResourceAsStream("reference-schema.json")) {
            "reference-schema.json غير موجود في test resources"
        }.bufferedReader(Charsets.UTF_8).readText()
        @Suppress("UNCHECKED_CAST")
        jsonParse(text) as Map<String, Any>
    }

    /** الإضافات المقصودة (موثّقة في docs/مخطط-القاعدة.md) — 5 جداول جديدة. */
    private val addedTables = setOf(
        "shop_settings", "import_batches", "external_ids", "import_conflicts", "create_request_results",
    )

    /** جداول الإنشاء التي حصلت على عمود request_id (T11). */
    private val requestIdTables = setOf(
        "invoices", "payments", "returns", "substitutions", "expenses", "other_income",
        "production_entries", "inventory_movements", "waste", "adjustments", "transfer_headers",
        "stocktakes", "worker_advances", "worker_payments", "worker_settlements",
        "worker_adjustments", "customer_transactions", "cash_actual",
    )

    private fun tables(): Map<String, Map<String, Any>> {
        @Suppress("UNCHECKED_CAST")
        return ref["tables"] as Map<String, Map<String, Any>>
    }

    @Test
    fun allReferenceTablesPresentPlusDocumentedAdditions() {
        JdbcTestDb.open().use { conn ->
            val actual = JdbcTestDb.queryStrings(
                conn,
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
            ).map { it[0]!! }.toSet()
            val expected = tables().keys + addedTables
            assertEquals("عدد الجداول = 36 مرجعية + 5 مضافات", expected, actual)
        }
    }

    @Test
    fun columnsMatchExactlyIncludingRequestAdditions() {
        JdbcTestDb.open().use { conn ->
            for ((table, meta) in tables()) {
                @Suppress("UNCHECKED_CAST")
                val refCols = meta["cols"] as List<Map<String, Any?>>
                val actualAll = JdbcTestDb.queryStrings(conn, "PRAGMA table_info(\"$table\")").map { it.drop(1) }
                // العمود المضاف request_id يُستثنى من المطابقة الحرفية ويُفحص ضمن الإضافات
                val actual = actualAll.filter { it[0] != "request_id" }
                val expected = refCols.map {
                    listOf(
                        it["name"] as String,
                        it["type"] as String,
                        (it["notnull"] as Long).toInt().toString(),
                        it["default"] as String?,
                        (it["pk"] as Long).toInt().toString(),
                    )
                }
                assertEquals("أعمدة الجدول $table", expected, actual)
                if (table in requestIdTables) {
                    val reqRow = actualAll.singleOrNull { it[0] == "request_id" }
                    assertEquals("طلب request_id في $table", "TEXT", reqRow?.get(1))
                    assertEquals("طلب request_id nullable في $table", "0", reqRow?.get(2))
                } else if (table !in addedTables) {
                    assertTrue("لا يوجد request_id في $table", actualAll.none { it[0] == "request_id" })
                }
            }
        }
    }

    @Test
    fun indexesMatchIncludingAutoUnique() {
        JdbcTestDb.open().use { conn ->
            for ((table, meta) in tables()) {
                @Suppress("UNCHECKED_CAST")
                val refIdx = meta["indices"] as List<Map<String, Any?>>
                val actual = JdbcTestDb.queryStrings(conn, "PRAGMA index_list(\"$table\")")
                    .filter { row -> row[1] != "ux_${table}_request_id" } // إضافة T11 تُفحص منفصلة
                    .map { row ->
                        val name = row[1]!!
                        val uniq = row[2]!!
                        val cols = JdbcTestDb.queryStrings(conn, "PRAGMA index_info(\"$name\")")
                            .joinToString(",") { it[2] ?: "" }
                        "$name|$uniq|$cols"
                    }.sorted()
                val expected = refIdx.map {
                    @Suppress("UNCHECKED_CAST")
                    "${it["name"]}|${it["unique"]}|${(it["cols"] as List<String?>).joinToString(",") { c -> c ?: "" }}"
                }.sorted()
                assertEquals("فهارس الجدول $table", expected, actual)
            }
        }
    }

    @Test
    fun requestIdColumnsAndUniqueIndexesOn18Tables() {
        JdbcTestDb.open().use { conn ->
            for (table in requestIdTables) {
                val idx = JdbcTestDb.queryStrings(
                    conn,
                    "PRAGMA index_list(\"$table\")",
                ).singleOrNull { it[1] == "ux_${table}_request_id" }
                assertTrue("فهرس التفرد ux_${table}_request_id موجود", idx != null && idx[2] == "1")
                val idxCols = JdbcTestDb.queryStrings(conn, "PRAGMA index_info(\"ux_${table}_request_id\")")
                assertEquals(listOf("request_id"), idxCols.map { it[2] })
            }
            // التفرد الفعلي: نفس request_id (غير فارغ) لا يتكرر في نفس الجدول
            JdbcTestDb.exec(
                conn,
                "INSERT INTO expenses (expense_date, name, amount, created_by, created_at, request_id) " +
                    "VALUES ('2026-12-19','م',1,1,'2026-12-19 10:00:00','dup-1')",
            )
            val dup = runCatching {
                JdbcTestDb.exec(
                    conn,
                    "INSERT INTO expenses (expense_date, name, amount, created_by, created_at, request_id) " +
                        "VALUES ('2026-12-19','م2',1,1,'2026-12-19 10:00:00','dup-1')",
                )
            }.exceptionOrNull()
            assertTrue("التفرد يمنع تكرار request_id", dup != null)
        }
    }

    @Test
    fun triggersMatchReferenceExactly() {
        JdbcTestDb.open().use { conn ->
            val actual = JdbcTestDb.queryStrings(
                conn,
                "SELECT name FROM sqlite_master WHERE type='trigger' ORDER BY name",
            ).map { it[0]!! }.toSet()
            @Suppress("UNCHECKED_CAST")
            val refTriggers = (ref["triggers"] as List<Map<String, Any?>>).map { it["name"] as String }.toSet()
            assertEquals("المشغّلات = 140 مرجعية حرفياً (بلا إضافات مشغّلات)", refTriggers, actual)
        }
    }

    @Test
    fun viewsMatchReference() {
        JdbcTestDb.open().use { conn ->
            val actual = JdbcTestDb.queryStrings(
                conn,
                "SELECT name FROM sqlite_master WHERE type='view'",
            ).map { it[0]!! }.toSet()
            @Suppress("UNCHECKED_CAST")
            val refViews = (ref["views"] as List<Map<String, Any?>>).map { it["name"] as String }.toSet()
            assertEquals(refViews, actual)
        }
    }

    @Test
    fun integrityOkAndForeignKeysEnforced() {
        JdbcTestDb.open().use { conn ->
            assertEquals("ok", JdbcTestDb.scalar(conn, "PRAGMA integrity_check"))
            val fkViolations = JdbcTestDb.queryStrings(conn, "PRAGMA foreign_key_check")
            assertTrue("foreign_key_check فارغ: $fkViolations", fkViolations.isEmpty())
            // FK فعّالة فعلاً: إدخال بمفتاح أب غير موجود يُرفض
            val err = runCatching {
                JdbcTestDb.exec(
                    conn,
                    "INSERT INTO expenses (expense_date, name, amount, created_by, created_at) " +
                        "VALUES ('2026-12-19','م',1,999999,'2026-12-19 10:00:00')",
                )
            }.exceptionOrNull()
            assertTrue("FK تمنع created_by غير موجود", err != null)
        }
    }

    @Test
    fun foreignKeyCountAndCheckConstraintsPreserved() {
        JdbcTestDb.open().use { conn ->
            // 29 قيد FK في المرجع — كل جدول FK يظهر في foreign_key_list
            var fkCount = 0
            for (table in tables().keys) {
                fkCount += JdbcTestDb.queryStrings(conn, "PRAGMA foreign_key_list(\"$table\")").size
            }
            assertEquals(79, fkCount)
            // قيود CHECK محفوظة: amount>0 في payments يُرفض صف سالب
            val err = runCatching {
                JdbcTestDb.exec(
                    conn,
                    "INSERT INTO payments (customer_id, pay_date, amount, created_by, created_at) " +
                        "VALUES (1,'2026-12-19',-5,1,'2026-12-19 10:00:00')",
                )
            }.exceptionOrNull()
            assertTrue("CHECK amount>0 يعمل", err != null)
        }
    }

    @Test
    fun addedTablesColumnsDocumented() {
        JdbcTestDb.open().use { conn ->
            fun cols(table: String) = JdbcTestDb.queryStrings(conn, "PRAGMA table_info(\"$table\")")
                .map { it.drop(1) }.associate { it[0] to it[1] }

            assertEquals(
                mapOf("key" to "TEXT", "value" to "TEXT", "updated_at" to "TEXT", "updated_by" to "INTEGER"),
                cols("shop_settings"),
            )
            assertEquals(
                mapOf(
                    "id" to "INTEGER", "batch_id" to "INTEGER", "entity_type" to "TEXT",
                    "external_id" to "TEXT", "local_id" to "INTEGER", "created_at" to "TEXT",
                ),
                cols("external_ids"),
            )
            // التفرد الموثّق: (entity_type, external_id)
            val ux = JdbcTestDb.queryStrings(conn, "PRAGMA index_list('external_ids')")
                .singleOrNull { it[2] == "1" && it[1] != "sqlite_autoindex_external_ids_1" }
            assertTrue("فهرس تفرد external_ids", ux != null)
        }
    }
}

/* ---------- محلّل JSON مصغّر (بلا مكتبات خارجية) ---------- */
internal fun jsonParse(text: String): Any? {
    val t = text.trim()
    var i = 0
    fun ws() { while (i < t.length && t[i].isWhitespace()) i++ }
    fun string(): String {
        require(t[i] == '"'); i++; val sb = StringBuilder()
        while (t[i] != '"') {
            if (t[i] == '\\') {
                i++
                when (t[i]) {
                    '"', '\\', '/' -> sb.append(t[i])
                    'n' -> sb.append('\n'); 't' -> sb.append('\t'); 'r' -> sb.append('\r')
                    'b' -> sb.append('\b'); 'f' -> sb.append('\u000C')
                    'u' -> { sb.append(t.substring(i + 1, i + 5).toInt(16).toChar()); i += 4 }
                }
            } else sb.append(t[i])
            i++
        }
        i++
        return sb.toString()
    }
    fun value(): Any? {
        ws()
        return when (t[i]) {
            '{' -> {
                i++; val m = LinkedHashMap<String, Any?>()
                ws()
                if (t[i] == '}') { i++; m } else {
                    while (true) {
                        ws(); val k = string(); ws(); require(t[i] == ':'); i++
                        m[k] = value(); ws()
                        when (t[i]) { ',' -> i++; '}' -> { i++; return m }; else -> throw IllegalArgumentException("json at $i") }
                    }
                }
            }
            '[' -> {
                i++; val l = mutableListOf<Any?>()
                ws()
                if (t[i] == ']') { i++; l } else {
                    while (true) {
                        l += value(); ws()
                        when (t[i]) { ',' -> i++; ']' -> { i++; return l }; else -> throw IllegalArgumentException("json at $i") }
                    }
                }
            }
            '"' -> string()
            't' -> { i += 4; true }
            'f' -> { i += 5; false }
            'n' -> { i += 4; null }
            else -> {
                val s = i
                while (i < t.length && (t[i].isDigit() || t[i] in "-+.eE")) i++
                val num = t.substring(s, i)
                if (num.contains('.') || num.contains('e') || num.contains('E')) num.toDouble()
                else num.toLong()
            }
        }
    }
    return value()
}
