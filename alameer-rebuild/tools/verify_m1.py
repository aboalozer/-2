#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
التحقق الخفيف M0/M1 — مخبز العامر (com.alamer.bakery)

1) يستخرج DDL الإنتاج حرفياً من ReferenceSchemaSql.kt (REFERENCE_DDL + ADDITIONS_DDL)
   ويستنسخه في قاعدة اختبار معزولة (:memory:).
2) يطابق الجداول/الأعمدة/الفهارس/المشغّلات/العروض مع قاعدة بيانات العامر المعدله.db،
   ويصرّح صراحةً بكل إضافة مقصودة (5 جداول + أعمدة request_id + فهارس تفريدها).
3) PRAGMA integrity_check = ok وPRAGMA foreign_key_check فارغ.
4) T11 على قاعدة معزولة: نفس request_id يُعيد أول مرجع بلا تكرار؛ معرّف جديد عملية جديدة.
5) الحراسات: منع حذف إيصالات التسديد/الفواتير/المصروفات/المستخدمين، تجميد الفاتورة
   وسطورها، ثبات الجرد المعتمد، عدم تعديل حركات المخزون.

الاستخدام (من جذر المشروع):
    python3 tools/verify_m1.py --reference-db "/path/قاعدة بيانات العامر المعدله.db"

المُعتمد: آخر سطر «الناجح: X / Y» وX = Y.
"""

import argparse
import os
import re
import sqlite3
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)

# جداول الإنشاء المالية/المخزنية التي تحمل request_id (T11) — إضافة مقصودة موثّقة
REQUEST_ID_TABLES = [
    "invoices", "payments", "returns", "substitutions", "expenses", "other_income",
    "production_entries", "inventory_movements", "waste", "adjustments", "transfer_headers",
    "stocktakes", "worker_advances", "worker_payments", "worker_settlements",
    "worker_adjustments", "customer_transactions", "cash_actual",
]

# أشكال الجداول الخمسة المضافة (أسماء الأعمدة وأنواعها — الإضافات مقصودة وموثّقة)
ADDED_TABLES_SHAPES = {
    "shop_settings": [("key", "TEXT"), ("value", "TEXT"), ("updated_at", "TEXT"), ("updated_by", "INTEGER")],
    "import_batches": [("id", "INTEGER"), ("source_file", "TEXT"), ("status", "TEXT"),
                       ("started_at", "TEXT"), ("finished_at", "TEXT"), ("summary", "TEXT")],
    "external_ids": [("id", "INTEGER"), ("batch_id", "INTEGER"), ("entity_type", "TEXT"),
                     ("external_id", "TEXT"), ("local_id", "INTEGER"), ("created_at", "TEXT")],
    "import_conflicts": [("id", "INTEGER"), ("batch_id", "INTEGER"), ("entity_type", "TEXT"),
                         ("external_id", "TEXT"), ("field", "TEXT"), ("existing_value", "TEXT"),
                         ("imported_value", "TEXT"), ("resolution", "TEXT"), ("created_at", "TEXT")],
    "create_request_results": [("request_id", "TEXT"), ("entity_type", "TEXT"),
                               ("entity_id", "TEXT"), ("created_at", "TEXT")],
}

PASS, FAIL = 0, 0


def check(ok, label, detail=""):
    global PASS, FAIL
    if ok:
        PASS += 1
        print(f"  ✓ {label}")
    else:
        FAIL += 1
        extra = f" — {detail}" if detail else ""
        print(f"  ✗ {label}{extra}")
    return ok


# ---------- استخراج DDL من المصدر المولَّد ----------

def extract_block(src: str, var: str):
    m = re.search(r"val %s(?::\s*List<String>)?\s*=\s*listOf\((.*?)\n    \)" % var, src, re.S)
    if not m:
        raise SystemExit(f"لم يُعثر على كتلة {var} في ReferenceSchemaSql.kt")
    stmts = re.findall(r'"""(.*?)"""', m.group(1), re.S)
    return [s.replace("${'$'}", "$").replace("${'\"\"\"'}", '"""') for s in stmts]


def load_ddl(kt_path: str):
    src = open(kt_path, encoding="utf-8").read()
    return extract_block(src, "REFERENCE_DDL"), extract_block(src, "ADDITIONS_DDL")


# ---------- بصمة المخطط ----------

def schema_of(conn):
    tables = {}
    for (name,) in conn.execute(
        "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'"
    ).fetchall():
        cols = [(r[1], r[2], r[3], r[4], r[5]) for r in conn.execute(f'PRAGMA table_info("{name}")')]
        fks = sorted(
            (r[2], r[3], r[4], r[5], r[6]) for r in conn.execute(f'PRAGMA foreign_key_list("{name}")')
        )
        idx = {}
        for r in conn.execute(f'PRAGMA index_list("{name}")'):
            iname, uniq, origin, partial = r[1], r[2], r[3], r[4]
            icols = tuple(x[2] for x in conn.execute(f'PRAGMA index_info("{iname}")'))
            idx[iname] = (uniq, origin, partial, icols)
        tables[name] = {"cols": cols, "fks": fks, "idx": idx}
    triggers = {n: s for n, s in conn.execute("SELECT name, sql FROM sqlite_master WHERE type='trigger'")}
    views = {n: s for n, s in conn.execute("SELECT name, sql FROM sqlite_master WHERE type='view'")}
    return {"tables": tables, "triggers": triggers, "views": views}


def derive_additions(add_stmts):
    add_tables, add_cols, add_idx = set(), set(), set()
    for s in add_stmts:
        m = re.search(r'CREATE TABLE (?:IF NOT EXISTS )?"?(\w+)"?', s, re.I)
        if m:
            add_tables.add(m.group(1))
        m = re.search(r'ALTER TABLE "?(\w+)"? ADD COLUMN "?(\w+)"?', s, re.I)
        if m:
            add_cols.add((m.group(1), m.group(2)))
        m = re.search(r'CREATE (?:UNIQUE )?INDEX (?:IF NOT EXISTS )?"?(\w+)"?', s, re.I)
        if m:
            add_idx.add(m.group(1))
    return add_tables, add_cols, add_idx


# ---------- عمليات T11 (نفس منطق T11Service حرفياً) ----------

def t11_create(conn, request_id, entity_type, insert_sql):
    """نفس T11Service.create: استعلام المرجع ← إدراج السجل ← تسجيل النتيجة (ذرّية)."""
    if not request_id.strip():
        raise ValueError("request_id مطلوب (T11)")
    row = conn.execute(
        "SELECT entity_id FROM create_request_results WHERE request_id = ?", (request_id,)
    ).fetchone()
    if row is not None:
        return int(row[0]), True
    conn.execute(insert_sql)
    entity_id = conn.execute("SELECT last_insert_rowid()").fetchone()[0]
    conn.execute(
        "INSERT INTO create_request_results (request_id, entity_type, entity_id, created_at) "
        "VALUES (?, ?, ?, datetime('now','localtime'))",
        (request_id, entity_type, str(entity_id)),
    )
    conn.commit()
    return int(entity_id), False


def expect_blocked(fn, keyword):
    """ينتظر فشل تشغيل يحمل رسالة منع تتضمن الكلمة المفتاحية."""
    try:
        fn()
        return False, "لم يُمنع (لا خطأ)"
    except sqlite3.Error as e:
        msg = str(e)
        return (keyword in msg), msg


def setup_session(conn):
    """جلسة المصادقة كما في التطبيق: أول مستخدم (bootstrap) مالك نشط في app_session id=1
    (مشغّلات الصلاحيات trg_perm_* تسمح تلقائياً للمالك النشط — trg_perm_8 يسمح بإنشاء أول مستخدم)."""
    conn.execute("INSERT INTO users (username, is_owner, is_active) VALUES ('tester', 1, 1)")
    conn.execute("INSERT INTO app_session (id, user_id) VALUES (1, 1)")
    conn.commit()


def seed_base(conn):
    """بيانات أساسية لازمة للقيود الأجنبية (عميل + وحدة + منتج) — ليست بيانات إنتاج."""
    setup_session(conn)
    conn.execute("INSERT INTO customers (name, is_active, created_at) VALUES ('عميل اختبار', 1, '2026-12-19 10:00:00')")
    conn.execute("INSERT INTO units (name, is_active, created_at) VALUES ('قطعة', 1, '2026-12-19 10:00:00')")
    conn.execute(
        "INSERT INTO products (name, unit_id, wholesale_price, retail_price, is_active, created_at) "
        "VALUES ('منتج اختبار', 1, 100, 120, 1, '2026-12-19 10:00:00')"
    )
    conn.commit()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument(
        "--kt",
        default=os.path.join(ROOT, "core/data/src/main/kotlin/com/alamer/bakery/data/db/ReferenceSchemaSql.kt"),
    )
    ap.add_argument("--reference-db", required=True, help="مسار قاعدة بيانات العامر المعدله.db (قراءة فقط)")
    args = ap.parse_args()

    ref_ddl, add_ddl = load_ddl(args.kt)
    print(f"=== التحقق الخفيف M0/M1 — مخبز العامر ===")
    print(f"DDL المرجعي: {len(ref_ddl)} بياناً | الإضافات: {len(add_ddl)} بياناً")

    # 1) قاعدة الاختبار المعزولة
    fresh = sqlite3.connect(":memory:")
    fresh.execute("PRAGMA foreign_keys = ON")
    replay_err = None
    for s in ref_ddl + add_ddl:
        try:
            fresh.executescript(s)
        except sqlite3.Error as e:
            replay_err = f"{e} | البيان: {s[:90]}"
            break
    print("\n[1] استنساخ المخطط")
    check(replay_err is None, "تنفيذ REFERENCE_DDL + ADDITIONS_DDL كاملاً", replay_err or "")

    ref = sqlite3.connect(f"file:{args.reference_db}?mode=ro", uri=True)
    f_sig, r_sig = schema_of(fresh), schema_of(ref)
    add_tables, add_cols, add_idx = derive_additions(add_ddl)

    # 2) الجداول
    print("\n[2] الجداول والأعمدة")
    exp_tables = set(r_sig["tables"]) | add_tables
    check(set(f_sig["tables"]) == exp_tables,
          f"الجداول = {len(r_sig['tables'])} مرجعية + {len(add_tables)} مضافات",
          f"فرق: {set(f_sig['tables']) ^ exp_tables}")

    cols_ok, cols_bad = True, []
    req_cols_ok, req_cols_bad = True, []
    for t, rmeta in r_sig["tables"].items():
        fcols_all = f_sig["tables"][t]["cols"]
        fcols = [c for c in fcols_all if c[0] != "request_id"]
        if fcols != rmeta["cols"]:
            cols_ok = False
            cols_bad.append(t)
        extra = [c for c in fcols_all if c[0] == "request_id"]
        if t in REQUEST_ID_TABLES:
            if len(extra) != 1 or extra[0][1] != "TEXT":
                req_cols_ok = False
                req_cols_bad.append(t)
        elif extra:
            req_cols_ok = False
            req_cols_bad.append(t)
    check(cols_ok, "أعمدة الجداول المرجعية مطابقة حرفياً", f"متخالفة: {cols_bad}")
    check(req_cols_ok, f"عمود request_id (TEXT) على {len(REQUEST_ID_TABLES)} جدول إنشاء فقط",
          f"متخالفة: {req_cols_bad}")

    shapes_ok, shapes_bad = True, []
    for t, exp in ADDED_TABLES_SHAPES.items():
        got = [(c[0], c[1]) for c in f_sig["tables"].get(t, {}).get("cols", [])]
        if got != exp:
            shapes_ok = False
            shapes_bad.append(t)
    check(shapes_ok, "أشكال الجداول الخمسة المضافة مطابقة", f"متخالفة: {shapes_bad}")

    # 3) المفاتيح الأجنبية وقيود CHECK
    print("\n[3] المفاتيح الأجنبية والقيود")
    fks_ok, fks_bad = True, []
    fk_total = 0
    for t, rmeta in r_sig["tables"].items():
        fk_total += len(rmeta["fks"])
        if f_sig["tables"][t]["fks"] != rmeta["fks"]:
            fks_ok = False
            fks_bad.append(t)
    check(fks_ok, f"مفاتيح FK مطابقة ({fk_total} قيداً — بلا إسقاط)", f"متخالفة: {fks_bad}")
    seed_base(fresh)  # جلسة مالك + بيانات أساسية للقيود الأجنبية قبل الفحوص الحية
    try:
        fresh.execute(
            "INSERT INTO expenses (expense_date, name, amount, created_by, created_at) "
            "VALUES ('2026-12-19','اختبار FK',1,999999,'2026-12-19 10:00:00')"
        )
        check(False, "FK تُمنع الأعمدة غير المطابقة (created_by غير موجود)")
        fresh.rollback()
    except sqlite3.Error:
        check(True, "FK تُمنع الأعمدة غير المطابقة (created_by غير موجود)")
    try:
        fresh.execute(
            "INSERT INTO payments (customer_id, amount, pay_date, status, source_type, line_no, created_by, created_at) "
            "VALUES (1,-5,'2026-12-19','active','manual',1,1,'2026-12-19 10:00:00')"
        )
        check(False, "قيد CHECK (amount>0) يعمل في payments")
        fresh.rollback()
    except sqlite3.Error:
        check(True, "قيد CHECK (amount>0) يعمل في payments")

    # 4) الفهارس
    print("\n[4] الفهارس")
    idx_ok, idx_bad = True, []
    for t, rmeta in r_sig["tables"].items():
        fidx = dict(f_sig["tables"][t]["idx"])
        ridx = dict(rmeta["idx"])
        for extra_name in (f"ux_{t}_request_id",):
            if t in REQUEST_ID_TABLES:
                got = fidx.pop(extra_name, None)
                if got is None or got[0] != 1:
                    idx_ok, idx_bad = False, idx_bad + [t + ":" + extra_name]
                elif got[3] != ("request_id",):
                    idx_ok, idx_bad = False, idx_bad + [t + ":" + extra_name + " أعمدة"]
            elif extra_name in fidx:
                idx_ok, idx_bad = False, idx_bad + [t + ":" + extra_name + " غير متوقع"]
        if fidx != ridx:
            idx_ok = False
            idx_bad.append(t)
    check(idx_ok, "الفهارس مطابقة + فهارس تفرد ux_*_request_id على 18 جدول إنشاء", f"متخالفة: {idx_bad}")

    add_idx_ok = add_idx <= set().union(*[set(m["idx"]) for m in f_sig["tables"].values()]) if add_idx else True
    check(add_idx_ok, f"فهارس الإضافات المقصودة موجودة ({len(add_idx)})", str(add_idx))

    ux_ext = f_sig["tables"].get("external_ids", {}).get("idx", {})
    ext_unique = any(v[0] == 1 and v[3] == ("entity_type", "external_id") for v in ux_ext.values())
    check(ext_unique, "تفرد (entity_type, external_id) في external_ids")
    ux_crr = f_sig["tables"].get("create_request_results", {}).get("idx", {})
    crr_pk = [c for c in f_sig["tables"].get("create_request_results", {}).get("cols", [])
              if c[0] == "request_id" and c[4] == 1]
    check(bool(crr_pk), "create_request_results: request_id هو المفتاح الأساسي (PK)")

    # 5) المشغّلات والعروض
    print("\n[5] المشغّلات والعروض")
    check(f_sig["triggers"] == r_sig["triggers"],
          f"المشغّلات مطابقة حرفياً ({len(r_sig['triggers'])} مشغّلاً — بلا إسقاط)",
          f"فرق الأسماء: {set(f_sig['triggers']) ^ set(r_sig['triggers'])}")
    check(f_sig["views"] == r_sig["views"], "العروض مطابقة (v_stock_balance)", "")

    # 6) السلامة
    print("\n[6] سلامة القاعدة")
    ic = fresh.execute("PRAGMA integrity_check").fetchone()[0]
    check(ic == "ok", "PRAGMA integrity_check = ok", ic)
    fkc = fresh.execute("PRAGMA foreign_key_check").fetchall()
    check(not fkc, "PRAGMA foreign_key_check فارغ", str(fkc[:3]))
    check(fresh.execute("PRAGMA foreign_keys").fetchone()[0] == 1, "PRAGMA foreign_keys = ON")

    # 7) T11 على قاعدة معزولة
    print("\n[7] T11 — منع تكرار الإنشاء (على قاعدة معزولة)")
    ins = ("INSERT INTO expenses (expense_date, name, amount, created_by, created_at) "
           "VALUES ('2026-12-19','مصروف تجريبي',100,1,'2026-12-19 10:00:00')")

    id1, rep1 = t11_create(fresh, "req-1", "expenses", ins)
    check((not rep1) and id1 > 0, "طلب أول: عملية جديدة (replayed=false)")
    id2, rep2 = t11_create(fresh, "req-1", "expenses", ins)
    check(rep2 and id2 == id1, "إعادة نفس request_id: لا تكرار وإعادة أول مرجع (replayed=true)")
    n = fresh.execute("SELECT count(*) FROM expenses").fetchone()[0]
    check(n == 1, "لا تكرار صف في expenses بعد إعادة الطلب", f"العدد={n}")
    id3, rep3 = t11_create(fresh, "req-2", "expenses", ins)
    check((not rep3) and id3 != id1, "معرّف جديد: عملية جديدة")
    try:
        fresh.execute(
            "INSERT INTO create_request_results (request_id, entity_type, entity_id, created_at) "
            "VALUES ('req-1','expenses','999','2026-12-19 10:00:00')"
        )
        check(False, "الفهرس الفريد يمنع التكرار المباشر في create_request_results")
        fresh.rollback()
    except sqlite3.Error:
        check(True, "الفهرس الفريد يمنع التكرار المباشر في create_request_results")
    try:
        t11_create(fresh, "   ", "expenses", ins)
        check(False, "request_id فارغ مرفوض")
    except ValueError:
        check(True, "request_id فارغ مرفوض")
    fresh.execute(
        "INSERT INTO payments (receipt_no, customer_id, amount, pay_date, status, source_type, line_no, created_by, created_at, request_id) "
        "VALUES ('R-0',1,50,'2026-12-19','active','manual',1,1,'2026-12-19 10:00:00','req-1')"
    )
    fresh.commit()
    check(True, "نفس request_id مسموح في جدول آخر (التفرد لكل جدول)")

    # 8) الحراسات
    print("\n[8] الحراسات — منع الحذف والتجميد")
    fresh.execute(
        "INSERT INTO payments (receipt_no, customer_id, amount, pay_date, status, source_type, line_no, created_by, created_at) "
        "VALUES ('R-1',1,50,'2026-12-19','active','manual',1,1,'2026-12-19 10:00:00')"
    )
    fresh.execute(
        "INSERT INTO invoices (invoice_no, invoice_type, payment_method, customer_id, invoice_date, "
        "total, paid, credit_used, debt_added, status, edit_open, created_by, created_at) "
        "VALUES ('INV-1','wholesale','cash',1,'2026-12-19',200,0,0,0,'active',0,1,'2026-12-19 10:00:00')"
    )
    fresh.execute(
        "INSERT INTO invoice_lines (invoice_id, line_no, product_id, qty, unit_price, line_total, created_at) "
        "VALUES (1,1,1,2,100,200,'2026-12-19 10:00:00')"
    )
    fresh.commit()

    ok, msg = expect_blocked(lambda: fresh.execute("DELETE FROM payments WHERE id=1").fetchall(), "الإيصالات لا تُحذف")
    check(ok, "منع حذف إيصالات التسديد (trg_no_del_payments)", msg)
    ok, msg = expect_blocked(lambda: fresh.execute("DELETE FROM invoices WHERE id=1").fetchall(), "الفواتير لا تُحذف")
    check(ok, "منع حذف الفواتير", msg)
    ok, msg = expect_blocked(lambda: fresh.execute("DELETE FROM expenses WHERE id=1").fetchall(), "المصروفات لا تُحذف")
    check(ok, "منع حذف المصروفات", msg)
    ok, msg = expect_blocked(lambda: fresh.execute("DELETE FROM users WHERE id=1").fetchall(), "المستخدمون يُعطّلون")
    check(ok, "منع حذف المستخدمين", msg)
    ok, msg = expect_blocked(
        lambda: fresh.execute("UPDATE invoices SET invoice_date='2020-01-01' WHERE id=1").fetchall(), "الفاتورة محفوظة"
    )
    check(ok, "تجميد تاريخ الفاتورة بعد الحفظ (C05)", msg)
    fresh.execute("UPDATE invoices SET edit_open=1 WHERE id=1")
    fresh.execute("UPDATE invoices SET invoice_date='2020-01-01' WHERE id=1")
    fresh.execute("UPDATE invoices SET edit_open=0 WHERE id=1")
    fresh.commit()
    check(fresh.execute("SELECT invoice_date FROM invoices WHERE id=1").fetchone()[0] == "2020-01-01",
          "فتح العملية المراقّبة (edit_open=1) يسمح بالتعديل ثم يُعاد التجميد")
    ok, msg = expect_blocked(
        lambda: fresh.execute("UPDATE invoice_lines SET qty=9 WHERE id=1").fetchall(), "مجمدة"
    )
    check(ok, "تجميد سطور الفاتورة", msg)
    ok, msg = expect_blocked(
        lambda: fresh.execute("DELETE FROM invoice_lines WHERE id=1").fetchall(), "مجمدة"
    )
    check(ok, "منع حذف سطور الفاتورة", msg)
    fresh.execute(
        "INSERT INTO stocktakes (location_type, stocktake_date, status, created_by, created_at) "
        "VALUES ('main','2026-12-19','draft',1,'2026-12-19 10:00:00')"
    )
    fresh.execute("UPDATE stocktakes SET status='approved' WHERE id=1")
    fresh.commit()
    ok, msg = expect_blocked(
        lambda: fresh.execute("UPDATE stocktakes SET stocktake_date='2020-01-01' WHERE id=1").fetchall(), "الجرد المعتمد"
    )
    check(ok, "ثبات الجرد المعتمد (منع التعديل)", msg)
    ok, msg = expect_blocked(
        lambda: fresh.execute("DELETE FROM stocktakes WHERE id=1").fetchall(), "الجرد المعتمد"
    )
    check(ok, "ثبات الجرد المعتمد (منع الحذف)", msg)
    fresh.execute(
        "INSERT INTO inventory_movements (product_id, location_type, movement_type, qty, source_type, source_id, "
        "line_no, movement_date, status, created_by, created_at) "
        "VALUES (1,'main','opening',5,'opening',1,1,'2026-12-19','active',1,'2026-12-19 10:00:00')"
    )
    fresh.commit()
    ok, msg = expect_blocked(
        lambda: fresh.execute("UPDATE inventory_movements SET qty=99 WHERE id=1").fetchall(), "لا تُعدّل"
    )
    check(ok, "منع تعديل حركات المخزون", msg)
    ok, msg = expect_blocked(
        lambda: fresh.execute("DELETE FROM inventory_movements WHERE id=1").fetchall(), "لا تُحذف"
    )
    check(ok, "منع حذف حركات المخزون", msg)

    # 9) دعم JSON1 (مشغّلات التدقيق) — توثيق الفجوة المعروفة عن محاكي Robolectric
    print("\n[9] دعم JSON1 في مشغّلات التدقيق")
    try:
        fresh.execute("INSERT INTO users (username) VALUES ('audit-test')")
        fresh.commit()
        row = fresh.execute("SELECT after_json FROM audit_events WHERE table_name='users' ORDER BY id DESC LIMIT 1").fetchone()
        valid = row is not None and fresh.execute("SELECT json_valid(?)", (row[0],)).fetchone()[0] == 1
        check(valid, "مشغّل التدقيق يعمل وjson_object/json_valid مدعومان (SQLite حقيقي)")
    except sqlite3.Error as e:
        check(False, "مشغّل التدقيق يعمل وjson_object/json_valid مدعومان (SQLite حقيقي)", str(e))

    fresh.close()
    ref.close()
    print(f"\nالناجح: {PASS} / {PASS + FAIL}")
    return 0 if FAIL == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
