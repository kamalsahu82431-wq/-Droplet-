package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.AdminPasscodeStore
import com.example.data.PortalMode
import com.example.data.SavedCustomerSession
import com.example.data.ThemePreferences
import com.example.data.model.UiState
import com.example.data.repository.AiBusinessManager
import com.example.data.repository.DropletRepository
import com.example.ui.components.DropletLogoBadge
import com.example.ui.components.FeedbackBanner
import com.example.ui.screens.AccountingScreen
import com.example.ui.screens.AiManagerScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.CustomersOrdersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliveryBoyPortalScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.PlantScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.RolePortalScreen
import com.example.ui.theme.DropletTheme
import com.example.viewmodel.ErpViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_PRODUCTS = "products"
const val ROUTE_OPERATIONS = "operations"
const val ROUTE_DELIVERY = "delivery"
const val ROUTE_PLANT = "plant"
const val ROUTE_ACCOUNTING = "accounting"
const val ROUTE_AI = "ai_manager"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val phoneDestinations = listOf(
    NavDestination(ROUTE_DASHBOARD, R.string.nav_home, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavDestination(ROUTE_OPERATIONS, R.string.nav_orders, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_operations"),
    NavDestination(ROUTE_DELIVERY, R.string.nav_delivery, Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping, "nav_delivery"),
    NavDestination(ROUTE_PLANT, R.string.nav_plant, Icons.Rounded.Factory, Icons.Outlined.Factory, "nav_plant"),
    NavDestination(ROUTE_ACCOUNTING, R.string.nav_accounting, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_accounting")
)

private val railDestinations = phoneDestinations + listOf(
    NavDestination(ROUTE_PRODUCTS, R.string.nav_products, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "nav_products"),
    NavDestination(ROUTE_AI, R.string.nav_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai")
)

@Composable
fun DropletAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember { ThemePreferences(context.applicationContext) }
    val isDarkMode by themePrefs.isDarkMode.collectAsStateWithLifecycle(initialValue = false)
    val languageCode by themePrefs.languageCode.collectAsStateWithLifecycle(initialValue = "hi")

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val toggleTheme: () -> Unit = {
        scope.launch { themePrefs.setDarkMode(!isDarkMode) }
    }

    val toggleLanguage: () -> Unit = {
        scope.launch { themePrefs.setLanguageCode(if (languageCode == "en") "hi" else "en") }
    }

    DropletTheme(darkTheme = isDarkMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                isDarkMode = isDarkMode,
                onToggleTheme = toggleTheme,
                onAuthSuccess = {}
            )
        } else {
            key(user.uid) {
                AuthenticatedPortalHost(
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    displayName = user.displayName.orEmpty(),
                    emailVerified = user.isEmailVerified,
                    isDarkMode = isDarkMode,
                    languageCode = languageCode,
                    onToggleTheme = toggleTheme,
                    onToggleLanguage = toggleLanguage
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedPortalHost(
    uid: String,
    email: String,
    displayName: String,
    emailVerified: Boolean,
    isDarkMode: Boolean,
    languageCode: String,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val portalStore = remember { AdminPasscodeStore(context.applicationContext) }

    val portalMode by portalStore.portalMode.collectAsStateWithLifecycle(initialValue = PortalMode.CHOOSER)
    val hasPasscode by portalStore.hasAdminPasscode.collectAsStateWithLifecycle(initialValue = false)
    val savedCustomer by portalStore.savedCustomer.collectAsStateWithLifecycle(initialValue = SavedCustomerSession())
    val activeStaffId by portalStore.activeStaffId.collectAsStateWithLifecycle(initialValue = "")

    val viewModel: ErpViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ErpViewModel(
                    repository = DropletRepository(db),
                    aiManager = AiBusinessManager(),
                    currentUserId = uid,
                    userEmail = email,
                    displayName = displayName,
                    emailVerified = emailVerified
                )
            }
        }
    )

    val staffList = if (viewModel.isAdmin) {
        val staffState by viewModel.staffState.collectAsStateWithLifecycle()
        (staffState as? UiState.Success)?.data.orEmpty()
    } else {
        emptyList()
    }

    val handleSignOut: () -> Unit = {
        scope.launch { portalStore.setPortalMode(PortalMode.CHOOSER) }
        signOut(credentialManager = credentialManager, scope = scope)
    }

    val handleLockToChooser: () -> Unit = {
        scope.launch { portalStore.setPortalMode(PortalMode.CHOOSER) }
    }

    when (portalMode) {
        PortalMode.CHOOSER -> {
            RolePortalScreen(
                hasAdminPasscode = hasPasscode,
                isAdminAccount = viewModel.isAdmin,
                savedCustomerName = savedCustomer.name,
                savedCustomerPhone = savedCustomer.phone,
                staffList = staffList,
                onCustomerLogin = { name, phone ->
                    scope.launch {
                        portalStore.saveCustomerSession(name, phone)
                        viewModel.saveCustomerContact(name, phone)
                    }
                },
                onVerifyDeliveryPin = { staff, pin -> viewModel.verifyStaffPin(staff, pin) },
                onDeliveryUnlocked = { staffId ->
                    scope.launch { portalStore.saveDeliveryBoySession(staffId) }
                },
                onSetupAdminPasscode = { passcode ->
                    if (viewModel.isAdmin) {
                        portalStore.setupAdminPasscode(passcode)
                    } else {
                        Result.failure(SecurityException("एडमिन खाते से लॉग इन करना आवश्यक है।"))
                    }
                },
                onVerifyAdminPasscode = { passcode ->
                    viewModel.isAdmin && portalStore.verifyAdminPasscode(passcode)
                },
                onAdminUnlocked = {
                    if (viewModel.isAdmin) {
                        scope.launch { portalStore.setPortalMode(PortalMode.ADMIN) }
                    }
                },
                onSignOut = handleSignOut
            )
        }
        PortalMode.CUSTOMER -> {
            CustomerHomeScreen(
                viewModel = viewModel,
                customerName = savedCustomer.name.ifBlank { displayName.ifBlank { "ग्राहक" } },
                customerPhone = savedCustomer.phone,
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                onSwitchRole = handleLockToChooser
            )
        }
        PortalMode.DELIVERY_BOY -> {
            DeliveryBoyPortalScreen(
                viewModel = viewModel,
                activeStaffId = activeStaffId,
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                onSwitchRole = handleLockToChooser
            )
        }
        PortalMode.ADMIN -> {
            if (viewModel.isAdmin) {
                AdminErpScaffold(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode,
                    languageCode = languageCode,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage,
                    onChangeAdminPasscode = { oldPass, newPass -> portalStore.changeAdminPasscode(oldPass, newPass) },
                    onLockAdmin = handleLockToChooser,
                    onSignOut = handleSignOut
                )
            } else {
                LaunchedEffect(uid) {
                    portalStore.setPortalMode(PortalMode.CHOOSER)
                }
            }
        }
    }
}

@Composable
private fun AdminErpScaffold(
    viewModel: ErpViewModel,
    isDarkMode: Boolean,
    languageCode: String,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onChangeAdminPasscode: suspend (String, String) -> Result<Unit>,
    onLockAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_DASHBOARD

    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val navigateTo: (String) -> Unit = { route ->
        if (route != currentRoute) {
            navController.navigate(route) {
                popUpTo(ROUTE_DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isWide) {
                    NavigationBar {
                        phoneDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(
                        header = {
                            Box(modifier = Modifier.padding(vertical = 12.dp)) {
                                DropletLogoBadge(size = 40.dp)
                            }
                        }
                    ) {
                        railDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    FeedbackBanner(
                        message = actionMessage,
                        error = actionError,
                        onDismiss = { viewModel.clearBanners() }
                    )
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                viewModel = viewModel,
                                isDarkMode = isDarkMode,
                                languageCode = languageCode,
                                isWideLayout = isWide,
                                onToggleTheme = onToggleTheme,
                                onToggleLanguage = onToggleLanguage,
                                onChangeAdminPasscode = onChangeAdminPasscode,
                                onLockAdmin = onLockAdmin,
                                onSignOut = onSignOut,
                                onNavigateToProducts = { navigateTo(ROUTE_PRODUCTS) },
                                onNavigateToOperations = { navigateTo(ROUTE_OPERATIONS) },
                                onNavigateToDelivery = { navigateTo(ROUTE_DELIVERY) },
                                onNavigateToPlant = { navigateTo(ROUTE_PLANT) },
                                onNavigateToAccounting = { navigateTo(ROUTE_ACCOUNTING) },
                                onNavigateToAi = { navigateTo(ROUTE_AI) }
                            )
                        }
                        composable(ROUTE_PRODUCTS) {
                            ProductsScreen(viewModel = viewModel)
                        }
                        composable(ROUTE_OPERATIONS) {
                            CustomersOrdersScreen(viewModel = viewModel)
                        }
                        composable(ROUTE_DELIVERY) {
                            DeliveryScreen(viewModel = viewModel)
                        }
                        composable(ROUTE_PLANT) {
                            PlantScreen(
                                viewModel = viewModel,
                                onOpenProducts = { navigateTo(ROUTE_PRODUCTS) }
                            )
                        }
                        composable(ROUTE_ACCOUNTING) {
                            AccountingScreen(viewModel = viewModel)
                        }
                        composable(ROUTE_AI) {
                            AiManagerScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
