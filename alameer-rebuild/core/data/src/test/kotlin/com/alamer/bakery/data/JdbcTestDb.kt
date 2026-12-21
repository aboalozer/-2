package com.alamer.bakery.data

import com.alamer.bakery.data.db.ReferenceSchemaSql
import java.sql.Connection
import java.sql.DriverManager

/**
 * قاعدة اختبار معزولة على SQLite حقيقي (xerial sqlite-jdbc — مدعوم بـ JSON1 مثل
 * الأدوات المرجعية python sqlite3). يُستنسخ نفس DDL الإنتاج حرفياً:
 * [ReferenceSchemaSql.REFERENCE_DDL] ثم [ReferenceSchemaSql.ADDITIONS_DDL].
 *
 * ملاحظة موثّقة: SQLite داخل Robolectric runtime بلا دوال JSON1 (json_object)،
 * بينما مشغّلات التدقيق المرجعية تعتمد عليها — لذا تُنفَّذ اختبارات القاعدة على
 * محرك SQLite الحقيقي هنا، وتبقى اختبارات توصيل Room في RoomWiringTest.
 */
object JdbcTestDb {

    fun open(): Connection {
        Class.forName("org.sqlite.JDBC")
        val conn = DriverManager.getConnection("jdbc:sqlite::memory:")
        conn.createStatement().use { st ->
            st.execute("PRAGMA foreign_keys = ON")
            ReferenceSchemaSql.REFERENCE_DDL.forEach { st.execute(it) }
            ReferenceSchemaSql.ADDITIONS_DDL.forEach { st.execute(it) }
            st.execute("INSERT OR IGNORE INTO users (id, username, is_owner, is_active) VALUES (1, 'owner', 1, 1)")
            st.execute("INSERT OR REPLACE INTO app_session (id, user_id) VALUES (1, 1)")
            st.execute("INSERT INTO customers (name) VALUES ('عميل افتراضي')")
        }
        return conn
    }

    fun queryStrings(conn: Connection, sql: String): List<List<String?>> =
        conn.createStatement().use { st ->
            st.executeQuery(sql).use { rs ->
                val cols = rs.metaData.columnCount
                val out = mutableListOf<List<String?>>()
                while (rs.next()) {
                    out += (1..cols).map { rs.getString(it) }
                }
                out
            }
        }

    fun exec(conn: Connection, sql: String) {
        conn.createStatement().use { it.execute(sql) }
    }

    /** أول عمود في أول صف أو null. */
    fun scalar(conn: Connection, sql: String): String? =
        queryStrings(conn, sql).firstOrNull()?.firstOrNull()
}
