package com.example.ui.screens.staff

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.model.DeliveryLocationSafety
import com.example.core.model.DeliveryStaffRecord
import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.core.model.SafetyRiskLevel
import com.example.core.model.StaffAssignmentStatus
import com.example.data.CatalogRepository
import com.example.data.EngagementRepository
import com.example.data.OrderRepository
import com.example.data.RoleSessionRepository
import com.example.ui.components.formatCurrency
import com.example.ui.screens.OrderStatusChip
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongError
import com.example.ui.theme.RongErrorContainer
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongInkSecondary
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongOrangeContainer
import com.example.ui.theme.RongSuccess
import com.example.ui.theme.RongSuccessContainer
import com.example.ui.theme.RongWhite
import com.example.ui.viewmodel.DeliveryStaffViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

private data class StaffTabItem(val label: String, val icon: ImageVector)

private val staffTabs = listOf(
    StaffTabItem("Tasks", Icons.Rounded.LocalShipping),
    StaffTabItem("Live GPS", Icons.Rounded.GpsFixed),
    StaffTabItem("Safety", Icons.Rounded.Security),
    StaffTabItem("History", Icons.Rounded.History)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryStaffShell(
    currentUserId: String,
    displayName: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: DeliveryStaffViewModel = viewModel(
        key = "staff_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                DeliveryStaffViewModel(
                    orderRepository = OrderRepository(db),
                    roleSessionRepository = RoleSessionRepository(db),
                    engagementRepository = EngagementRepository(db),
                    catalogRepository = CatalogRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val assignedOrders by viewModel.assignedOrders.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val deliveredCount by viewModel.deliveredCount.collectAsStateWithLifecycle()
    val totalEarnings by viewModel.totalEarnings.collectAsStateWithLifecycle()
    val staffProfile by viewModel.staffProfile.collectAsStateWithLifecycle()
    val safetyLocations by viewModel.deliverySafetyLocations.collectAsStateWithLifecycle()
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

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
    }

    var liveSharingOrderId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastGpsCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val activeSharingOrder = assignedOrders.firstOrNull {
        it.id == liveSharingOrderId &&
            it.resolvedStatus != OrderStatus.DELIVERED &&
            it.resolvedStatus != OrderStatus.CANCELLED &&
            it.resolvedStatus != OrderStatus.REJECTED
    }

    @SuppressLint("MissingPermission")
    DisposableEffect(hasLocationPermission, activeSharingOrder?.id) {
        val orderId = activeSharingOrder?.id
        if (!hasLocationPermission || orderId == null) {
            onDispose { }
        } else {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 15000L)
                .setMinUpdateIntervalMillis(8000L)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    lastGpsCoords = loc.latitude to loc.longitude
                    viewModel.updateLiveLocation(orderId, loc.latitude, loc.longitude, true)
                }
            }
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    lastGpsCoords = loc.latitude to loc.longitude
                    viewModel.updateLiveLocation(orderId, loc.latitude, loc.longitude, true)
                }
            }
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            onDispose {
                fusedClient.removeLocationUpdates(callback)
            }
        }
    }

    val activeTasks = assignedOrders.filter {
        it.resolvedStatus != OrderStatus.DELIVERED &&
            it.resolvedStatus != OrderStatus.CANCELLED &&
            it.resolvedStatus != OrderStatus.REJECTED
    }
    val completedTasks = assignedOrders.filter {
        it.resolvedStatus == OrderStatus.DELIVERED ||
            it.resolvedStatus == OrderStatus.CANCELLED ||
            it.resolvedStatus == OrderStatus.REJECTED
    }

    var unsafeReportTarget by remember { mutableStateOf<Order?>(null) }
    var problemReportTarget by remember { mutableStateOf<Order?>(null) }
    var showGenericSafetyDialog by remember { mutableStateOf(false) }

    if (unsafeReportTarget != null || showGenericSafetyDialog) {
        val targetOrder = unsafeReportTarget
        UnsafeLocationReportDialog(
            initialArea = targetOrder?.shippingCity ?: "",
            initialAddress = targetOrder?.shippingAddress ?: "",
            onDismiss = {
                unsafeReportTarget = null
                showGenericSafetyDialog = false
            },
            onSubmit = { area, addr, risk, reason ->
                viewModel.reportUnsafeLocation(targetOrder, area, addr, risk, reason)
                unsafeReportTarget = null
                showGenericSafetyDialog = false
            }
        )
    }

    problemReportTarget?.let { targetOrder ->
        DeliveryProblemReportDialog(
            orderNumber = targetOrder.orderNumber,
            initialNote = targetOrder.deliveryProblemNote.orEmpty(),
            onDismiss = { problemReportTarget = null },
            onSubmit = { note ->
                viewModel.reportDeliveryProblem(targetOrder.id, note)
                problemReportTarget = null
            }
        )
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
                                    text = "Rong Kart Courier",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = RongInk
                                )
                                Text(
                                    text = staffProfile?.displayName?.ifBlank { displayName } ?: displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RongInkMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(50), color = RongOrangeContainer) {
                                Text(
                                    text = "DELIVERY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RongOrangeAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("staff_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = RongError)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = RongWhite, tonalElevation = 4.dp) {
                        staffTabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 0 && activeTasks.isNotEmpty()) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = RongOrangeAccent, contentColor = RongWhite) {
                                                    Text(activeTasks.size.toString())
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
                                )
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
                        staffTabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> StaffTasksTab(
                            tasks = activeTasks,
                            defaultCourierPayout = appSettings.defaultCourierPayout,
                            isBusy = isBusy,
                            onAccept = { viewModel.respondToTask(it, true) },
                            onReject = { viewModel.respondToTask(it, false) },
                            onMarkOutForDelivery = {
                                viewModel.updateDeliveryStatus(it, OrderStatus.OUT_FOR_DELIVERY, "Courier is out for delivery")
                            },
                            onMarkDelivered = {
                                if (liveSharingOrderId == it.id) liveSharingOrderId = null
                                viewModel.updateDeliveryStatus(it, OrderStatus.DELIVERED, "Delivered to customer doorstep")
                            },
                            onNavigate = { order ->
                                val query = Uri.encode("${order.shippingAddress}, ${order.shippingCity}")
                                val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$query"))
                                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))
                                runCatching { context.startActivity(navIntent) }
                                    .onFailure { runCatching { context.startActivity(fallbackIntent) } }
                            },
                            onReportUnsafe = { unsafeReportTarget = it },
                            onReportProblem = { problemReportTarget = it }
                        )

                        1 -> StaffLiveGpsTab(
                            activeTasks = activeTasks,
                            hasLocationPermission = hasLocationPermission,
                            sharingOrderId = liveSharingOrderId,
                            lastGpsCoords = lastGpsCoords,
                            onRequestPermission = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            onToggleSharing = { order, enable ->
                                if (enable) {
                                    if (!hasLocationPermission) {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else {
                                        liveSharingOrderId = order.id
                                        viewModel.updateLiveLocation(
                                            order.id,
                                            lastGpsCoords?.first,
                                            lastGpsCoords?.second,
                                            true
                                        )
                                    }
                                } else {
                                    if (liveSharingOrderId == order.id) liveSharingOrderId = null
                                    viewModel.updateLiveLocation(order.id, null, null, false)
                                }
                            }
                        )

                        2 -> StaffSafetyAlertsTab(
                            locations = safetyLocations,
                            onReportNew = { showGenericSafetyDialog = true }
                        )

                        3 -> StaffHistoryAndProfileTab(
                            staffProfile = staffProfile,
                            completedOrders = completedTasks,
                            deliveredCount = deliveredCount,
                            totalEarnings = totalEarnings,
                            perDeliveryPayout = appSettings.defaultCourierPayout,
                            isBusy = isBusy,
                            onSaveAvailability = viewModel::updateAvailability
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffTasksTab(
    tasks: List<Order>,
    defaultCourierPayout: Double,
    isBusy: Boolean,
    onAccept: (Order) -> Unit,
    onReject: (Order) -> Unit,
    onMarkOutForDelivery: (Order) -> Unit,
    onMarkDelivered: (Order) -> Unit,
    onNavigate: (Order) -> Unit,
    onReportUnsafe: (Order) -> Unit,
    onReportProblem: (Order) -> Unit
) {
    if (tasks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = RongBluePrimary, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text("No active deliveries assigned", style = MaterialTheme.typography.titleMedium)
                Text("New orders assigned by the store Owner Admin will appear here.", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RongWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (defaultCourierPayout > 0.0) {
            item(key = "payout_rate_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RongBlueContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active Courier Tasks (${tasks.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongBluePrimary
                        )
                        Text(
                            text = "Est. Payout ${formatCurrency(defaultCourierPayout)}/drop",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = RongOrangeAccent
                        )
                    }
                }
            }
        }

        items(tasks, key = { it.id }) { order ->
            val assignment = order.resolvedStaffAssignmentStatus
            val safetyBlocked = order.deliverySafetyFlagged && !order.safetyConfirmed
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, if (safetyBlocked) RongError else RongCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("staff_task_card_${order.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${order.orderNumber} • COD ${formatCurrency(order.totalAmount)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OrderStatusChip(order.resolvedStatus)
                    }
                    Text("Customer: ${order.shippingName} (${order.shippingPhone})", style = MaterialTheme.typography.bodyMedium, color = RongInk)
                    val postalSuffix = if (order.shippingPostalCode.isNotBlank()) " ${order.shippingPostalCode}" else ""
                    Text("Address: ${order.shippingAddress}, ${order.shippingCity}$postalSuffix", style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)

                    if (!order.deliveryProblemNote.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = RongOrangeContainer, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Reported Delay / Issue: ${order.deliveryProblemNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RongOrangeAccent,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (safetyBlocked) {
                        Surface(shape = RoundedCornerShape(10.dp), color = RongErrorContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RongError, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Safety Gate Active: Discuss with Admin & wait for safety confirmation before delivering.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RongError
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = RongCardBorder)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(order) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("staff_navigate_button_${order.id}")
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Navigate")
                        }
                        OutlinedButton(
                            onClick = { onReportUnsafe(order) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("staff_flag_unsafe_button_${order.id}")
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RongOrangeAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Flag Unsafe", color = RongOrangeAccent)
                        }
                    }

                    OutlinedButton(
                        onClick = { onReportProblem(order) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("staff_report_problem_button_${order.id}")
                    ) {
                        Text("Report Delivery Problem / Delay", color = RongInkSecondary)
                    }

                    if (assignment == StaffAssignmentStatus.ASSIGNED) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAccept(order) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("staff_accept_task_button_${order.id}")
                            ) { Text("Accept Task") }
                            OutlinedButton(
                                onClick = { onReject(order) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("staff_decline_task_button_${order.id}")
                            ) { Text("Decline", color = RongError) }
                        }
                    } else if (assignment == StaffAssignmentStatus.ACCEPTED) {
                        val readyForDispatch = order.resolvedStatus in listOf(
                            OrderStatus.ACCEPTED,
                            OrderStatus.PROCESSING,
                            OrderStatus.PACKED,
                            OrderStatus.SHIPPED
                        )
                        if (readyForDispatch) {
                            Button(
                                onClick = { onMarkOutForDelivery(order) },
                                enabled = !isBusy && !safetyBlocked,
                                colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("staff_start_delivery_button_${order.id}")
                            ) { Text("Start Delivery (Out for Delivery)") }
                        } else if (order.resolvedStatus == OrderStatus.OUT_FOR_DELIVERY) {
                            Button(
                                onClick = { onMarkDelivered(order) },
                                enabled = !isBusy && !safetyBlocked,
                                colors = ButtonDefaults.buttonColors(containerColor = RongSuccess),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("staff_mark_delivered_button_${order.id}")
                            ) {
                                val payoutSuffix = if (defaultCourierPayout > 0.0) {
                                    " (+${formatCurrency(defaultCourierPayout)})"
                                } else {
                                    ""
                                }
                                Text("Mark Delivered & Collect COD$payoutSuffix")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffLiveGpsTab(
    activeTasks: List<Order>,
    hasLocationPermission: Boolean,
    sharingOrderId: String?,
    lastGpsCoords: Pair<Double, Double>?,
    onRequestPermission: () -> Unit,
    onToggleSharing: (Order, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RongWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "gps_privacy_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RongBlueContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Live Location & Privacy Control", style = MaterialTheme.typography.titleMedium, color = RongBluePrimary)
                    Text(
                        "Location is shared ONLY while an order switch below is turned ON, and stops automatically when marked Delivered.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkSecondary
                    )
                    if (!hasLocationPermission) {
                        Button(onClick = onRequestPermission, colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)) {
                            Text("Grant GPS Permission")
                        }
                    } else if (lastGpsCoords != null) {
                        Text(
                            text = String.format(Locale.US, "Current GPS: %.5f, %.5f", lastGpsCoords.first, lastGpsCoords.second),
                            style = MaterialTheme.typography.labelMedium,
                            color = RongSuccess
                        )
                    }
                }
            }
        }

        items(activeTasks, key = { "gps_${it.id}" }) { order ->
            val isSharing = order.locationSharingEnabled || sharingOrderId == order.id
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${order.orderNumber} • ${order.shippingName}", style = MaterialTheme.typography.titleSmall)
                        Text("${order.shippingAddress}, ${order.shippingCity}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                    }
                    Switch(
                        checked = isSharing,
                        onCheckedChange = { checked -> onToggleSharing(order, checked) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffSafetyAlertsTab(
    locations: List<DeliveryLocationSafety>,
    onReportNew: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RongWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "report_btn") {
            Button(
                onClick = onReportNew,
                colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Report Unsafe / Inaccessible Area", fontWeight = FontWeight.Bold)
            }
        }
        items(locations, key = { it.id }) { loc ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = if (loc.adminConfirmed) RongSuccessContainer.copy(alpha = 0.25f) else RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${loc.areaName} (${loc.resolvedStatus.label})", style = MaterialTheme.typography.titleSmall)
                    Text(loc.address, style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                    Text("${loc.resolvedRiskLevel.label}: ${loc.reason}", style = MaterialTheme.typography.bodySmall, color = RongError)
                    if (loc.discussionNote.isNotBlank()) {
                        Text("Admin Note: ${loc.discussionNote}", style = MaterialTheme.typography.bodySmall, color = RongBluePrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffHistoryAndProfileTab(
    staffProfile: DeliveryStaffRecord?,
    completedOrders: List<Order>,
    deliveredCount: Int,
    totalEarnings: Double,
    perDeliveryPayout: Double,
    isBusy: Boolean,
    onSaveAvailability: (phone: String, vehicle: String, available: Boolean) -> Unit
) {
    var phone by remember(staffProfile?.phone) { mutableStateOf(staffProfile?.phone ?: "") }
    var vehicle by remember(staffProfile?.vehicleType) { mutableStateOf(staffProfile?.vehicleType ?: "Scooter") }
    var available by remember(staffProfile?.available) { mutableStateOf(staffProfile?.available ?: true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RongWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "earnings_summary") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RongBlueContainer),
                border = BorderStroke(1.dp, RongBluePrimary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth().testTag("staff_earnings_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Courier Earnings & Performance",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = RongBluePrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = RongWhite, modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Total Earned", style = MaterialTheme.typography.labelSmall, color = RongInkMuted)
                                Text(
                                    text = formatCurrency(totalEarnings),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = RongSuccess
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = RongWhite, modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Completed", style = MaterialTheme.typography.labelSmall, color = RongInkMuted)
                                Text(
                                    text = "$deliveredCount drops",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = RongBluePrimary
                                )
                            }
                        }
                    }
                    Text(
                        text = "Current Payout Rate: ${formatCurrency(perDeliveryPayout)} per completed delivery",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkSecondary
                    )
                }
            }
        }

        item(key = "staff_profile") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Courier Profile & Availability", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Available for new deliveries", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = available, onCheckedChange = { available = it })
                    }
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("Vehicle Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onSaveAvailability(phone, vehicle, available) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                        modifier = Modifier.height(48.dp).testTag("staff_update_profile_button")
                    ) { Text("Update Courier Status") }
                }
            }
        }

        item(key = "history_title") {
            Text("Delivery History (${completedOrders.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(completedOrders, key = { "hist_${it.id}" }) { order ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${order.orderNumber} • ${order.shippingName}", style = MaterialTheme.typography.titleSmall)
                        Text("${order.shippingAddress}, ${order.shippingCity}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                        if (order.resolvedStatus == OrderStatus.DELIVERED && order.deliveryEarnings > 0.0) {
                            Text(
                                text = "Courier Payout: +${formatCurrency(order.deliveryEarnings)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RongSuccess
                            )
                        }
                        if (!order.deliveryProblemNote.isNullOrBlank()) {
                            Text(
                                text = "Note: ${order.deliveryProblemNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RongOrangeAccent
                            )
                        }
                    }
                    OrderStatusChip(order.resolvedStatus)
                }
            }
        }
    }
}

@Composable
private fun DeliveryProblemReportDialog(
    orderNumber: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSubmit: (note: String) -> Unit
) {
    var note by remember(orderNumber) { mutableStateOf(initialNote) }
    val presets = listOf(
        "Customer phone unreachable at delivery gate",
        "Heavy traffic / road closure delay",
        "Customer requested reschedule for later today",
        "Address landmark unclear, awaiting callback"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Issue ($orderNumber)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Describe the delivery problem or delay. Both the customer and store Admin will see this update immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RongInkSecondary
                )
                presets.forEach { preset ->
                    FilterChip(
                        selected = note == preset,
                        onClick = { note = preset },
                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Problem / Delay Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("staff_problem_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(note) },
                enabled = note.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent),
                modifier = Modifier.testTag("staff_problem_submit_button")
            ) { Text("Send Report") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun UnsafeLocationReportDialog(
    initialArea: String,
    initialAddress: String,
    onDismiss: () -> Unit,
    onSubmit: (area: String, address: String, risk: SafetyRiskLevel, reason: String) -> Unit
) {
    var area by remember { mutableStateOf(initialArea) }
    var address by remember { mutableStateOf(initialAddress) }
    var reason by remember { mutableStateOf("") }
    var risk by remember { mutableStateOf(SafetyRiskLevel.UNSAFE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Unsafe Delivery Location", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area / Zone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / Street") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SafetyRiskLevel.entries.forEach { level ->
                        FilterChip(selected = risk == level, onClick = { risk = level }, label = { Text(level.label) })
                    }
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Hazard / Access Issue") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(area, address, risk, reason) },
                enabled = area.trim().length >= 2 && address.trim().length >= 3 && reason.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = RongError)
            ) { Text("Submit Safety Alert") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
