package com.alamer.bakery.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alamer.bakery.AlAmerContainer
import com.alamer.bakery.data.repository.ProductionEntryRequest
import com.alamer.bakery.domain.format.Money
import com.alamer.bakery.ui.theme.AlamerBackground
import com.alamer.bakery.ui.theme.AlamerBorder
import com.alamer.bakery.ui.theme.AlamerHeaderSubtitle
import com.alamer.bakery.ui.theme.AlamerPrimary
import com.alamer.bakery.data.repository.MasterWorkerRequest
import com.alamer.bakery.data.repository.WorkerCashRequest
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

@Composable
private fun AlamerSectionHeader(title: String, subtitle: String) {
    Surface(color = AlamerPrimary, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = AlamerHeaderSubtitle, fontSize = 12.sp)
        }
    }
}

@Composable
fun SettingsScreen(container: AlAmerContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var logo by remember { mutableStateOf("") }
    var showShopInfo by remember { mutableStateOf(false) }
    var showPrevious by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                try {
                    val backup = BackupRestore.createBackup(context, container.database)
                    BackupRestore.copyToUri(context, backup, it)
                    message = "تم تصدير النسخة الاحتياطية"
                } catch (e: Exception) { message = e.message ?: "تعذر تصدير النسخة" }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(arrayOf("application/zip", "application/octet-stream"))) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                try {
                    val validated = BackupRestore.extractAndValidate(context, it)
                    withContext(Dispatchers.Main) {
                        container.database.close()
                    }
                    BackupRestore.replaceLiveDatabase(context, validated)
                    withContext(Dispatchers.Main) {
                        message = "تم استعادة النسخة؛ سيعاد تشغيل التطبيق"
                        BackupRestore.restartApp(context)
                    }
                } catch (e: Exception) { message = e.message ?: "تعذر استعادة النسخة" }
            }
        }
    }
    LaunchedEffect(Unit) {
        name = container.shopSettingsRepository.get("shop_name").orEmpty()
        address = container.shopSettingsRepository.get("shop_address").orEmpty()
        phone = container.shopSettingsRepository.get("shop_phone").orEmpty()
        logo = container.shopSettingsRepository.get("shop_logo").orEmpty()
        showShopInfo = container.shopSettingsRepository.get("show_shop_info")?.lowercase() in listOf("1", "true", "on")
        showPrevious = container.shopSettingsRepository.get("show_previous_balance")?.lowercase() in listOf("1", "true", "on")
    }
    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        AlamerSectionHeader("الإعدادات", "إدارة إعدادات المخبز")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("اسم المحل") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("الهاتف") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(logo, { logo = it }, label = { Text("شعار المحل (رابط http/https أو data:image)") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(showShopInfo, { showShopInfo = it })
                        Text("إظهار بيانات المحل والشعار في الفواتير")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(showPrevious, { showPrevious = it })
                        Text("إظهار الرصيد السابق عند عدم الصفر")
                    }
                    Button(onClick = {
                        val now = LocalDateTime.now().format(dateTimeFormatter)
                        container.shopSettingsRepository.put("shop_name", name, null, now)
                        container.shopSettingsRepository.put("shop_address", address, null, now)
                        container.shopSettingsRepository.put("shop_phone", phone, null, now)
                        container.shopSettingsRepository.put("shop_logo", logo, null, now)
                        container.shopSettingsRepository.put("show_shop_info", if (showShopInfo) "1" else "0", null, now)
                        container.shopSettingsRepository.put("show_previous_balance", if (showPrevious) "1" else "0", null, now)
                        message = "تم حفظ الإعدادات"
                    }, modifier = Modifier.fillMaxWidth()) { Text("حفظ") }
                    Button(onClick = { exportLauncher.launch("alamer-backup-${System.currentTimeMillis()}.zip") }, modifier = Modifier.fillMaxWidth()) { Text("تصدير نسخة احتياطية مضغوطة") }
                    Button(onClick = {
                        scope.launch(Dispatchers.IO) {
                            try {
                                val backup = BackupRestore.createBackup(context, container.database)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", backup)
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/zip"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                withContext(Dispatchers.Main) { context.startActivity(Intent.createChooser(share, "مشاركة النسخة الاحتياطية")) }
                            } catch (e: Exception) { message = e.message ?: "تعذر مشاركة النسخة" }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("مشاركة نسخة احتياطية") }
                    Button(onClick = { restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) { Text("استعادة نسخة احتياطية") }
                    Button(onClick = {
                        scope.launch(Dispatchers.IO) {
                            try {
                                container.database.openHelper.writableDatabase.execSQL("VACUUM")
                                message = "تم تحسين قاعدة البيانات"
                            } catch (e: Exception) { message = e.message ?: "تعذر تحسين قاعدة البيانات" }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("تحسين قاعدة البيانات (VACUUM)") }
                    if (message.isNotEmpty()) Text(message)
                }
            }
        }
    }
}

@Composable
fun ProductionScreen(container: AlAmerContainer) {
    var workerId by remember { mutableStateOf("") }
    var productId by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unitId by remember { mutableStateOf("") }
    var resultQty by remember { mutableStateOf("") }
    var flourBags by remember { mutableStateOf("0") }
    var extra by remember { mutableStateOf("0") }
    var packing by remember { mutableStateOf("0") }
    var entryDate by remember { mutableStateOf(LocalDate.now().format(dateFormatter)) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        AlamerSectionHeader("الإنتاج اليومي", "تسجيل إنتاج اليوم")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(workerId, { workerId = it }, label = { Text("معرّف العامل") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(productId, { productId = it }, label = { Text("معرّف الصنف") })
        OutlinedTextField(entryDate, { entryDate = it }, label = { Text("التاريخ YYYY-MM-DD") })
        OutlinedTextField(quantity, { quantity = it }, label = { Text("الكمية") })
        OutlinedTextField(unitId, { unitId = it }, label = { Text("معرّف الوحدة") })
        OutlinedTextField(resultQty, { resultQty = it }, label = { Text("الكمية الناتجة") })
        OutlinedTextField(flourBags, { flourBags = it }, label = { Text("عدد أكياس الطحين") })
        OutlinedTextField(extra, { extra = it }, label = { Text("الإضافي") })
        OutlinedTextField(packing, { packing = it }, label = { Text("التكيس") })
        Button(onClick = {
            scope.launch {
                try {
                    val request = ProductionEntryRequest(
                        requestId = UUID.randomUUID().toString(),
                        workerId = workerId.toLongOrNull() ?: throw IllegalArgumentException("معرّف العامل مطلوب"),
                        productId = productId.toLongOrNull() ?: throw IllegalArgumentException("معرّف الصنف مطلوب"),
                        entryDate = entryDate,
                        quantity = quantity.toLongOrNull() ?: throw IllegalArgumentException("الكمية غير صالحة"),
                        unitId = unitId.toLongOrNull() ?: throw IllegalArgumentException("معرّف الوحدة مطلوب"),
                        conversionRuleId = null,
                        factorNum = null,
                        factorDen = null,
                        resultQuantity = resultQty.toLongOrNull() ?: throw IllegalArgumentException("الكمية الناتجة غير صالحة"),
                        flourBags = flourBags.toLongOrNull() ?: throw IllegalArgumentException("أكياس الطحين غير صالحة"),
                        extraAmount = extra.toLongOrNull() ?: throw IllegalArgumentException("الإضافي غير صالح"),
                        packingAmount = packing.toLongOrNull() ?: throw IllegalArgumentException("التكيس غير صالح"),
                        note = null,
                        createdBy = 1,
                        createdAt = LocalDateTime.now().format(dateTimeFormatter),
                    )
                    val result = withContext(Dispatchers.IO) { container.productionRepository.create(request) }
                    message = if (result.replayed) "تمت معالجة الطلب سابقاً ولم يُكرر الحفظ" else "تم حفظ الإنتاج والمرآتا المصروفتين"
                } catch (e: Exception) {
                    message = e.message?.substringAfter(": ") ?: "تعذر حفظ الإنتاج"
                }
            }
        }) { Text("حفظ الإنتاج") }
        if (message.isNotEmpty()) Text(message)
                }
            }
        }
    }
}

@Composable
fun WorkerLedgerScreen(container: AlAmerContainer) {
    var balances by remember { mutableStateOf(emptyList<com.alamer.bakery.domain.accounting.WorkerBalance>()) }
    var message by remember { mutableStateOf("") }
    var workerName by remember { mutableStateOf("") }
    var dailyWage by remember { mutableStateOf("0") }
    var workers by remember { mutableStateOf(container.masterDataRepository.workers()) }
    var selectedWorker by remember { mutableStateOf<Long?>(null) }
    var workerAmount by remember { mutableStateOf("") }
    var workerActionMessage by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        try {
            balances = withContext(Dispatchers.IO) { container.workerLedgerRepository.ledger(LocalDate.now().format(dateFormatter)) }
            workers = withContext(Dispatchers.IO) { container.masterDataRepository.workers() }
        } catch (e: Exception) {
            message = e.message ?: "تعذر تحميل كشف العمال"
        }
    }
    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        AlamerSectionHeader("كشف العمال", "أرصدة العمال للحظة العرض")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("إدارة العمال", fontWeight = FontWeight.Bold)
                OutlinedTextField(workerName, { workerName = it }, label = { Text("اسم العامل") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dailyWage, { if (it.all(Char::isDigit) || it.isEmpty()) dailyWage = it }, label = { Text("الأجر اليومي") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    try {
                        container.masterDataRepository.saveWorker(MasterWorkerRequest(name = workerName, dailyWage = dailyWage.toLongOrNull() ?: 0, active = true))
                        workers = container.masterDataRepository.workers(); workerName = ""; workerActionMessage = "تم حفظ العامل"
                    } catch (e: Exception) { workerActionMessage = e.message ?: "تعذر الحفظ" }
                }) { Text("حفظ العامل") }
                workers.forEach { worker ->
                    TextButton(onClick = { selectedWorker = worker.id }) { Text(worker.name + if (selectedWorker == worker.id) " ✓" else "") }
                }
                OutlinedTextField(workerAmount, { if (it.all(Char::isDigit) || it.isEmpty()) workerAmount = it }, label = { Text("مبلغ سلفة أو دفعة") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val id = selectedWorker
                        if (id == null) { workerActionMessage = "اختر عاملًا"; return@Button }
                        try {
                            container.masterDataRepository.createWorkerAdvance(WorkerCashRequest(UUID.randomUUID().toString(), id, workerAmount.toLongOrNull() ?: 0, LocalDate.now().format(dateFormatter), null, 1))
                            workerAmount = ""; workerActionMessage = "تم تسجيل السلفة ومصروفها"
                        } catch (e: Exception) { workerActionMessage = e.message ?: "تعذر الحفظ" }
                    }) { Text("سلفة") }
                    Button(onClick = {
                        val id = selectedWorker
                        if (id == null) { workerActionMessage = "اختر عاملًا"; return@Button }
                        try {
                            container.masterDataRepository.createWorkerPayment(WorkerCashRequest(UUID.randomUUID().toString(), id, workerAmount.toLongOrNull() ?: 0, LocalDate.now().format(dateFormatter), null, 1))
                            workerAmount = ""; workerActionMessage = "تم تسجيل الدفعة ومصروفها"
                        } catch (e: Exception) { workerActionMessage = e.message ?: "تعذر الحفظ" }
                    }) { Text("دفعة") }
                }
                if (workerActionMessage.isNotEmpty()) Text(workerActionMessage)
            }
        }
        if (message.isNotEmpty()) Text(message)
        balances.forEach { balance ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp)) {
                    val workerName = workers.firstOrNull { it.id.toString() == balance.workerId }?.name ?: "عامل رقم ${balance.workerId}"
                    Text(workerName, fontWeight = FontWeight.Bold)
                    Text("باقي له: ${Money.money(balance.dueToWorker)}")
                    Text("باقي عليه: ${Money.money(balance.dueFromWorker)}")
                }
            }
        }
        if (balances.isNotEmpty()) {
            HorizontalDivider()
            Text("إجمالي باقي له: ${Money.money(balances.sumOf { it.dueToWorker })}")
            Text("إجمالي باقي عليه: ${Money.money(balances.sumOf { it.dueFromWorker })}")
        }
        }
    }
}
