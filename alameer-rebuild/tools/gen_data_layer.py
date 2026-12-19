#!/usr/bin/env python3
"""مولّد طبقة البيانات — مخبز العامر (إعادة بناء نظيفة)
يقرأ المخطط المرجعي الكامل من reference-schema.json (المستخرج من قاعدة بيانات العامر المعدله.db)
ويولّد:
  1) كيانات Room (Entity) لكل جدول مرجعي — دون إسقاط أي حقل.
  2) ReferenceSchemaSql.kt — نص DDL المرجعي الكامل (جداول + فهارس + مشغّلات + عروض) كما هو حرفياً،
     لإعادة تشغيله في RoomDatabase.Callback.onCreate (تصميم موثّق في docs/مخطط-القاعدة.md).
  3) الكيانات الخمسة الجديدة المضافة بإذن (shop_settings, import_batches, external_ids,
     import_conflicts, create_request_results) + أعمدة request_id لجداول الإنشاء.
"""
import json, os, re, sys

ROOT = '/home/user'
SCHEMA_JSON = f'{ROOT}/alameer-verify/reference-schema.json'
DB_PATH = f'{ROOT}/alameer-refs/قاعدة بيانات العامر المعدله.db'
ENTITY_DIR = f'{ROOT}/alameer-rebuild/core/data/src/main/kotlin/com/alamer/bakery/data/db/entity'
SQL_KT = f'{ROOT}/alameer-rebuild/core/data/src/main/kotlin/com/alamer/bakery/data/db/ReferenceSchemaSql.kt'

# جداول الإنشاء المالية/المخزنية التي تحمل request_id (T11) — إضافة مقصودة موثّقة
REQUEST_ID_TABLES = [
    'invoices', 'payments', 'returns', 'substitutions', 'expenses', 'other_income',
    'production_entries', 'inventory_movements', 'waste', 'adjustments',
    'transfer_headers', 'stocktakes', 'worker_advances', 'worker_payments',
    'worker_settlements', 'worker_adjustments', 'customer_transactions', 'cash_actual',
]

KOTLIN_KEYWORDs = {
    'as','break','class','continue','do','else','false','for','fun','if','in','interface','is','null',
    'object','package','return','super','this','throw','true','try','typealias','typeof','val','var',
    'when','while','by','catch','constructor','delegate','dynamic','field','file','finally','get','import',
    'init','param','property','receiver','set','setparam','where','actual','abstract','annotation','companion',
    'const','crossinline','data','enum','expect','external','final','infix','inline','inner','internal',
    'lateinit','noinline','open','operator','out','override','private','protected','public','reified',
    'sealed','suspend','tailrec','vararg',
}

def kname(name: str) -> str:
    """اسم حقل Kotlin آمن."""
    n = re.sub(r'[^A-Za-z0-9_]', '_', name)
    if not n or n[0].isdigit():
        n = '_' + n
    if n in KOTLIN_KEYWORDs:
        return f'`{n}`'
    return n

def kt_type(decl: str, notnull: bool) -> str:
    """تحويل نوع SQLite المعلن إلى نوع Kotlin (انحياز الأنواع)."""
    d = (decl or '').upper()
    if 'INT' in d:
        t = 'Long'
    elif 'CHAR' in d or 'CLOB' in d or 'TEXT' in d or 'DATE' in d or 'TIME' in d:
        t = 'String'
    elif 'BLOB' in d or d == '':
        t = 'ByteArray'
    elif 'REAL' in d or 'FLOA' in d or 'DOUB' in d:
        t = 'Double'
    else:  # NUMERIC/DECIMAL/BOOLEAN/غير ذلك → انحياز NUMERIC
        t = 'Long'
    return t if notnull else f'{t}?'

def colname(name: str) -> str:
    return name.replace('"', '""')

def build_entity(table: str, meta: dict) -> str:
    cols = meta['cols']
    fks = meta['fks']
    idxs = [i for i in meta['indices'] if not i['name'].startswith('sqlite_autoindex')
            and i['cols'] and all(c is not None for c in i['cols'])]
    ddl = meta['sql'] or ''

    pk_cols = [c['name'] for c in sorted(cols, key=lambda c: c['pk']) if c['pk'] > 0]
    single_int_pk = (
        len(pk_cols) == 1
        and pk_cols[0] == cols[0]['name']
        and 'INT' in (cols[0]['type'] or '').upper()
        and 'INTEGER PRIMARY KEY' in ddl.upper().replace(f'"{pk_cols[0]}"', f'"{pk_cols[0]}"')
    )
    # INTEGER PRIMARY KEY = rowid alias فقط يقبل autoGenerate
    m = re.search(re.escape(pk_cols[0]) + r'"\s+INTEGER\s+PRIMARY\s+KEY' if pk_cols else r'(?!)', ddl, re.I)
    m2 = re.search(r'\b' + re.escape(pk_cols[0]) + r'\b\s+INTEGER\s+PRIMARY\s+KEY', ddl, re.I) if pk_cols else None
    auto_gen = bool(m or m2)

    # فهارس FK المطلوبة لغوياً عند Room (كل عمود FK يحتاج فهرساً في التعليقات)
    covered = set()
    for i in idxs:
        for c in i['cols']:
            covered.add(tuple(i['cols']))
    fk_index_defs = []
    used_index_names = {i['name'] for i in idxs}
    for fk in fks:
        key = (fk['from'],)
        if key not in covered:
            nm = f"ix_{table}_{re.sub(r'[^A-Za-z0-9_]', '_', fk['from'])}"
            base, n = nm, 2
            while nm in used_index_names:
                nm = f'{base}_{n}'; n += 1
            used_index_names.add(nm)
            fk_index_defs.append((nm, [fk['from']], False))

    entity_name = ''.join(p.capitalize() for p in table.split('_')) + 'Entity'

    lines = []
    lines.append('package com.alamer.bakery.data.db.entity')
    lines.append('')
    lines.append('import androidx.room.ColumnInfo')
    lines.append('import androidx.room.Entity')
    if pk_cols and len(pk_cols) == 1:
        lines.append('import androidx.room.PrimaryKey')
    if fks or idxs or fk_index_defs:
        lines.append('import androidx.room.ForeignKey')
        lines.append('import androidx.room.Index')
    lines.append('')
    lines.append('/**')
    lines.append(f' * كيان الجدول `{table}` — مطابق حرفياً للمخطط المرجعي')
    lines.append(' * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.')
    lines.append(' * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.')
    lines.append(' */')

    entity_args = [f'tableName = "{table}"']
    if pk_cols and len(pk_cols) > 1:
        pk_list = ', '.join(f'"{colname(p)}"' for p in pk_cols)
        entity_args.append(f'primaryKeys = [{pk_list}]')
    if fks:
        fk_defs = []
        for fk in fks:
            fk_defs.append(
                'ForeignKey(entity = %s::class, parentColumns = ["%s"], childColumns = ["%s"], '
                'onDelete = ForeignKey.%s, onUpdate = ForeignKey.%s)'
                % (entity_name_of(fk['table']), colname(fk['to'] or 'id'), colname(fk['from']),
                   fk_action(fk['on_delete']), fk_action(fk['on_update']))
            )
        entity_args.append('foreignKeys = [\n        ' + ',\n        '.join(fk_defs) + ',\n    ]')
    all_idx = [(i['name'], i['cols'], i['unique']) for i in idxs] + fk_index_defs
    if all_idx:
        idx_defs = []
        for nm, icols, uniq in all_idx:
            icols_s = ', '.join(f'"{colname(c)}"' for c in icols)
            idx_defs.append(f'Index(value = [{icols_s}], unique = {"true" if uniq else "false"}, name = "{nm}")')
        entity_args.append('indices = [\n        ' + ',\n        '.join(idx_defs) + ',\n    ]')

    lines.append('@Entity(')
    for a in entity_args:
        lines.append('    ' + a + ',')
    lines.append(')')
    lines.append(f'data class {entity_name}(')
    for c in cols:
        kn = kname(c['name'])
        kt = kt_type(c['type'], bool(c['notnull']))
        # المفتاح الأساسي لا يكون nullable في الكيان حتى لو أبلغ PRAGMA table_info عكس ذلك
        if pk_cols and len(pk_cols) == 1 and c['name'] == pk_cols[0]:
            kt = kt_type(c['type'], True)
        pk_attr = ''
        if pk_cols and len(pk_cols) == 1 and c['name'] == pk_cols[0]:
            pk_attr = '@PrimaryKey(autoGenerate = true) ' if auto_gen else '@PrimaryKey '
        default = ''
        if c['default'] is not None:
            dv = str(c['default']).strip()
            # تعبيرات غير حرفية (مثل date('now','localtime')) تُغلَّف بأقواس كما في المرجع،
            # وإلا يفشل تحقق Room من الاستعلامات (SQLITE_ERROR near "now")
            literal = (
                (dv.startswith("'") and dv.endswith("'"))
                or dv.startswith('(')
                or dv.upper() == 'NULL'
                or re.fullmatch(r'-?\d+(\.\d+)?', dv)
            )
            if not literal:
                dv = f'({dv})'
            dv = dv.replace('"', '\\"')
            default = f', defaultValue = "{dv}"'
        lines.append(f'    {pk_attr}@ColumnInfo(name = "{colname(c["name"])}"{default})')
        # قيم افتراضية للمعاملات الاختيارية (حقول nullable) والمفاتيح التلقائية
        if c['notnull'] == 0 and kt.endswith('?'):
            lines.append(f'    val {kn}: {kt} = null,')
        elif pk_attr and auto_gen:
            lines.append(f'    val {kn}: {kt} = 0,')
        else:
            lines.append(f'    val {kn}: {kt},')
    lines.append(')')
    return '\n'.join(lines)

def entity_name_of(table: str) -> str:
    return ''.join(p.capitalize() for p in table.split('_')) + 'Entity'

def fk_action(v: str) -> str:
    v = (v or 'NO ACTION').upper().replace(' ', '_')
    return {'NO_ACTION': 'NO_ACTION', 'RESTRICT': 'RESTRICT', 'SET_NULL': 'SET_NULL',
            'SET_DEFAULT': 'SET_DEFAULT', 'CASCADE': 'CASCADE'}.get(v, 'NO_ACTION')

NEW_TABLES_SQL = [
    ('shop_settings', '''CREATE TABLE IF NOT EXISTS "shop_settings" (
  "key" TEXT NOT NULL PRIMARY KEY,
  "value" TEXT,
  "updated_at" TEXT,
  "updated_by" INTEGER,
  FOREIGN KEY("updated_by") REFERENCES "users"("id")
)'''),
    ('import_batches', '''CREATE TABLE IF NOT EXISTS "import_batches" (
  "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
  "source_file" TEXT NOT NULL,
  "status" TEXT NOT NULL DEFAULT 'pending',
  "started_at" TEXT,
  "finished_at" TEXT,
  "summary" TEXT
)'''),
    ('external_ids', '''CREATE TABLE IF NOT EXISTS "external_ids" (
  "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
  "batch_id" INTEGER NOT NULL,
  "entity_type" TEXT NOT NULL,
  "external_id" TEXT NOT NULL,
  "local_id" INTEGER NOT NULL,
  "created_at" TEXT NOT NULL,
  FOREIGN KEY("batch_id") REFERENCES "import_batches"("id")
)'''),
    ('import_conflicts', '''CREATE TABLE IF NOT EXISTS "import_conflicts" (
  "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
  "batch_id" INTEGER NOT NULL,
  "entity_type" TEXT NOT NULL,
  "external_id" TEXT NOT NULL,
  "field" TEXT NOT NULL,
  "existing_value" TEXT,
  "imported_value" TEXT,
  "resolution" TEXT NOT NULL DEFAULT 'pending',
  "created_at" TEXT NOT NULL,
  FOREIGN KEY("batch_id") REFERENCES "import_batches"("id")
)'''),
    ('create_request_results', '''CREATE TABLE IF NOT EXISTS "create_request_results" (
  "request_id" TEXT NOT NULL PRIMARY KEY,
  "entity_type" TEXT NOT NULL,
  "entity_id" TEXT NOT NULL,
  "created_at" TEXT NOT NULL
)'''),
]

NEW_INDEXES_SQL = [
    'CREATE UNIQUE INDEX IF NOT EXISTS "ux_external_ids_entity" ON "external_ids" ("entity_type", "external_id")',
    'CREATE INDEX IF NOT EXISTS "ix_external_ids_batch" ON "external_ids" ("batch_id")',
    'CREATE INDEX IF NOT EXISTS "ix_import_conflicts_batch" ON "import_conflicts" ("batch_id")',
]

def request_id_ddl(table: str):
    add = f'ALTER TABLE "{table}" ADD COLUMN "request_id" TEXT'
    idx = (f'CREATE UNIQUE INDEX IF NOT EXISTS "ux_{table}_request_id" ON "{table}" ("request_id") '
           f'WHERE "request_id" IS NOT NULL')
    return add, idx

NEW_ENTITIES = {
    'shop_settings': '''package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** إعدادات المحل الموحّدة (قرار 4-10) — بديل التكرار القديم demo_shop/app_settings. */
@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "value") val value: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: String?,
    @ColumnInfo(name = "updated_by") val updatedBy: Long?,
)
''',
    'import_batches': '''package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** دفعة استيراد (البنية الأساسية — تُفصَّل في M9 بعد فحص ملف Excel). */
@Entity(tableName = "import_batches")
data class ImportBatchesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "source_file") val sourceFile: String,
    @ColumnInfo(name = "status") val status: String = "pending",
    @ColumnInfo(name = "started_at") val startedAt: String?,
    @ColumnInfo(name = "finished_at") val finishedAt: String?,
    @ColumnInfo(name = "summary") val summary: String?,
)
''',
    'external_ids': '''package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** هوية السجل الخارجي (منع التكرار في الاستيراد المتكرر). */
@Entity(tableName = "external_ids")
data class ExternalIdsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "batch_id") val batchId: Long,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "external_id") val externalId: String,
    @ColumnInfo(name = "local_id") val localId: Long,
    @ColumnInfo(name = "created_at") val createdAt: String,
)
''',
    'import_conflicts': '''package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** تعارض استيراد يُعرض للمراجعة (لا يستبدل تعديلات التطبيق). */
@Entity(tableName = "import_conflicts")
data class ImportConflictsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "batch_id") val batchId: Long,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "external_id") val externalId: String,
    @ColumnInfo(name = "field") val field: String,
    @ColumnInfo(name = "existing_value") val existingValue: String?,
    @ColumnInfo(name = "imported_value") val importedValue: String?,
    @ColumnInfo(name = "resolution") val resolution: String = "pending",
    @ColumnInfo(name = "created_at") val createdAt: String,
)
''',
    'create_request_results': '''package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** نتيجة طلب الإنشاء (T11): نفس request_id يُعيد المرجع الأول ولا يُكرّر السجل. */
@Entity(tableName = "create_request_results")
data class CreateRequestResultsEntity(
    @PrimaryKey @ColumnInfo(name = "request_id") val requestId: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
)
''',
}

def main():
    d = json.load(open(SCHEMA_JSON, encoding='utf-8'))
    os.makedirs(ENTITY_DIR, exist_ok=True)

    # 1) الكيانات المرجعية
    for table, meta in d['tables'].items():
        code = build_entity(table, meta)
        # أعمدة request_id (T11) — إضافة مقصودة على جداول الإنشاء (موثّقة في docs/مخطط-القاعدة.md)
        if table in REQUEST_ID_TABLES:
            body = code.rstrip()
            assert body.endswith(')')
            code = body[:-1].rstrip() + (
                '\n    @ColumnInfo(name = "request_id")\n'
                '    val request_id: String? = null,\n)\n'
            )
        path = os.path.join(ENTITY_DIR, entity_name_of(table) + '.kt')
        open(path, 'w', encoding='utf-8').write(code)
    # 2) الكيانات الجديدة
    for name, code in NEW_ENTITIES.items():
        open(os.path.join(ENTITY_DIR, entity_name_of(name) + '.kt'), 'w', encoding='utf-8').write(code)

    # 3) ReferenceSchemaSql.kt — DDL حرفي كامل
    import sqlite3
    con = sqlite3.connect(f'file:{DB_PATH}?mode=ro', uri=True)
    cur = con.cursor()
    stmts = []
    for (sql,) in cur.execute(
        "SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%' "
        "ORDER BY CASE type WHEN 'table' THEN 0 WHEN 'index' THEN 1 WHEN 'trigger' THEN 2 ELSE 3 END, name"
    ).fetchall():
        stmts.append(sql.strip().rstrip(';') + ';')
    con.close()

    # إضافات مقصودة (موثّقة)
    drops = list(d['tables'].keys()) + [n for n, _ in NEW_TABLES_SQL]
    parts = []
    parts.append('package com.alamer.bakery.data.db')
    parts.append('')
    parts.append('/**')
    parts.append(' * DDL المرجعي الكامل — مستنسخ حرفياً من `قاعدة بيانات العامر المعدله.db`')
    parts.append(' * (36 جدولاً + الفهارس + 140 مشغّلاً + العرض v_stock_balance).')
    parts.append(' * يُنفَّذ في RoomDatabase.Callback.onCreate بعد إسقاط جداول Room — التصميم موثّق في')
    parts.append(' * docs/مخطط-القاعدة.md — فلا يُسقط أي حقل أو قيد سلامة (CHECK/UNIQUE/تلقائي الأندكس).')
    parts.append(' */')
    parts.append('object ReferenceSchemaSql {')
    parts.append('    /** جداول Room التي تُسقط قبل إعادة بناء المخطط المرجعي (لا يُمسّ room_master_table). */')
    dl = ',\n        '.join(f'"{t}"' for t in drops)
    parts.append(f'    val DROP_TABLES: List<String> = listOf(\n        {dl},\n    )')
    parts.append('')
    parts.append('    /** جمل DDL المرجعية بالترتيب: جداول ← فهارس ← مشغّلات ← عروض. */')
    parts.append('    val REFERENCE_DDL: List<String> = listOf(')
    for s in stmts:
        esc = s.replace('\\', '\\\\').replace('$', '${\'$\'}').replace('"""', '${\'"""\'}')
        parts.append('        """' + esc + '""",')
    parts.append('    )')
    parts.append('')
    parts.append('    /** الإضافات المقصودة على المرجع (موثّقة في docs/مخطط-القاعدة.md). */')
    parts.append('    val ADDITIONS_DDL: List<String> = listOf(')
    for _, sql in NEW_TABLES_SQL:
        esc = sql.replace('\\', '\\\\').replace('$', '${\'$\'}').replace('"""', '${\'"""\'}')
        parts.append('        """' + esc + '""",')
    for s in NEW_INDEXES_SQL:
        esc = s.replace('\\', '\\\\').replace('$', '${\'$\'}').replace('"""', '${\'"""\'}')
        parts.append('        """' + esc + '""",')
    for t in REQUEST_ID_TABLES:
        add, idx = request_id_ddl(t)
        for s in (add, idx):
            esc = s.replace('\\', '\\\\').replace('$', '${\'$\'}').replace('"""', '${\'"""\'}')
            parts.append('        """' + esc + '""",')
    parts.append('    )')
    parts.append('}')
    open(SQL_KT, 'w', encoding='utf-8').write('\n'.join(parts) + '\n')

    print(f'entities written: {len(d["tables"]) + len(NEW_ENTITIES)}')
    print(f'reference DDL statements: {len(stmts)}')
    print(f'request_id tables: {len(REQUEST_ID_TABLES)}')

if __name__ == '__main__':
    main()
