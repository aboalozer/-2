package com.alamer.bakery.ui.screens

import androidx.compose.foundation.background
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
import com.alamer.bakery.data.repository.BranchRequest
import com.alamer.bakery.data.repository.StocktakeLineRequest
import com.alamer.bakery.data.repository.StocktakeRequest
import com.alamer.bakery.data.repository.TransferLineRequest
import com.alamer.bakery.data.repository.TransferRequest
import com.alamer.bakery.data.repository.WasteRequest
import com.alamer.bakery.domain.accounting.BranchDailyStatementCalculation
import com.alamer.bakery.domain.format.Money
import com.alamer.bakery.ui.theme.AlamerBackground
import com.alamer.bakery.ui.theme.AlamerHeaderSubtitle
import com.alamer.bakery.ui.theme.AlamerPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

private fun westernDigitsOnly(value: String): Boolean =
    value.isEmpty() || value.all { it in '0'..'9' }

@Composable
private fun M6Header(title: String, subtitle: String) {
    Surface(color = AlamerPrimary, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = AlamerHeaderSubtitle, fontSize = 12.sp)
        }
    }
}

@Composable
fun BranchesScreen(container: AlAmerContainer) {
    var tick by remember { mutableStateOf(0) }
    var branches by remember { mutableStateOf(container.m6Repository.branches()) }
    var products by remember { mutableStateOf(container.masterDataRepository.products()) }
    var branchName by remember { mutableStateOf("") }
    var selectedBranchId by remember { mutableStateOf<Long?>(null) }
    var selectedProductId by remember { mutableStateOf<Long?>(null) }
    var quantity by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf(emptyList<TransferLineRequest>()) }
    var note by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(tick) {
        branches = withContext(Dispatchers.IO) { container.m6Repository.branches() }
        products = withContext(Dispatchers.IO) { container.masterDataRepository.products() }
    }

    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        M6Header("الفروع والتحويلات", "إدارة الفروع والتحويلات من المخزن الرئيسي")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("فرع جديد", fontWeight = FontWeight.Bold)
                    OutlinedTextField(branchName, { branchName = it }, label = { Text("اسم الفرع") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        try {
                            container.m6Repository.saveBranch(BranchRequest(name = branchName, active = true))
                            branchName = ""; tick++; message = "تم حفظ الفرع"
                        } catch (e: Exception) { message = e.message ?: "تعذر الحفظ" }
                    }) { Text("حفظ الفرع") }
                    branches.forEach { branch ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(branch.name, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                container.m6Repository.saveBranch(BranchRequest(branch.id, branch.name, branch.is_active == 0L))
                                tick++
                            }) { Text(if (branch.is_active == 1L) "إيقاف" else "تفعيل") }
                        }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تحويل صادر متعدد الأسطر", fontWeight = FontWeight.Bold)
                    Text("الفرع")
                    branches.filter { it.is_active == 1L }.forEach { branch ->
                        TextButton(onClick = { selectedBranchId = branch.id }) {
                            Text(branch.name + if (selectedBranchId == branch.id) " ✓" else "")
                        }
                    }
                    Text("الصنف")
                    products.forEach { product ->
                        TextButton(onClick = { selectedProductId = product.id }) {
                            Text(product.name + if (selectedProductId == product.id) " ✓" else "")
                        }
                    }
                    OutlinedTextField(quantity, { if (westernDigitsOnly(it)) quantity = it }, label = { Text("الكمية") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        val productId = selectedProductId
                        val qty = quantity.toLongOrNull()
                        if (productId == null || qty == null || qty <= 0) { message = "اختر الصنف وأدخل كمية موجبة"; return@Button }
                        lines = lines + TransferLineRequest(productId, qty)
                        quantity = ""
                    }) { Text("إضافة للسطر") }
                    lines.forEach { line ->
                        Text("${products.firstOrNull { it.id == line.productId }?.name ?: line.productId}: ${line.quantity}")
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("ملاحظة") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        val branchId = selectedBranchId
                        if (branchId == null || lines.isEmpty()) { message = "اختر الفرع وأضف سطرًا واحدًا على الأقل"; return@Button }
                        try {
                            container.m6Repository.createTransfer(TransferRequest(UUID.randomUUID().toString(), branchId, lines, note.ifBlank { null }, 1))
                            lines = emptyList(); note = ""; message = "تم حفظ التحويل وحركات المخزون"
                        } catch (e: Exception) { message = e.message ?: "تعذر حفظ التحويل" }
                    }) { Text("حفظ التحويل") }
                }
            }
            if (message.isNotEmpty()) Text(message)
        }
    }
}

@Composable
fun WarehouseScreen(container: AlAmerContainer) {
    var section by remember { mutableStateOf("waste") }
    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        M6Header("المخزن والجرد", "الهالك والجرد والبيان اليومي للفروع")
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { section = "waste" }) { Text("الهالك") }
            TextButton(onClick = { section = "stocktake" }) { Text("الجرد") }
            TextButton(onClick = { section = "statement" }) { Text("البيان اليومي") }
        }
        when (section) {
            "waste" -> WasteSection(container)
            "stocktake" -> StocktakeSection(container)
            "statement" -> BranchDailyStatementSection()
        }
    }
}

@Composable
private fun WasteSection(container: AlAmerContainer) {
    var products by remember { mutableStateOf(container.masterDataRepository.products()) }
    var branches by remember { mutableStateOf(container.m6Repository.branches()) }
    var productId by remember { mutableStateOf<Long?>(null) }
    var branchId by remember { mutableStateOf<Long?>(null) }
    var location by remember { mutableStateOf("main") }
    var quantity by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        products = withContext(Dispatchers.IO) { container.masterDataRepository.products() }
        branches = withContext(Dispatchers.IO) { container.m6Repository.branches() }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("هالك مستقل", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { location = "main"; branchId = null }) { Text("الرئيسي" + if (location == "main") " ✓" else "") }
            TextButton(onClick = { location = "branch" }) { Text("فرع" + if (location == "branch") " ✓" else "") }
        }
        if (location == "branch") branches.forEach { branch ->
            TextButton(onClick = { branchId = branch.id }) { Text(branch.name + if (branchId == branch.id) " ✓" else "") }
        }
        Text("الصنف")
        products.forEach { product ->
            TextButton(onClick = { productId = product.id }) { Text(product.name + if (productId == product.id) " ✓" else "") }
        }
        OutlinedTextField(quantity, { if (westernDigitsOnly(it)) quantity = it }, label = { Text("الكمية") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(reason, { reason = it }, label = { Text("سبب الهالك (اختياري)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val p = productId
            val q = quantity.toLongOrNull()
            if (p == null || q == null) { message = "اختر الصنف وأدخل الكمية"; return@Button }
            if (location == "branch" && branchId == null) { message = "اختر الفرع"; return@Button }
            try {
                container.m6Repository.createWaste(WasteRequest(UUID.randomUUID().toString(), p, location, if (location == "branch") branchId else null, q, reason.ifBlank { null }, 1))
                quantity = ""; reason = ""; message = "تم تسجيل الهالك وحركة المخزون"
            } catch (e: Exception) { message = e.message ?: "تعذر الحفظ" }
        }) { Text("تسجيل الهالك") }
        if (message.isNotEmpty()) Text(message)
    }
}

@Composable
private fun StocktakeSection(container: AlAmerContainer) {
    var products by remember { mutableStateOf(container.masterDataRepository.products()) }
    var branches by remember { mutableStateOf(container.m6Repository.branches()) }
    var stocktakes by remember { mutableStateOf(container.m6Repository.stocktakes()) }
    var location by remember { mutableStateOf("main") }
    var branchId by remember { mutableStateOf<Long?>(null) }
    var productId by remember { mutableStateOf<Long?>(null) }
    var computed by remember { mutableStateOf("") }
    var actual by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf(emptyList<StocktakeLineRequest>()) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        products = withContext(Dispatchers.IO) { container.masterDataRepository.products() }
        branches = withContext(Dispatchers.IO) { container.m6Repository.branches() }
        stocktakes = withContext(Dispatchers.IO) { container.m6Repository.stocktakes() }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("جرد مسودة", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { location = "main"; branchId = null }) { Text("الرئيسي" + if (location == "main") " ✓" else "") }
            TextButton(onClick = { location = "branch" }) { Text("فرع" + if (location == "branch") " ✓" else "") }
        }
        if (location == "branch") branches.forEach { branch ->
            TextButton(onClick = { branchId = branch.id }) { Text(branch.name + if (branchId == branch.id) " ✓" else "") }
        }
        products.forEach { product ->
            TextButton(onClick = { productId = product.id }) { Text(product.name + if (productId == product.id) " ✓" else "") }
        }
        OutlinedTextField(computed, { if (westernDigitsOnly(it)) computed = it }, label = { Text("الكمية المحسوبة") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(actual, { if (westernDigitsOnly(it)) actual = it }, label = { Text("الكمية الفعلية") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val p = productId
            val c = computed.toLongOrNull()
            val a = actual.toLongOrNull()
            if (p == null || c == null || a == null) { message = "أدخل بيانات السطر كاملة"; return@Button }
            lines = lines + StocktakeLineRequest(p, c, a, null)
            computed = ""; actual = ""
        }) { Text("إضافة سطر") }
        lines.forEach { line ->
            val diff = line.computedQty - line.actualQty
            Text("${products.firstOrNull { it.id == line.productId }?.name ?: line.productId}: الفرق ${if (diff > 0) "عجز " else if (diff < 0) "زيادة " else ""}${kotlin.math.abs(diff)}")
        }
        Button(onClick = {
            if (location == "branch" && branchId == null) { message = "اختر الفرع"; return@Button }
            if (lines.isEmpty()) { message = "أضف سطرًا واحدًا على الأقل"; return@Button }
            try {
                container.m6Repository.createStocktake(StocktakeRequest(UUID.randomUUID().toString(), location, if (location == "branch") branchId else null, lines, 1))
                lines = emptyList(); stocktakes = container.m6Repository.stocktakes(); message = "تم إنشاء مسودة الجرد"
            } catch (e: Exception) { message = e.message ?: "تعذر الحفظ" }
        }) { Text("حفظ مسودة الجرد") }
        Text("الجرديات", fontWeight = FontWeight.Bold)
        stocktakes.forEach { stocktake ->
            Row(Modifier.fillMaxWidth()) {
                Text("${stocktake.id} — ${stocktake.status}", modifier = Modifier.weight(1f))
                if (stocktake.status == "draft") TextButton(onClick = {
                    try {
                        container.m6Repository.approveStocktake(stocktake.id, 1)
                        stocktakes = container.m6Repository.stocktakes()
                        message = "تم اعتماد الجرد وقفل فروقه"
                    } catch (e: Exception) { message = e.message ?: "تعذر الاعتماد" }
                }) { Text("اعتماد") }
            }
        }
        if (message.isNotEmpty()) Text(message)
    }
}

@Composable
private fun BranchDailyStatementSection() {
    var opening by remember { mutableStateOf("") }
    var incoming by remember { mutableStateOf("") }
    var closing by remember { mutableStateOf("") }
    var waste by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var expenses by remember { mutableStateOf("") }
    var actualEntered by remember { mutableStateOf(false) }
    var actual by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("البيان اليومي للفرع", fontWeight = FontWeight.Bold)
        listOf(
            "الرصيد الافتتاحي" to opening,
            "الوارد" to incoming,
            "الإغلاق الفعلي" to closing,
            "الهالك" to waste,
            "سعر التجزئة اليومي" to price,
            "مصروفات الفرع" to expenses,
        ).forEach { (label, value) ->
            OutlinedTextField(value, {
                if (westernDigitsOnly(it)) {
                    when (label) {
                        "الرصيد الافتتاحي" -> opening = it
                        "الوارد" -> incoming = it
                        "الإغلاق الفعلي" -> closing = it
                        "الهالك" -> waste = it
                        "سعر التجزئة اليومي" -> price = it
                        "مصروفات الفرع" -> expenses = it
                    }
                }
            }, label = { Text(label) }, modifier = Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { actualEntered = false }) { Text("لم يُدخل" + if (!actualEntered) " ✓" else "") }
            TextButton(onClick = { actualEntered = true }) { Text("صفر صريح أو مبلغ" + if (actualEntered) " ✓" else "") }
        }
        if (actualEntered) OutlinedTextField(actual, { if (westernDigitsOnly(it)) actual = it }, label = { Text("النقد الفعلي") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val cash = if (actualEntered) (actual.toLongOrNull() ?: 0) else null
            try {
                val statement = BranchDailyStatementCalculation.calculate(
                    opening.toLongOrNull() ?: 0,
                    incoming.toLongOrNull() ?: 0,
                    closing.toLongOrNull() ?: 0,
                    waste.toLongOrNull() ?: 0,
                    price.toLongOrNull() ?: 0,
                    expenses.toLongOrNull() ?: 0,
                    cash,
                )
                val diffText = statement.diff?.let {
                    "فرق ${Money.money(kotlin.math.abs(it))} " + if (it > 0) "عجز" else if (it < 0) "زيادة" else "مطابق"
                } ?: "لم يُدخل النقد الفعلي"
                result = "المستهلك ${statement.consumed} — المبيعات ${Money.money(statement.sales)} — المتوقع ${Money.money(statement.expected)} — $diffText"
            } catch (e: Exception) { result = e.message }
        }) { Text("احتساب البيان") }
        if (result != null) Text(result!!)
        Text("تاريخ الجهاز: ${LocalDate.now()}", fontSize = 12.sp)
    }
}
