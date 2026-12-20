package com.alamer.bakery.domain.printing

data class ShopPrintInfo(val name: String?, val address: String?, val phone: String?, val logo: String? = null)

data class InvoicePrintLine(
    val name: String,
    val quantity: Long,
    val unitPrice: Long,
    val lineTotal: Long,
    val fixedDiscount: Long = 0,
)

data class InvoicePrintData(
    val invoiceNumber: String,
    val date: String,
    val customerName: String,
    val paymentMethod: String,
    val lines: List<InvoicePrintLine>,
    val total: Long,
    val paid: Long,
    val previousBalance: Long? = null,
)

data class AccountMovement(val date: String, val description: String, val debit: Long = 0, val credit: Long = 0)
data class AccountStatementPrintData(val customerName: String, val periodStart: String, val periodEnd: String, val openingBalance: Long, val movements: List<AccountMovement>, val closingBalance: Long)
data class BranchDailyPrintData(val opening: Long, val incoming: Long, val closingActual: Long, val waste: Long, val consumed: Long, val sales: Long, val expenses: Long, val expected: Long, val actualCash: Long?, val diff: Long?)
data class WorkerPrintRow(val name: String, val attendanceDays: Long, val wages: Long, val advances: Long, val payments: Long, val adjustments: Long)
data class WorkerLedgerPrintData(val asOf: String, val workers: List<WorkerPrintRow>)

object OfflineHtml {
    private fun escape(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&#39;")

    private fun western(value: Long): String = value.toString()
    private fun money(value: Long): String = "${western(value)} ريال"
    private fun methodArabic(value: String): String = when (value.lowercase()) {
        "cash" -> "نقدي"
        "debt", "آجل" -> "آجل"
        "partial" -> "جزئي"
        else -> escape(value)
    }

    private fun document(title: String, size: String, body: String): String = """<!doctype html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><title>${escape(title)}</title>
<style>
  :root{--green:#205B44;--gold:#E7B75F;--paper:#F7F8F4;--white:#FFFFFF;--line:#E2E8DF}
  *{box-sizing:border-box} body{margin:0;background:var(--paper);color:#17251f;font-family:Tahoma,Arial,sans-serif;direction:rtl}
  .sheet{width:${if (size == "A5") "148mm" else "210mm"};min-height:${if (size == "A5") "210mm" else "297mm"};margin:auto;background:var(--white);padding:${if (size == "A5") "8mm" else "12mm"}}
  header{border-bottom:3px solid var(--green);padding-bottom:8px;margin-bottom:12px}
  .shopmark{max-height:32mm;max-width:70mm;display:block;margin:0 0 8px auto}
  h1,h2{color:var(--green);margin:4px 0}
  table{width:100%;border-collapse:collapse;font-size:12px} th{background:var(--green);color:white} th,td{border:1px solid var(--line);padding:6px;text-align:right}
  .totals{margin-top:12px;border-top:2px solid var(--gold);padding-top:8px}
  @media print{body{background:white}.sheet{width:auto;min-height:0;margin:0}@page{size:${size};margin:8mm}}
</style></head><body><main class="sheet">$body</main></body></html>"""

    fun invoice(data: InvoicePrintData, size: String = "A4", shop: ShopPrintInfo = ShopPrintInfo(null, null, null), showPreviousBalance: Boolean = false): String {
        val logo = shop.logo?.trim()?.takeIf { it.isNotBlank() }?.let { source ->
            val safeSource = if (source.startsWith("data:image/", ignoreCase = true) ||
                source.startsWith("http://", ignoreCase = true) ||
                source.startsWith("https://", ignoreCase = true)
            ) source else null
            safeSource?.let { "<img class=\"shopmark\" src=\"${escape(it)}\" alt=\"${escape(shop.name.orEmpty())}\">" }
        }.orEmpty()
        val shopHeader = listOfNotNull(
            shop.name?.takeIf { it.isNotBlank() }?.let { "<h1>${escape(it)}</h1>" },
            shop.address?.takeIf { it.isNotBlank() }?.let { "<div>${escape(it)}</div>" },
            shop.phone?.takeIf { it.isNotBlank() }?.let { "<div>${escape(it)}</div>" },
        ).joinToString("")
        val previous = if (showPreviousBalance && (data.previousBalance ?: 0) != 0L) "<div>الرصيد السابق: ${money(data.previousBalance!!)}</div>" else ""
        val rows = data.lines.joinToString("") {
            val discount = if (it.fixedDiscount > 0) "<br><small>خصم ثابت: ${money(it.fixedDiscount)}</small>" else ""
            "<tr><td>${escape(it.name)}</td><td>${western(it.quantity)}</td><td>${money(it.unitPrice)}</td><td>${money(it.lineTotal)}$discount</td></tr>"
        }
        val body = "<header>$logo$shopHeader</header><h2>فاتورة ${escape(data.invoiceNumber)}</h2><div>${escape(data.date)}</div><div>العميل: ${escape(data.customerName)}</div><div>طريقة الدفع: ${methodArabic(data.paymentMethod)}</div>$previous<table><thead><tr><th>الصنف</th><th>الكمية</th><th>سعر الوحدة</th><th>الإجمالي</th></tr></thead><tbody>$rows</tbody></table><div class='totals'>الإجمالي: ${money(data.total)}<br>المدفوع: ${money(data.paid)}</div>"
        return document("فاتورة ${data.invoiceNumber}", size.uppercase(), body)
    }

    fun customerStatement(data: AccountStatementPrintData): String {
        val rows = data.movements.joinToString("") { "<tr><td>${escape(it.date)}</td><td>${escape(it.description)}</td><td>${if (it.debit != 0L) money(it.debit) else "-"}</td><td>${if (it.credit != 0L) money(it.credit) else "-"}</td></tr>" }
        val body = "<h1>كشف حساب عميل</h1><h2>${escape(data.customerName)}</h2><div>الفترة: ${escape(data.periodStart)} - ${escape(data.periodEnd)}</div><table><thead><tr><th>التاريخ</th><th>البيان</th><th>مدين</th><th>دائن</th></tr></thead><tbody><tr><td colspan='2'>الرصيد الافتتاحي قبل الفترة</td><td colspan='2'>${money(data.openingBalance)}</td></tr>$rows</tbody></table><div class='totals'>الرصيد الختامي: ${money(data.closingBalance)}</div>"
        return document("كشف حساب ${data.customerName}", "A4", body)
    }

    fun branchDaily(data: BranchDailyPrintData): String {
        val actual = if (data.actualCash == null) "لم يُدخل" else money(data.actualCash)
        val diff = data.diff?.let { "فرق ${money(kotlin.math.abs(it))} " + if (it > 0) "عجز" else if (it < 0) "زيادة" else "مطابق" } ?: "غير محسوب"
        val body = "<h1>البيان اليومي للفرع</h1><table><tbody><tr><th>الرصيد الافتتاحي</th><td>${money(data.opening)}</td></tr><tr><th>الوارد</th><td>${money(data.incoming)}</td></tr><tr><th>الإغلاق الفعلي</th><td>${money(data.closingActual)}</td></tr><tr><th>الهالك</th><td>${money(data.waste)}</td></tr><tr><th>المستهلك</th><td>${money(data.consumed)}</td></tr><tr><th>المبيعات</th><td>${money(data.sales)}</td></tr><tr><th>مصروفات الفرع</th><td>${money(data.expenses)}</td></tr><tr><th>المتوقع</th><td>${money(data.expected)}</td></tr><tr><th>النقد الفعلي</th><td>$actual</td></tr><tr><th>الفرق</th><td>$diff</td></tr></tbody></table>"
        return document("البيان اليومي للفرع", "A4", body)
    }

    fun workerLedger(data: WorkerLedgerPrintData): String {
        val rows = data.workers.joinToString("") { row ->
            val balance = row.wages - row.advances - row.payments + row.adjustments
            val disposition = if (balance >= 0) "باقي له" else "باقي عليه"
            "<tr><td>${escape(row.name)}</td><td>${western(row.attendanceDays)}</td><td>${money(row.wages)}</td><td>${money(row.advances)}</td><td>${money(row.payments)}</td><td>${money(row.adjustments)}</td><td>$disposition ${money(kotlin.math.abs(balance))}</td></tr>"
        }
        val body = "<h1>كشف وحساب العمال</h1><div>حتى: ${escape(data.asOf)}</div><table><thead><tr><th>العامل</th><th>أيام الحضور</th><th>الأجور</th><th>السلف</th><th>المدفوعات</th><th>التسويات المعتمدة</th><th>الرصيد</th></tr></thead><tbody>$rows</tbody></table>"
        return document("كشف العمال", "A4", body)
    }
}
