package com.example.ui.screens.admin

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CatalogRepository
import com.example.data.EngagementRepository
import com.example.data.OrderRepository
import com.example.data.RoleSessionRepository
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongError
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongOrangeContainer
import com.example.ui.theme.RongWhite
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.firestore.FirebaseFirestore

private data class AdminTabItem(
    val label: String,
    val icon: ImageVector
)

private val adminTabs = listOf(
    AdminTabItem("Orders & KPI", Icons.Rounded.Analytics),
    AdminTabItem("Catalog", Icons.Rounded.Inventory),
    AdminTabItem("Team & Help", Icons.Rounded.Groups),
    AdminTabItem("Security", Icons.Rounded.Security)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardShell(
    currentUserId: String,
    displayName: String,
    isOwnerAdmin: Boolean,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(
                    catalogRepository = CatalogRepository(db),
                    orderRepository = OrderRepository(db),
                    roleSessionRepository = RoleSessionRepository(db),
                    engagementRepository = EngagementRepository(db),
                    currentUserId = currentUserId,
                    isOwnerAdmin = isOwnerAdmin
                )
            }
        }
    )

    val isSessionRevoked by viewModel.isSessionRevoked.collectAsStateWithLifecycle()
    LaunchedEffect(isSessionRevoked) {
        if (isSessionRevoked) {
            onSignOut()
        }
    }

    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val allBrands by viewModel.allBrands.collectAsStateWithLifecycle()
    val allInventory by viewModel.allInventory.collectAsStateWithLifecycle()
    val promotions by viewModel.promotions.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val allDeliveryStaff by viewModel.allDeliveryStaff.collectAsStateWithLifecycle()
    val allAdmins by viewModel.allAdmins.collectAsStateWithLifecycle()
    val adminSessions by viewModel.adminSessions.collectAsStateWithLifecycle()
    val safetyLocations by viewModel.deliverySafetyLocations.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = RongWhite,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(
                                    text = if (isOwnerAdmin) "Rong Kart Owner" else "Rong Kart Admin",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = RongInk
                                )
                                Text(
                                    text = displayName.ifBlank { "Administrator" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RongInkMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOwnerAdmin) RongOrangeContainer else RongBlueContainer
                            ) {
                                Text(
                                    text = if (isOwnerAdmin) "OWNER" else "ADMIN",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOwnerAdmin) RongOrangeAccent else RongBluePrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("admin_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out",
                                tint = RongError
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = RongWhite, tonalElevation = 4.dp) {
                        adminTabs.forEachIndexed { idx, tab ->
                            val badgeCount = when (idx) {
                                0 -> analytics.pendingOrders
                                2 -> analytics.openTicketsCount
                                3 -> analytics.openSafetyAlerts
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (badgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = RongOrangeAccent, contentColor = RongWhite) {
                                                    Text(badgeCount.toString())
                                                }
                                            }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RongBluePrimary,
                                    selectedTextColor = RongBluePrimary,
                                    indicatorColor = RongBlueContainer,
                                    unselectedIconColor = RongInkMuted,
                                    unselectedTextColor = RongInkMuted
                                ),
                                modifier = Modifier.testTag("admin_nav_$idx")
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
                if (useRail) {
                    NavigationRail(containerColor = RongWhite) {
                        adminTabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RongBluePrimary,
                                    selectedTextColor = RongBluePrimary,
                                    indicatorColor = RongBlueContainer,
                                    unselectedIconColor = RongInkMuted,
                                    unselectedTextColor = RongInkMuted
                                )
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> AdminAnalyticsAndOrdersTab(
                        analytics = analytics,
                        orders = allOrders,
                        deliveryStaff = allDeliveryStaff,
                        appSettings = appSettings,
                        isBusy = isBusy,
                        onUpdateOrderStatus = viewModel::updateOrderStatus,
                        onProcessRefund = viewModel::processRefund,
                        onAssignStaff = viewModel::assignDeliveryStaff,
                        onSaveAppSettings = viewModel::updateAppSettings,
                        modifier = Modifier.weight(1f)
                    )

                    1 -> AdminCatalogTab(
                        products = allProducts,
                        categories = allCategories,
                        brands = allBrands,
                        inventory = allInventory,
                        promotions = promotions,
                        isBusy = isBusy,
                        onSyncStarterCatalog = viewModel::syncStarterCatalog,
                        onUpsertProduct = viewModel::upsertProduct,
                        onDeleteProduct = viewModel::deleteProduct,
                        onUpdateStock = viewModel::updateStock,
                        onUpsertCategory = viewModel::upsertCategory,
                        onDeleteCategory = viewModel::deleteCategory,
                        onUpsertBrand = viewModel::upsertBrand,
                        onDeleteBrand = viewModel::deleteBrand,
                        onUpsertPromotion = viewModel::upsertPromotion,
                        modifier = Modifier.weight(1f)
                    )

                    2 -> AdminTeamAndSafetyTab(
                        isOwnerAdmin = isOwnerAdmin,
                        customers = allCustomers,
                        deliveryStaff = allDeliveryStaff,
                        admins = allAdmins,
                        supportTickets = supportTickets,
                        isBusy = isBusy,
                        onRegisterStaff = viewModel::registerDeliveryStaff,
                        onGrantAdmin = viewModel::grantAdminAccess,
                        onSetAdminActive = viewModel::setAdminActive,
                        onRespondToTicket = viewModel::respondToSupportTicket,
                        modifier = Modifier.weight(1f)
                    )

                    3 -> AdminSafetyAndSecurityTab(
                        isOwnerAdmin = isOwnerAdmin,
                        currentSessionId = viewModel.localSessionId,
                        adminName = displayName.ifBlank { "Owner Admin" },
                        safetyLocations = safetyLocations,
                        adminSessions = adminSessions,
                        isBusy = isBusy,
                        onReportSafetyLocation = viewModel::reportSafetyLocation,
                        onResolveSafetyLocation = viewModel::resolveSafetyLocation,
                        onRevokeSession = viewModel::revokeAdminSession,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
