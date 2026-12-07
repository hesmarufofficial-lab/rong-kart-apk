package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.CartRepository
import com.example.data.CatalogRepository
import com.example.data.CustomerRepository
import com.example.data.EngagementRepository
import com.example.data.OrderRepository
import com.example.data.ResolvedRoleAccess
import com.example.data.RoleSessionRepository
import com.example.data.UiState
import com.example.data.signOut
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthPortal
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.CustomerRegistrationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrderInvoiceScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.RongKartSplashScreen
import com.example.ui.screens.SupportAndFaqScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.screens.admin.AdminDashboardShell
import com.example.ui.screens.staff.DeliveryStaffShell
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongError
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongInkSecondary
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongWhite
import com.example.ui.viewmodel.ShopViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

const val ROUTE_HOME = "home"
const val ROUTE_CATEGORIES = "categories"
const val ROUTE_WISHLIST = "wishlist"
const val ROUTE_CART = "cart"
const val ROUTE_ACCOUNT = "account"
const val ROUTE_ORDERS = "orders"
const val ROUTE_NOTIFICATIONS = "notifications"
const val ROUTE_SUPPORT = "support"
const val ROUTE_PRODUCT_DETAIL = "product/{productId}"
const val ROUTE_CHECKOUT = "checkout"
const val ROUTE_ORDER_TRACKING = "order_tracking/{orderId}"
const val ROUTE_INVOICE = "invoice/{orderId}"

private data class TopLevelNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelItems = listOf(
    TopLevelNavItem(ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TopLevelNavItem(ROUTE_CATEGORIES, "Categories", Icons.Rounded.Category, Icons.Outlined.Category),
    TopLevelNavItem(ROUTE_WISHLIST, "Wishlist", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    TopLevelNavItem(ROUTE_CART, "Cart", Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
    TopLevelNavItem(ROUTE_ACCOUNT, "Account", Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
fun RongKartApp(
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(950L)
        showSplash = false
    }

    if (showSplash) {
        RongKartSplashScreen()
        return
    }

    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var selectedPortal by rememberSaveable { mutableStateOf(AuthPortal.CUSTOMER) }
    var accessDeniedMessage by rememberSaveable { mutableStateOf<String?>(null) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            selectedPortal = selectedPortal,
            onSelectPortal = {
                selectedPortal = it
                accessDeniedMessage = null
            },
            accessDeniedMessage = accessDeniedMessage,
            onAuthSuccess = {
                accessDeniedMessage = null
                currentUser = auth.currentUser
            }
        )
        return
    }

    var resolvedAccess by remember(user.uid) { mutableStateOf<ResolvedRoleAccess?>(null) }
    LaunchedEffect(user.uid) {
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        val roleRepo = RoleSessionRepository(db, auth)
        resolvedAccess = roleRepo.resolveCurrentUserRole().getOrNull()
            ?: ResolvedRoleAccess(
                role = com.example.core.model.UserRole.CUSTOMER,
                isOwnerAdmin = false,
                isAdmin = false,
                isDeliveryStaff = false
            )
    }

    val roleAccess = resolvedAccess
    if (roleAccess == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RongWhite),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = RongBluePrimary)
                Spacer(modifier = Modifier.height(12.dp))
                Text("Verifying role permissions…", style = MaterialTheme.typography.bodyMedium, color = RongInkMuted)
            }
        }
        return
    }

    val handleSignOut: () -> Unit = {
        accessDeniedMessage = null
        signOut(credentialManager = credentialManager, scope = scope)
    }

    when (selectedPortal) {
        AuthPortal.OWNER_ADMIN -> {
            if (!roleAccess.isAdmin) {
                UnauthorizedPortalGate(
                    portalTitle = "Owner Admin Portal",
                    userEmail = user.email ?: "",
                    userId = user.uid,
                    reason = "Your account does not have Administrator authorization in /admins. Customers cannot elevate themselves to Admin.",
                    onContinueCustomer = { selectedPortal = AuthPortal.CUSTOMER },
                    onSignOut = handleSignOut
                )
            } else {
                key("admin_${user.uid}_${roleAccess.role.name}") {
                    AdminDashboardShell(
                        currentUserId = user.uid,
                        displayName = user.displayName ?: "",
                        isOwnerAdmin = roleAccess.isOwnerAdmin,
                        onSignOut = handleSignOut
                    )
                }
            }
        }

        AuthPortal.DELIVERY_STAFF -> {
            if (!roleAccess.isDeliveryStaff && !roleAccess.isAdmin) {
                UnauthorizedPortalGate(
                    portalTitle = "Delivery Staff Portal",
                    userEmail = user.email ?: "",
                    userId = user.uid,
                    reason = "Your account is not registered in /deliveryStaff. Share your Account UID below with the Owner Admin to activate courier access.",
                    onContinueCustomer = { selectedPortal = AuthPortal.CUSTOMER },
                    onSignOut = handleSignOut
                )
            } else {
                key("staff_${user.uid}_${roleAccess.role.name}") {
                    DeliveryStaffShell(
                        currentUserId = user.uid,
                        displayName = user.displayName ?: "",
                        onSignOut = handleSignOut
                    )
                }
            }
        }

        AuthPortal.CUSTOMER -> {
            key("cust_${user.uid}") {
                RongKartAuthenticatedShell(
                    currentUserId = user.uid,
                    authDisplayName = user.displayName ?: "",
                    authEmail = user.email ?: "",
                    onSignOut = handleSignOut
                )
            }
        }
    }
}

@Composable
private fun UnauthorizedPortalGate(
    portalTitle: String,
    userEmail: String,
    userId: String,
    reason: String,
    onContinueCustomer: () -> Unit,
    onSignOut: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RongWhite)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RongWhite),
            border = BorderStroke(1.dp, RongCardBorder),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = RongError, modifier = Modifier.size(44.dp))
                Text(
                    text = "$portalTitle Access Restricted",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = RongInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RongInkSecondary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Signed in: $userEmail\nUID: $userId",
                    style = MaterialTheme.typography.labelSmall,
                    color = RongInkMuted,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(userId))
                        copied = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (copied) "UID Copied!" else "Copy User UID")
                }
                Button(
                    onClick = onContinueCustomer,
                    colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continue to Customer Store")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sign Out & Switch Account", color = RongError)
                }
            }
        }
    }
}

@Composable
private fun RongKartAuthenticatedShell(
    currentUserId: String,
    authDisplayName: String,
    authEmail: String,
    onSignOut: () -> Unit
) {
    val viewModel: ShopViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ShopViewModel(
                    customerRepository = CustomerRepository(db),
                    cartRepository = CartRepository(db),
                    orderRepository = OrderRepository(db),
                    catalogRepository = CatalogRepository(db),
                    engagementRepository = EngagementRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.customerProfileState.collectAsStateWithLifecycle()
    val addressesState by viewModel.addressesState.collectAsStateWithLifecycle()
    val recentlyViewedState by viewModel.recentlyViewedState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val wishlistIds by viewModel.wishlistIds.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProductsState.collectAsStateWithLifecycle()
    val dynamicCategories by viewModel.categoriesState.collectAsStateWithLifecycle()
    val availableBrands by viewModel.availableBrands.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationsState.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTicketsState.collectAsStateWithLifecycle()
    val stockAlerts by viewModel.myStockAlertsState.collectAsStateWithLifecycle()
    val activeReviews by viewModel.activeProductReviews.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategorySlug by viewModel.selectedCategorySlug.collectAsStateWithLifecycle()
    val selectedBrand by viewModel.selectedBrand.collectAsStateWithLifecycle()
    val priceFilter by viewModel.priceFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val appliedPromoCode by viewModel.appliedPromoCode.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var skippedRegistration by rememberSaveable(currentUserId) { mutableStateOf(false) }

    val loadedProfile = (profileState as? UiState.Success)?.data
    val needsRegistration = (profileState is UiState.Success) &&
        (loadedProfile == null || !loadedProfile.isProfileComplete) &&
        !skippedRegistration

    if (needsRegistration) {
        CustomerRegistrationScreen(
            initialName = loadedProfile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName,
            initialEmail = loadedProfile?.email?.ifBlank { authEmail } ?: authEmail,
            isSaving = isBusy,
            onSaveProfile = { name, email, phone, address, city, postal ->
                viewModel.saveCustomerProfile(
                    displayName = name,
                    email = email,
                    phone = phone,
                    defaultAddress = address,
                    city = city,
                    postalCode = postal,
                    onSuccess = { skippedRegistration = true }
                )
            },
            onSkip = { skippedRegistration = true }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showNavigationChrome = currentRoute in topLevelItems.map { it.route }

    val cartItems = (cartState as? UiState.Success)?.data ?: emptyList()
    val totalCartQuantity = cartItems.sumOf { it.quantity }.toInt()
    val ordersList = (ordersState as? UiState.Success)?.data ?: emptyList()
    val unreadNotifications = notifications.count { !it.read }
    val wishlistProducts = remember(allProducts, wishlistIds) {
        allProducts.filter { wishlistIds.contains(it.id) }
    }
    val recentlyViewedProducts = remember(recentlyViewedState, allProducts) {
        recentlyViewedState.mapNotNull { rv -> allProducts.firstOrNull { it.id == rv.productId } }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val customerFullName = loadedProfile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName
    val customerFirstName = customerFullName.trim().substringBefore(" ")
    val customerEmail = loadedProfile?.email?.ifBlank { authEmail } ?: authEmail

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = RongWhite,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showNavigationChrome && !useRail) {
                    NavigationBar(
                        containerColor = RongWhite,
                        tonalElevation = 4.dp
                    ) {
                        topLevelItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (item.route == ROUTE_CART && totalCartQuantity > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = RongOrangeAccent,
                                                    contentColor = RongWhite
                                                ) {
                                                    Text(
                                                        text = if (totalCartQuantity > 99) "99+" else totalCartQuantity.toString()
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(iconVector, contentDescription = item.label)
                                        }
                                    } else if (item.route == ROUTE_WISHLIST && wishlistProducts.isNotEmpty()) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = RongBluePrimary,
                                                    contentColor = RongWhite
                                                ) {
                                                    Text(text = wishlistProducts.size.toString())
                                                }
                                            }
                                        ) {
                                            Icon(iconVector, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RongBluePrimary,
                                    selectedTextColor = RongBluePrimary,
                                    indicatorColor = RongBlueContainer,
                                    unselectedIconColor = RongInkMuted,
                                    unselectedTextColor = RongInkMuted
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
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
                if (showNavigationChrome && useRail) {
                    NavigationRail(containerColor = RongWhite) {
                        topLevelItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (item.route == ROUTE_CART && totalCartQuantity > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = RongOrangeAccent,
                                                    contentColor = RongWhite
                                                ) {
                                                    Text(totalCartQuantity.toString())
                                                }
                                            }
                                        ) {
                                            Icon(iconVector, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label) },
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

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            customerFirstName = customerFirstName,
                            cartCount = totalCartQuantity,
                            unreadNotifications = unreadNotifications,
                            appSettings = appSettings,
                            searchQuery = searchQuery,
                            searchSuggestions = searchSuggestions,
                            selectedCategorySlug = selectedCategorySlug,
                            selectedBrand = selectedBrand,
                            availableBrands = availableBrands,
                            priceFilter = priceFilter,
                            sortOption = sortOption,
                            dynamicCategories = dynamicCategories,
                            banners = viewModel.banners,
                            products = filteredProducts,
                            allProducts = allProducts,
                            recentlyViewedProducts = recentlyViewedProducts,
                            wishlistIds = wishlistIds,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSelectCategorySlug = viewModel::selectCategorySlug,
                            onSelectBrand = viewModel::selectBrand,
                            onSelectPriceFilter = viewModel::selectPriceFilter,
                            onSelectSortOption = viewModel::selectSortOption,
                            onResetFilters = viewModel::resetCatalogFilters,
                            onBannerClick = { banner ->
                                viewModel.selectCategory(banner.targetCategory)
                                viewModel.applyPromoCode(banner.promoCode)
                            },
                            onProductClick = { product ->
                                navController.navigate("product/${product.id}")
                            },
                            onAddToCart = { product ->
                                val defaultVariant = product.variants.firstOrNull() ?: "Standard"
                                viewModel.addToCart(product, defaultVariant, 1L)
                            },
                            onToggleWishlist = viewModel::toggleWishlist,
                            onNotificationsClick = { navController.navigate(ROUTE_NOTIFICATIONS) },
                            onCartClick = { navigateTopLevel(ROUTE_CART) },
                            onViewAllCategories = { navigateTopLevel(ROUTE_CATEGORIES) }
                        )
                    }

                    composable(ROUTE_CATEGORIES) {
                        CategoriesScreen(
                            allProducts = allProducts,
                            dynamicCategories = dynamicCategories,
                            selectedCategorySlug = selectedCategorySlug,
                            wishlistIds = wishlistIds,
                            onSelectCategorySlug = viewModel::selectCategorySlug,
                            onProductClick = { product ->
                                navController.navigate("product/${product.id}")
                            },
                            onAddToCart = { product ->
                                val defaultVariant = product.variants.firstOrNull() ?: "Standard"
                                viewModel.addToCart(product, defaultVariant, 1L)
                            },
                            onToggleWishlist = viewModel::toggleWishlist
                        )
                    }

                    composable(ROUTE_WISHLIST) {
                        WishlistScreen(
                            wishlistProducts = wishlistProducts,
                            onProductClick = { product ->
                                navController.navigate("product/${product.id}")
                            },
                            onAddToCart = { product ->
                                val defaultVariant = product.variants.firstOrNull() ?: "Standard"
                                viewModel.addToCart(product, defaultVariant, 1L)
                            },
                            onToggleWishlist = viewModel::toggleWishlist,
                            onStartShoppingClick = { navigateTopLevel(ROUTE_HOME) }
                        )
                    }

                    composable(ROUTE_CART) {
                        CartScreen(
                            cartState = cartState,
                            appliedPromoCode = appliedPromoCode,
                            freeDeliveryThreshold = appSettings.freeDeliveryThreshold,
                            standardDeliveryFee = appSettings.standardDeliveryFee,
                            customerProfile = loadedProfile,
                            savedAddresses = addressesState,
                            fallbackName = authDisplayName,
                            appSettings = appSettings,
                            isBusy = isBusy,
                            calculateDiscount = viewModel::calculateDiscount,
                            onUpdateQuantity = viewModel::updateCartQuantity,
                            onRemoveItem = viewModel::removeCartItem,
                            onApplyPromo = viewModel::applyPromoCode,
                            onCheckoutClick = { navController.navigate(ROUTE_CHECKOUT) },
                            onOrderCartViaWhatsApp = { items, name, phone, address, city, postal, onUrlReady ->
                                viewModel.placeWhatsAppOrder(
                                    items = items,
                                    shippingName = name,
                                    shippingPhone = phone,
                                    shippingAddress = address,
                                    shippingCity = city,
                                    shippingPostalCode = postal,
                                    clearCart = true,
                                    onLaunch = { launch ->
                                        onUrlReady(launch.clickToChatUrl)
                                        navController.navigate("order_tracking/${launch.orderId}")
                                    }
                                )
                            },
                            onStartShoppingClick = { navigateTopLevel(ROUTE_HOME) }
                        )
                    }

                    composable(ROUTE_ORDERS) {
                        OrdersScreen(
                            ordersState = ordersState,
                            onOrderClick = { order ->
                                navController.navigate("order_tracking/${order.id}")
                            },
                            onViewInvoice = { order ->
                                navController.navigate("invoice/${order.id}")
                            },
                            onStartShoppingClick = { navigateTopLevel(ROUTE_HOME) }
                        )
                    }

                    composable(ROUTE_ACCOUNT) {
                        AccountScreen(
                            currentUserId = currentUserId,
                            profile = loadedProfile,
                            authName = authDisplayName,
                            authEmail = authEmail,
                            savedAddresses = addressesState,
                            savedProducts = wishlistProducts,
                            ordersCount = ordersList.size,
                            unreadNotifications = unreadNotifications,
                            isSaving = isBusy,
                            onSaveProfile = { name, email, phone, address, city, postal ->
                                viewModel.saveCustomerProfile(name, email, phone, address, city, postal)
                            },
                            onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                            onSaveAddress = viewModel::saveAddress,
                            onDeleteAddress = viewModel::deleteAddress,
                            onProductClick = { product ->
                                navController.navigate("product/${product.id}")
                            },
                            onOpenOrders = { navController.navigate(ROUTE_ORDERS) },
                            onOpenNotifications = { navController.navigate(ROUTE_NOTIFICATIONS) },
                            onOpenSupport = { navController.navigate(ROUTE_SUPPORT) },
                            onSignOut = onSignOut,
                            onDeleteAccount = { viewModel.deleteAccount(onSignOut) }
                        )
                    }

                    composable(ROUTE_NOTIFICATIONS) {
                        NotificationsScreen(
                            notifications = notifications,
                            onMarkRead = viewModel::markNotificationRead,
                            onOpenOrder = { orderId ->
                                navController.navigate("order_tracking/$orderId")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_SUPPORT) {
                        SupportAndFaqScreen(
                            customerName = customerFullName,
                            customerEmail = customerEmail,
                            appSettings = appSettings,
                            orders = ordersList,
                            tickets = supportTickets,
                            isBusy = isBusy,
                            onCreateTicket = { cat, subj, msg, orderId, orderNum, onClear ->
                                viewModel.createSupportTicket(
                                    customerName = customerFullName,
                                    customerEmail = customerEmail,
                                    category = cat,
                                    subject = subj,
                                    message = msg,
                                    orderId = orderId,
                                    orderNumber = orderNum,
                                    onSuccess = onClear
                                )
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = ROUTE_PRODUCT_DETAIL,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType })
                    ) { entry ->
                        val productId = entry.arguments?.getString("productId") ?: ""
                        val product = viewModel.findProductById(productId)
                        if (product != null) {
                            val related = remember(product.id, allProducts) {
                                allProducts.filter {
                                    it.id != product.id &&
                                        (it.category.equals(product.category, ignoreCase = true) ||
                                            it.brand.equals(product.brand, ignoreCase = true))
                                }.take(6)
                            }
                            val hasStockAlert = remember(product.id, stockAlerts) {
                                stockAlerts.any { it.productId == product.id }
                            }
                            ProductDetailScreen(
                                product = product,
                                relatedProducts = related,
                                wishlistIds = wishlistIds,
                                isWishlisted = wishlistIds.contains(product.id),
                                isStockAlertSubscribed = hasStockAlert,
                                reviews = activeReviews,
                                customerProfile = loadedProfile,
                                savedAddresses = addressesState,
                                fallbackName = authDisplayName,
                                fallbackEmail = customerEmail,
                                appSettings = appSettings,
                                isBusy = isBusy,
                                onObserveReviews = viewModel::setActiveReviewProduct,
                                onProductViewed = viewModel::recordRecentlyViewed,
                                onSubscribeStockAlert = viewModel::subscribeStockAlert,
                                onSubmitReview = { rating, comment, onClear ->
                                    viewModel.submitReview(
                                        productId = product.id,
                                        authorName = customerFullName,
                                        rating = rating,
                                        comment = comment,
                                        onSuccess = onClear
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onToggleWishlist = viewModel::toggleWishlist,
                                onRelatedProductClick = { rel ->
                                    navController.navigate("product/${rel.id}")
                                },
                                onAddToCart = { variant, qty ->
                                    viewModel.addToCart(product, variant, qty)
                                },
                                onQuickAddRelated = { rel ->
                                    val v = rel.variants.firstOrNull() ?: "Standard"
                                    viewModel.addToCart(rel, v, 1L)
                                },
                                onBuyNow = { variant, qty ->
                                    viewModel.addToCart(product, variant, qty)
                                    navController.navigate(ROUTE_CHECKOUT)
                                },
                                onOrderViaWhatsApp = { items, name, phone, address, city, postal, onUrlReady ->
                                    viewModel.placeWhatsAppOrder(
                                        items = items,
                                        shippingName = name,
                                        shippingPhone = phone,
                                        shippingAddress = address,
                                        shippingCity = city,
                                        shippingPostalCode = postal,
                                        clearCart = false,
                                        onLaunch = { launch ->
                                            onUrlReady(launch.clickToChatUrl)
                                            navController.navigate("order_tracking/${launch.orderId}")
                                        }
                                    )
                                }
                            )
                        }
                    }

                    composable(ROUTE_CHECKOUT) {
                        CheckoutScreen(
                            cartItems = cartItems,
                            customerProfile = loadedProfile,
                            savedAddresses = addressesState,
                            fallbackName = authDisplayName,
                            appliedPromoCode = appliedPromoCode,
                            appSettings = appSettings,
                            calculateDiscount = viewModel::calculateDiscount,
                            isPlacingOrder = isBusy,
                            onBack = { navController.popBackStack() },
                            onPlaceOrder = { name, phone, address, city, postal, paymentMethod ->
                                viewModel.placeOrder(
                                    cartItems = cartItems,
                                    shippingName = name,
                                    shippingPhone = phone,
                                    shippingAddress = address,
                                    shippingCity = city,
                                    shippingPostalCode = postal,
                                    paymentMethod = paymentMethod,
                                    onOrderPlaced = { orderId ->
                                        navController.navigate("order_tracking/$orderId") {
                                            popUpTo(ROUTE_HOME) { saveState = true }
                                        }
                                    }
                                )
                            }
                        )
                    }

                    composable(
                        route = ROUTE_ORDER_TRACKING,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { entry ->
                        val orderId = entry.arguments?.getString("orderId") ?: ""
                        val order = ordersList.firstOrNull { it.id == orderId }
                        OrderTrackingScreen(
                            order = order,
                            returnPolicyText = appSettings.returnPolicyText,
                            isBusy = isBusy,
                            onBack = { navController.popBackStack() },
                            onViewInvoice = { target ->
                                navController.navigate("invoice/${target.id}")
                            },
                            onCancelOrRequest = viewModel::cancelOrRequestCancellation,
                            onRequestReturn = viewModel::requestReturnAndRefund
                        )
                    }

                    composable(
                        route = ROUTE_INVOICE,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { entry ->
                        val orderId = entry.arguments?.getString("orderId") ?: ""
                        val order = ordersList.firstOrNull { it.id == orderId }
                        OrderInvoiceScreen(
                            order = order,
                            appSettings = appSettings,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
