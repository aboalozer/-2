package com.alamer.bakery.data.db

/**
 * DDL المرجعي الكامل — مستنسخ حرفياً من `قاعدة بيانات العامر المعدله.db`
 * (36 جدولاً + الفهارس + 140 مشغّلاً + العرض v_stock_balance).
 * يُنفَّذ في RoomDatabase.Callback.onCreate بعد إسقاط جداول Room — التصميم موثّق في
 * docs/مخطط-القاعدة.md — فلا يُسقط أي حقل أو قيد سلامة (CHECK/UNIQUE/تلقائي الأندكس).
 */
object ReferenceSchemaSql {
    /** فهارس تشغيلية إضافية؛ منفصلة عن مخطط المرجع حتى لا تغيّر اختبارات مطابقة المرجع. */
    val PERFORMANCE_INDEX_DDL: List<String> = listOf(
        """CREATE INDEX IF NOT EXISTS ix_m8_invoices_date_customer ON invoices (invoice_date, customer_id)""",
        """CREATE INDEX IF NOT EXISTS ix_m8_invoice_lines_invoice_product ON invoice_lines (invoice_id, product_id)""",
        """CREATE INDEX IF NOT EXISTS ix_m8_payments_date_customer ON payments (pay_date, customer_id)""",
        // inventory_movements uses branch_id (and location_type), not location_id.
        """CREATE INDEX IF NOT EXISTS ix_m8_inventory_movement_date_product_location ON inventory_movements (movement_date, product_id, branch_id)""",
        """CREATE INDEX IF NOT EXISTS ix_m8_expenses_date_source ON expenses (expense_date, source_type)""",
        """CREATE INDEX IF NOT EXISTS ix_m8_attendance_worker_date ON attendance (worker_id, work_date)""",
        // audit_events has event_time, not created_at.
        """CREATE INDEX IF NOT EXISTS ix_m8_audit_event_time ON audit_events (event_time)""",
    )

    /** جداول Room التي تُسقط قبل إعادة بناء المخطط المرجعي (لا يُمسّ room_master_table). */
    val DROP_TABLES: List<String> = listOf(
        "adjustments",
        "app_session",
        "attendance",
        "audit_events",
        "branches",
        "cash_actual",
        "categories",
        "conversion_rules",
        "customer_transactions",
        "customers",
        "daily_reports",
        "deleted_items",
        "expenses",
        "inventory_movements",
        "invoice_lines",
        "invoices",
        "other_income",
        "payments",
        "permissions",
        "production_entries",
        "products",
        "returns",
        "settlement_days",
        "stocktake_lines",
        "stocktakes",
        "substitutions",
        "transfer_headers",
        "transfer_lines",
        "units",
        "users",
        "waste",
        "worker_adjustments",
        "worker_advances",
        "worker_payments",
        "worker_settlements",
        "workers",
        "shop_settings",
        "import_batches",
        "external_ids",
        "import_conflicts",
        "create_request_results",
    )

    /** جمل DDL المرجعية بالترتيب: جداول ← فهارس ← مشغّلات ← عروض. */
    val REFERENCE_DDL: List<String> = listOf(
        """CREATE TABLE adjustments (                 -- التصحيح بتسوية جديدة بتاريخ الجهاز (C06)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  location_type TEXT NOT NULL CHECK (location_type IN ('main','branch')),
  branch_id INTEGER REFERENCES branches(id),
  product_id INTEGER NOT NULL REFERENCES products(id),
  qty_delta INTEGER NOT NULL CHECK (qty_delta <> 0),
  reason TEXT,
  stocktake_id INTEGER REFERENCES stocktakes(id),
  adjustment_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')), status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0,
  CHECK ((location_type = 'main'   AND branch_id IS NULL) OR
         (location_type = 'branch' AND branch_id IS NOT NULL))
);""",
        """CREATE TABLE app_session (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  user_id INTEGER
);""",
        """CREATE TABLE attendance (                   -- قيد فريد لعامل/تاريخ (G1)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  worker_id INTEGER NOT NULL REFERENCES workers(id),
  work_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  status TEXT NOT NULL CHECK (status IN ('present','absent','traveling')),
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  changed_by INTEGER, changed_at TEXT,                    -- تعديل الحضور موثّق (G3)
  UNIQUE (worker_id, work_date)
);""",
        """CREATE TABLE audit_events (                 -- سجل تدقيق داخلي (C10)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  event_time TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  user_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
  action TEXT NOT NULL CHECK (action IN ('insert','update','delete')),
  table_name TEXT NOT NULL,
  record_id INTEGER,
  before_json TEXT,
  after_json TEXT
);""",
        """CREATE TABLE branches (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
);""",
        """CREATE TABLE cash_actual (                  -- NULL = لم يُدخل ≠ 0 = صفر صريح (H7/C07)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  entry_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  location_type TEXT NOT NULL CHECK (location_type IN ('main','branch')),
  branch_id INTEGER REFERENCES branches(id),
  amount INTEGER CHECK (amount IS NULL OR amount >= 0),
  note TEXT,
  entered_by INTEGER REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT,
  CHECK ((location_type = 'main'   AND branch_id IS NULL) OR
         (location_type = 'branch' AND branch_id IS NOT NULL))
);""",
        """CREATE TABLE categories (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  color TEXT,
  sort_order INTEGER NOT NULL DEFAULT 0,
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
);""",
        """CREATE TABLE conversion_rules (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  product_id INTEGER REFERENCES products(id),
  from_unit_id INTEGER NOT NULL REFERENCES units(id),
  to_unit_id INTEGER NOT NULL REFERENCES units(id),
  factor_num INTEGER NOT NULL CHECK (factor_num > 0),   -- معامل على شكل كسر
  factor_den INTEGER NOT NULL CHECK (factor_den > 0),   -- (لا كسور عائمة في القيم)
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT,
  CHECK (from_unit_id <> to_unit_id)
);""",
        """CREATE TABLE customer_transactions (        -- أثر الرصيد فقط؛ منفصل عن البيع والتحصيل (C08)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  customer_id INTEGER NOT NULL REFERENCES customers(id),
  tx_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  tx_type TEXT NOT NULL CHECK (tx_type IN
    ('invoice','collection','return_compensation','credit_used','credit_granted','opening','adjustment')),
  direction TEXT NOT NULL CHECK (direction IN ('debit','credit')),  -- debit=دين عليه، credit=له
  amount INTEGER NOT NULL CHECK (amount > 0),
  invoice_id INTEGER REFERENCES invoices(id),
  payment_id INTEGER REFERENCES payments(id),
  return_id INTEGER REFERENCES returns(id),
  source_type TEXT NOT NULL,
  source_id INTEGER NOT NULL,
  line_no INTEGER NOT NULL DEFAULT 0,
  note TEXT,
  created_by INTEGER REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')), status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT,
  UNIQUE (source_type, source_id, line_no)                -- C01: أثر واحد لكل مصدر
);""",
        """CREATE TABLE customers (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  phone TEXT,
  note TEXT,
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
  -- لا يوجد عمود رصيد مخزَّن: الرصيد مشتق من customer_transactions (منع تكرار الحساب C02)
);""",
        """CREATE TABLE daily_reports (                -- مشتق من الحركات؛ المخرجات تُملأ بعد اعتماد المعادلة فقط (C12)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  report_date TEXT NOT NULL,
  location_type TEXT NOT NULL CHECK (location_type IN ('main','branch')),
  branch_id INTEGER REFERENCES branches(id),
  status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft','final')),
  equation_code TEXT,                                     -- مرجع المعادلة المعتمدة المستخدمة
  inputs_json TEXT NOT NULL,                              -- مدخلات من الحركات المصدرية
  outputs_json TEXT,                                      -- مخرجات: NULL حتى اعتماد المعادلة
  computed_by INTEGER REFERENCES users(id),
  computed_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  CHECK ((location_type = 'main'   AND branch_id IS NULL) OR
         (location_type = 'branch' AND branch_id IS NOT NULL))
);""",
        """CREATE TABLE deleted_items (                -- سلة محذوفات التعريفات للمالك فقط (A7)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  table_name TEXT NOT NULL,
  record_id INTEGER NOT NULL,
  payload_json TEXT NOT NULL,
  deleted_by INTEGER REFERENCES users(id),
  deleted_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  restored_at TEXT
);""",
        """CREATE TABLE expenses (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  expense_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  name TEXT NOT NULL,
  amount INTEGER NOT NULL CHECK (amount >= 0),
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')),
  source_type TEXT NOT NULL DEFAULT 'manual',             -- manual/worker_advance/worker_payment/production_extra/production_packing
  source_id INTEGER,
  line_no INTEGER NOT NULL DEFAULT 0,
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  voided_at TEXT, void_reason TEXT
, updated_at TEXT);""",
        """CREATE TABLE "inventory_movements" (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  product_id INTEGER NOT NULL REFERENCES products(id),
  location_type TEXT NOT NULL CHECK (location_type IN ('main','branch')),
  branch_id INTEGER REFERENCES branches(id),
  movement_type TEXT NOT NULL CHECK (movement_type IN
    ('opening','production','sale','sale_return','return_damage','waste',
     'transfer_in','transfer_out','stocktake','adjustment')),
  qty INTEGER NOT NULL CHECK (qty <> 0),
  source_type TEXT NOT NULL,
  source_id INTEGER NOT NULL,
  line_no INTEGER NOT NULL DEFAULT 0,
  note TEXT,
  created_by INTEGER REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  movement_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')),
  updated_at TEXT,
  CHECK ((location_type = 'main'   AND branch_id IS NULL) OR
         (location_type = 'branch' AND branch_id IS NOT NULL))
);""",
        """CREATE TABLE invoice_lines (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  invoice_id INTEGER NOT NULL REFERENCES invoices(id),
  line_no INTEGER NOT NULL,
  product_id INTEGER NOT NULL REFERENCES products(id),
  qty INTEGER NOT NULL CHECK (qty > 0),
  unit_price INTEGER NOT NULL CHECK (unit_price > 0),   -- السعر الفعلي التاريخي المجمّد (C05)
  line_total INTEGER NOT NULL CHECK (line_total >= 0),  -- = qty × unit_price
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')), created_by INTEGER REFERENCES users(id), updated_at TEXT,
  UNIQUE (invoice_id, line_no)
);""",
        """CREATE TABLE invoices (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  invoice_no TEXT NOT NULL UNIQUE,
  invoice_type TEXT NOT NULL CHECK (invoice_type IN ('wholesale','retail')),   -- نوع واحد للفاتورة (B11)
  payment_method TEXT NOT NULL CHECK (payment_method IN ('cash','debt','partial')),
  customer_id INTEGER NOT NULL REFERENCES customers(id),                       -- عميل إلزامي حتى النقد (B5)
  invoice_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  total INTEGER NOT NULL CHECK (total >= 0),
  paid INTEGER NOT NULL DEFAULT 0 CHECK (paid >= 0),
  credit_used INTEGER NOT NULL DEFAULT 0 CHECK (credit_used >= 0),             -- رصيد دائن مستخدم (B13)
  debt_added INTEGER NOT NULL DEFAULT 0 CHECK (debt_added >= 0),               -- متبقي جزئي لدين العميل
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), -- إلغاء بحالة لا حذف (C04)
  edit_open INTEGER NOT NULL DEFAULT 0 CHECK (edit_open IN (0,1)),             -- باب التعديل المراقّب (B8/C05)
  voided_at TEXT, void_reason TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
);""",
        """CREATE TABLE other_income (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  income_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  amount INTEGER NOT NULL CHECK (amount > 0),
  description TEXT NOT NULL,
  entity_name TEXT,
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')),
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  voided_at TEXT
, updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE payments (                    -- إيصالات التسديد: لا تُحذف إطلاقاً (F2/C04)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  receipt_no TEXT UNIQUE,
  customer_id INTEGER NOT NULL REFERENCES customers(id),
  invoice_id INTEGER REFERENCES invoices(id),
  amount INTEGER NOT NULL CHECK (amount > 0),
  pay_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT                                         -- تعديل مسموح حسب الصلاحية، الحذف ممنوع
, status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE permissions (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL REFERENCES users(id),
  permission_code TEXT NOT NULL,                        -- مثال: invoice.edit, stocktake.approve
  granted INTEGER NOT NULL DEFAULT 0 CHECK (granted IN (0,1)),
  granted_by INTEGER REFERENCES users(id),
  granted_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  UNIQUE (user_id, permission_code)
);""",
        """CREATE TABLE production_entries (           -- التكيس ليس تالفاً (C2/C3)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  worker_id INTEGER NOT NULL REFERENCES workers(id),
  product_id INTEGER NOT NULL REFERENCES products(id),
  entry_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  qty INTEGER NOT NULL CHECK (qty > 0),
  unit_id INTEGER NOT NULL REFERENCES units(id),
  conversion_rule_id INTEGER REFERENCES conversion_rules(id),
  factor_num INTEGER, factor_den INTEGER,                -- المعامل المحفوظ في العملية (C4)
  result_qty INTEGER NOT NULL CHECK (result_qty > 0),     -- نتيجة التحويل محفوظة في السجل
  flour_bags INTEGER NOT NULL DEFAULT 0 CHECK (flour_bags >= 0),
  extra_amount INTEGER NOT NULL DEFAULT 0 CHECK (extra_amount >= 0),   -- الإضافي → مصروف
  packing_amount INTEGER NOT NULL DEFAULT 0 CHECK (packing_amount >= 0),-- التكيس → مصروف
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
  -- تكرار الصنف/العامل في اليوم مسموح (C1) — لا قيد فريد على التاريخ
, status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE products (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  barcode TEXT UNIQUE,                                 -- مهيأ في القاعدة فقط؛ بدون مسح حالياً (D4)
  name TEXT NOT NULL,
  category_id INTEGER REFERENCES categories(id),
  unit_id INTEGER NOT NULL REFERENCES units(id),
  wholesale_price INTEGER NOT NULL DEFAULT 0 CHECK (wholesale_price >= 0),
  retail_price    INTEGER NOT NULL DEFAULT 0 CHECK (retail_price >= 0),
  last_sale_price INTEGER CHECK (last_sale_price IS NULL OR last_sale_price >= 0),
  color TEXT,
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
);""",
        """CREATE TABLE returns (                     -- مرتجع تالف من مبيعات سابقة (B10)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  customer_id INTEGER NOT NULL REFERENCES customers(id),
  invoice_id INTEGER REFERENCES invoices(id),            -- الفاتورة الحالية المرتبطة
  product_id INTEGER NOT NULL REFERENCES products(id),
  qty INTEGER NOT NULL CHECK (qty > 0),
  compensation_price INTEGER NOT NULL CHECK (compensation_price >= 0),
  total INTEGER NOT NULL CHECK (total >= 0),
  waste_id INTEGER,                                      -- ربط سجل التالف (لا خصم مخزون ثانٍ)
  return_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
, status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE settlement_days (               -- يمنع توصيل يوم واحد مرتين (G5/C01)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  settlement_id INTEGER NOT NULL REFERENCES worker_settlements(id),
  worker_id INTEGER NOT NULL REFERENCES workers(id),
  work_date TEXT NOT NULL,
  wage_amount INTEGER NOT NULL CHECK (wage_amount >= 0), created_by INTEGER REFERENCES users(id), updated_at TEXT, created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  UNIQUE (worker_id, work_date)
);""",
        """CREATE TABLE stocktake_lines (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  stocktake_id INTEGER NOT NULL REFERENCES stocktakes(id),
  product_id INTEGER NOT NULL REFERENCES products(id),
  computed_qty INTEGER NOT NULL CHECK (computed_qty >= 0),
  actual_qty INTEGER NOT NULL CHECK (actual_qty >= 0),
  diff INTEGER NOT NULL,
  note TEXT, created_by INTEGER REFERENCES users(id), updated_at TEXT, created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  UNIQUE (stocktake_id, product_id)
);""",
        """CREATE TABLE stocktakes (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  location_type TEXT NOT NULL CHECK (location_type IN ('main','branch')),
  branch_id INTEGER REFERENCES branches(id),
  stocktake_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft','approved')),
  approved_by INTEGER REFERENCES users(id),
  approved_at TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')), updated_at TEXT,
  CHECK ((location_type = 'main'   AND branch_id IS NULL) OR
         (location_type = 'branch' AND branch_id IS NOT NULL))
);""",
        """CREATE TABLE substitutions (               -- البدل في السلة (B9)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  invoice_id INTEGER NOT NULL REFERENCES invoices(id),
  line_id INTEGER NOT NULL REFERENCES invoice_lines(id),
  product_id INTEGER NOT NULL REFERENCES products(id),
  qty INTEGER NOT NULL CHECK (qty > 0),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')), status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), created_by INTEGER REFERENCES users(id), updated_at TEXT,
  UNIQUE (invoice_id, line_id, product_id)
);""",
        """CREATE TABLE transfer_headers (             -- صادر من الرئيسي فقط (E1)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  transfer_no TEXT UNIQUE,
  from_location_type TEXT NOT NULL DEFAULT 'main' CHECK (from_location_type = 'main'),
  branch_id INTEGER NOT NULL REFERENCES branches(id),
  transfer_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft','completed','voided')),
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  completed_at TEXT
, updated_at TEXT);""",
        """CREATE TABLE transfer_lines (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  header_id INTEGER NOT NULL REFERENCES transfer_headers(id),
  line_no INTEGER NOT NULL,
  product_id INTEGER NOT NULL REFERENCES products(id),
  qty INTEGER NOT NULL CHECK (qty > 0), created_by INTEGER REFERENCES users(id), updated_at TEXT, created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),                   -- سند بالكميات لا الأسعار (E1)
  UNIQUE (header_id, line_no)
);""",
        """CREATE TABLE units (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
);""",
        """CREATE TABLE users (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  username TEXT NOT NULL UNIQUE,
  password_hash TEXT,                                  -- مشتقة بتجزئة + ملح (تُملأ لاحقاً)
  password_salt TEXT,
  pin_hash TEXT,                                       -- رقم الموظف السري اختياري (A5)
  pin_salt TEXT,
  is_owner INTEGER NOT NULL DEFAULT 0 CHECK (is_owner IN (0,1)),
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
);""",
        """CREATE TABLE waste (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  product_id INTEGER NOT NULL REFERENCES products(id),
  location_type TEXT NOT NULL CHECK (location_type IN ('main','branch')),
  branch_id INTEGER REFERENCES branches(id),
  qty INTEGER NOT NULL CHECK (qty > 0),
  waste_source TEXT NOT NULL CHECK (waste_source IN ('main','customer_return')), -- مصدر مميز (D6)
  return_id INTEGER REFERENCES returns(id),
  waste_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')), status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0,
  CHECK ((location_type = 'main'   AND branch_id IS NULL) OR
         (location_type = 'branch' AND branch_id IS NOT NULL))
);""",
        """CREATE TABLE worker_adjustments (           -- تسووية تصحيحية بصلاحية الاعتماد (G5)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  worker_id INTEGER NOT NULL REFERENCES workers(id),
  amount INTEGER NOT NULL CHECK (amount <> 0),
  reason TEXT NOT NULL,
  related_settlement_id INTEGER REFERENCES worker_settlements(id),
  adjustment_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  approved_by INTEGER REFERENCES users(id),
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
, status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE worker_advances (              -- السلفة: قيد واحد يرتبط بمصروف واحد (G4/C01)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  worker_id INTEGER NOT NULL REFERENCES workers(id),
  amount INTEGER NOT NULL CHECK (amount > 0),
  advance_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
, status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE worker_payments (              -- المدفوع بعد التوصيل: مستقل ومصروفه (G6)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  worker_id INTEGER NOT NULL REFERENCES workers(id),
  amount INTEGER NOT NULL CHECK (amount > 0),
  pay_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
, status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','voided')), updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE worker_settlements (           -- التوصيل: تسووية غير نقدية (G6)
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  worker_id INTEGER NOT NULL REFERENCES workers(id),
  settlement_date TEXT NOT NULL DEFAULT (date('now','localtime')),
  total_wages INTEGER NOT NULL CHECK (total_wages >= 0),
  total_applied INTEGER NOT NULL CHECK (total_applied >= 0),
  balance_after INTEGER NOT NULL,                          -- مثال 30000−40000 = −10000
  status TEXT NOT NULL DEFAULT 'applied' CHECK (status IN ('applied','voided')),
  note TEXT,
  created_by INTEGER NOT NULL REFERENCES users(id),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  approved_by INTEGER REFERENCES users(id)
, updated_at TEXT, source_type TEXT NOT NULL DEFAULT 'manual', source_id INTEGER, line_no INTEGER NOT NULL DEFAULT 0);""",
        """CREATE TABLE workers (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  daily_wage INTEGER NOT NULL DEFAULT 0 CHECK (daily_wage >= 0),
  monthly_salary INTEGER CHECK (monthly_salary IS NULL OR monthly_salary >= 0), -- تمييز الراتب الشهري (G2)
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
  created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  updated_at TEXT
);""",
        """CREATE INDEX ix_audit_table ON audit_events (table_name, record_id);""",
        """CREATE INDEX ix_audit_time ON audit_events (event_time);""",
        """CREATE INDEX ix_cash_actual_date ON cash_actual (entry_date);""",
        """CREATE INDEX ix_cust_tx ON customer_transactions (customer_id, tx_date);""",
        """CREATE INDEX ix_daily_reports_date ON daily_reports (report_date);""",
        """CREATE INDEX ix_expenses_date ON expenses (expense_date);""",
        """CREATE INDEX ix_inv_mov_date ON inventory_movements (movement_date);""",
        """CREATE INDEX ix_inv_mov_loc ON inventory_movements (location_type, branch_id, product_id);""",
        """CREATE INDEX ix_invoice_lines ON invoice_lines (invoice_id);""",
        """CREATE INDEX ix_payments_cust ON payments (customer_id, pay_date);""",
        """CREATE INDEX ix_prod_product ON production_entries (product_id, entry_date);""",
        """CREATE INDEX ix_prod_worker ON production_entries (worker_id, entry_date);""",
        """CREATE INDEX ix_returns_cust ON returns (customer_id, return_date);""",
        """CREATE INDEX ix_stocktake_lines ON stocktake_lines (stocktake_id);""",
        """CREATE INDEX ix_transfer_lines ON transfer_lines (header_id);""",
        """CREATE INDEX ix_waste_product ON waste (product_id, waste_date);""",
        """CREATE UNIQUE INDEX ux_adjustments_source ON adjustments (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_cash_actual_day
  ON cash_actual (location_type, COALESCE(branch_id,0), entry_date);""",
        """CREATE UNIQUE INDEX ux_conversion ON conversion_rules (COALESCE(product_id,0), from_unit_id, to_unit_id);""",
        """CREATE UNIQUE INDEX ux_daily_reports_day
  ON daily_reports (location_type, COALESCE(branch_id,0), report_date);""",
        """CREATE UNIQUE INDEX ux_expenses_source ON expenses (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_inv_mov_source ON "inventory_movements"
  (source_type, source_id, line_no, location_type, COALESCE(branch_id,0));""",
        """CREATE UNIQUE INDEX ux_other_income_source ON other_income (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_payments_source ON payments (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_production_entries_source ON production_entries (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_returns_source ON returns (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_stocktake_day
  ON stocktakes (location_type, COALESCE(branch_id,0), stocktake_date);""",
        """CREATE UNIQUE INDEX ux_waste_return ON waste (return_id) WHERE return_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_waste_source ON waste (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_worker_adjustments_source ON worker_adjustments (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_worker_advances_source ON worker_advances (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_worker_payments_source ON worker_payments (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE UNIQUE INDEX ux_worker_settlements_source ON worker_settlements (source_type, source_id, line_no) WHERE source_id IS NOT NULL;""",
        """CREATE TRIGGER trg_adjustments_audit_d AFTER DELETE ON adjustments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'adjustments', OLD.id, json_object('location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'product_id', OLD.product_id, 'qty_delta', OLD.qty_delta, 'reason', OLD.reason, 'stocktake_id', OLD.stocktake_id, 'adjustment_date', OLD.adjustment_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_adjustments_audit_i AFTER INSERT ON adjustments
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','adjustments',NEW.id,NULL,json_object('location_type',NEW.location_type,'branch_id',NEW.branch_id,'product_id',NEW.product_id,'qty_delta',NEW.qty_delta,'reason',NEW.reason,'stocktake_id',NEW.stocktake_id,'adjustment_date',NEW.adjustment_date)); END;""",
        """CREATE TRIGGER trg_adjustments_audit_u AFTER UPDATE ON adjustments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'adjustments', NEW.id, json_object('location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'product_id', OLD.product_id, 'qty_delta', OLD.qty_delta, 'reason', OLD.reason, 'stocktake_id', OLD.stocktake_id, 'adjustment_date', OLD.adjustment_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('location_type', NEW.location_type, 'branch_id', NEW.branch_id, 'product_id', NEW.product_id, 'qty_delta', NEW.qty_delta, 'reason', NEW.reason, 'stocktake_id', NEW.stocktake_id, 'adjustment_date', NEW.adjustment_date, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_attendance_audit_d AFTER DELETE ON attendance
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'attendance', OLD.id, json_object('worker_id', OLD.worker_id, 'work_date', OLD.work_date, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_attendance_audit_i AFTER INSERT ON attendance
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','attendance',NEW.id,NULL,json_object('worker_id',NEW.worker_id,'work_date',NEW.work_date,'status',NEW.status)); END;""",
        """CREATE TRIGGER trg_attendance_audit_u AFTER UPDATE ON attendance
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'attendance', NEW.id, json_object('worker_id', OLD.worker_id, 'work_date', OLD.work_date, 'status', OLD.status), json_object('worker_id', NEW.worker_id, 'work_date', NEW.work_date, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_branches_audit_d AFTER DELETE ON branches
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'branches', OLD.id, json_object('name', OLD.name, 'is_active', OLD.is_active), NULL);
END;""",
        """CREATE TRIGGER trg_branches_audit_i AFTER INSERT ON branches
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','branches',NEW.id,NULL,json_object('name',NEW.name,'is_active',NEW.is_active)); END;""",
        """CREATE TRIGGER trg_branches_audit_u AFTER UPDATE ON branches
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'branches', NEW.id, json_object('name', OLD.name, 'is_active', OLD.is_active), json_object('name', NEW.name, 'is_active', NEW.is_active));
END;""",
        """CREATE TRIGGER trg_cash_actual_audit_d AFTER DELETE ON cash_actual
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'cash_actual', OLD.id, json_object('entry_date', OLD.entry_date, 'location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'amount', OLD.amount, 'updated_at', OLD.updated_at), NULL);
END;""",
        """CREATE TRIGGER trg_cash_actual_audit_i AFTER INSERT ON cash_actual
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','cash_actual',NEW.id,NULL,json_object('entry_date',NEW.entry_date,'location_type',NEW.location_type,'branch_id',NEW.branch_id,'amount',NEW.amount)); END;""",
        """CREATE TRIGGER trg_cash_actual_audit_u AFTER UPDATE ON cash_actual
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'cash_actual', NEW.id, json_object('entry_date', OLD.entry_date, 'location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'amount', OLD.amount, 'updated_at', OLD.updated_at), json_object('entry_date', NEW.entry_date, 'location_type', NEW.location_type, 'branch_id', NEW.branch_id, 'amount', NEW.amount, 'updated_at', NEW.updated_at));
END;""",
        """CREATE TRIGGER trg_categories_audit_d AFTER DELETE ON categories
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'categories', OLD.id, json_object('name', OLD.name, 'color', OLD.color, 'sort_order', OLD.sort_order, 'is_active', OLD.is_active), NULL);
END;""",
        """CREATE TRIGGER trg_categories_audit_i AFTER INSERT ON categories
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','categories',NEW.id,NULL,json_object('name',NEW.name,'color',NEW.color,'sort_order',NEW.sort_order,'is_active',NEW.is_active)); END;""",
        """CREATE TRIGGER trg_categories_audit_u AFTER UPDATE ON categories
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'categories', NEW.id, json_object('name', OLD.name, 'color', OLD.color, 'sort_order', OLD.sort_order, 'is_active', OLD.is_active), json_object('name', NEW.name, 'color', NEW.color, 'sort_order', NEW.sort_order, 'is_active', NEW.is_active));
END;""",
        """CREATE TRIGGER trg_customer_transactions_audit_d AFTER DELETE ON customer_transactions
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'customer_transactions', OLD.id, json_object('customer_id', OLD.customer_id, 'tx_date', OLD.tx_date, 'tx_type', OLD.tx_type, 'direction', OLD.direction, 'amount', OLD.amount, 'invoice_id', OLD.invoice_id, 'payment_id', OLD.payment_id, 'return_id', OLD.return_id, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_customer_transactions_audit_i AFTER INSERT ON customer_transactions
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','customer_transactions',NEW.id,NULL,json_object('customer_id',NEW.customer_id,'tx_date',NEW.tx_date,'tx_type',NEW.tx_type,'direction',NEW.direction,'amount',NEW.amount,'invoice_id',NEW.invoice_id,'payment_id',NEW.payment_id,'return_id',NEW.return_id,'source_type',NEW.source_type,'source_id',NEW.source_id)); END;""",
        """CREATE TRIGGER trg_customer_transactions_audit_u AFTER UPDATE ON customer_transactions
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'customer_transactions', NEW.id, json_object('customer_id', OLD.customer_id, 'tx_date', OLD.tx_date, 'tx_type', OLD.tx_type, 'direction', OLD.direction, 'amount', OLD.amount, 'invoice_id', OLD.invoice_id, 'payment_id', OLD.payment_id, 'return_id', OLD.return_id, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'status', OLD.status), json_object('customer_id', NEW.customer_id, 'tx_date', NEW.tx_date, 'tx_type', NEW.tx_type, 'direction', NEW.direction, 'amount', NEW.amount, 'invoice_id', NEW.invoice_id, 'payment_id', NEW.payment_id, 'return_id', NEW.return_id, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_customers_audit_d AFTER DELETE ON customers
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'customers', OLD.id, json_object('name', OLD.name, 'phone', OLD.phone, 'is_active', OLD.is_active), NULL);
END;""",
        """CREATE TRIGGER trg_customers_audit_i AFTER INSERT ON customers
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','customers',NEW.id,NULL,json_object('name',NEW.name,'phone',NEW.phone,'is_active',NEW.is_active)); END;""",
        """CREATE TRIGGER trg_customers_audit_u AFTER UPDATE ON customers
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'customers', NEW.id, json_object('name', OLD.name, 'phone', OLD.phone, 'is_active', OLD.is_active), json_object('name', NEW.name, 'phone', NEW.phone, 'is_active', NEW.is_active));
END;""",
        """CREATE TRIGGER trg_daily_reports_audit_d AFTER DELETE ON daily_reports
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'delete','daily_reports',OLD.id,json_object('report_date',OLD.report_date,'location_type',OLD.location_type,'branch_id',OLD.branch_id,'status',OLD.status,'equation_code',OLD.equation_code,'inputs_json',OLD.inputs_json,'outputs_json',OLD.outputs_json,'computed_by',OLD.computed_by),NULL); END;""",
        """CREATE TRIGGER trg_daily_reports_audit_i AFTER INSERT ON daily_reports
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','daily_reports',NEW.id,NULL,json_object('report_date',NEW.report_date,'location_type',NEW.location_type,'branch_id',NEW.branch_id,'status',NEW.status,'equation_code',NEW.equation_code,'inputs_json',NEW.inputs_json,'outputs_json',NEW.outputs_json,'computed_by',NEW.computed_by)); END;""",
        """CREATE TRIGGER trg_daily_reports_audit_u AFTER UPDATE ON daily_reports
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'update','daily_reports',NEW.id,json_object('report_date',OLD.report_date,'location_type',OLD.location_type,'branch_id',OLD.branch_id,'status',OLD.status,'equation_code',OLD.equation_code,'inputs_json',OLD.inputs_json,'outputs_json',OLD.outputs_json,'computed_by',OLD.computed_by),json_object('report_date',NEW.report_date,'location_type',NEW.location_type,'branch_id',NEW.branch_id,'status',NEW.status,'equation_code',NEW.equation_code,'inputs_json',NEW.inputs_json,'outputs_json',NEW.outputs_json,'computed_by',NEW.computed_by)); END;""",
        """CREATE TRIGGER trg_del_transfer BEFORE DELETE ON transfer_headers
WHEN OLD.status <> 'draft'
BEGIN SELECT RAISE(ABORT, 'تحويل مكتمل/ملغى لا يُحذف'); END;""",
        """CREATE TRIGGER trg_del_transfer_lines BEFORE DELETE ON transfer_lines
WHEN (SELECT status FROM transfer_headers WHERE id = OLD.header_id) <> 'draft'
BEGIN SELECT RAISE(ABORT, 'سطور تحويل مكتمل لا تُحذف'); END;""",
        """CREATE TRIGGER trg_expenses_audit_d AFTER DELETE ON expenses
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'expenses', OLD.id, json_object('expense_date', OLD.expense_date, 'name', OLD.name, 'amount', OLD.amount, 'status', OLD.status, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'updated_at', OLD.updated_at), NULL);
END;""",
        """CREATE TRIGGER trg_expenses_audit_i AFTER INSERT ON expenses
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','expenses',NEW.id,NULL,json_object('expense_date',NEW.expense_date,'name',NEW.name,'amount',NEW.amount,'status',NEW.status,'source_type',NEW.source_type,'source_id',NEW.source_id,'line_no',NEW.line_no)); END;""",
        """CREATE TRIGGER trg_expenses_audit_u AFTER UPDATE ON expenses
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'expenses', NEW.id, json_object('expense_date', OLD.expense_date, 'name', OLD.name, 'amount', OLD.amount, 'status', OLD.status, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'updated_at', OLD.updated_at), json_object('expense_date', NEW.expense_date, 'name', NEW.name, 'amount', NEW.amount, 'status', NEW.status, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'updated_at', NEW.updated_at));
END;""",
        """CREATE TRIGGER trg_inv_immutable BEFORE UPDATE ON invoices
WHEN OLD.edit_open = 0 AND NEW.edit_open = 0 AND (
     NEW.invoice_date <> OLD.invoice_date OR NEW.invoice_type <> OLD.invoice_type
  OR NEW.customer_id   <> OLD.customer_id   OR NEW.payment_method <> OLD.payment_method
  OR NEW.total         <> OLD.total         OR NEW.paid <> OLD.paid
  OR NEW.credit_used   <> OLD.credit_used   OR NEW.debt_added <> OLD.debt_added)
BEGIN SELECT RAISE(ABORT, 'الفاتورة محفوظة — التعديل يتطلب فتح العملية المراقّبة'); END;""",
        """CREATE TRIGGER trg_inv_no_delete BEFORE DELETE ON invoices
BEGIN SELECT RAISE(ABORT, 'الفاتورة لا تُحذف — ألغِها'); END;""",
        """CREATE TRIGGER trg_inv_no_reopen_voided BEFORE UPDATE OF edit_open ON invoices
WHEN NEW.edit_open = 1 AND OLD.status = 'voided'
BEGIN SELECT RAISE(ABORT, 'فاتورة ملغاة لا تُعدّل'); END;""",
        """CREATE TRIGGER trg_inv_void_terminal BEFORE UPDATE OF status ON invoices
WHEN OLD.status = 'voided' AND NEW.status <> 'voided'
BEGIN SELECT RAISE(ABORT, 'إلغاء الفاتورة نهائي'); END;""",
        """CREATE TRIGGER trg_inventory_movements_audit_d AFTER DELETE ON inventory_movements
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'inventory_movements', OLD.id,
          json_object('product_id', OLD.product_id, 'location_type', OLD.location_type, 'branch_id', OLD.branch_id,
                      'movement_type', OLD.movement_type, 'qty', OLD.qty, 'source_type', OLD.source_type,
                      'source_id', OLD.source_id, 'line_no', OLD.line_no, 'note', OLD.note,
                      'movement_date', OLD.movement_date, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_inventory_movements_audit_i AFTER INSERT ON inventory_movements
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','inventory_movements',NEW.id,NULL,json_object('product_id',NEW.product_id,'location_type',NEW.location_type,'branch_id',NEW.branch_id,'movement_type',NEW.movement_type,'qty',NEW.qty,'source_type',NEW.source_type,'source_id',NEW.source_id,'line_no',NEW.line_no)); END;""",
        """CREATE TRIGGER trg_inventory_movements_audit_u AFTER UPDATE ON inventory_movements
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'inventory_movements', NEW.id,
          json_object('product_id', OLD.product_id, 'location_type', OLD.location_type, 'branch_id', OLD.branch_id,
                      'movement_type', OLD.movement_type, 'qty', OLD.qty, 'source_type', OLD.source_type,
                      'source_id', OLD.source_id, 'line_no', OLD.line_no, 'note', OLD.note,
                      'movement_date', OLD.movement_date, 'status', OLD.status),
          json_object('product_id', NEW.product_id, 'location_type', NEW.location_type, 'branch_id', NEW.branch_id,
                      'movement_type', NEW.movement_type, 'qty', NEW.qty, 'source_type', NEW.source_type,
                      'source_id', NEW.source_id, 'line_no', NEW.line_no, 'note', NEW.note,
                      'movement_date', NEW.movement_date, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_invoice_lines_audit_d AFTER DELETE ON invoice_lines
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'invoice_lines', OLD.id, json_object('invoice_id', OLD.invoice_id, 'line_no', OLD.line_no, 'product_id', OLD.product_id, 'qty', OLD.qty, 'unit_price', OLD.unit_price, 'line_total', OLD.line_total, 'created_by', OLD.created_by), NULL);
END;""",
        """CREATE TRIGGER trg_invoice_lines_audit_i AFTER INSERT ON invoice_lines
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','invoice_lines',NEW.id,NULL,json_object('invoice_id',NEW.invoice_id,'line_no',NEW.line_no,'product_id',NEW.product_id,'qty',NEW.qty,'unit_price',NEW.unit_price,'line_total',NEW.line_total)); END;""",
        """CREATE TRIGGER trg_invoice_lines_audit_u AFTER UPDATE ON invoice_lines
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'invoice_lines', NEW.id, json_object('invoice_id', OLD.invoice_id, 'line_no', OLD.line_no, 'product_id', OLD.product_id, 'qty', OLD.qty, 'unit_price', OLD.unit_price, 'line_total', OLD.line_total, 'created_by', OLD.created_by), json_object('invoice_id', NEW.invoice_id, 'line_no', NEW.line_no, 'product_id', NEW.product_id, 'qty', NEW.qty, 'unit_price', NEW.unit_price, 'line_total', NEW.line_total, 'created_by', NEW.created_by));
END;""",
        """CREATE TRIGGER trg_invoices_audit_d AFTER DELETE ON invoices
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'invoices', OLD.id, json_object('invoice_no', OLD.invoice_no, 'invoice_type', OLD.invoice_type, 'payment_method', OLD.payment_method, 'customer_id', OLD.customer_id, 'invoice_date', OLD.invoice_date, 'total', OLD.total, 'paid', OLD.paid, 'credit_used', OLD.credit_used, 'debt_added', OLD.debt_added, 'status', OLD.status, 'edit_open', OLD.edit_open), NULL);
END;""",
        """CREATE TRIGGER trg_invoices_audit_i AFTER INSERT ON invoices
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','invoices',NEW.id,NULL,json_object('invoice_no',NEW.invoice_no,'invoice_type',NEW.invoice_type,'payment_method',NEW.payment_method,'customer_id',NEW.customer_id,'invoice_date',NEW.invoice_date,'total',NEW.total,'paid',NEW.paid,'credit_used',NEW.credit_used,'debt_added',NEW.debt_added,'status',NEW.status,'edit_open',NEW.edit_open)); END;""",
        """CREATE TRIGGER trg_invoices_audit_u AFTER UPDATE ON invoices
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'invoices', NEW.id, json_object('invoice_no', OLD.invoice_no, 'invoice_type', OLD.invoice_type, 'payment_method', OLD.payment_method, 'customer_id', OLD.customer_id, 'invoice_date', OLD.invoice_date, 'total', OLD.total, 'paid', OLD.paid, 'credit_used', OLD.credit_used, 'debt_added', OLD.debt_added, 'status', OLD.status, 'edit_open', OLD.edit_open), json_object('invoice_no', NEW.invoice_no, 'invoice_type', NEW.invoice_type, 'payment_method', NEW.payment_method, 'customer_id', NEW.customer_id, 'invoice_date', NEW.invoice_date, 'total', NEW.total, 'paid', NEW.paid, 'credit_used', NEW.credit_used, 'debt_added', NEW.debt_added, 'status', NEW.status, 'edit_open', NEW.edit_open));
END;""",
        """CREATE TRIGGER trg_lines_freeze_delete BEFORE DELETE ON invoice_lines
WHEN (SELECT edit_open FROM invoices WHERE id = OLD.invoice_id) = 0
BEGIN SELECT RAISE(ABORT, 'سطور الفاتورة مجمدة — افتح العملية المراقّبة'); END;""",
        """CREATE TRIGGER trg_lines_freeze_update BEFORE UPDATE ON invoice_lines
WHEN (SELECT edit_open FROM invoices WHERE id = OLD.invoice_id) = 0
BEGIN SELECT RAISE(ABORT, 'سطور الفاتورة مجمدة — افتح العملية المراقّبة'); END;""",
        """CREATE TRIGGER trg_mov_immutable_update BEFORE UPDATE ON inventory_movements
BEGIN SELECT RAISE(ABORT, 'حركة المخزون لا تُعدّل — سجّل حركة عكسية'); END;""",
        """CREATE TRIGGER trg_mov_source_pair BEFORE INSERT ON inventory_movements
WHEN NOT (
     (NEW.movement_type = 'production'   AND NEW.source_type = 'production') OR
     (NEW.movement_type = 'sale'         AND NEW.source_type = 'invoice')    OR
     (NEW.movement_type IN ('transfer_in','transfer_out') AND NEW.source_type = 'transfer') OR
     (NEW.movement_type = 'waste'        AND NEW.source_type IN ('waste','adjustment')) OR
     (NEW.movement_type = 'sale_return'  AND NEW.source_type = 'return')    OR
     (NEW.movement_type = 'return_damage' AND NEW.source_type = 'return')   OR
     (NEW.movement_type = 'stocktake'    AND NEW.source_type IN ('stocktake','adjustment')) OR
     (NEW.movement_type = 'adjustment'   AND NEW.source_type = 'adjustment') OR
     (NEW.movement_type = 'opening'      AND NEW.source_type = 'opening')
)
BEGIN SELECT RAISE(ABORT, 'مصدر الحركة غير مطابق لنوعها (INV-01)'); END;""",
        """CREATE TRIGGER trg_no_del_adjustments BEFORE DELETE ON adjustments
BEGIN SELECT RAISE(ABORT, 'التسويات لا تُحذف'); END;""",
        """CREATE TRIGGER trg_no_del_advances BEFORE DELETE ON worker_advances
BEGIN SELECT RAISE(ABORT, 'السلف لا تُحذف'); END;""",
        """CREATE TRIGGER trg_no_del_attendance BEFORE DELETE ON attendance
BEGIN SELECT RAISE(ABORT, 'الحضور لا يُحذف — عدّل الحالة'); END;""",
        """CREATE TRIGGER trg_no_del_cash BEFORE DELETE ON cash_actual
BEGIN SELECT RAISE(ABORT, 'النقد الفعلي لا يُحذف — عدّل القيمة'); END;""",
        """CREATE TRIGGER trg_no_del_cust_tx BEFORE DELETE ON customer_transactions
BEGIN SELECT RAISE(ABORT, 'حركات الحساب لا تُحذف — سجّل عكسياً'); END;""",
        """CREATE TRIGGER trg_no_del_expenses BEFORE DELETE ON expenses
BEGIN SELECT RAISE(ABORT, 'المصروفات لا تُحذف — ألغِها بحالة'); END;""",
        """CREATE TRIGGER trg_no_del_invoices BEFORE DELETE ON invoices
BEGIN SELECT RAISE(ABORT, 'الفواتير لا تُحذف — استخدم الإلغاء (voided)'); END;""",
        """CREATE TRIGGER trg_no_del_moves BEFORE DELETE ON inventory_movements
BEGIN SELECT RAISE(ABORT, 'حركات المخزون لا تُحذف — سجّل عكسياً'); END;""",
        """CREATE TRIGGER trg_no_del_other_income BEFORE DELETE ON other_income
BEGIN SELECT RAISE(ABORT, 'الوارد الآخر لا يُحذف — ألغِه بحالة'); END;""",
        """CREATE TRIGGER trg_no_del_payments BEFORE DELETE ON payments
BEGIN SELECT RAISE(ABORT, 'الإيصالات لا تُحذف إطلاقاً'); END;""",
        """CREATE TRIGGER trg_no_del_production BEFORE DELETE ON production_entries
BEGIN SELECT RAISE(ABORT, 'سجلات الإنتاج لا تُحذف — صحّح بتسوية'); END;""",
        """CREATE TRIGGER trg_no_del_returns BEFORE DELETE ON returns
BEGIN SELECT RAISE(ABORT, 'المرتجعات لا تُحذف'); END;""",
        """CREATE TRIGGER trg_no_del_settle_days BEFORE DELETE ON settlement_days
BEGIN SELECT RAISE(ABORT, 'أيام التوصيل لا تُحذف — منع توصيل مكرر'); END;""",
        """CREATE TRIGGER trg_no_del_settlements BEFORE DELETE ON worker_settlements
BEGIN SELECT RAISE(ABORT, 'التوصيلات لا تُحذف — صحّح بتسوية'); END;""",
        """CREATE TRIGGER trg_no_del_subs BEFORE DELETE ON substitutions
BEGIN SELECT RAISE(ABORT, 'البدلات لا تُحذف'); END;""",
        """CREATE TRIGGER trg_no_del_waste BEFORE DELETE ON waste
BEGIN SELECT RAISE(ABORT, 'سجلات التالف لا تُحذف'); END;""",
        """CREATE TRIGGER trg_no_del_worker_pay BEFORE DELETE ON worker_payments
BEGIN SELECT RAISE(ABORT, 'مدفوعات العمال لا تُحذف'); END;""",
        """CREATE TRIGGER trg_other_income_audit_d AFTER DELETE ON other_income
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'other_income', OLD.id, json_object('income_date', OLD.income_date, 'amount', OLD.amount, 'description', OLD.description, 'entity_name', OLD.entity_name, 'status', OLD.status, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no), NULL);
END;""",
        """CREATE TRIGGER trg_other_income_audit_i AFTER INSERT ON other_income
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','other_income',NEW.id,NULL,json_object('income_date',NEW.income_date,'amount',NEW.amount,'description',NEW.description,'entity_name',NEW.entity_name,'status',NEW.status)); END;""",
        """CREATE TRIGGER trg_other_income_audit_u AFTER UPDATE ON other_income
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'other_income', NEW.id, json_object('income_date', OLD.income_date, 'amount', OLD.amount, 'description', OLD.description, 'entity_name', OLD.entity_name, 'status', OLD.status, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no), json_object('income_date', NEW.income_date, 'amount', NEW.amount, 'description', NEW.description, 'entity_name', NEW.entity_name, 'status', NEW.status, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no));
END;""",
        """CREATE TRIGGER trg_payments_audit_d AFTER DELETE ON payments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'payments', OLD.id, json_object('customer_id', OLD.customer_id, 'invoice_id', OLD.invoice_id, 'amount', OLD.amount, 'pay_date', OLD.pay_date, 'note', OLD.note, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_payments_audit_i AFTER INSERT ON payments
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','payments',NEW.id,NULL,json_object('customer_id',NEW.customer_id,'invoice_id',NEW.invoice_id,'amount',NEW.amount,'pay_date',NEW.pay_date,'note',NEW.note)); END;""",
        """CREATE TRIGGER trg_payments_audit_u AFTER UPDATE ON payments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'payments', NEW.id, json_object('customer_id', OLD.customer_id, 'invoice_id', OLD.invoice_id, 'amount', OLD.amount, 'pay_date', OLD.pay_date, 'note', OLD.note, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('customer_id', NEW.customer_id, 'invoice_id', NEW.invoice_id, 'amount', NEW.amount, 'pay_date', NEW.pay_date, 'note', NEW.note, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_perm_0_invoice_create BEFORE INSERT ON invoices
WHEN NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'invoice.create' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: إنشاء فاتورة (invoice.create)'); END;""",
        """CREATE TRIGGER trg_perm_10_permission_manage BEFORE UPDATE ON permissions
WHEN NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'permission.manage' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: تعديل صلاحية (permission.manage)'); END;""",
        """CREATE TRIGGER trg_perm_1_invoice_edit BEFORE UPDATE OF edit_open ON invoices
WHEN NEW.edit_open = 1 AND OLD.edit_open = 0 AND NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'invoice.edit' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: فتح باب تعديل الفاتورة (invoice.edit)'); END;""",
        """CREATE TRIGGER trg_perm_2_invoice_void BEFORE UPDATE OF status ON invoices
WHEN NEW.status = 'voided' AND OLD.status = 'active' AND NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'invoice.void' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: إلغاء فاتورة (invoice.void)'); END;""",
        """CREATE TRIGGER trg_perm_3_payment_create BEFORE INSERT ON payments
WHEN NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'payment.create' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: إنشاء إيصال (payment.create)'); END;""",
        """CREATE TRIGGER trg_perm_4_expense_create BEFORE INSERT ON expenses
WHEN NEW.source_type = 'manual' AND NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'expense.create' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: إنشاء مصروف يدوي (expense.create)'); END;""",
        """CREATE TRIGGER trg_perm_5_stocktake_approve BEFORE UPDATE OF status ON stocktakes
WHEN NEW.status = 'approved' AND OLD.status = 'draft' AND NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'stocktake.approve' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: اعتماد جرد (stocktake.approve)'); END;""",
        """CREATE TRIGGER trg_perm_6_settlement_apply BEFORE INSERT ON worker_settlements
WHEN NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'settlement.apply' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: تطبيق توصيل (settlement.apply)'); END;""",
        """CREATE TRIGGER trg_perm_7_advance_create BEFORE INSERT ON worker_advances
WHEN NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'advance.create' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: إنشاء سلفة (advance.create)'); END;""",
        """CREATE TRIGGER trg_perm_8_user_manage BEFORE INSERT ON users
WHEN (SELECT count(*) FROM users) > 0 AND NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'user.manage' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: إنشاء مستخدم (user.manage)'); END;""",
        """CREATE TRIGGER trg_perm_9_permission_manage BEFORE INSERT ON permissions
WHEN NOT ( EXISTS (SELECT 1 FROM users u WHERE u.id = (SELECT user_id FROM app_session WHERE id=1)         AND u.is_owner = 1 AND u.is_active = 1) OR EXISTS (SELECT 1 FROM permissions p WHERE p.user_id = (SELECT user_id FROM app_session WHERE id=1)        AND p.permission_code = 'permission.manage' AND p.granted = 1))
BEGIN SELECT RAISE(ABORT, 'لا صلاحية: منح صلاحية (permission.manage)'); END;""",
        """CREATE TRIGGER trg_perm_attendance_add BEFORE INSERT ON attendance
WHEN NOT (EXISTS(SELECT 1 FROM users u WHERE u.id=(SELECT user_id FROM app_session WHERE id=1) AND u.is_owner=1 AND u.is_active=1) OR EXISTS(SELECT 1 FROM permissions p WHERE p.user_id=(SELECT user_id FROM app_session WHERE id=1) AND p.permission_code='attendance.add' AND p.granted=1)) BEGIN SELECT RAISE(ABORT,'لا صلاحية: attendance.add'); END;""",
        """CREATE TRIGGER trg_perm_attendance_delete BEFORE DELETE ON attendance
WHEN NOT (EXISTS(SELECT 1 FROM users u WHERE u.id=(SELECT user_id FROM app_session WHERE id=1) AND u.is_owner=1 AND u.is_active=1) OR EXISTS(SELECT 1 FROM permissions p WHERE p.user_id=(SELECT user_id FROM app_session WHERE id=1) AND p.permission_code='attendance.delete' AND p.granted=1)) BEGIN SELECT RAISE(ABORT,'لا صلاحية: attendance.delete'); END;""",
        """CREATE TRIGGER trg_perm_attendance_edit BEFORE UPDATE ON attendance
WHEN NOT (EXISTS(SELECT 1 FROM users u WHERE u.id=(SELECT user_id FROM app_session WHERE id=1) AND u.is_owner=1 AND u.is_active=1) OR EXISTS(SELECT 1 FROM permissions p WHERE p.user_id=(SELECT user_id FROM app_session WHERE id=1) AND p.permission_code='attendance.edit' AND p.granted=1)) BEGIN SELECT RAISE(ABORT,'لا صلاحية: attendance.edit'); END;""",
        """CREATE TRIGGER trg_permissions_audit_d AFTER DELETE ON permissions
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'permissions', OLD.id, json_object('permission_code', OLD.permission_code, 'granted', OLD.granted), NULL);
END;""",
        """CREATE TRIGGER trg_permissions_audit_i AFTER INSERT ON permissions
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','permissions',NEW.id,NULL,json_object('permission_code',NEW.permission_code,'granted',NEW.granted)); END;""",
        """CREATE TRIGGER trg_permissions_audit_u AFTER UPDATE ON permissions
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'permissions', NEW.id, json_object('permission_code', OLD.permission_code, 'granted', OLD.granted), json_object('permission_code', NEW.permission_code, 'granted', NEW.granted));
END;""",
        """CREATE TRIGGER trg_perms_no_del BEFORE DELETE ON permissions
BEGIN SELECT RAISE(ABORT, 'الصلاحيات تُعطّل لا تُحذف'); END;""",
        """CREATE TRIGGER trg_production_entries_audit_d AFTER DELETE ON production_entries
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'production_entries', OLD.id, json_object('worker_id', OLD.worker_id, 'product_id', OLD.product_id, 'entry_date', OLD.entry_date, 'qty', OLD.qty, 'unit_id', OLD.unit_id, 'result_qty', OLD.result_qty, 'flour_bags', OLD.flour_bags, 'extra_amount', OLD.extra_amount, 'packing_amount', OLD.packing_amount, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_production_entries_audit_i AFTER INSERT ON production_entries
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','production_entries',NEW.id,NULL,json_object('worker_id',NEW.worker_id,'product_id',NEW.product_id,'entry_date',NEW.entry_date,'qty',NEW.qty,'unit_id',NEW.unit_id,'result_qty',NEW.result_qty,'flour_bags',NEW.flour_bags,'extra_amount',NEW.extra_amount,'packing_amount',NEW.packing_amount)); END;""",
        """CREATE TRIGGER trg_production_entries_audit_u AFTER UPDATE ON production_entries
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'production_entries', NEW.id, json_object('worker_id', OLD.worker_id, 'product_id', OLD.product_id, 'entry_date', OLD.entry_date, 'qty', OLD.qty, 'unit_id', OLD.unit_id, 'result_qty', OLD.result_qty, 'flour_bags', OLD.flour_bags, 'extra_amount', OLD.extra_amount, 'packing_amount', OLD.packing_amount, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('worker_id', NEW.worker_id, 'product_id', NEW.product_id, 'entry_date', NEW.entry_date, 'qty', NEW.qty, 'unit_id', NEW.unit_id, 'result_qty', NEW.result_qty, 'flour_bags', NEW.flour_bags, 'extra_amount', NEW.extra_amount, 'packing_amount', NEW.packing_amount, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_products_audit_d AFTER DELETE ON products
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'products', OLD.id, json_object('barcode', OLD.barcode, 'name', OLD.name, 'category_id', OLD.category_id, 'unit_id', OLD.unit_id, 'wholesale_price', OLD.wholesale_price, 'retail_price', OLD.retail_price, 'last_sale_price', OLD.last_sale_price, 'color', OLD.color, 'is_active', OLD.is_active), NULL);
END;""",
        """CREATE TRIGGER trg_products_audit_i AFTER INSERT ON products
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','products',NEW.id,NULL,json_object('barcode',NEW.barcode,'name',NEW.name,'category_id',NEW.category_id,'unit_id',NEW.unit_id,'wholesale_price',NEW.wholesale_price,'retail_price',NEW.retail_price,'last_sale_price',NEW.last_sale_price,'color',NEW.color,'is_active',NEW.is_active)); END;""",
        """CREATE TRIGGER trg_products_audit_u AFTER UPDATE ON products
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'products', NEW.id, json_object('barcode', OLD.barcode, 'name', OLD.name, 'category_id', OLD.category_id, 'unit_id', OLD.unit_id, 'wholesale_price', OLD.wholesale_price, 'retail_price', OLD.retail_price, 'last_sale_price', OLD.last_sale_price, 'color', OLD.color, 'is_active', OLD.is_active), json_object('barcode', NEW.barcode, 'name', NEW.name, 'category_id', NEW.category_id, 'unit_id', NEW.unit_id, 'wholesale_price', NEW.wholesale_price, 'retail_price', NEW.retail_price, 'last_sale_price', NEW.last_sale_price, 'color', NEW.color, 'is_active', NEW.is_active));
END;""",
        """CREATE TRIGGER trg_returns_audit_d AFTER DELETE ON returns
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'returns', OLD.id, json_object('customer_id', OLD.customer_id, 'invoice_id', OLD.invoice_id, 'product_id', OLD.product_id, 'qty', OLD.qty, 'compensation_price', OLD.compensation_price, 'total', OLD.total, 'waste_id', OLD.waste_id, 'return_date', OLD.return_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_returns_audit_i AFTER INSERT ON returns
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','returns',NEW.id,NULL,json_object('customer_id',NEW.customer_id,'invoice_id',NEW.invoice_id,'product_id',NEW.product_id,'qty',NEW.qty,'compensation_price',NEW.compensation_price,'total',NEW.total,'waste_id',NEW.waste_id,'return_date',NEW.return_date)); END;""",
        """CREATE TRIGGER trg_returns_audit_u AFTER UPDATE ON returns
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'returns', NEW.id, json_object('customer_id', OLD.customer_id, 'invoice_id', OLD.invoice_id, 'product_id', OLD.product_id, 'qty', OLD.qty, 'compensation_price', OLD.compensation_price, 'total', OLD.total, 'waste_id', OLD.waste_id, 'return_date', OLD.return_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('customer_id', NEW.customer_id, 'invoice_id', NEW.invoice_id, 'product_id', NEW.product_id, 'qty', NEW.qty, 'compensation_price', NEW.compensation_price, 'total', NEW.total, 'waste_id', NEW.waste_id, 'return_date', NEW.return_date, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_settlement_days_audit_d AFTER DELETE ON settlement_days
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'settlement_days', OLD.id, json_object('settlement_id', OLD.settlement_id, 'worker_id', OLD.worker_id, 'work_date', OLD.work_date, 'wage_amount', OLD.wage_amount, 'created_by', OLD.created_by), NULL);
END;""",
        """CREATE TRIGGER trg_settlement_days_audit_i AFTER INSERT ON settlement_days
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','settlement_days',NEW.id,NULL,json_object('settlement_id',NEW.settlement_id,'worker_id',NEW.worker_id,'work_date',NEW.work_date,'wage_amount',NEW.wage_amount)); END;""",
        """CREATE TRIGGER trg_settlement_days_audit_u AFTER UPDATE ON settlement_days
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'settlement_days', NEW.id, json_object('settlement_id', OLD.settlement_id, 'worker_id', OLD.worker_id, 'work_date', OLD.work_date, 'wage_amount', OLD.wage_amount, 'created_by', OLD.created_by), json_object('settlement_id', NEW.settlement_id, 'worker_id', NEW.worker_id, 'work_date', NEW.work_date, 'wage_amount', NEW.wage_amount, 'created_by', NEW.created_by));
END;""",
        """CREATE TRIGGER trg_stocktake_frozen_del BEFORE DELETE ON stocktakes
WHEN OLD.status = 'approved'
BEGIN SELECT RAISE(ABORT, 'الجرد المعتمد لا يُحذف'); END;""",
        """CREATE TRIGGER trg_stocktake_frozen_upd BEFORE UPDATE ON stocktakes
WHEN OLD.status = 'approved'
BEGIN SELECT RAISE(ABORT, 'الجرد المعتمد لا يتغير — صحّح بتسوية جديدة'); END;""",
        """CREATE TRIGGER trg_stocktake_lines_audit_d AFTER DELETE ON stocktake_lines
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'stocktake_lines', OLD.id, json_object('stocktake_id', OLD.stocktake_id, 'product_id', OLD.product_id, 'computed_qty', OLD.computed_qty, 'actual_qty', OLD.actual_qty, 'diff', OLD.diff, 'note', OLD.note, 'created_by', OLD.created_by), NULL);
END;""",
        """CREATE TRIGGER trg_stocktake_lines_audit_u AFTER UPDATE ON stocktake_lines
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'stocktake_lines', NEW.id, json_object('stocktake_id', OLD.stocktake_id, 'product_id', OLD.product_id, 'computed_qty', OLD.computed_qty, 'actual_qty', OLD.actual_qty, 'diff', OLD.diff, 'note', OLD.note, 'created_by', OLD.created_by), json_object('stocktake_id', NEW.stocktake_id, 'product_id', NEW.product_id, 'computed_qty', NEW.computed_qty, 'actual_qty', NEW.actual_qty, 'diff', NEW.diff, 'note', NEW.note, 'created_by', NEW.created_by));
END;""",
        """CREATE TRIGGER trg_stocktake_lines_frozen_del BEFORE DELETE ON stocktake_lines
WHEN (SELECT status FROM stocktakes WHERE id = OLD.stocktake_id) = 'approved'
BEGIN SELECT RAISE(ABORT, 'سطور جرد معتمد لا تُحذف'); END;""",
        """CREATE TRIGGER trg_stocktake_lines_frozen_upd BEFORE UPDATE ON stocktake_lines
WHEN (SELECT status FROM stocktakes WHERE id = OLD.stocktake_id) = 'approved'
BEGIN SELECT RAISE(ABORT, 'سطور جرد معتمد لا تتغير'); END;""",
        """CREATE TRIGGER trg_stocktakes_audit_d AFTER DELETE ON stocktakes
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'stocktakes', OLD.id, json_object('location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'stocktake_date', OLD.stocktake_date, 'status', OLD.status, 'approved_by', OLD.approved_by, 'updated_at', OLD.updated_at), NULL);
END;""",
        """CREATE TRIGGER trg_stocktakes_audit_i AFTER INSERT ON stocktakes
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','stocktakes',NEW.id,NULL,json_object('location_type',NEW.location_type,'branch_id',NEW.branch_id,'stocktake_date',NEW.stocktake_date,'status',NEW.status,'approved_by',NEW.approved_by)); END;""",
        """CREATE TRIGGER trg_stocktakes_audit_u AFTER UPDATE ON stocktakes
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'stocktakes', NEW.id, json_object('location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'stocktake_date', OLD.stocktake_date, 'status', OLD.status, 'approved_by', OLD.approved_by, 'updated_at', OLD.updated_at), json_object('location_type', NEW.location_type, 'branch_id', NEW.branch_id, 'stocktake_date', NEW.stocktake_date, 'status', NEW.status, 'approved_by', NEW.approved_by, 'updated_at', NEW.updated_at));
END;""",
        """CREATE TRIGGER trg_substitutions_audit_d AFTER DELETE ON substitutions
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'substitutions', OLD.id, json_object('invoice_id', OLD.invoice_id, 'line_id', OLD.line_id, 'product_id', OLD.product_id, 'qty', OLD.qty, 'status', OLD.status, 'created_by', OLD.created_by), NULL);
END;""",
        """CREATE TRIGGER trg_substitutions_audit_u AFTER UPDATE ON substitutions
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'substitutions', NEW.id, json_object('invoice_id', OLD.invoice_id, 'line_id', OLD.line_id, 'product_id', OLD.product_id, 'qty', OLD.qty, 'status', OLD.status, 'created_by', OLD.created_by), json_object('invoice_id', NEW.invoice_id, 'line_id', NEW.line_id, 'product_id', NEW.product_id, 'qty', NEW.qty, 'status', NEW.status, 'created_by', NEW.created_by));
END;""",
        """CREATE TRIGGER trg_transfer_headers_audit_d AFTER DELETE ON transfer_headers
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'transfer_headers', OLD.id, json_object('transfer_no', OLD.transfer_no, 'branch_id', OLD.branch_id, 'transfer_date', OLD.transfer_date, 'status', OLD.status, 'updated_at', OLD.updated_at), NULL);
END;""",
        """CREATE TRIGGER trg_transfer_headers_audit_i AFTER INSERT ON transfer_headers
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','transfer_headers',NEW.id,NULL,json_object('transfer_no',NEW.transfer_no,'branch_id',NEW.branch_id,'transfer_date',NEW.transfer_date,'status',NEW.status)); END;""",
        """CREATE TRIGGER trg_transfer_headers_audit_u AFTER UPDATE ON transfer_headers
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'transfer_headers', NEW.id, json_object('transfer_no', OLD.transfer_no, 'branch_id', OLD.branch_id, 'transfer_date', OLD.transfer_date, 'status', OLD.status, 'updated_at', OLD.updated_at), json_object('transfer_no', NEW.transfer_no, 'branch_id', NEW.branch_id, 'transfer_date', NEW.transfer_date, 'status', NEW.status, 'updated_at', NEW.updated_at));
END;""",
        """CREATE TRIGGER trg_transfer_lines_audit_d AFTER DELETE ON transfer_lines
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'transfer_lines', OLD.id, json_object('header_id', OLD.header_id, 'line_no', OLD.line_no, 'product_id', OLD.product_id, 'qty', OLD.qty, 'created_by', OLD.created_by), NULL);
END;""",
        """CREATE TRIGGER trg_transfer_lines_audit_u AFTER UPDATE ON transfer_lines
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'transfer_lines', NEW.id, json_object('header_id', OLD.header_id, 'line_no', OLD.line_no, 'product_id', OLD.product_id, 'qty', OLD.qty, 'created_by', OLD.created_by), json_object('header_id', NEW.header_id, 'line_no', NEW.line_no, 'product_id', NEW.product_id, 'qty', NEW.qty, 'created_by', NEW.created_by));
END;""",
        """CREATE TRIGGER trg_units_audit_d AFTER DELETE ON units
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'units', OLD.id, json_object('name', OLD.name, 'is_active', OLD.is_active), NULL);
END;""",
        """CREATE TRIGGER trg_units_audit_i AFTER INSERT ON units
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','units',NEW.id,NULL,json_object('name',NEW.name,'is_active',NEW.is_active)); END;""",
        """CREATE TRIGGER trg_units_audit_u AFTER UPDATE ON units
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'units', NEW.id, json_object('name', OLD.name, 'is_active', OLD.is_active), json_object('name', NEW.name, 'is_active', NEW.is_active));
END;""",
        """CREATE TRIGGER trg_users_audit_d AFTER DELETE ON users
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'users', OLD.id, json_object('username', OLD.username, 'is_owner', OLD.is_owner, 'is_active', OLD.is_active), NULL);
END;""",
        """CREATE TRIGGER trg_users_audit_i AFTER INSERT ON users
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','users',NEW.id,NULL,json_object('username',NEW.username,'is_owner',NEW.is_owner,'is_active',NEW.is_active)); END;""",
        """CREATE TRIGGER trg_users_audit_u AFTER UPDATE ON users
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'users', NEW.id, json_object('username', OLD.username, 'is_owner', OLD.is_owner, 'is_active', OLD.is_active), json_object('username', NEW.username, 'is_owner', NEW.is_owner, 'is_active', NEW.is_active));
END;""",
        """CREATE TRIGGER trg_users_no_del BEFORE DELETE ON users
BEGIN SELECT RAISE(ABORT, 'المستخدمون يُعطّلون لا يُحذفون'); END;""",
        """CREATE TRIGGER trg_waste_audit_d AFTER DELETE ON waste
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'waste', OLD.id, json_object('product_id', OLD.product_id, 'location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'qty', OLD.qty, 'waste_source', OLD.waste_source, 'return_id', OLD.return_id, 'waste_date', OLD.waste_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_waste_audit_i AFTER INSERT ON waste
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','waste',NEW.id,NULL,json_object('product_id',NEW.product_id,'location_type',NEW.location_type,'branch_id',NEW.branch_id,'qty',NEW.qty,'waste_source',NEW.waste_source,'return_id',NEW.return_id,'waste_date',NEW.waste_date)); END;""",
        """CREATE TRIGGER trg_waste_audit_u AFTER UPDATE ON waste
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'waste', NEW.id, json_object('product_id', OLD.product_id, 'location_type', OLD.location_type, 'branch_id', OLD.branch_id, 'qty', OLD.qty, 'waste_source', OLD.waste_source, 'return_id', OLD.return_id, 'waste_date', OLD.waste_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('product_id', NEW.product_id, 'location_type', NEW.location_type, 'branch_id', NEW.branch_id, 'qty', NEW.qty, 'waste_source', NEW.waste_source, 'return_id', NEW.return_id, 'waste_date', NEW.waste_date, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_worker_adjustments_audit_d AFTER DELETE ON worker_adjustments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'worker_adjustments', OLD.id, json_object('worker_id', OLD.worker_id, 'amount', OLD.amount, 'reason', OLD.reason, 'related_settlement_id', OLD.related_settlement_id, 'adjustment_date', OLD.adjustment_date, 'approved_by', OLD.approved_by, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_worker_adjustments_audit_i AFTER INSERT ON worker_adjustments
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','worker_adjustments',NEW.id,NULL,json_object('worker_id',NEW.worker_id,'amount',NEW.amount,'reason',NEW.reason,'related_settlement_id',NEW.related_settlement_id,'adjustment_date',NEW.adjustment_date,'approved_by',NEW.approved_by)); END;""",
        """CREATE TRIGGER trg_worker_adjustments_audit_u AFTER UPDATE ON worker_adjustments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'worker_adjustments', NEW.id, json_object('worker_id', OLD.worker_id, 'amount', OLD.amount, 'reason', OLD.reason, 'related_settlement_id', OLD.related_settlement_id, 'adjustment_date', OLD.adjustment_date, 'approved_by', OLD.approved_by, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('worker_id', NEW.worker_id, 'amount', NEW.amount, 'reason', NEW.reason, 'related_settlement_id', NEW.related_settlement_id, 'adjustment_date', NEW.adjustment_date, 'approved_by', NEW.approved_by, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_worker_advances_audit_d AFTER DELETE ON worker_advances
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'worker_advances', OLD.id, json_object('worker_id', OLD.worker_id, 'amount', OLD.amount, 'advance_date', OLD.advance_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_worker_advances_audit_i AFTER INSERT ON worker_advances
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','worker_advances',NEW.id,NULL,json_object('worker_id',NEW.worker_id,'amount',NEW.amount,'advance_date',NEW.advance_date)); END;""",
        """CREATE TRIGGER trg_worker_advances_audit_u AFTER UPDATE ON worker_advances
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'worker_advances', NEW.id, json_object('worker_id', OLD.worker_id, 'amount', OLD.amount, 'advance_date', OLD.advance_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('worker_id', NEW.worker_id, 'amount', NEW.amount, 'advance_date', NEW.advance_date, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_worker_payments_audit_d AFTER DELETE ON worker_payments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'worker_payments', OLD.id, json_object('worker_id', OLD.worker_id, 'amount', OLD.amount, 'pay_date', OLD.pay_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), NULL);
END;""",
        """CREATE TRIGGER trg_worker_payments_audit_i AFTER INSERT ON worker_payments
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','worker_payments',NEW.id,NULL,json_object('worker_id',NEW.worker_id,'amount',NEW.amount,'pay_date',NEW.pay_date)); END;""",
        """CREATE TRIGGER trg_worker_payments_audit_u AFTER UPDATE ON worker_payments
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'worker_payments', NEW.id, json_object('worker_id', OLD.worker_id, 'amount', OLD.amount, 'pay_date', OLD.pay_date, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no, 'status', OLD.status), json_object('worker_id', NEW.worker_id, 'amount', NEW.amount, 'pay_date', NEW.pay_date, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no, 'status', NEW.status));
END;""",
        """CREATE TRIGGER trg_worker_settlements_audit_d AFTER DELETE ON worker_settlements
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'worker_settlements', OLD.id, json_object('worker_id', OLD.worker_id, 'settlement_date', OLD.settlement_date, 'total_wages', OLD.total_wages, 'total_applied', OLD.total_applied, 'balance_after', OLD.balance_after, 'status', OLD.status, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no), NULL);
END;""",
        """CREATE TRIGGER trg_worker_settlements_audit_i AFTER INSERT ON worker_settlements
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','worker_settlements',NEW.id,NULL,json_object('worker_id',NEW.worker_id,'settlement_date',NEW.settlement_date,'total_wages',NEW.total_wages,'total_applied',NEW.total_applied,'balance_after',NEW.balance_after,'status',NEW.status)); END;""",
        """CREATE TRIGGER trg_worker_settlements_audit_u AFTER UPDATE ON worker_settlements
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'worker_settlements', NEW.id, json_object('worker_id', OLD.worker_id, 'settlement_date', OLD.settlement_date, 'total_wages', OLD.total_wages, 'total_applied', OLD.total_applied, 'balance_after', OLD.balance_after, 'status', OLD.status, 'source_type', OLD.source_type, 'source_id', OLD.source_id, 'line_no', OLD.line_no), json_object('worker_id', NEW.worker_id, 'settlement_date', NEW.settlement_date, 'total_wages', NEW.total_wages, 'total_applied', NEW.total_applied, 'balance_after', NEW.balance_after, 'status', NEW.status, 'source_type', NEW.source_type, 'source_id', NEW.source_id, 'line_no', NEW.line_no));
END;""",
        """CREATE TRIGGER trg_workers_audit_d AFTER DELETE ON workers
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'delete', 'workers', OLD.id, json_object('name', OLD.name, 'daily_wage', OLD.daily_wage, 'monthly_salary', OLD.monthly_salary, 'is_active', OLD.is_active), NULL);
END;""",
        """CREATE TRIGGER trg_workers_audit_i AFTER INSERT ON workers
BEGIN INSERT INTO audit_events(user_id,action,table_name,record_id,before_json,after_json)
VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1),NULL),'insert','workers',NEW.id,NULL,json_object('name',NEW.name,'daily_wage',NEW.daily_wage,'monthly_salary',NEW.monthly_salary,'is_active',NEW.is_active)); END;""",
        """CREATE TRIGGER trg_workers_audit_u AFTER UPDATE ON workers
BEGIN
  INSERT INTO audit_events (user_id, action, table_name, record_id, before_json, after_json)
  VALUES (COALESCE((SELECT user_id FROM app_session WHERE id=1), NULL), 'update', 'workers', NEW.id, json_object('name', OLD.name, 'daily_wage', OLD.daily_wage, 'monthly_salary', OLD.monthly_salary, 'is_active', OLD.is_active), json_object('name', NEW.name, 'daily_wage', NEW.daily_wage, 'monthly_salary', NEW.monthly_salary, 'is_active', NEW.is_active));
END;""",
        """CREATE VIEW v_stock_balance AS
SELECT product_id, location_type, branch_id, SUM(qty) AS qty
FROM inventory_movements
GROUP BY product_id, location_type, branch_id;""",
    )

    /** الإضافات المقصودة على المرجع (موثّقة في docs/مخطط-القاعدة.md). */
    val ADDITIONS_DDL: List<String> = listOf(
        """INSERT OR IGNORE INTO users (id, username, is_owner, is_active, created_at)
VALUES (1, 'owner', 1, 1, datetime('now','localtime'))""",
        """INSERT OR IGNORE INTO app_session (id, user_id) VALUES (1, 1)""",
        """CREATE TABLE IF NOT EXISTS "shop_settings" (
  "key" TEXT NOT NULL PRIMARY KEY,
  "value" TEXT,
  "updated_at" TEXT,
  "updated_by" INTEGER,
  FOREIGN KEY("updated_by") REFERENCES "users"("id")
)""",
        """CREATE TABLE IF NOT EXISTS "import_batches" (
  "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
  "source_file" TEXT NOT NULL,
  "status" TEXT NOT NULL DEFAULT 'pending',
  "started_at" TEXT,
  "finished_at" TEXT,
  "summary" TEXT
)""",
        """CREATE TABLE IF NOT EXISTS "external_ids" (
  "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
  "batch_id" INTEGER NOT NULL,
  "entity_type" TEXT NOT NULL,
  "external_id" TEXT NOT NULL,
  "local_id" INTEGER NOT NULL,
  "created_at" TEXT NOT NULL,
  FOREIGN KEY("batch_id") REFERENCES "import_batches"("id")
)""",
        """CREATE TABLE IF NOT EXISTS "import_conflicts" (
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
)""",
        """CREATE TABLE IF NOT EXISTS "create_request_results" (
  "request_id" TEXT NOT NULL PRIMARY KEY,
  "entity_type" TEXT NOT NULL,
  "entity_id" TEXT NOT NULL,
  "created_at" TEXT NOT NULL
)""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_external_ids_entity" ON "external_ids" ("entity_type", "external_id")""",
        """CREATE INDEX IF NOT EXISTS "ix_external_ids_batch" ON "external_ids" ("batch_id")""",
        """CREATE INDEX IF NOT EXISTS "ix_import_conflicts_batch" ON "import_conflicts" ("batch_id")""",
        """ALTER TABLE "invoices" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_invoices_request_id" ON "invoices" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "payments" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_payments_request_id" ON "payments" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "returns" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_returns_request_id" ON "returns" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "substitutions" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_substitutions_request_id" ON "substitutions" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "expenses" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_expenses_request_id" ON "expenses" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "other_income" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_other_income_request_id" ON "other_income" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "production_entries" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_production_entries_request_id" ON "production_entries" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "inventory_movements" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_inventory_movements_request_id" ON "inventory_movements" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "waste" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_waste_request_id" ON "waste" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "adjustments" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_adjustments_request_id" ON "adjustments" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "transfer_headers" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_transfer_headers_request_id" ON "transfer_headers" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "stocktakes" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_stocktakes_request_id" ON "stocktakes" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "worker_advances" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_worker_advances_request_id" ON "worker_advances" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "worker_payments" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_worker_payments_request_id" ON "worker_payments" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "worker_settlements" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_worker_settlements_request_id" ON "worker_settlements" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "worker_adjustments" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_worker_adjustments_request_id" ON "worker_adjustments" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "customer_transactions" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_customer_transactions_request_id" ON "customer_transactions" ("request_id") WHERE "request_id" IS NOT NULL""",
        """ALTER TABLE "cash_actual" ADD COLUMN "request_id" TEXT""",
        """CREATE UNIQUE INDEX IF NOT EXISTS "ux_cash_actual_request_id" ON "cash_actual" ("request_id") WHERE "request_id" IS NOT NULL""",
    )
}
