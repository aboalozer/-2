package com.alamer.bakery.ui.screens

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.alamer.bakery.AlAmerContainer
import com.alamer.bakery.domain.printing.AccountStatementPrintData
import com.alamer.bakery.domain.printing.BranchDailyPrintData
import com.alamer.bakery.domain.printing.InvoicePrintData
import com.alamer.bakery.domain.printing.InvoicePrintLine
import com.alamer.bakery.domain.printing.OfflineHtml
import com.alamer.bakery.domain.printing.ShopPrintInfo
import com.alamer.bakery.domain.printing.WorkerLedgerPrintData
import com.alamer.bakery.domain.printing.WorkerPrintRow
import com.alamer.bakery.domain.printing.AccountMovement
import com.alamer.bakery.data.db.entity.InvoicesEntity
import com.alamer.bakery.ui.theme.AlamerBackground
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun cleanupStaleOfflineHtml(context: Context) {
    val dir = File(context.cacheDir, "offline-html")
    val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
    dir.listFiles()?.forEach { file -> if (file.isFile && file.lastModified() < cutoff) file.delete() }
}

private fun openOfflineHtml(context: Context, html: String, name: String) {
    cleanupStaleOfflineHtml(context)
    val dir = File(context.cacheDir, "offline-html").apply { mkdirs() }
    val file = File(dir, "$name.html")
    file.writeText(html, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val view = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "text/html")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(view, "فتح التقرير"))
}

private fun offlineHtmlFile(context: Context, html: String, name: String): File {
    cleanupStaleOfflineHtml(context)
    val dir = File(context.cacheDir, "offline-html").apply { mkdirs() }
    return File(dir, "$name.html").apply { writeText(html, Charsets.UTF_8) }
}

private fun shareOfflineHtml(context: Context, html: String, name: String) {
    val file = offlineHtmlFile(context, html, name)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/html"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, "مشاركة التقرير"))
}

private fun printOfflineHtml(context: Context, html: String, name: String) {
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            printManager.print(name, view.createPrintDocumentAdapter(name), PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun invoiceHtml(container: AlAmerContainer, invoice: InvoicesEntity, size: String): String {
    val customer = container.database.masterDataDao().customers("").firstOrNull { it.id == invoice.customer_id }
    val products = container.database.masterDataDao().products().associateBy { it.id }
    val lines = container.database.invoiceDao().lines(invoice.id).map {
        InvoicePrintLine(products[it.product_id]?.name ?: "صنف ${it.product_id}", it.qty, it.unit_price, it.line_total)
    }
    val showPrevious = container.shopSettingsRepository.get("show_previous_balance")?.lowercase() in listOf("1", "true", "on")
    val previous = if (showPrevious) container.database.customerBalanceDao().balance(invoice.customer_id) else null
    val showShopInfo = container.shopSettingsRepository.get("show_shop_info")?.lowercase() in listOf("1", "true", "on")
    val shop = if (showShopInfo) ShopPrintInfo(
        container.shopSettingsRepository.get("shop_name"),
        container.shopSettingsRepository.get("shop_address"),
        container.shopSettingsRepository.get("shop_phone"),
        container.shopSettingsRepository.get("shop_logo"),
    ) else ShopPrintInfo(null, null, null)
    return OfflineHtml.invoice(
        InvoicePrintData(invoice.invoice_no, invoice.invoice_date, customer?.name ?: "عميل", invoice.payment_method, lines, invoice.total, invoice.paid, previous),
        size,
        shop,
        showPrevious,
    )
}

@Composable
fun InvoicesHistoryScreen(container: AlAmerContainer) {
    val context = LocalContext.current
    var invoices by remember { mutableStateOf(emptyList<com.alamer.bakery.data.db.entity.InvoicesEntity>()) }
    var message by remember { mutableStateOf("") }
    var offset by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        invoices = withContext(Dispatchers.IO) { container.database.invoiceDao().page(50, 0) }
        offset = invoices.size
    }
    Column(Modifier.fillMaxSize().background(AlamerBackground).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("سجل الفواتير", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
        if (invoices.isEmpty()) {
            Text("لا توجد فواتير محفوظة")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(invoices, key = { it.id }) { invoice ->
                    androidx.compose.material3.Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${invoice.invoice_no} — ${invoice.invoice_date}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("A4", "A5").forEach { size ->
                                    TextButton(onClick = {
                                        scope.launch {
                                            try {
                                                val html = withContext(Dispatchers.IO) { invoiceHtml(container, invoice, size) }
                                                withContext(Dispatchers.Main) { openOfflineHtml(context, html, "invoice-${invoice.invoice_no}-$size") }
                                            } catch (e: Exception) { message = e.message ?: "تعذر فتح الفاتورة" }
                                        }
                                    }) { Text("فتح $size") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            val html = withContext(Dispatchers.IO) { invoiceHtml(container, invoice, size) }
                                            withContext(Dispatchers.Main) { shareOfflineHtml(context, html, "invoice-${invoice.invoice_no}-$size") }
                                        }
                                    }) { Text("مشاركة") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            val html = withContext(Dispatchers.IO) { invoiceHtml(container, invoice, size) }
                                            withContext(Dispatchers.Main) { printOfflineHtml(context, html, "invoice-${invoice.invoice_no}-$size") }
                                        }
                                    }) { Text("طباعة") }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (invoices.isNotEmpty()) Button(onClick = {
            scope.launch {
                val next = withContext(Dispatchers.IO) { container.database.invoiceDao().page(50, offset) }
                if (next.isNotEmpty()) { invoices = invoices + next; offset += next.size }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("عرض المزيد") }
        if (message.isNotEmpty()) Text(message)
    }
}

@Composable
fun WorkerAttendanceSettlementScreen(container: AlAmerContainer) {
    val workers = remember { container.database.m7Dao().workers() }
    var workerId by remember { mutableStateOf(workers.firstOrNull()?.id) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var status by remember { mutableStateOf("present") }
    var previewText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(AlamerBackground).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("الحضور والتوصيل", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
        workers.forEach { TextButton(onClick = { workerId = it.id }) { Text(it.name + if (workerId == it.id) " ✓" else "") } }
        OutlinedTextField(date, { date = it }, label = { Text("تاريخ العمل") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("present" to "حاضر", "absent" to "غائب", "traveling" to "مسافر").forEach { (key, label) ->
                TextButton(onClick = { status = key }) { Text(label + if (status == key) " ✓" else "") }
            }
        }
        Button(onClick = {
            try { container.m7Repository.markAttendance(workerId ?: return@Button, date, status, 1); message = "تم حفظ الحضور" }
            catch (e: Exception) { message = e.message ?: "تعذر الحفظ" }
        }) { Text("حفظ الحضور") }
        Button(onClick = {
            try {
                val p = container.m7Repository.settlementPreview(workerId ?: return@Button, date)
                previewText = "الأيام ${p.days} — الأجور ${p.wages} ريال — السلف ${p.advances} ريال — الرصيد ${p.balance} ريال"
            } catch (e: Exception) { previewText = e.message ?: "تعذر المعاينة" }
        }) { Text("معاينة التوصيل") }
        if (previewText.isNotEmpty()) Text(previewText)
        Button(onClick = {
            try { container.m7Repository.confirmSettlement(workerId ?: return@Button, date, 1); message = "تم تأكيد التوصيل" }
            catch (e: Exception) { message = e.message ?: "تعذر التأكيد" }
        }) { Text("تأكيد التوصيل") }
        if (message.isNotEmpty()) Text(message)
    }
}

@Composable
fun M7ReportsScreen(container: AlAmerContainer) {
    val context = LocalContext.current
    var customerName by remember { mutableStateOf("") }
    var opening by remember { mutableStateOf("") }
    var closing by remember { mutableStateOf("") }
    var branchActual by remember { mutableStateOf("") }
    var actualEntered by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val customerHtml = remember(customerName, opening, closing) {
        {
            OfflineHtml.customerStatement(AccountStatementPrintData(
                customerName.ifBlank { "عميل" },
                LocalDate.now().minusMonths(1).toString(),
                LocalDate.now().toString(),
                opening.toLongOrNull() ?: 0,
                emptyList<AccountMovement>(),
                closing.toLongOrNull() ?: 0,
            ))
        }
    }
    val branchHtml = remember(branchActual, actualEntered) {
        {
            val actual = if (actualEntered) branchActual.toLongOrNull() ?: 0 else null
            OfflineHtml.branchDaily(BranchDailyPrintData(0, 0, 0, 0, 0, 0, 0, 0, actual, null))
        }
    }
    val workerHtml = remember(container) {
        {
            val rows = container.database.m7Dao().workers().map { WorkerPrintRow(it.name, 0, 0, 0, 0, 0) }
            OfflineHtml.workerLedger(WorkerLedgerPrintData(LocalDate.now().toString(), rows))
        }
    }
    Column(Modifier.fillMaxSize().background(AlamerBackground).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("التقارير", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
        OutlinedTextField(customerName, { customerName = it }, label = { Text("اسم العميل") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(opening, { opening = it }, label = { Text("الرصيد الافتتاحي") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(closing, { closing = it }, label = { Text("الرصيد الختامي") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { openOfflineHtml(context, customerHtml(), "customer-statement") }) { Text("فتح كشف الحساب") }
            TextButton(onClick = { shareOfflineHtml(context, customerHtml(), "customer-statement") }) { Text("مشاركة") }
            TextButton(onClick = { printOfflineHtml(context, customerHtml(), "customer-statement") }) { Text("طباعة") }
        }
        OutlinedTextField(branchActual, { branchActual = it }, label = { Text("النقد الفعلي للفرع") }, modifier = Modifier.fillMaxWidth())
        Row { TextButton(onClick = { actualEntered = false }) { Text("لم يُدخل") }; TextButton(onClick = { actualEntered = true }) { Text("مبلغ/صفر") } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { openOfflineHtml(context, branchHtml(), "branch-daily") }) { Text("فتح البيان اليومي") }
            TextButton(onClick = { shareOfflineHtml(context, branchHtml(), "branch-daily") }) { Text("مشاركة") }
            TextButton(onClick = { printOfflineHtml(context, branchHtml(), "branch-daily") }) { Text("طباعة") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { openOfflineHtml(context, workerHtml(), "worker-ledger") }) { Text("فتح كشف العمال") }
            TextButton(onClick = { shareOfflineHtml(context, workerHtml(), "worker-ledger") }) { Text("مشاركة") }
            TextButton(onClick = { printOfflineHtml(context, workerHtml(), "worker-ledger") }) { Text("طباعة") }
        }
        if (message.isNotEmpty()) Text(message)
    }
}
