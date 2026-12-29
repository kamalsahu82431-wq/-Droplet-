package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.repository.DropletRepository
import com.example.util.NotificationHelper
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AuditLog
import com.example.data.model.InventoryItem
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.ui.components.DropletLogoBadge
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatIstTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.viewmodel.ErpViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ErpViewModel,
    isDarkMode: Boolean,
    languageCode: String,
    isWideLayout: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onChangeAdminPasscode: suspend (String, String) -> Result<Unit>,
    onLockAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToOperations: () -> Unit,
    onNavigateToDelivery: () -> Unit,
    onNavigateToPlant: () -> Unit,
    onNavigateToAccounting: () -> Unit,
    onNavigateToAi: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEn = languageCode == "en"
    val branchesState by viewModel.branchesState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val auditState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var showExpenseDialog by remember { mutableStateOf(false) }
    var showAddBranchDialog by remember { mutableStateOf(false) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val inventory = (inventoryState as? UiState.Success)?.data.orEmpty()
    val logs = (auditState as? UiState.Success)?.data.orEmpty()

    val lowStockProducts = products.filter { it.stockQty <= it.lowStockThreshold }
    val lowStockInventory = inventory.filter { it.quantity <= it.lowStockThreshold }
    val reorderCandidates = customers.filter { it.emptyCansHeld >= 3 }

    val liveAlerts = remember(metrics, lowStockProducts, lowStockInventory, reorderCandidates) {
        buildList {
            if (metrics.pendingOrdersCount > 0) {
                add(Triple("लंबित डिलीवरी अलर्ट", "${metrics.pendingOrdersCount} ऑर्डर अभी डिलीवर होने बाकी हैं।", onNavigateToDelivery))
            }
            if (lowStockProducts.isNotEmpty() || lowStockInventory.isNotEmpty()) {
                add(Triple("कम स्टॉक चेतावनी", "${lowStockProducts.size} उत्पाद और ${lowStockInventory.size} कच्चे माल कम स्तर पर हैं।", onNavigateToPlant))
            }
            if (metrics.customersWithDueCount > 0) {
                add(Triple("बकाया भुगतान रिमाइंडर", "${metrics.customersWithDueCount} ग्राहकों पर कुल ${formatInr(metrics.totalOutstandingInr)} बाकी है।", onNavigateToAccounting))
            }
            if (reorderCandidates.isNotEmpty()) {
                add(Triple("दोबारा ऑर्डर व खाली कैन", "${reorderCandidates.size} ग्राहकों के पास 3 या अधिक खाली कैन हैं।", onNavigateToOperations))
            }
            if (metrics.todayWastageQty > 0) {
                add(Triple("वेस्टेज सूचना", "आज प्लांट में ${metrics.todayWastageQty} यूनिट वेस्टेज दर्ज हुआ।", onNavigateToPlant))
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val summary = liveAlerts.firstOrNull()?.second ?: "सभी कार्य सामान्य हैं।"
            NotificationHelper.postAlertSummary(context, "Droplet बिजनेस अलर्ट (${liveAlerts.size})", summary)
            Toast.makeText(context, "फोन अलर्ट सक्रिय हो गए!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "नोटिफिकेशन अनुमति नहीं दी गई।", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    DropletLogoBadge(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.brand_company),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { showAlertsSheet = true },
                    modifier = Modifier.testTag("dashboard_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (liveAlerts.isNotEmpty()) {
                                Badge { Text(liveAlerts.size.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "बिजनेस अलर्ट व सूचनाएं",
                            tint = if (liveAlerts.isNotEmpty()) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onNavigateToAi,
                    modifier = Modifier.testTag("dashboard_ai_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.nav_ai),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier.testTag("dashboard_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = if (isEn) "Super Admin Settings & Backup" else "सुपर एडमिन सेटिंग्स व बैकअप",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("dashboard_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.cd_theme_toggle),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onLockAdmin,
                    modifier = Modifier.testTag("dashboard_lock_admin")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = if (isEn) "Lock Admin / Switch Role" else "एडमिन लॉक / रोल बदलें",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("dashboard_sign_out")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.action_sign_out),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Hero Banner Card with Live Net Estimate
        item {
            val netToday = metrics.todaySalesInr - metrics.todayExpensesInr
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_droplet_banner),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF002F5C).copy(alpha = 0.88f),
                                        Color(0xFF005AA7).copy(alpha = 0.68f),
                                        Color(0xFF007B8A).copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { if (viewModel.isAdmin) showAddBranchDialog = true },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.testTag("dashboard_branch_chip")
                            ) {
                                Text(
                                    text = (branches.firstOrNull()?.nameHi ?: "धूमा मुख्य शाखा") + if (branches.size > 1) " (+${branches.size - 1})" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                label = "उत्पादन ${metrics.todayProducedQty} • वेस्टेज ${metrics.todayWastageQty}",
                                backgroundColor = Color.White.copy(alpha = 0.24f),
                                contentColor = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = if (isEn) "Estimated Net Profit Today (Sales − Expenses)" else "आज का अनुमानित शुद्ध लाभ (बिक्री − खर्च)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = formatInr(netToday),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // First-time Dhuma Bootstrap Card (Admin only, when DB has no branch yet)
        if (viewModel.isAdmin && branchesState is UiState.Success && branches.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "धूमा मुख्य शाखा प्रारंभिक सेटअप",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "एक टैप में 'सृजन मिनरल वाटर धूमा' शाखा, 5 Droplet उत्पाद (20L कैन, 200ml, 500ml, 1L, वाटर पाउच) और प्रारंभिक प्लांट स्टॉक सीधे Firestore में जोड़ें।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(
                            onClick = { viewModel.bootstrapDhumaWorkspace() },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("bootstrap_dhuma_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("धूमा शाखा व उत्पाद सेटअप करें")
                        }
                    }
                }
            }
        }

        // KPI Grid (Adaptive: 4 across on tablets, 2x2 on phones)
        item {
            if (isWideLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        title = "आज की बिक्री",
                        value = formatInr(metrics.todaySalesInr),
                        subtitle = "खर्च: ${formatInr(metrics.todayExpensesInr)}",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = SuccessGreen,
                        containerColor = SuccessGreenContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "डिलीवर कैन/यूनिट",
                        value = metrics.todayCansDelivered.toString(),
                        subtitle = "लंबित ऑर्डर: ${metrics.pendingOrdersCount}",
                        icon = Icons.Rounded.LocalShipping,
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "कुल बकाया राशि",
                        value = formatInr(metrics.totalOutstandingInr),
                        subtitle = "${metrics.customersWithDueCount} ग्राहक बाकी",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = AmberWarning,
                        containerColor = AmberWarningContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "खाली कैन / अलर्ट",
                        value = "${metrics.totalEmptyCansHeld}",
                        subtitle = "कम स्टॉक: ${metrics.lowStockItemsCount}",
                        icon = Icons.Rounded.WaterDrop,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiMetricCard(
                            title = "आज की बिक्री",
                            value = formatInr(metrics.todaySalesInr),
                            subtitle = "खर्च: ${formatInr(metrics.todayExpensesInr)}",
                            icon = Icons.Rounded.TrendingUp,
                            accentColor = SuccessGreen,
                            containerColor = SuccessGreenContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "डिलीवर कैन",
                            value = metrics.todayCansDelivered.toString(),
                            subtitle = "लंबित ऑर्डर: ${metrics.pendingOrdersCount}",
                            icon = Icons.Rounded.LocalShipping,
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiMetricCard(
                            title = "कुल बकाया",
                            value = formatInr(metrics.totalOutstandingInr),
                            subtitle = "${metrics.customersWithDueCount} ग्राहक बाकी",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accentColor = AmberWarning,
                            containerColor = AmberWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "खाली कैन (बाहर)",
                            value = metrics.totalEmptyCansHeld.toString(),
                            subtitle = "कम स्टॉक अलर्ट: ${metrics.lowStockItemsCount}",
                            icon = Icons.Rounded.WaterDrop,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Text(
                text = if (isEn) "Quick Actions" else "त्वरित कार्रवाई",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.WaterDrop,
                    label = if (isEn) "Products" else "उत्पाद सूची",
                    onClick = onNavigateToProducts,
                    modifier = Modifier.weight(1f).testTag("qa_products")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Payments,
                    label = if (isEn) "Add Expense" else "खर्च दर्ज",
                    onClick = { showExpenseDialog = true },
                    modifier = Modifier.weight(1f).testTag("qa_expense")
                )
                QuickActionTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = if (isEn) "AI Manager" else "AI प्रबंधक",
                    onClick = onNavigateToAi,
                    modifier = Modifier.weight(1f).testTag("qa_ai")
                )
            }
        }

        // Low Stock Alert Section
        if (lowStockProducts.isNotEmpty() || lowStockInventory.isNotEmpty()) {
            item {
                LowStockAlertCard(
                    products = lowStockProducts,
                    inventory = lowStockInventory,
                    onOpenProducts = onNavigateToProducts
                )
            }
        }

        // Phase Roadmap Status Cards
        item {
            Text(
                text = "सिस्टम मॉड्यूल स्थिति (Roadmap)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RoadmapModuleRow(
                    icon = Icons.Rounded.CheckCircle,
                    title = "डैशबोर्ड, उत्पाद, ग्राहक, ऑर्डर व AI प्रबंधक",
                    badge = "सक्रिय",
                    isActive = true
                )
                RoadmapModuleRow(
                    icon = Icons.Rounded.LocalShipping,
                    title = "डिलीवरी स्टाफ (4-अंक PIN, Maps, लोकल फोटो प्रूफ)",
                    badge = "सक्रिय",
                    isActive = true
                )
                RoadmapModuleRow(
                    icon = Icons.Rounded.Factory,
                    title = "प्लांट उत्पादन, वेस्टेज व कच्चा माल स्टॉक",
                    badge = "सक्रिय",
                    isActive = true
                )
                RoadmapModuleRow(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "खाता-बही, PDF रिपोर्ट, ग्राहक ऐप व मल्टी-ब्रांच",
                    badge = "सक्रिय",
                    isActive = true
                )
                RoadmapModuleRow(
                    icon = Icons.Rounded.Schedule,
                    title = "Firebase Storage फोटो अपलोड, FCM व लाइव पेमेंट गेटवे",
                    badge = "कंसोल सेटअप",
                    isActive = false
                )
            }
        }

        // Audit Logs Section
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "स्थायी ऑडिट लॉग (Immutable)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "अभी कोई ऑडिट गतिविधि दर्ज नहीं है। पहला बदलाव करने पर वह यहाँ स्थायी रूप से दिखेगा।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(logs.take(8), key = { it.id }) { log ->
                AuditLogRow(log)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showExpenseDialog) {
        RecordExpenseDialog(
            onDismiss = { showExpenseDialog = false },
            onSubmit = { amount, desc, mode ->
                viewModel.recordExpense(amount, desc, mode)
                showExpenseDialog = false
            }
        )
    }

    if (showAddBranchDialog) {
        AddBranchDialog(
            onDismiss = { showAddBranchDialog = false },
            onSave = { code, nameEn, nameHi, city, phone ->
                viewModel.addBranch(code, nameEn, nameHi, city, phone)
                showAddBranchDialog = false
            }
        )
    }

    if (showAlertsSheet) {
        ModalBottomSheet(onDismissRequest = { showAlertsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("लाइव बिजनेस अलर्ट व सूचनाएं", style = MaterialTheme.typography.titleLarge)
                if (liveAlerts.isEmpty()) {
                    Text(
                        text = "शानदार! अभी कोई लंबित चेतावनी या कम स्टॉक अलर्ट नहीं है।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    liveAlerts.forEach { (title, detail, action) ->
                        Surface(
                            onClick = {
                                showAlertsSheet = false
                                action()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = AmberWarningContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val msg = liveAlerts.firstOrNull()?.second ?: "सभी कार्य सामान्य हैं।"
                            val ok = NotificationHelper.postAlertSummary(context, "Droplet अलर्ट (${liveAlerts.size})", msg)
                            Toast.makeText(
                                context,
                                if (ok) "नोटिफिकेशन फोन पर भेजा गया!" else "नोटिफिकेशन अनुमति सेटिंग्स से चालू करें।",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_phone_alert_button")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Send Phone Alert" else "फोन नोटिफिकेशन भेजें")
                }
            }
        }
    }

    if (showSettingsDialog) {
        SuperAdminSettingsDialog(
            languageCode = languageCode,
            adminEmail = viewModel.userEmail,
            onDismiss = { showSettingsDialog = false },
            onToggleLanguage = onToggleLanguage,
            onChangeAdminPasscode = { oldPass, newPass, onResult ->
                scope.launch {
                    val res = onChangeAdminPasscode(oldPass, newPass)
                    onResult(res)
                }
            },
            onExportBackup = {
                viewModel.exportBackupJson(context).onSuccess {
                    Toast.makeText(
                        context,
                        if (isEn) "JSON backup ready to share!" else "JSON बैकअप शेयर के लिए तैयार है!",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Backup failed.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }
}

@Composable
private fun SuperAdminSettingsDialog(
    languageCode: String,
    adminEmail: String,
    onDismiss: () -> Unit,
    onToggleLanguage: () -> Unit,
    onChangeAdminPasscode: (oldPass: String, newPass: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onExportBackup: () -> Unit
) {
    val isEn = languageCode == "en"
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var passMsg by remember { mutableStateOf<String?>(null) }
    var passOk by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isEn) "Super Admin Settings" else "सुपर एडमिन सेटिंग्स")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        StatusPill(
                            label = "SUPER ADMIN",
                            backgroundColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${DropletRepository.SUPER_ADMIN_NAME} • ${DropletRepository.SUPER_ADMIN_PHONE}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = adminEmail.ifBlank { "Google Verified Account" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                // Language Switcher
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(if (isEn) "App Language" else "ऐप भाषा (Language)", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isEn,
                            onClick = { if (isEn) onToggleLanguage() },
                            label = { Text("हिंदी") },
                            modifier = Modifier.testTag("lang_chip_hi")
                        )
                        FilterChip(
                            selected = isEn,
                            onClick = { if (!isEn) onToggleLanguage() },
                            label = { Text("English") },
                            modifier = Modifier.testTag("lang_chip_en")
                        )
                    }
                }

                HorizontalDivider()

                // Change Admin Passcode
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isEn) "Change Admin Passcode" else "एडमिन पासकोड बदलें", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it; passMsg = null },
                        label = { Text(if (isEn) "Current Passcode" else "वर्तमान पासकोड") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; passMsg = null },
                        label = { Text(if (isEn) "New Passcode (min 4 chars)" else "नया पासकोड (कम से कम 4 अक्षर)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; passMsg = null },
                        label = { Text(if (isEn) "Confirm New Passcode" else "नया पासकोड पुनः दर्ज करें") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    passMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (passOk) SuccessGreen else MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (newPass.trim() != confirmPass.trim()) {
                                passOk = false
                                passMsg = if (isEn) "New passcodes do not match." else "दोनों नए पासकोड मेल नहीं खाते।"
                            } else {
                                onChangeAdminPasscode(oldPass, newPass) { res ->
                                    res.fold(
                                        onSuccess = {
                                            passOk = true
                                            passMsg = if (isEn) "Passcode updated securely!" else "पासकोड सुरक्षित रूप से अपडेट हो गया!"
                                            oldPass = ""
                                            newPass = ""
                                            confirmPass = ""
                                        },
                                        onFailure = { e ->
                                            passOk = false
                                            passMsg = e.message ?: "Error updating passcode."
                                        }
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_change_passcode_btn")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Update Passcode" else "पासकोड अपडेट करें")
                    }
                }

                HorizontalDivider()

                // Backup Export
                Button(
                    onClick = onExportBackup,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_export_backup_btn")
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Export JSON Backup" else "JSON बैकअप निर्यात व शेयर करें")
                }

                // Firebase Console Checklist
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (isEn) "Manual Firebase Console Checklist" else "कंसोल सेटअप चेकलिस्ट (वैकल्पिक क्लाउड)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text("• Firebase Storage — cloud product & proof photos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• FCM Push — background order & low-stock alerts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Phone OTP Auth — optional customer OTP login", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Cloud Functions — monthly auto-billing & payment webhooks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Live Payment Gateway — disabled until admin approval", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isEn) "Close" else "बंद करें") }
        }
    )
}

@Composable
private fun AddBranchDialog(
    onDismiss: () -> Unit,
    onSave: (code: String, name: String, nameHi: String, city: String, phone: String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var nameHi by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("नई शाखा जोड़ें (Multi-Branch)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("शाखा कोड (जैसे: SEONI02)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("शाखा नाम (हिंदी)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("शाखा नाम (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("शहर / कस्बा") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) },
                    label = { Text("संपर्क नंबर") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        code.trim().length < 2 -> err = "सही शाखा कोड दर्ज करें।"
                        nameHi.trim().length < 2 -> err = "शाखा नाम (हिंदी) दर्ज करें।"
                        city.trim().length < 2 -> err = "शहर का नाम दर्ज करें।"
                        else -> onSave(code.trim(), nameEn.ifBlank { nameHi }, nameHi.trim(), city.trim(), phone.trim())
                    }
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LowStockAlertCard(
    products: List<Product>,
    inventory: List<InventoryItem>,
    onOpenProducts: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AmberWarningContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = AmberWarning
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "कम स्टॉक चेतावनी",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(onClick = onOpenProducts) {
                    Text("देखें")
                }
            }
            products.forEach { p ->
                Text(
                    text = "• ${p.nameHi}: केवल ${p.stockQty} ${p.unitLabel} बचा (सीमा: ${p.lowStockThreshold})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            inventory.forEach { inv ->
                Text(
                    text = "• ${inv.nameHi}: केवल ${inv.quantity} ${inv.unit} बचा (सीमा: ${inv.lowStockThreshold})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun RoadmapModuleRow(
    icon: ImageVector,
    title: String,
    badge: String,
    isActive: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isActive) icon else Icons.Rounded.Schedule,
                contentDescription = null,
                tint = if (isActive) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                label = badge,
                backgroundColor = if (isActive) SuccessGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isActive) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AuditLogRow(log: AuditLog) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = log.action,
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = formatIstTimestamp(log.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = log.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RecordExpenseDialog(
    onDismiss: () -> Unit,
    onSubmit: (Double, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("CASH") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        title = { Text("दैनिक खर्च दर्ज करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("राशि (₹ INR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("खर्च विवरण (जैसे: डीज़ल, बिजली, मरम्मत)") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CASH" to "नकद", "UPI" to "UPI", "BANK_TRANSFER" to "बैंक").forEach { (key, label) ->
                        FilterChip(
                            selected = mode == key,
                            onClick = { mode = key },
                            label = { Text(label) }
                        )
                    }
                }
                if (!err.isNullOrBlank()) {
                    Text(
                        text = err.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        err = "सही राशि (₹) दर्ज करें।"
                    } else if (description.trim().length < 2) {
                        err = "खर्च का संक्षिप्त विवरण लिखें।"
                    } else {
                        onSubmit(amt, description.trim(), mode)
                    }
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
