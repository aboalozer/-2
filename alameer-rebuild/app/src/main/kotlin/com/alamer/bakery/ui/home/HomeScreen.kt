package com.alamer.bakery.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.alamer.bakery.ui.icons.AppIcons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.alamer.bakery.domain.session.SessionPermissions
import com.alamer.bakery.ui.PlaceholderScreen
import kotlinx.coroutines.launch
import com.alamer.bakery.AlAmerContainer
import com.alamer.bakery.ui.screens.SettingsScreen
import com.alamer.bakery.ui.screens.QuickSaleScreen
import com.alamer.bakery.ui.screens.ProductionScreen
import com.alamer.bakery.ui.screens.WorkerLedgerScreen
import com.alamer.bakery.ui.screens.MasterCatalogScreen
import com.alamer.bakery.ui.screens.CustomersReceiptsScreen
import com.alamer.bakery.ui.screens.WorkersExpensesScreen
import com.alamer.bakery.ui.screens.BranchesScreen
import com.alamer.bakery.ui.screens.WarehouseScreen
import com.alamer.bakery.ui.screens.InvoicesHistoryScreen
import com.alamer.bakery.ui.screens.WorkerAttendanceSettlementScreen
import com.alamer.bakery.ui.screens.M7ReportsScreen

/** بطاقة من بطاقات الرئيسية (عمودان) — عنوان وأيقونة فقط؛ بلا أرقام أو منطق مالي. */
data class HomeCard(
    val title: String,
    val stage: String,
    val icon: ImageVector,
    val route: String,
)

/** عنصر القائمة الجانبية — يظهر حسب الصلاحية (هيكل واعٍ بالصلاحيات؛ الربط الكامل في M8). */
data class DrawerEntry(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val permission: String? = null,
)

object Routes {
    const val HOME = "home"
    const val SALE = "sale"
    const val PRODUCTION = "production"
    const val INVENTORY = "inventory"
    const val BRANCHES = "branches"
    const val CUSTOMERS = "customers"
    const val WORKERS = "workers"
    const val MASTER_DATA = "master_data"
    const val RECEIPTS = "receipts"
    const val EXPENSES = "expenses"
    const val TOTAL_ACCOUNT = "total_account"
    const val REPORTS = "reports"
    const val INVOICES_HISTORY = "invoices_history"
    const val ATTENDANCE_SETTLEMENT = "attendance_settlement"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val USERS = "users"
    const val AUDIT = "audit"

    val titles: Map<String, Pair<String, String>> = mapOf(
        SALE to ("البيع السريع والفواتير" to "M3"),
        PRODUCTION to ("الإنتاج" to "M4"),
        INVENTORY to ("المخزن والجرد" to "M4"),
        BRANCHES to ("الفروع والتحويلات" to "M4"),
        CUSTOMERS to ("العملاء والديون" to "M3"),
        WORKERS to ("العمال والحضور والتوصيل" to "M5"),
        MASTER_DATA to ("الأصناف والأقسام" to "M5"),
        RECEIPTS to ("إيصالات العملاء" to "M5"),
        EXPENSES to ("المصروفات" to "M5"),
        TOTAL_ACCOUNT to ("إجمالي الحساب" to "M6"),
        REPORTS to ("التقارير" to "M6"),
        INVOICES_HISTORY to ("سجل الفواتير" to "M7"),
        ATTENDANCE_SETTLEMENT to ("الحضور والتوصيل" to "M7"),
        SETTINGS to ("الإعدادات" to "M8"),
        BACKUP to ("النسخ الاحتياطي والاستعادة" to "M8"),
        USERS to ("المستخدمون والصلاحيات" to "M8"),
        AUDIT to ("سجل التدقيق" to "M8"),
    )
}

val homeCards: List<HomeCard> = listOf(
    HomeCard("البيع", "M3", AppIcons.Sale, Routes.SALE),
    HomeCard("الإنتاج", "M4", AppIcons.Production, Routes.PRODUCTION),
    HomeCard("المخزن", "M4", AppIcons.Inventory, Routes.INVENTORY),
    HomeCard("الفروع", "M4", AppIcons.Branch, Routes.BRANCHES),
    HomeCard("العملاء", "M3", AppIcons.Customer, Routes.CUSTOMERS),
    HomeCard("العمال", "M5", AppIcons.Worker, Routes.WORKERS),
    HomeCard("بيانات الأصناف", "M5", AppIcons.Inventory, Routes.MASTER_DATA),
    HomeCard("إيصالات العملاء", "M5", AppIcons.Customer, Routes.RECEIPTS),
    HomeCard("المصروفات", "M5", AppIcons.Balance, Routes.EXPENSES),
    HomeCard("إجمالي الحساب", "M6", AppIcons.Balance, Routes.TOTAL_ACCOUNT),
    HomeCard("التقارير", "M6", AppIcons.Report, Routes.REPORTS),
    HomeCard("سجل الفواتير", "M7", AppIcons.History, Routes.INVOICES_HISTORY),
    HomeCard("الحضور والتوصيل", "M7", AppIcons.Worker, Routes.ATTENDANCE_SETTLEMENT),
    HomeCard("الإعدادات", "M8", AppIcons.Settings, Routes.SETTINGS),
)

val drawerEntries: List<DrawerEntry> = listOf(
    DrawerEntry("الرئيسية", AppIcons.Home, Routes.HOME),
    DrawerEntry("البيع", AppIcons.Sale, Routes.SALE),
    DrawerEntry("الإنتاج", AppIcons.Production, Routes.PRODUCTION),
    DrawerEntry("المخزن والجرد", AppIcons.Inventory, Routes.INVENTORY),
    DrawerEntry("الفروع", AppIcons.Branch, Routes.BRANCHES),
    DrawerEntry("العملاء", AppIcons.Customer, Routes.CUSTOMERS),
    DrawerEntry("العمال", AppIcons.Worker, Routes.WORKERS),
    DrawerEntry("الأصناف والأقسام", AppIcons.Inventory, Routes.MASTER_DATA),
    DrawerEntry("إيصالات العملاء", AppIcons.Customer, Routes.RECEIPTS),
    DrawerEntry("المصروفات", AppIcons.Balance, Routes.EXPENSES),
    DrawerEntry("إجمالي الحساب", AppIcons.Balance, Routes.TOTAL_ACCOUNT),
    DrawerEntry("التقارير", AppIcons.Report, Routes.REPORTS),
    DrawerEntry("سجل الفواتير", AppIcons.History, Routes.INVOICES_HISTORY),
    DrawerEntry("الحضور والتوصيل", AppIcons.Worker, Routes.ATTENDANCE_SETTLEMENT),
    DrawerEntry("الإعدادات", AppIcons.Settings, Routes.SETTINGS),
    DrawerEntry("النسخ الاحتياطي", AppIcons.Backup, Routes.BACKUP, SessionPermissions.MANAGE_BACKUP),
    DrawerEntry("المستخدمون والصلاحيات", AppIcons.ManageUsers, Routes.USERS, SessionPermissions.MANAGE_USERS),
    DrawerEntry("سجل التدقيق", AppIcons.History, Routes.AUDIT, SessionPermissions.VIEW_AUDIT),
)

/** الجذر: تنقل أساسي يعمل + قائمة جانبية واعية بالصلاحيات (قالب هيكلي — بلا أرقام وهمية). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(container: AlAmerContainer, session: SessionPermissions = SessionPermissions.OWNER) {
    val navController: NavHostController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    text = "مخبز العامر",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(16.dp),
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(4.dp))
                drawerEntries
                    .filter { it.permission == null || session.can(it.permission) }
                    .forEach { entry ->
                        NavigationDrawerItem(
                            label = { Text(entry.title) },
                            icon = { Icon(entry.icon, contentDescription = entry.title) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(entry.route)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("مخبز العامر") },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(AppIcons.Menu, contentDescription = "القائمة الجانبية")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(padding),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(onOpen = { navController.navigate(it) })
                }
                composable(Routes.SETTINGS) { SettingsScreen(container) }
                composable(Routes.SALE) { QuickSaleScreen(container) }
                composable(Routes.PRODUCTION) { ProductionScreen(container) }
                composable(Routes.WORKERS) { WorkerLedgerScreen(container) }
                composable(Routes.MASTER_DATA) { MasterCatalogScreen(container) }
                composable(Routes.CUSTOMERS) { CustomersReceiptsScreen(container, receiptsOnly = false) }
                composable(Routes.RECEIPTS) { CustomersReceiptsScreen(container, receiptsOnly = true) }
                composable(Routes.EXPENSES) { WorkersExpensesScreen(container, expensesOnly = true) }
                composable(Routes.INVENTORY) { WarehouseScreen(container) }
                composable(Routes.BRANCHES) { BranchesScreen(container) }
                composable(Routes.INVOICES_HISTORY) { InvoicesHistoryScreen(container) }
                composable(Routes.ATTENDANCE_SETTLEMENT) { WorkerAttendanceSettlementScreen(container) }
                composable(Routes.REPORTS) { M7ReportsScreen(container) }
                (Routes.titles.keys - setOf(Routes.SETTINGS, Routes.SALE, Routes.PRODUCTION, Routes.INVENTORY, Routes.BRANCHES, Routes.WORKERS, Routes.MASTER_DATA, Routes.CUSTOMERS, Routes.RECEIPTS, Routes.EXPENSES, Routes.REPORTS, Routes.INVOICES_HISTORY, Routes.ATTENDANCE_SETTLEMENT))
                    .forEach { route ->
                        val titleStage = Routes.titles[route]!!
                        composable(route) {
                            PlaceholderScreen(title = titleStage.first, stage = titleStage.second)
                        }
                    }
            }
        }
    }
}

/** الرئيسية: بطاقات في عمودين ضمن نظام العامر المعتمد. */
@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(homeCards) { card ->
            Card(
                onClick = { onOpen(card.route) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        card.icon,
                        contentDescription = card.title,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
