package com.alamer.bakery.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alamer.bakery.AlAmerContainer
import com.alamer.bakery.data.repository.ManualExpenseRequest
import com.alamer.bakery.data.repository.MasterCategoryRequest
import com.alamer.bakery.data.repository.MasterCustomerRequest
import com.alamer.bakery.data.repository.MasterProductRequest
import com.alamer.bakery.data.repository.PaymentReceiptRequest
import com.alamer.bakery.domain.format.Money
import com.alamer.bakery.ui.theme.AlamerBackground
import com.alamer.bakery.ui.theme.AlamerBorder
import com.alamer.bakery.ui.theme.AlamerHeaderSubtitle
import com.alamer.bakery.ui.theme.AlamerPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val m5Date = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@Composable
private fun M5Header(title: String, subtitle: String) {
    Surface(color = AlamerPrimary, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = AlamerHeaderSubtitle, fontSize = 12.sp)
        }
    }
}

@Composable
fun MasterCatalogScreen(container: AlAmerContainer) {
    var tick by remember { mutableStateOf(0) }
    var categories by remember { mutableStateOf(emptyList<com.alamer.bakery.data.db.entity.CategoriesEntity>()) }
    var products by remember { mutableStateOf(emptyList<com.alamer.bakery.data.db.entity.ProductsEntity>()) }
    var categoryName by remember { mutableStateOf("") }
    var productName by remember { mutableStateOf("") }
    var wholesale by remember { mutableStateOf("0") }
    var retail by remember { mutableStateOf("0") }
    var color by remember { mutableStateOf("#205B44") }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var feedback by remember { mutableStateOf("") }

    suspend fun load() {
        categories = container.masterDataRepository.categories()
        products = container.masterDataRepository.products()
    }
    LaunchedEffect(tick) { withContext(Dispatchers.IO) { load() } }

    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        M5Header("الأصناف والأقسام", "إدارة بيانات الأصناف")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("قسم جديد", fontWeight = FontWeight.Bold)
                    OutlinedTextField(categoryName, { categoryName = it }, label = { Text("اسم القسم") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        try {
                            container.masterDataRepository.saveCategory(MasterCategoryRequest(name = categoryName, color = null, active = true))
                            categoryName = ""; tick++
                            feedback = "تم حفظ القسم"
                        } catch (e: Exception) { feedback = e.message ?: "تعذر الحفظ" }
                    }) { Text("حفظ القسم") }
                }
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("صنف جديد", fontWeight = FontWeight.Bold)
                    OutlinedTextField(productName, { productName = it }, label = { Text("اسم الصنف") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(wholesale, { if (it.all(Char::isDigit) || it.isEmpty()) wholesale = it }, label = { Text("سعر الجملة") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(retail, { if (it.all(Char::isDigit) || it.isEmpty()) retail = it }, label = { Text("سعر البيع") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(color, { color = it }, label = { Text("لون HEX") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { category ->
                            TextButton(onClick = { categoryId = category.id }) { Text(category.name + if (categoryId == category.id) " ✓" else "") }
                        }
                    }
                    Button(onClick = {
                        try {
                            val unitId = container.masterDataRepository.ensureUnit("قطعة")
                            container.masterDataRepository.saveProduct(MasterProductRequest(name = productName, categoryId = categoryId, unitId = unitId, wholesale = wholesale.toLongOrNull() ?: 0, retail = retail.toLongOrNull() ?: 0, color = color, active = true))
                            productName = ""; tick++; feedback = "تم حفظ الصنف"
                        } catch (e: Exception) { feedback = e.message ?: "تعذر الحفظ" }
                    }) { Text("حفظ الصنف") }
                }
            }
            Text("الأقسام", fontWeight = FontWeight.Bold)
            categories.forEach { Text("${it.name}${if (it.is_active == 0L) " (متوقف)" else ""}") }
            Text("الأصناف", fontWeight = FontWeight.Bold)
            products.forEach { Text("${it.name} — ${Money.money(it.retail_price)}") }
            if (feedback.isNotEmpty()) Text(feedback)
        }
    }
}

@Composable
fun CustomersReceiptsScreen(container: AlAmerContainer, receiptsOnly: Boolean) {
    var customers by remember { mutableStateOf(emptyList<com.alamer.bakery.data.db.entity.CustomersEntity>()) }
    var payments by remember { mutableStateOf(emptyList<com.alamer.bakery.data.db.entity.PaymentsEntity>()) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    suspend fun load() { customers = container.masterDataRepository.customers(search) }
    LaunchedEffect(search) { withContext(Dispatchers.IO) { load() } }
    LaunchedEffect(selectedId) {
        payments = selectedId?.let { withContext(Dispatchers.IO) { container.masterDataRepository.payments(it) } } ?: emptyList()
    }

    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        M5Header(if (receiptsOnly) "إيصالات العملاء" else "العملاء", "إدارة العملاء وإيصالات التسديد")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!receiptsOnly) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم عميل جديد") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("الهاتف") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    try { container.masterDataRepository.saveCustomer(MasterCustomerRequest(name = name, phone = phone, note = null, active = true)); name = ""; phone = ""; customers = container.masterDataRepository.customers(search); feedback = "تم حفظ العميل" }
                    catch (e: Exception) { feedback = e.message ?: "تعذر الحفظ" }
                }) { Text("حفظ عميل") }
            }
            OutlinedTextField(search, { search = it }, label = { Text("بحث العملاء") }, modifier = Modifier.fillMaxWidth())
            customers.forEach { customer ->
                TextButton(onClick = { selectedId = customer.id }) { Text(customer.name + if (selectedId == customer.id) " ✓" else "") }
            }
            if (receiptsOnly) {
                OutlinedTextField(amount, { if (it.all(Char::isDigit) || it.isEmpty()) amount = it }, label = { Text("المبلغ") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    val id = selectedId
                    if (id == null) { feedback = "اختر عميلًا"; return@Button }
                    try {
                        container.masterDataRepository.createPayment(PaymentReceiptRequest(UUID.randomUUID().toString(), null, id, amount.toLongOrNull() ?: 0, LocalDate.now().format(m5Date), null, 1))
                        amount = ""; feedback = "تم حفظ إيصال التسديد"
                        payments = container.masterDataRepository.payments(id)
                    } catch (e: Exception) { feedback = e.message ?: "تعذر حفظ الإيصال" }
                }) { Text("حفظ إيصال") }
                Text("الإيصالات السابقة", fontWeight = FontWeight.Bold)
                payments.forEach { payment ->
                    Text("${payment.receipt_no ?: "إيصال"} — ${Money.money(payment.amount)} — ${payment.pay_date}")
                }
            }
            if (feedback.isNotEmpty()) Text(feedback)
        }
    }
}

@Composable
fun WorkersExpensesScreen(container: AlAmerContainer, expensesOnly: Boolean) {
    var expenses by remember { mutableStateOf(emptyList<com.alamer.bakery.data.db.entity.ExpensesEntity>()) }
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var offset by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        expenses = withContext(Dispatchers.IO) { container.masterDataRepository.expensesPage(50, 0) }
        offset = expenses.size
    }
    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        M5Header("المصروفات", "المصروفات اليدوية ومرايا سلف ودفع العمال")
        Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("اسم المصروف") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(amount, { if (it.all(Char::isDigit) || it.isEmpty()) amount = it }, label = { Text("المبلغ") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                try {
                    container.masterDataRepository.createExpense(ManualExpenseRequest(UUID.randomUUID().toString(), LocalDate.now().format(m5Date), name, amount.toLongOrNull() ?: 0, null, 1))
                    name = ""; amount = ""
                    scope.launch {
                        expenses = withContext(Dispatchers.IO) { container.masterDataRepository.expensesPage(50, 0) }
                        offset = expenses.size
                    }
                    feedback = "تم حفظ المصروف"
                } catch (e: Exception) { feedback = e.message ?: "تعذر الحفظ" }
            }) { Text("حفظ مصروف") }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(expenses, key = { it.id }) { expense ->
                    val source = when (expense.source_type) {
                        "manual" -> "مصروف يدوي"
                        "production_extra" -> "مرآة إضافي الإنتاج"
                        "production_packing" -> "مرآة تكيس الإنتاج"
                        "worker_advance" -> "مرآة سلفة عامل"
                        "worker_payment" -> "مرآة دفعة عامل"
                        else -> expense.source_type
                    }
                    Text("${expense.name} — ${Money.money(expense.amount)} — $source")
                }
            }
            Button(onClick = {
                scope.launch {
                    val next = withContext(Dispatchers.IO) { container.masterDataRepository.expensesPage(50, offset) }
                    if (next.isNotEmpty()) { expenses = expenses + next; offset += next.size }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("عرض المزيد") }
            if (feedback.isNotEmpty()) Text(feedback)
        }
    }
}
