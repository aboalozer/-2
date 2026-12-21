package com.alamer.bakery.ui.screens

import android.content.ContentValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.CompositionLocalProvider
import androidx.sqlite.db.SupportSQLiteCursor
import com.alamer.bakery.AlAmerContainer
import com.alamer.bakery.data.repository.SaleLineRequest
import com.alamer.bakery.data.repository.SaleRequest
import com.alamer.bakery.data.repository.MasterCustomerRequest
import com.alamer.bakery.domain.format.Money
import com.alamer.bakery.ui.theme.AlamerBackground
import com.alamer.bakery.ui.theme.AlamerBorder
import com.alamer.bakery.ui.theme.AlamerDangerMuted
import com.alamer.bakery.ui.theme.AlamerDisabled
import com.alamer.bakery.ui.theme.AlamerGold
import com.alamer.bakery.ui.theme.AlamerGoldText
import com.alamer.bakery.ui.theme.AlamerHeaderSubtitle
import com.alamer.bakery.ui.theme.AlamerLineText
import com.alamer.bakery.ui.theme.AlamerMuted
import com.alamer.bakery.ui.theme.AlamerMutedSecondary
import com.alamer.bakery.ui.theme.AlamerPrimary
import com.alamer.bakery.ui.theme.AlamerStepper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private data class QuickProduct(val id: Long, val name: String, val retailPrice: Long, val wholesalePrice: Long, val lastSalePrice: Long?, val unit: String, val categoryId: Long?, val color: String?)
private data class QuickCategory(val id: Long, val name: String)
private data class QuickCustomer(val id: Long, val name: String)
private data class CartLine(val product: QuickProduct, val quantity: Int = 1, val unitPrice: String, val discount: String = "0")

private val saleDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val saleDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

private fun safeColor(value: String?): Color {
    return try {
        if (!value.isNullOrBlank()) Color(android.graphics.Color.parseColor(value)) else AlamerPrimary
    } catch (_: Exception) {
        AlamerPrimary
    }
}

private fun SupportSQLiteCursor.stringColumn(name: String): String? {
    val column = getColumnIndex(name)
    return if (column >= 0 && !isNull(column)) getString(column) else null
}

private fun SupportSQLiteCursor.longColumn(name: String): Long? {
    val column = getColumnIndex(name)
    return if (column >= 0 && !isNull(column)) getLong(column) else null
}

private fun SupportSQLiteCursor.requiredStringColumn(name: String): String {
    return stringColumn(name) ?: ""
}

private fun SupportSQLiteCursor.requiredLongColumn(name: String): Long {
    return longColumn(name) ?: 0L
}

@Composable
fun QuickSaleScreen(container: AlAmerContainer) {
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf(emptyList<QuickProduct>() ) }
    var categories by remember { mutableStateOf(emptyList<QuickCategory>() ) }
    var customers by remember { mutableStateOf(emptyList<QuickCustomer>() ) }
    var selectedCategory by remember { mutableStateOf<Long?>(null) }
    var search by remember { mutableStateOf("") }
    var cart by remember { mutableStateOf(emptyList<CartLine>()) }
    var checkoutOpen by remember { mutableStateOf(false) }
    var addProductOpen by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var loadTick by remember { mutableStateOf(0) }
    var invoiceType by remember { mutableStateOf("wholesale") }

    suspend fun loadDatabase() {
        val db = container.database.openHelper.readableDatabase
        val loadedProducts = mutableListOf<QuickProduct>()
        db.query(
            "SELECT p.id AS product_id,p.name AS product_name,p.retail_price,p.wholesale_price,p.last_sale_price,p.category_id,p.color,u.name AS unit_name FROM products p LEFT JOIN units u ON u.id=p.unit_id WHERE p.is_active=1 ORDER BY p.name",
        ).use { cursor ->
            while (cursor.moveToNext()) loadedProducts += QuickProduct(
                cursor.requiredLongColumn("product_id"),
                cursor.requiredStringColumn("product_name"),
                cursor.requiredLongColumn("retail_price"),
                cursor.requiredLongColumn("wholesale_price"),
                cursor.longColumn("last_sale_price"),
                cursor.requiredStringColumn("unit_name"),
                cursor.longColumn("category_id"),
                cursor.stringColumn("color"),
            )
        }
        val loadedCategories = mutableListOf<QuickCategory>()
        db.query("SELECT id,name FROM categories WHERE is_active=1 ORDER BY sort_order,name").use { cursor ->
            while (cursor.moveToNext()) loadedCategories += QuickCategory(
                cursor.requiredLongColumn("id"),
                cursor.requiredStringColumn("name"),
            )
        }
        val loadedCustomers = mutableListOf<QuickCustomer>()
        db.query("SELECT id,name FROM customers WHERE is_active=1 ORDER BY name").use { cursor ->
            while (cursor.moveToNext()) loadedCustomers += QuickCustomer(
                cursor.requiredLongColumn("id"),
                cursor.requiredStringColumn("name"),
            )
        }
        products = loadedProducts
        categories = loadedCategories
        customers = loadedCustomers
    }

    LaunchedEffect(loadTick) {
        withContext(Dispatchers.IO) { loadDatabase() }
    }

    fun add(product: QuickProduct) {
        val index = cart.indexOfFirst { it.product.id == product.id }
        cart = if (index >= 0) cart.mapIndexed { i, line ->
            if (i == index) line.copy(quantity = line.quantity + 1) else line
        } else cart + CartLine(
            product = product,
            unitPrice = (product.lastSalePrice?.takeIf { it > 0 }
                ?: if (invoiceType == "wholesale") product.wholesalePrice else product.retailPrice).toString(),
        )
    }

    val filtered = products.filter { product ->
        (selectedCategory == null || product.categoryId == selectedCategory) &&
            (search.isBlank() || product.name.contains(search.trim(), ignoreCase = true))
    }
    val grossById = remember(cart) {
        cart.associate { it.product.id to (it.unitPrice.toLongOrNull() ?: 0) * it.quantity }
    }
    val discountInvalid = cart.any {
        val discount = it.discount.toLongOrNull()
        discount == null || discount < 0 || discount > (grossById[it.product.id] ?: 0)
    }
    val total = cart.sumOf { line ->
        val gross = (grossById[line.product.id] ?: 0)
        val discount = line.discount.toLongOrNull()?.coerceAtLeast(0)?.coerceAtMost(gross) ?: 0
        gross - discount
    }

    Column(Modifier.fillMaxSize().background(AlamerBackground)) {
        Surface(color = AlamerPrimary, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 19.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp)).clickable { },
                        contentAlignment = Alignment.Center,
                    ) { Text("›", color = Color.White, fontSize = 28.sp) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("البيع السريع", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("اختر الأصناف ثم أضفها إلى السلة", color = AlamerHeaderSubtitle, fontSize = 12.sp)
                    }
                    Surface(color = Color.White.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                        Text("فاتورة جديدة", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("ابحث عن صنف...", color = AlamerMuted) },
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                    )
                    Button(
                        onClick = { },
                        colors = ButtonDefaults.buttonColors(containerColor = AlamerGold, contentColor = AlamerGoldText),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(56.dp),
                    ) { Text("بحث", fontWeight = FontWeight.Bold) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نوع الفاتورة", color = Color.White, modifier = Modifier.weight(1f))
                    listOf("wholesale" to "جملة", "retail" to "تجزئة").forEach { (type, label) ->
                        FilterChip(
                            selected = invoiceType == type,
                            onClick = { invoiceType = type },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AlamerGold,
                                selectedLabelColor = AlamerGoldText,
                                containerColor = Color.White,
                                labelColor = AlamerPrimary,
                            ),
                        )
                    }
                }
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("الأصناف", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    val chipItems = listOf(null to "الكل") + categories.map { it.id to it.name }
                    chipItems.forEach { (id, name) ->
                        val active = selectedCategory == id
                        FilterChip(
                            selected = active,
                            onClick = { selectedCategory = id },
                            label = { Text(name, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AlamerPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = Color(0xFF586960),
                            ),
                            border = FilterChipDefaults.filterChipBorder(borderColor = Color(0xFFDFE6DD), selectedBorderColor = AlamerPrimary, enabled = true, selected = active),
                        )
                    }
                }

                if (products.isEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("لا توجد أصناف بعد", fontWeight = FontWeight.Bold)
                            Text("أضف صنفاً إلى قاعدة البيانات لبدء البيع", color = AlamerMuted, fontSize = 12.sp)
                            Button(onClick = { addProductOpen = true }) { Text("إضافة صنف") }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    Text("لا توجد أصناف مطابقة", color = AlamerMuted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        userScrollEnabled = false,
                        modifier = Modifier.fillMaxWidth().height((((filtered.size + 2) / 3) * 111).dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        items(filtered, key = { it.id }) { product ->
                            Card(
                                onClick = { add(product) },
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, AlamerBorder),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 102.dp),
                            ) {
                                Column(Modifier.padding(9.dp)) {
                                    Box(Modifier.fillMaxWidth().height(5.dp).background(safeColor(product.color), RoundedCornerShape(4.dp)))
                                    Spacer(Modifier.height(10.dp))
                                    Text(product.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                                    Text(product.unit.ifBlank { "قطعة" }, color = AlamerMutedSecondary, fontSize = 11.sp)
                                    Text(
                                        Money.money(product.lastSalePrice?.takeIf { it > 0 } ?: if (invoiceType == "wholesale") product.wholesalePrice else product.retailPrice),
                                        color = AlamerPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("السلة (${cart.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { cart = emptyList() }) { Text("مسح السلة", color = AlamerDangerMuted, fontSize = 12.sp) }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, AlamerBorder), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    if (cart.isEmpty()) {
                        Text("السلة فارغة", color = AlamerMuted, fontSize = 12.sp, modifier = Modifier.padding(16.dp).fillMaxWidth(), textAlign = TextAlign.Center)
                    } else {
                        Column {
                            cart.forEachIndexed { index, line ->
                                val unitPrice = line.unitPrice.toLongOrNull() ?: 0
                                val gross = unitPrice * line.quantity
                                val discount = line.discount.toLongOrNull()
                                val excess = discount != null && discount > gross
                                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(line.product.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text(Money.money(gross - (discount?.coerceAtMost(gross)?.coerceAtLeast(0) ?: 0)), color = AlamerLineText, fontSize = 12.sp)
                                    }
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.size(27.dp).background(AlamerStepper, RoundedCornerShape(7.dp)).clickable {
                                                cart = if (line.quantity <= 1) cart.filterIndexed { i, _ -> i != index } else cart.mapIndexed { i, item -> if (i == index) item.copy(quantity = item.quantity - 1) else item }
                                            }, contentAlignment = Alignment.Center) { Text("-", color = AlamerPrimary, fontWeight = FontWeight.Bold) }
                                            Text(line.quantity.toString(), fontWeight = FontWeight.Bold)
                                            Box(Modifier.size(27.dp).background(AlamerStepper, RoundedCornerShape(7.dp)).clickable {
                                                cart = cart.mapIndexed { i, item -> if (i == index) item.copy(quantity = item.quantity + 1) else item }
                                            }, contentAlignment = Alignment.Center) { Text("+", color = AlamerPrimary, fontWeight = FontWeight.Bold) }
                                        }
                                        OutlinedTextField(
                                            value = line.unitPrice,
                                            onValueChange = { value ->
                                                if (value.all(Char::isDigit) || value.isEmpty()) {
                                                    cart = cart.mapIndexed { i, item -> if (i == index) item.copy(unitPrice = value) else item }
                                                }
                                            },
                                            label = { Text("سعر الوحدة") },
                                            modifier = Modifier.width(120.dp).height(58.dp),
                                            singleLine = true,
                                        )
                                        OutlinedTextField(
                                            value = line.discount,
                                            onValueChange = { value ->
                                                if (value.all { it.isDigit() } || value.isEmpty()) {
                                                    cart = cart.mapIndexed { i, item -> if (i == index) item.copy(discount = value) else item }
                                                }
                                            },
                                            label = { Text("خصم ثابت") },
                                            isError = excess || discount == null,
                                            modifier = Modifier.width(120.dp).height(58.dp),
                                            singleLine = true,
                                        )
                                    }
                                    if (excess) Text("الخصم أكبر من إجمالي السطر", color = AlamerDangerMuted, fontSize = 11.sp)
                                }
                                if (index != cart.lastIndex) HorizontalDivider(color = Color(0xFFEDF0EB))
                            }
                        }
                    }
                }
            }
        }

        Surface(color = Color.White, shape = RoundedCornerShape(0.dp), shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("الإجمالي", modifier = Modifier.weight(1f))
                    Text("${com.alamer.bakery.domain.format.Numbers.formatInt(total)} ريال", color = AlamerPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { checkoutOpen = true },
                    enabled = cart.isNotEmpty() && !discountInvalid,
                    colors = ButtonDefaults.buttonColors(containerColor = AlamerPrimary, disabledContainerColor = AlamerDisabled),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("حاسب", color = Color.White, fontWeight = FontWeight.Bold) }
                Text("العميل وطريقة الدفع بعد الضغط على حاسب", color = Color(0xFF8B9990), fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }

    if (checkoutOpen) {
        CheckoutDialog(
            container = container,
            customers = customers,
            total = total,
            cart = cart,
            invoiceType = invoiceType,
            onDismiss = { checkoutOpen = false },
            onSuccess = { checkoutOpen = false; cart = emptyList(); message = it },
            onCustomerAdded = { loadTick++ },
        )
    }
    if (addProductOpen) {
        QuickAddProductDialog(
            container = container,
            categories = categories,
            onDismiss = { addProductOpen = false },
            onAdded = { addProductOpen = false; loadTick++ },
        )
    }
    if (message.isNotEmpty()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(onDismissRequest = { message = "" }, confirmButton = { TextButton(onClick = { message = "" }) { Text("حسنًا") } }, text = { Text(message, modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) })
        }
    }
}

@Composable
private fun CheckoutDialog(
    container: AlAmerContainer,
    customers: List<QuickCustomer>,
    total: Long,
    cart: List<CartLine>,
    invoiceType: String,
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit,
    onCustomerAdded: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedCustomer by remember { mutableStateOf(customers.firstOrNull()) }
    var customerMenuOpen by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf("cash") }
    var paid by remember { mutableStateOf("0") }
    var showPreviousSetting by remember { mutableStateOf(false) }
    var previousBalance by remember { mutableStateOf<Long?>(null) }
    var availableCredit by remember { mutableStateOf(0L) }
    var useCredit by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }
    var quickCustomerName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        showPreviousSetting = container.shopSettingsRepository.get("show_previous_balance")?.lowercase() in listOf("1", "true", "on")
    }
    LaunchedEffect(selectedCustomer, showPreviousSetting) {
        if (selectedCustomer != null) {
            val balance = withContext(Dispatchers.IO) { container.database.customerBalanceDao().balance(selectedCustomer!!.id) }
            previousBalance = if (showPreviousSetting) balance else null
            availableCredit = if (balance < 0) -balance else 0
        } else {
            previousBalance = null
            availableCredit = 0
        }
    }
    val appliedCredit = if (useCredit) kotlin.math.min(availableCredit, total) else 0L
    LaunchedEffect(paymentMethod, appliedCredit, total) {
        paid = when (paymentMethod) {
            "cash" -> (total - appliedCredit).coerceAtLeast(0).toString()
            "debt" -> "0"
            else -> if (paid.isBlank()) "0" else paid
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Color(0x99173327)).padding(16.dp), contentAlignment = Alignment.Center) {
            Surface(color = Color.White, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("إتمام البيع", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedTextField(
                            value = selectedCustomer?.name ?: "اختر العميل",
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth().clickable { customerMenuOpen = true },
                            label = { Text("العميل") },
                        )
                        androidx.compose.foundation.layout.Box(modifier = Modifier.matchParentSize().clickable { customerMenuOpen = true })
                        androidx.compose.material3.DropdownMenu(expanded = customerMenuOpen, onDismissRequest = { customerMenuOpen = false }) {
                            customers.forEach { customer ->
                                androidx.compose.material3.DropdownMenuItem(text = { Text(customer.name) }, onClick = { selectedCustomer = customer; customerMenuOpen = false })
                            }
                        }
                    }
                    OutlinedTextField(quickCustomerName, { quickCustomerName = it }, label = { Text("عميل جديد (اسم)") }, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        if (quickCustomerName.isBlank()) { feedback = "اسم العميل الجديد مطلوب" } else {
                            try {
                                container.masterDataRepository.saveCustomer(MasterCustomerRequest(name = quickCustomerName, phone = null, note = null, active = true))
                                feedback = "تم إضافة العميل؛ افتح القائمة واختره"
                                quickCustomerName = ""
                                onCustomerAdded()
                            } catch (e: Exception) { feedback = e.message ?: "تعذر إضافة العميل" }
                        }
                    }) { Text("إضافة عميل سريع") }
                    Text("طريقة الدفع", fontWeight = FontWeight.Bold)
                    listOf("cash" to "نقد", "debt" to "آجل", "partial" to "جزئي").forEach { (key, label) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = paymentMethod == key, onClick = { paymentMethod = key })
                            Text(label)
                        }
                    }
                    if (paymentMethod == "partial") {
                        OutlinedTextField(value = paid, onValueChange = { if (it.all(Char::isDigit) || it.isEmpty()) paid = it }, label = { Text("المبلغ المدفوع") }, modifier = Modifier.fillMaxWidth())
                    } else {
                        Text("المبلغ المدفوع: ${Money.money(paid.toLongOrNull() ?: 0)}")
                    }
                    if (showPreviousSetting && previousBalance != null && previousBalance != 0L) {
                        Text("الرصيد السابق: ${Money.money(kotlin.math.abs(previousBalance!!))}", color = AlamerLineText)
                    }
                    if (availableCredit > 0) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = useCredit, onCheckedChange = { useCredit = it })
                            Text("المقاصة")
                        }
                        Text("المقاصة المستخدمة: ${Money.money(appliedCredit)}", color = AlamerLineText)
                    }
                    Text("الإجمالي: ${Money.money(total)}", color = AlamerPrimary, fontWeight = FontWeight.Bold)
                    Text("المتبقي: ${Money.money((total - appliedCredit - (paid.toLongOrNull() ?: 0)).coerceAtLeast(0))}", color = AlamerLineText)
                    if (feedback.isNotEmpty()) Text(feedback, color = AlamerPrimary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                        Button(
                            onClick = {
                                val customer = selectedCustomer
                                if (customer == null) { feedback = "اختر عميلاً"; return@Button }
                                scope.launch {
                                    try {
                                        val saleLines = cart.mapIndexed { index, line ->
                                            val discount = line.discount.toLongOrNull() ?: 0
                                            SaleLineRequest(index + 1, line.product.id, line.quantity.toLong(), line.unitPrice.toLongOrNull() ?: 0, discount)
                                        }
                                        val request = SaleRequest(
                                            UUID.randomUUID().toString(),
                                            "QS-${System.currentTimeMillis()}",
                                            invoiceType,
                                            paymentMethod,
                                            if (paymentMethod == "debt") "آجل" else null,
                                            customer.id,
                                            LocalDate.now().format(saleDateFormatter),
                                            1,
                                            LocalDateTime.now().format(saleDateTimeFormatter),
                                            if (paymentMethod == "debt") 0 else paid.toLongOrNull() ?: 0,
                                            appliedCredit,
                                            saleLines,
                                        )
                                        val result = withContext(Dispatchers.IO) { container.saleRepository.create(request) }
                                        feedback = if (result.replayed) "تمت معالجة الطلب سابقاً ولم يُكرر الحفظ" else "تم حفظ الفاتورة بنجاح"
                                        onSuccess(feedback)
                                    } catch (e: Exception) {
                                        val raw = e.message.orEmpty()
                                        feedback = if ("1811" in raw || "SQLITE_CONSTRAINT_TRIGGER" in raw.uppercase() || "CONSTRAINT_TRIGGER" in raw.uppercase()) {
                                            "تعذر حفظ الفاتورة بسبب إعداد قاعدة البيانات أو صلاحيات الإنشاء. يرجى إعادة المحاولة."
                                        } else raw.substringAfter(": ")
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("حفظ") }
                }
                }
            }
        }
    }
}
}

@Composable
private fun QuickAddProductDialog(container: AlAmerContainer, categories: List<QuickCategory>, onDismiss: () -> Unit, onAdded: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("0") }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull()) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) { error = "اسم الصنف مطلوب"; return@TextButton }
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val db = container.database.openHelper.writableDatabase
                            var unitId: Long
                            db.query("SELECT id FROM units WHERE is_active=1 ORDER BY id LIMIT 1").use { cursor ->
                                unitId = if (cursor.moveToFirst()) cursor.requiredLongColumn("id") else {
                                    db.insert("units", 0, ContentValues().apply {
                                        put("name", "قطعة"); put("is_active", 1)
                                    }).also { if (it < 1) throw IllegalStateException("تعذر إنشاء وحدة") }
                                }
                            }
                            val values = ContentValues().apply {
                                put("name", name.trim())
                                put("unit_id", unitId)
                                put("retail_price", price.toLongOrNull()?.coerceAtLeast(0) ?: 0)
                                put("wholesale_price", 0)
                                put("is_active", 1)
                                selectedCategory?.let { put("category_id", it.id) }
                            }
                            db.insert("products", 0, values)
                        }
                        onAdded()
                    } catch (e: Exception) { error = e.message ?: "تعذر إضافة الصنف" }
                }
            }) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
        title = { Text("إضافة صنف") },
        text = {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم الصنف") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(price, { if (it.all(Char::isDigit) || it.isEmpty()) price = it }, label = { Text("سعر البيع") }, modifier = Modifier.fillMaxWidth())
                if (categories.isNotEmpty()) {
                    Text("القسم")
                    categories.forEach { category ->
                        Row(Modifier.fillMaxWidth().clickable { selectedCategory = category }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedCategory?.id == category.id, onClick = { selectedCategory = category })
                            Text(category.name)
                        }
                    }
                }
                if (error.isNotEmpty()) Text(error, color = AlamerDangerMuted)
            }
        },
    )
    }
}
