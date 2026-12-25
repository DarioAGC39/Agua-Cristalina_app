package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.AguaCristalinaRepository
import com.example.data.BusinessRepository
import com.example.data.CompanyPricing
import com.example.data.DriverAccessoryPricing
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.ui.AdminBossesScreen
import com.example.ui.AdminContractsScreen
import com.example.ui.AdminDriversScreen
import com.example.ui.AdminOfficeSalesScreen
import com.example.ui.AdminOrdersOverviewScreen
import com.example.ui.AdminPricingScreen
import com.example.ui.AuthScreen
import com.example.ui.BossDashboardScreen
import com.example.ui.ClientOnboardingScreen
import com.example.ui.ClientOrderScreen
import com.example.ui.ClientOrdersHistoryScreen
import com.example.ui.DriverChangePasswordScreen
import com.example.ui.DriverCredentialLoginScreen
import com.example.ui.DriverEarningsScreen
import com.example.ui.DriverOrdersScreen
import com.example.ui.DriverProfileOnboardingScreen
import com.example.ui.DriverSalesScreen
import com.example.ui.ProfileSettingsSheet
import com.example.ui.UpdateAvailableDialog
import com.example.ui.theme.AguaCristalinaTheme
import com.example.util.AguaNotificationHelper
import com.example.util.AppUpdateInfo
import com.example.util.UpdateCheckResult
import com.example.util.checkGitHubForUpdate
import com.example.util.openUpdateDownload
import com.example.viewmodel.AguaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AguaCristalinaTheme {
                AguaCristalinaRoot()
            }
        }
    }
}

private enum class ClientTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    ORDER("Pedir", Icons.Filled.WaterDrop, Icons.Outlined.WaterDrop),
    MY_ORDERS("Mis pedidos", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
}

private enum class DriverTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    ORDERS("Pedidos", Icons.Filled.DeliveryDining, Icons.Outlined.DeliveryDining),
    SALES("Ventas", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale),
    EARNINGS("Ganancias", Icons.Filled.Analytics, Icons.Outlined.Analytics),
}

private enum class AdminTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    OFFICE("Oficina", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    BOSSES("Jefes", Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium),
    PRICING("Precios", Icons.Filled.PriceChange, Icons.Outlined.PriceChange),
    ORDERS("Pedidos", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
}

private enum class BossTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    SUMMARY("Reportes", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    DRIVERS("Domiciliarios", Icons.Filled.Group, Icons.Outlined.Group),
    CONTRACTS("Contratos", Icons.Filled.Business, Icons.Outlined.Business),
}

@Composable
private fun AguaCristalinaRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    // Schedule friendly rotating reminders (Duolingo-style) & check GitHub Releases once per launch
    LaunchedEffect(Unit) {
        AguaNotificationHelper.scheduleDailyFriendlyReminders(context)
        when (val result = checkGitHubForUpdate()) {
            is UpdateCheckResult.UpdateAvailable -> availableUpdate = result.info
            else -> Unit
        }
    }

    val manualCheck: () -> Unit = {
        if (!isCheckingUpdates) {
            isCheckingUpdates = true
            updateStatusMessage = null
            scope.launch {
                try {
                    when (val result = checkGitHubForUpdate()) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            availableUpdate = result.info
                            updateStatusMessage = "Nueva versión disponible: ${result.info.latestVersion}"
                        }
                        UpdateCheckResult.UpToDate -> {
                            updateStatusMessage = "Tienes la versión más reciente."
                        }
                        UpdateCheckResult.NoReleasesYet -> {
                            updateStatusMessage = "Aún no hay versiones publicadas en GitHub Releases."
                        }
                        is UpdateCheckResult.Failed -> {
                            updateStatusMessage = result.message
                        }
                    }
                } finally {
                    isCheckingUpdates = false
                }
            }
        }
    }

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedApp(
                currentUserId = user.uid,
                googleDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Usuario",
                googleEmail = user.email.orEmpty(),
                isCheckingUpdates = isCheckingUpdates,
                updateStatusMessage = updateStatusMessage,
                onCheckForUpdates = manualCheck,
            )
        }
    }

    availableUpdate?.let { info ->
        UpdateAvailableDialog(
            updateInfo = info,
            onUpdateNow = {
                availableUpdate = null
                openUpdateDownload(context, info.targetUrl)
            },
            onDismiss = { availableUpdate = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    googleDisplayName: String,
    googleEmail: String,
    isCheckingUpdates: Boolean,
    updateStatusMessage: String?,
    onCheckForUpdates: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: AguaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                // Keep offline cache lightweight (10 MB) to reduce network reads on Firebase free tier
                runCatching {
                    db.firestoreSettings = firestoreSettings {
                        setLocalCacheSettings(
                            persistentCacheSettings {
                                setSizeBytes(10L * 1024L * 1024L)
                            }
                        )
                    }
                }
                AguaViewModel(
                    repository = AguaCristalinaRepository(db),
                    businessRepository = BusinessRepository(db),
                    currentUserId = currentUserId,
                    googleDisplayName = googleDisplayName,
                    googleEmail = googleEmail,
                )
            }
        },
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val authorizedDriverState by viewModel.authorizedDriverState.collectAsStateWithLifecycle()
    val isAuthorizedDriver by viewModel.isAuthorizedDriver.collectAsStateWithLifecycle()
    val authorizedBossState by viewModel.authorizedBossState.collectAsStateWithLifecycle()
    val isAuthorizedBoss by viewModel.isAuthorizedBoss.collectAsStateWithLifecycle()
    val driverSessionUnlocked by viewModel.driverSessionUnlocked.collectAsStateWithLifecycle()
    val adminWorkspaceMode by viewModel.adminWorkspaceMode.collectAsStateWithLifecycle()
    val companyPricingState by viewModel.companyPricingState.collectAsStateWithLifecycle()
    val selectedDayKey by viewModel.selectedDayKey.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val pState = profileState
    val authRoleLoading = !viewModel.isAdminAccount &&
        (authorizedDriverState is UiState.Loading || authorizedBossState is UiState.Loading)

    when {
        pState is UiState.Loading || authRoleLoading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        pState is UiState.Error -> Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = pState.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        pState is UiState.Success -> {
            val profile = pState.data
            val driverAuth = (authorizedDriverState as? UiState.Success)?.data
            val accountRole = when {
                viewModel.isAdminAccount -> UserRole.ADMIN
                isAuthorizedBoss -> UserRole.BOSS
                isAuthorizedDriver -> UserRole.DRIVER
                else -> UserRole.CLIENT
            }

            // Detect PENDING -> EN_ROUTE transitions so client receives real notification when accepted
            if (accountRole == UserRole.CLIENT) {
                val clientOrdersUi by viewModel.customerOrdersState.collectAsStateWithLifecycle()
                val seenStatuses = remember { mutableMapOf<String, OrderStatus>() }
                LaunchedEffect(clientOrdersUi) {
                    val orders = (clientOrdersUi as? UiState.Success)?.data ?: return@LaunchedEffect
                    for (order in orders) {
                        val previous = seenStatuses[order.id]
                        if (previous == OrderStatus.PENDING && order.parsedStatus == OrderStatus.EN_ROUTE) {
                            AguaNotificationHelper.notifyOrderAccepted(context, order)
                        }
                        seenStatuses[order.id] = order.parsedStatus
                    }
                }
            }

            when {
                // Step 1: Authorized driver with configured password must unlock with username + password
                accountRole == UserRole.DRIVER && driverAuth != null &&
                    driverAuth.hasPasswordConfigured && !driverSessionUnlocked -> {
                    DriverCredentialLoginScreen(
                        expectedUsername = driverAuth.username,
                        googleEmail = googleEmail,
                        onSubmitCredentials = { user, pass ->
                            viewModel.unlockDriverWithCredentials(user, pass)
                        },
                        onSignOut = { signOut(credentialManager, scope) },
                    )
                }
                // Step 2: First login forces password change
                accountRole == UserRole.DRIVER && driverAuth != null && driverAuth.mustChangePassword -> {
                    DriverChangePasswordScreen(
                        username = driverAuth.username,
                        isBusy = isBusy,
                        onChangePassword = { newPass ->
                            viewModel.changeDriverPassword(newPass)
                        },
                        onSignOut = { signOut(credentialManager, scope) },
                    )
                }
                // Step 3: Prompt driver to register full name & phone/WhatsApp visible to clients
                accountRole == UserRole.DRIVER && driverAuth != null && driverAuth.needsProfileCompletion -> {
                    DriverProfileOnboardingScreen(
                        initialName = driverAuth.displayName.ifBlank { googleDisplayName },
                        initialPhone = driverAuth.phone,
                        isBusy = isBusy,
                        onSaveProfile = { fullName, phone ->
                            viewModel.completeDriverProfile(fullName, phone)
                        },
                    )
                }
                // Clients complete onboarding once
                profile == null && accountRole == UserRole.CLIENT -> {
                    ClientOnboardingScreen(
                        displayName = googleDisplayName,
                        email = googleEmail,
                        isBusy = isBusy,
                        onCreateClientAccount = { fullName, phone, address ->
                            viewModel.saveInitialClientProfile(fullName, phone, address)
                        },
                    )
                }
                else -> {
                val activeWorkspace = if (viewModel.isAdminAccount) adminWorkspaceMode else accountRole
                val companyPricing = (companyPricingState as? UiState.Success)?.data ?: CompanyPricing()

                var clientTab by rememberSaveable { mutableStateOf(ClientTab.ORDER) }
                var driverTab by rememberSaveable { mutableStateOf(DriverTab.ORDERS) }
                var adminTab by rememberSaveable { mutableStateOf(AdminTab.OFFICE) }
                var bossTab by rememberSaveable { mutableStateOf(BossTab.SUMMARY) }
                var showProfileSheet by remember { mutableStateOf(false) }

                BackHandler(
                    enabled = (activeWorkspace == UserRole.CLIENT && clientTab != ClientTab.ORDER) ||
                        (activeWorkspace == UserRole.DRIVER && driverTab != DriverTab.ORDERS) ||
                        (activeWorkspace == UserRole.ADMIN && adminTab != AdminTab.OFFICE) ||
                        (activeWorkspace == UserRole.BOSS && bossTab != BossTab.SUMMARY),
                ) {
                    when (activeWorkspace) {
                        UserRole.CLIENT -> clientTab = ClientTab.ORDER
                        UserRole.DRIVER -> driverTab = DriverTab.ORDERS
                        UserRole.ADMIN -> adminTab = AdminTab.OFFICE
                        UserRole.BOSS -> bossTab = BossTab.SUMMARY
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                ),
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = when (activeWorkspace) {
                                                UserRole.ADMIN -> Icons.Filled.AdminPanelSettings
                                                UserRole.BOSS -> Icons.Filled.WorkspacePremium
                                                else -> Icons.Filled.WaterDrop
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Agua Cristalina",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                    }
                                },
                                actions = {
                                    if (viewModel.isAdminAccount) {
                                        Surface(
                                            onClick = {
                                                val next = when (adminWorkspaceMode) {
                                                    UserRole.ADMIN -> UserRole.BOSS
                                                    UserRole.BOSS -> UserRole.DRIVER
                                                    UserRole.DRIVER -> UserRole.CLIENT
                                                    UserRole.CLIENT -> UserRole.ADMIN
                                                }
                                                viewModel.setAdminWorkspaceMode(next)
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                            modifier = Modifier.testTag("admin_mode_switch_chip"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.SwapHoriz,
                                                    contentDescription = "Cambiar vista de administrador",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = adminWorkspaceMode.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        ) {
                                            Text(
                                                text = accountRole.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showProfileSheet = true },
                                        modifier = Modifier.testTag("profile_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = "Perfil de cuenta",
                                        )
                                    }
                                },
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                    when (activeWorkspace) {
                                        UserRole.CLIENT -> ClientTab.entries.forEach { tab ->
                                            val selected = clientTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { clientTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("nav_client_${tab.name.lowercase()}"),
                                            )
                                        }
                                        UserRole.DRIVER -> DriverTab.entries.forEach { tab ->
                                            val selected = driverTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { driverTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("nav_driver_${tab.name.lowercase()}"),
                                            )
                                        }
                                        UserRole.ADMIN -> AdminTab.entries.forEach { tab ->
                                            val selected = adminTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { adminTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag("nav_admin_${tab.name.lowercase()}"),
                                            )
                                        }
                                        UserRole.BOSS -> BossTab.entries.forEach { tab ->
                                            val selected = bossTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { bossTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag("nav_boss_${tab.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets(0, 0, 0, 0),
                                    modifier = Modifier.fillMaxHeight(),
                                ) {
                                    when (activeWorkspace) {
                                        UserRole.CLIENT -> ClientTab.entries.forEach { tab ->
                                            val selected = clientTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { clientTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                        UserRole.DRIVER -> DriverTab.entries.forEach { tab ->
                                            val selected = driverTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { driverTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                        UserRole.ADMIN -> AdminTab.entries.forEach { tab ->
                                            val selected = adminTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { adminTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                        UserRole.BOSS -> BossTab.entries.forEach { tab ->
                                            val selected = bossTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { bossTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                val contentModifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp)

                                when (activeWorkspace) {
                                    UserRole.CLIENT -> when (clientTab) {
                                        ClientTab.ORDER -> ClientOrderScreen(
                                            profile = profile,
                                            googleName = googleDisplayName,
                                            pricing = companyPricing,
                                            isBusy = isBusy,
                                            onPlaceOrder = { name, address, phone, notes, lat, lng, qty, onSuccess ->
                                                viewModel.placeClientOrder(
                                                    name, address, phone, notes, lat, lng, qty,
                                                ) {
                                                    onSuccess()
                                                    clientTab = ClientTab.MY_ORDERS
                                                }
                                            },
                                            modifier = contentModifier,
                                        )
                                        ClientTab.MY_ORDERS -> {
                                            val customerOrdersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
                                            ClientOrdersHistoryScreen(
                                                ordersState = customerOrdersState,
                                                onCancelOrder = viewModel::cancelOrder,
                                                onGoToOrder = { clientTab = ClientTab.ORDER },
                                                modifier = contentModifier,
                                            )
                                        }
                                    }
                                    UserRole.DRIVER -> {
                                        val driverOrdersState by viewModel.driverOrdersState.collectAsStateWithLifecycle()
                                        val accessoryPricingState by viewModel.accessoryPricingState.collectAsStateWithLifecycle()
                                        val accessoryPricing = (accessoryPricingState as? UiState.Success)?.data
                                            ?: DriverAccessoryPricing(userId = currentUserId)
                                        when (driverTab) {
                                            DriverTab.ORDERS -> {
                                                val pendingOrdersState by viewModel.pendingOrdersState.collectAsStateWithLifecycle()
                                                val contractsState by viewModel.contractCompaniesState.collectAsStateWithLifecycle()
                                                val contractCompanies = (contractsState as? UiState.Success)?.data.orEmpty()
                                                DriverOrdersScreen(
                                                    pendingOrdersState = pendingOrdersState,
                                                    driverOrdersState = driverOrdersState,
                                                    companyPricing = companyPricing,
                                                    accessoryPricing = accessoryPricing,
                                                    contractCompanies = contractCompanies,
                                                    isBusy = isBusy,
                                                    onClaimOrder = viewModel::claimOrder,
                                                    onClaimOrders = viewModel::claimOrders,
                                                    onDeliverOrder = viewModel::deliverOrder,
                                                    onCancelOrder = viewModel::cancelOrder,
                                                    onDeleteCancelledManual = viewModel::deleteCancelledManualOrder,
                                                    onLogManualOrder = viewModel::logManualOrder,
                                                    onLogContractDelivery = viewModel::logContractDelivery,
                                                    modifier = contentModifier,
                                                )
                                            }
                                            DriverTab.SALES -> {
                                                val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
                                                DriverSalesScreen(
                                                    dayKey = selectedDayKey,
                                                    summary = dailySummary,
                                                    companyPricing = companyPricing,
                                                    accessoryPricing = accessoryPricing,
                                                    driverOrdersState = driverOrdersState,
                                                    onPrevDay = { viewModel.shiftSelectedDay(-1) },
                                                    onNextDay = { viewModel.shiftSelectedDay(1) },
                                                    onSelectToday = viewModel::selectToday,
                                                    modifier = contentModifier,
                                                )
                                            }
                                            DriverTab.EARNINGS -> {
                                                val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
                                                val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
                                                DriverEarningsScreen(
                                                    dayKey = selectedDayKey,
                                                    summary = dailySummary,
                                                    companyPricing = companyPricing,
                                                    accessoryPricing = accessoryPricing,
                                                    expensesState = expensesState,
                                                    isBusy = isBusy,
                                                    onPrevDay = { viewModel.shiftSelectedDay(-1) },
                                                    onNextDay = { viewModel.shiftSelectedDay(1) },
                                                    onSelectToday = viewModel::selectToday,
                                                    onSaveAccessoryPricing = viewModel::saveAccessoryPricing,
                                                    onAddExpense = viewModel::addExpense,
                                                    onDeleteExpense = viewModel::deleteExpense,
                                                    modifier = contentModifier,
                                                )
                                            }
                                        }
                                    }
                                    UserRole.ADMIN -> when (adminTab) {
                                        AdminTab.OFFICE -> {
                                            val officeSalesState by viewModel.officeSalesState.collectAsStateWithLifecycle()
                                            AdminOfficeSalesScreen(
                                                dayKey = selectedDayKey,
                                                pricing = companyPricing,
                                                officeSalesState = officeSalesState,
                                                isBusy = isBusy,
                                                onPrevDay = { viewModel.shiftSelectedDay(-1) },
                                                onNextDay = { viewModel.shiftSelectedDay(1) },
                                                onSelectToday = viewModel::selectToday,
                                                onCreateSale = viewModel::createOfficeSale,
                                                onDeleteSale = viewModel::deleteOfficeSale,
                                                modifier = contentModifier,
                                            )
                                        }
                                        AdminTab.BOSSES -> {
                                            val bossesState by viewModel.authorizedBossesState.collectAsStateWithLifecycle()
                                            AdminBossesScreen(
                                                bossesState = bossesState,
                                                isBusy = isBusy,
                                                onSaveBoss = viewModel::saveAuthorizedBoss,
                                                onDeleteBoss = viewModel::deleteAuthorizedBoss,
                                                modifier = contentModifier,
                                            )
                                        }
                                        AdminTab.PRICING -> AdminPricingScreen(
                                            current = companyPricing,
                                            isBusy = isBusy,
                                            onSavePricing = { updated ->
                                                viewModel.saveCompanyPricing(updated)
                                            },
                                            modifier = contentModifier,
                                        )
                                        AdminTab.ORDERS -> {
                                            val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
                                            AdminOrdersOverviewScreen(
                                                ordersState = adminOrdersState,
                                                dayKey = selectedDayKey,
                                                onPrevDay = { viewModel.shiftSelectedDay(-1) },
                                                onNextDay = { viewModel.shiftSelectedDay(1) },
                                                onSelectToday = viewModel::selectToday,
                                                modifier = contentModifier,
                                            )
                                        }
                                    }
                                    UserRole.BOSS -> when (bossTab) {
                                        BossTab.SUMMARY -> {
                                            val reportPeriod by viewModel.bossReportPeriod.collectAsStateWithLifecycle()
                                            val reportState by viewModel.bossReportState.collectAsStateWithLifecycle()
                                            val driversState by viewModel.authorizedDriversState.collectAsStateWithLifecycle()
                                            BossDashboardScreen(
                                                selectedPeriod = reportPeriod,
                                                reportState = reportState,
                                                driversState = driversState,
                                                pricing = companyPricing,
                                                onSelectPeriod = { period ->
                                                    viewModel.selectBossReportPeriod(period, forceRefresh = false)
                                                },
                                                onRefresh = {
                                                    viewModel.loadBossReport(reportPeriod, forceRefresh = true)
                                                },
                                                onExportMessage = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                },
                                                modifier = contentModifier,
                                            )
                                        }
                                        BossTab.DRIVERS -> {
                                            val driversState by viewModel.authorizedDriversState.collectAsStateWithLifecycle()
                                            AdminDriversScreen(
                                                driversState = driversState,
                                                isBusy = isBusy,
                                                onSaveDriver = viewModel::saveAuthorizedDriver,
                                                onToggleActive = viewModel::toggleDriverActive,
                                                onDeleteDriver = viewModel::deleteAuthorizedDriver,
                                                modifier = contentModifier,
                                            )
                                        }
                                        BossTab.CONTRACTS -> {
                                            val contractsState by viewModel.contractCompaniesState.collectAsStateWithLifecycle()
                                            AdminContractsScreen(
                                                contractsState = contractsState,
                                                isBusy = isBusy,
                                                onSaveContract = viewModel::saveContractCompany,
                                                onDeleteContract = viewModel::deleteContractCompany,
                                                modifier = contentModifier,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showProfileSheet) {
                    ProfileSettingsSheet(
                        profile = profile,
                        googleName = googleDisplayName,
                        googleEmail = googleEmail,
                        accountRole = accountRole,
                        isCheckingUpdates = isCheckingUpdates,
                        updateStatusMessage = updateStatusMessage,
                        onCheckForUpdates = onCheckForUpdates,
                        onDismiss = { showProfileSheet = false },
                        onSave = { name, phone, address ->
                            viewModel.updateProfile(name, phone, address)
                        },
                        onSignOut = {
                            signOut(credentialManager, scope)
                        },
                    )
                }
                }
            }
        }
    }
}
