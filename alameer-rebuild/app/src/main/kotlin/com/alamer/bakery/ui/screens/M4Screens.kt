package com.alamer.bakery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.alamer.bakery.AlAmerContainer
import com.alamer.bakery.data.repository.ProductionEntryRequest
import com.alamer.bakery.data.repository.SaleLineRequest
import com.alamer.bakery.data.repository.SaleRequest
import com.alamer.bakery.domain.format.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

@Composable
fun SettingsScreen(container: AlAmerContainer) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var showPrevious by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        name = container.shopSettingsRepository.get("shop_name").orEmpty()
        address = container.shopSettingsRepository.get("shop_address").orEmpty()
        phone = container.shopSettingsRepository.get("shop_phone").orEmpty()
        showPrevious = container.shopSettingsRepository.get("show_previous_balance")?.lowercase() in listOf("1", "true", "on")
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("الإعدادات")
        OutlinedTextField(name, { name = it }, label = { Text("اسم المحل") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(address, { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(phone, { phone = it }, label = { Text("الهاتف") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(showPrevious, { showPrevious = it })
            Text("إظهار الرصيد السابق عند عدم الصفر")
        }
        Button(onClick = {
            val now = LocalDateTime.now().format(dateTimeFormatter)
            container.shopSettingsRepository.put("shop_name", name, null, now)
            container.shopSettingsRepository.put("shop_address", address, null, now)
            container.shopSettingsRepository.put("shop_phone", phone, null, now)
            container.shopSettingsRepository.put("show_previous_balance", if (showPrevious) "1" else "0", null, now)
            message = "تم حفظ الإعدادات"
        }) { Text("حفظ") }
        if (message.isNotEmpty()) Text(message)
    }
}

private data class SaleLineUi(
    val productId: String = "",
    val quantity: String = "",
    val unitPrice: String = "",
    val discount: String = "0",
)

@Composable
fun QuickSaleScreen(container: AlAmerContainer) {
    var invoiceNo by remember { mutableStateOf("") }
    var customerId by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf(listOf(SaleLineUi())) }
    var paymentMethod by remember { mutableStateOf("cash") }
    var paid by remember { mutableStateOf("0") }
    var message by remember { mutableStateOf("") }
    var showPreviousSetting by remember { mutableStateOf(false) }
    var previousBalance by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        showPreviousSetting = container.shopSettingsRepository.get("show_previous_balance")?.lowercase() in listOf("1", "true", "on")
    }
    LaunchedEffect(customerId) {
        val id = customerId.toLongOrNull()
        previousBalance = if (showPreviousSetting && id != null) withContext(Dispatchers.IO) {
            container.database.customerBalanceDao().balance(id)
        } else null
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("البيع السريع")
        OutlinedTextField(invoiceNo, { invoiceNo = it }, label = { Text("رقم الفاتورة") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(customerId, { customerId = it }, label = { Text("معرّف العميل") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        if (showPreviousSetting && previousBalance != null && previousBalance != 0L) {
            Text("الرصيد السابق: ${Money.money(kotlin.math.abs(previousBalance!!))}")
        }
        Text("طريقة الدفع")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(paymentMethod == "cash", { paymentMethod = "cash" }, label = { Text("نقدي") })
            FilterChip(paymentMethod == "debt", { paymentMethod = "debt" }, label = { Text("آجل") })
            FilterChip(paymentMethod == "partial", { paymentMethod = "partial" }, label = { Text("جزئي") })
        }
        if (paymentMethod == "partial") {
            OutlinedTextField(paid, { paid = it }, label = { Text("المبلغ المدفوع") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        lines.forEachIndexed { index, line ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("السطر ${index + 1}")
                    OutlinedTextField(
                        line.productId,
                        { value -> lines = lines.toMutableList().also { list -> list[index] = line.copy(productId = value) } },
                        label = { Text("معرّف الصنف") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        line.quantity,
                        { value -> lines = lines.toMutableList().also { list -> list[index] = line.copy(quantity = value) } },
                        label = { Text("الكمية") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        line.unitPrice,
                        { value -> lines = lines.toMutableList().also { list -> list[index] = line.copy(unitPrice = value) } },
                        label = { Text("سعر الوحدة") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        line.discount,
                        { value -> lines = lines.toMutableList().also { list -> list[index] = line.copy(discount = value) } },
                        label = { Text("خصم ثابت للسطر") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { lines = lines + SaleLineUi() }) { Text("إضافة سطر") }
            if (lines.size > 1) Button(onClick = { lines = lines.dropLast(1) }) { Text("حذف آخر سطر") }
        }
        Button(onClick = {
            scope.launch {
                try {
                    val cId = customerId.toLongOrNull() ?: throw IllegalArgumentException("معرّف العميل مطلوب")
                    val saleLines = lines.mapIndexed { index, line ->
                        SaleLineRequest(
                            index + 1,
                            line.productId.toLongOrNull() ?: throw IllegalArgumentException("معرّف الصنف للسطر ${index + 1} غير صالح"),
                            line.quantity.toLongOrNull() ?: throw IllegalArgumentException("كمية السطر ${index + 1} غير صالحة"),
                            line.unitPrice.toLongOrNull() ?: throw IllegalArgumentException("سعر السطر ${index + 1} غير صالح"),
                            line.discount.toLongOrNull() ?: throw IllegalArgumentException("الخصم السطر ${index + 1} غير صالح"),
                        )
                    }
                    val request = SaleRequest(
                        requestId = UUID.randomUUID().toString(),
                        invoiceNo = invoiceNo,
                        invoiceType = "retail",
                        paymentMethod = paymentMethod,
                        creditLabel = if (paymentMethod == "debt") "آجل" else null,
                        customerId = cId,
                        invoiceDate = LocalDate.now().format(dateFormatter),
                        createdBy = 1,
                        createdAt = LocalDateTime.now().format(dateTimeFormatter),
                        paid = paid.toLongOrNull() ?: 0,
                        creditUsed = 0,
                        lines = saleLines,
                    )
                    val result = withContext(Dispatchers.IO) { container.saleRepository.create(request) }
                    message = if (result.replayed) "تمت معالجة الطلب سابقاً ولم يُكرر الحفظ" else "تم حفظ الفاتورة بنجاح"
                } catch (e: Exception) {
                    message = e.message?.substringAfter(": ") ?: "تعذر حفظ الفاتورة"
                }
            }
        }) { Text("حفظ الفاتورة") }
        if (message.isNotEmpty()) Text(message)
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("الإنتاج اليومي")
        OutlinedTextField(workerId, { workerId = it }, label = { Text("معرّف العامل") })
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

@Composable
fun WorkerLedgerScreen(container: AlAmerContainer) {
    var balances by remember { mutableStateOf(emptyList<com.alamer.bakery.domain.accounting.WorkerBalance>()) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        try {
            balances = withContext(Dispatchers.IO) { container.workerLedgerRepository.ledger(LocalDate.now().format(dateFormatter)) }
        } catch (e: Exception) {
            message = e.message ?: "تعذر تحميل كشف العمال"
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("كشف العمال")
        if (message.isNotEmpty()) Text(message)
        balances.forEach { balance ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("العامل ${balance.workerId}")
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
