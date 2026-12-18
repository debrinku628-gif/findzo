package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.data.auth.SessionPrefs
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutFromFindIt
import com.example.data.model.AppMode
import com.example.data.model.DEFAULT_RETAIL_CATEGORIES
import com.example.data.model.OwnerAdminPolicy
import com.example.data.model.Product
import com.example.data.model.ReportTargetType
import com.example.data.model.ReservationStatus
import com.example.data.model.Shop
import com.example.data.model.UserProfile
import com.example.data.repository.FindItRepository
import com.example.data.util.SearchAndGeoUtils
import com.example.ui.screens.admin.AdminPanelScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.customer.CustomerHomeScreen
import com.example.ui.screens.customer.CustomerReservationsScreen
import com.example.ui.screens.customer.NearbyShopsScreen
import com.example.ui.screens.customer.NotificationsScreen
import com.example.ui.screens.customer.ProductDetailScreen
import com.example.ui.screens.customer.ProfileAndSettingsScreen
import com.example.ui.screens.customer.SavedProductsScreen
import com.example.ui.screens.customer.ShopDetailScreen
import com.example.ui.screens.shopkeeper.ProductEditorScreen
import com.example.ui.screens.shopkeeper.ShopManagementScreen
import com.example.ui.screens.shopkeeper.ShopkeeperDashboardScreen
import com.example.ui.screens.shopkeeper.ShopkeeperInventoryScreen
import com.example.ui.screens.shopkeeper.ShopkeeperReservationsScreen
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguagePrefs
import com.example.ui.i18n.LanguageSelectorSheet
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.FindItTheme
import com.example.ui.viewmodel.FindItViewModel
import com.example.ui.viewmodel.LoadableState
import com.example.ui.viewmodel.ProductWithDistance
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FindItTheme {
                FindItRoot()
            }
        }
    }
}

@Composable
private fun FindItRoot() {
    val context = LocalContext.current
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    var selectedLanguage by remember { mutableStateOf(LanguagePrefs.load(context)) }
    var selectedAuthRole by remember { mutableStateOf(SessionPrefs.loadPendingAuthRole(context)) }
    var explicitAuthRole by remember { mutableStateOf<AppMode?>(null) }

    val updateLocalLanguage: (AppLanguage) -> Unit = { lang ->
        selectedLanguage = lang
        LanguagePrefs.save(context, lang)
    }

    CompositionLocalProvider(
        LocalAppLanguage provides selectedLanguage,
        LocalAppStrings provides stringsFor(selectedLanguage)
    ) {
        if (user == null) {
            AuthScreen(
                selectedRole = selectedAuthRole,
                onSelectRole = { role ->
                    selectedAuthRole = role
                    SessionPrefs.savePendingAuthRole(context, role)
                },
                selectedLanguage = selectedLanguage,
                onSelectLanguage = updateLocalLanguage,
                onSignInStarted = { chosenRole ->
                    selectedAuthRole = chosenRole
                    explicitAuthRole = chosenRole
                    SessionPrefs.savePendingAuthRole(context, chosenRole)
                    SessionPrefs.setExplicitlySignedOut(context, false)
                },
                onAuthSuccess = { chosenRole ->
                    selectedAuthRole = chosenRole
                    explicitAuthRole = chosenRole
                    SessionPrefs.savePendingAuthRole(context, chosenRole)
                    SessionPrefs.setExplicitlySignedOut(context, false)
                }
            )
        } else {
            LaunchedEffect(user.uid) {
                SessionPrefs.saveSignedInUser(context, user.uid, user.email)
            }
            key(user.uid) {
                FindItAuthenticatedShell(
                    currentUser = user,
                    initialRequestedRole = SessionPrefs.loadActiveMode(context, user.uid) ?: selectedAuthRole,
                    explicitAuthRole = explicitAuthRole,
                    selectedLanguage = selectedLanguage,
                    onLocalLanguageSync = updateLocalLanguage,
                    onPreselectAuthRoleOnSignOut = { nextRole ->
                        selectedAuthRole = nextRole
                        explicitAuthRole = null
                        SessionPrefs.savePendingAuthRole(context, nextRole)
                        SessionPrefs.setExplicitlySignedOut(context, true)
                    }
                )
            }
        }
    }
}

private enum class CustomerTab(val icon: ImageVector) {
    HOME(Icons.Filled.Home),
    SHOPS(Icons.Filled.Storefront),
    SAVED(Icons.Filled.Favorite),
    PICKUPS(Icons.Filled.ShoppingBag),
    PROFILE(Icons.Filled.Person)
}

private enum class ShopkeeperTab(val icon: ImageVector) {
    DASHBOARD(Icons.Filled.Dashboard),
    PRODUCTS(Icons.Filled.Inventory2),
    REQUESTS(Icons.Filled.ReceiptLong),
    MY_SHOP(Icons.Filled.Storefront)
}

private sealed interface SubScreen {
    data object None : SubScreen
    data class ProductDetail(val productId: String) : SubScreen
    data class ShopDetail(val shopId: String) : SubScreen
    data object Notifications : SubScreen
    data class ProductEditor(val product: Product?) : SubScreen
    data object AdminPanel : SubScreen
}

@Composable
private fun FindItAuthenticatedShell(
    currentUser: FirebaseUser,
    initialRequestedRole: AppMode,
    explicitAuthRole: AppMode?,
    selectedLanguage: AppLanguage,
    onLocalLanguageSync: (AppLanguage) -> Unit,
    onPreselectAuthRoleOnSignOut: (AppMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current

    val resolvedOwnerEmail = remember(currentUser.email, currentUser.providerData) {
        currentUser.email?.takeIf { it.isNotBlank() }
            ?: currentUser.providerData.firstOrNull { !it.email.isNullOrBlank() }?.email
    }
    val isOwnerAdmin = remember(resolvedOwnerEmail, currentUser.isEmailVerified) {
        OwnerAdminPolicy.isOwnerAdmin(resolvedOwnerEmail, currentUser.isEmailVerified)
    }

    val viewModel: FindItViewModel = viewModel(
        key = "${currentUser.uid}_${isOwnerAdmin}_${explicitAuthRole?.name ?: "restored"}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FindItViewModel(
                    appContext = app.applicationContext,
                    repository = FindItRepository(db),
                    currentUserId = currentUser.uid,
                    initialDisplayName = currentUser.displayName ?: "Findzo Shopper",
                    initialPhotoUrl = currentUser.photoUrl?.toString(),
                    initialMode = initialRequestedRole,
                    explicitAuthRole = explicitAuthRole,
                    initialLanguageCode = selectedLanguage.code,
                    isOwnerAdmin = isOwnerAdmin
                )
            }
        }
    )

    val profile by viewModel.resolvedProfile.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val enrichedShops by viewModel.enrichedShops.collectAsStateWithLifecycle()
    val myShopsState by viewModel.myShopsState.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val activeProductsState by viewModel.activeProductsState.collectAsStateWithLifecycle()
    val myProductsState by viewModel.myProductsState.collectAsStateWithLifecycle()
    val customerReservationsState by viewModel.customerReservationsState.collectAsStateWithLifecycle()
    val shopkeeperReservationsState by viewModel.shopkeeperReservationsState.collectAsStateWithLifecycle()
    val activeReviewsState by viewModel.activeReviewsState.collectAsStateWithLifecycle()
    val wishlistState by viewModel.wishlistState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val filters by viewModel.filterState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isCatalogLoading by viewModel.isCatalogLoading.collectAsStateWithLifecycle()

    val categories = (categoriesState as? LoadableState.Success)?.data.orEmpty()
    val myShops = (myShopsState as? LoadableState.Success)?.data.orEmpty()
    val allProducts = (activeProductsState as? LoadableState.Success)?.data.orEmpty()
    val myProducts = (myProductsState as? LoadableState.Success)?.data.orEmpty()
    val customerReservations = (customerReservationsState as? LoadableState.Success)?.data.orEmpty()
    val shopkeeperReservations = (shopkeeperReservationsState as? LoadableState.Success)?.data.orEmpty()
    val allReviews = (activeReviewsState as? LoadableState.Success)?.data.orEmpty()
    val wishlist = (wishlistState as? LoadableState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? LoadableState.Success)?.data.orEmpty()

    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
    val pendingShopRequests = remember(shopkeeperReservations) {
        shopkeeperReservations.count { it.statusEnum() == ReservationStatus.PENDING }
    }
    val categoryNameMap = remember(categories) {
        val base = DEFAULT_RETAIL_CATEGORIES.associate { it.id to it.name }.toMutableMap()
        categories.forEach { base[it.id] = it.name }
        base
    }

    var customerTab by remember { mutableStateOf(CustomerTab.HOME) }
    var shopkeeperTab by remember { mutableStateOf(ShopkeeperTab.DASHBOARD) }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    // Sync cloud-persisted language preference when user profile loads
    LaunchedEffect(profile.preferredLanguage) {
        val cloudLang = profile.preferredLanguage
        if (!cloudLang.isNullOrBlank()) {
            val parsed = AppLanguage.fromCode(cloudLang)
            if (parsed != selectedLanguage) {
                onLocalLanguageSync(parsed)
            }
        }
    }

    val handleSelectLanguage: (AppLanguage) -> Unit = { lang ->
        onLocalLanguageSync(lang)
        val localized = stringsFor(lang)
        viewModel.updatePreferredLanguage(lang.code, "${localized.languageUpdatedPrefix} ${lang.nativeName}")
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Handle full-screen sub-screens with proper BackHandler inside each screen
    when (val activeSub = subScreen) {
        is SubScreen.Notifications -> {
            NotificationsScreen(
                notifications = notifications,
                onMarkRead = viewModel::markNotificationRead,
                onBack = { subScreen = SubScreen.None }
            )
            return
        }
        is SubScreen.ProductEditor -> {
            ProductEditorScreen(
                existingProduct = activeSub.product,
                myShops = myShops,
                categories = categories,
                isBusy = isBusy,
                onBack = { subScreen = SubScreen.None },
                onSave = { existingId, shop, catId, name, brand, model, alts, desc, price, qty, status, staleHrs, imgs, source, addAnother, onSavedCallback ->
                    viewModel.saveProduct(
                        existingId, shop, catId, name, brand, model, alts, desc, price, qty, status, staleHrs, imgs, source
                    ) {
                        onSavedCallback()
                        if (!addAnother) {
                            subScreen = SubScreen.None
                        }
                    }
                }
            )
            return
        }
        is SubScreen.ProductDetail -> {
            val product = allProducts.firstOrNull { it.id == activeSub.productId }
                ?: myProducts.firstOrNull { it.id == activeSub.productId }
            if (product != null) {
                val shop = enrichedShops.firstOrNull { it.shop.id == product.shopId }?.shop
                val distKm = if (shop != null) {
                    SearchAndGeoUtils.distanceKm(profile.latitude, profile.longitude, shop.latitude, shop.longitude)
                } else 0.0
                val item = ProductWithDistance(product, shop, distKm, product.effectiveStockStatus())
                ProductDetailScreen(
                    item = item,
                    exactModelMatches = viewModel.compareExactMatches(product),
                    isWishlisted = product.id in wishlistIds,
                    isBusy = isBusy,
                    onBack = { subScreen = SubScreen.None },
                    onToggleWishlist = viewModel::toggleWishlist,
                    onOpenShop = { targetShop -> subScreen = SubScreen.ShopDetail(targetShop.id) },
                    onOpenComparableProduct = { comp -> subScreen = SubScreen.ProductDetail(comp.product.id) },
                    onReserve = { targetShop, targetProd, qty, note ->
                        viewModel.reserveProduct(targetShop, targetProd, qty, note)
                    }
                )
                return
            } else {
                subScreen = SubScreen.None
            }
        }
        is SubScreen.ShopDetail -> {
            val shopItem = enrichedShops.firstOrNull { it.shop.id == activeSub.shopId }
            val shop = shopItem?.shop ?: myShops.firstOrNull { it.id == activeSub.shopId }
            if (shop != null) {
                val distKm = shopItem?.distanceKm ?: 0.0
                val shopProducts = allProducts.filter { it.shopId == shop.id }.map { p ->
                    ProductWithDistance(p, shop, distKm, p.effectiveStockStatus())
                }
                val shopReviews = allReviews.filter { it.shopId == shop.id }
                ShopDetailScreen(
                    shop = shop,
                    distanceKm = distKm,
                    categoryName = categoryNameMap[shop.categoryId] ?: "Local Store",
                    currentUserId = currentUser.uid,
                    shopProducts = shopProducts,
                    shopReviews = shopReviews,
                    wishlistIds = wishlistIds,
                    onBack = { subScreen = SubScreen.None },
                    onProductClick = { subScreen = SubScreen.ProductDetail(it.product.id) },
                    onToggleWishlist = viewModel::toggleWishlist,
                    onSubmitReview = viewModel::submitReview,
                    onReportReview = { reviewId, reason, details ->
                        viewModel.reportContent(ReportTargetType.REVIEW, reviewId, reason, details)
                    }
                )
                return
            } else {
                subScreen = SubScreen.None
            }
        }
        is SubScreen.AdminPanel -> {
            if (isOwnerAdmin) {
                val adminShopsState by viewModel.adminAllShopsState.collectAsStateWithLifecycle()
                val adminCategoriesState by viewModel.adminAllCategoriesState.collectAsStateWithLifecycle()
                val adminProductsState by viewModel.adminAllProductsState.collectAsStateWithLifecycle()
                val adminReservationsState by viewModel.adminAllReservationsState.collectAsStateWithLifecycle()
                val adminReviewsState by viewModel.adminAllReviewsState.collectAsStateWithLifecycle()
                val adminReportsState by viewModel.adminAllReportsState.collectAsStateWithLifecycle()
                val adminUsersState by viewModel.adminAllUsersState.collectAsStateWithLifecycle()

                AdminPanelScreen(
                    ownerEmail = currentUser.email.orEmpty(),
                    shops = (adminShopsState as? LoadableState.Success)?.data.orEmpty(),
                    categories = (adminCategoriesState as? LoadableState.Success)?.data.orEmpty(),
                    products = (adminProductsState as? LoadableState.Success)?.data.orEmpty(),
                    reservations = (adminReservationsState as? LoadableState.Success)?.data.orEmpty(),
                    reviews = (adminReviewsState as? LoadableState.Success)?.data.orEmpty(),
                    reports = (adminReportsState as? LoadableState.Success)?.data.orEmpty(),
                    users = (adminUsersState as? LoadableState.Success)?.data.orEmpty(),
                    isBusy = isBusy,
                    snackbarHostState = snackbarHostState,
                    onBack = { subScreen = SubScreen.None },
                    onSetShopVerification = viewModel::adminSetShopVerification,
                    onToggleShopFeatured = viewModel::adminToggleShopFeatured,
                    onToggleShopActive = viewModel::adminToggleShopActive,
                    onDeleteShop = viewModel::adminDeleteShop,
                    onCreateCategory = viewModel::adminCreateCategory,
                    onToggleCategoryActive = viewModel::adminToggleCategoryActive,
                    onDeleteCategory = viewModel::adminDeleteCategory,
                    onUpdateReportStatus = viewModel::adminUpdateReportStatus,
                    onDeleteReport = viewModel::adminDeleteReport,
                    onToggleReviewActive = viewModel::adminToggleReviewActive,
                    onDeleteReview = viewModel::adminDeleteReview,
                    onToggleProductActive = viewModel::adminToggleProductActive,
                    onDeleteProduct = viewModel::adminDeleteProduct,
                    onUpdateReservationStatus = viewModel::adminUpdateReservationStatus
                )
                return
            } else {
                subScreen = SubScreen.None
            }
        }
        SubScreen.None -> Unit
    }

    val isShopkeeperMode = profile.mode() == AppMode.SHOPKEEPER

    fun customerTabLabel(tab: CustomerTab): String = when (tab) {
        CustomerTab.HOME -> strings.navHome
        CustomerTab.SHOPS -> strings.navShops
        CustomerTab.SAVED -> strings.navSaved
        CustomerTab.PICKUPS -> strings.navPickups
        CustomerTab.PROFILE -> strings.navProfile
    }

    fun shopkeeperTabLabel(tab: ShopkeeperTab): String = when (tab) {
        ShopkeeperTab.DASHBOARD -> strings.navDashboard
        ShopkeeperTab.PRODUCTS -> strings.navProducts
        ShopkeeperTab.REQUESTS -> strings.navRequests
        ShopkeeperTab.MY_SHOP -> strings.navMyShop
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            val navItemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!isShopkeeperMode) {
                                CustomerTab.entries.forEach { tab ->
                                    val label = customerTabLabel(tab)
                                    NavigationBarItem(
                                        selected = customerTab == tab,
                                        onClick = { customerTab = tab },
                                        colors = navItemColors,
                                        modifier = Modifier.testTag("nav_customer_${tab.name.lowercase()}"),
                                        icon = { Icon(tab.icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) }
                                    )
                                }
                            } else {
                                ShopkeeperTab.entries.forEach { tab ->
                                    val label = shopkeeperTabLabel(tab)
                                    NavigationBarItem(
                                        selected = shopkeeperTab == tab,
                                        onClick = { shopkeeperTab = tab },
                                        colors = navItemColors,
                                        modifier = Modifier.testTag("nav_shopkeeper_${tab.name.lowercase()}"),
                                        icon = {
                                            if (tab == ShopkeeperTab.REQUESTS && pendingShopRequests > 0) {
                                                BadgedBox(badge = { Badge { Text(pendingShopRequests.toString()) } }) {
                                                    Icon(tab.icon, contentDescription = label)
                                                }
                                            } else {
                                                Icon(tab.icon, contentDescription = label)
                                            }
                                        },
                                        label = { Text(label, maxLines = 1) }
                                    )
                                }
                            }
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
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        if (!isShopkeeperMode) {
                            CustomerTab.entries.forEach { tab ->
                                val label = customerTabLabel(tab)
                                NavigationRailItem(
                                    selected = customerTab == tab,
                                    onClick = { customerTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = label) },
                                    label = { Text(label) }
                                )
                            }
                        } else {
                            ShopkeeperTab.entries.forEach { tab ->
                                val label = shopkeeperTabLabel(tab)
                                NavigationRailItem(
                                    selected = shopkeeperTab == tab,
                                    onClick = { shopkeeperTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = label) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (!isShopkeeperMode) {
                        AnimatedContent(
                            targetState = customerTab,
                            transitionSpec = {
                                (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(210, easing = FastOutSlowInEasing)))
                                    .togetherWith(fadeOut(tween(140)))
                            },
                            label = "customer_tab_transition"
                        ) { activeTab ->
                            when (activeTab) {
                                CustomerTab.HOME -> CustomerHomeScreen(
                                    profile = profile,
                                    categories = categories,
                                    shops = enrichedShops,
                                    filteredProducts = filteredProducts,
                                    allProducts = allProducts,
                                    wishlistIds = wishlistIds,
                                    unreadNotificationCount = unreadNotifCount,
                                    filters = filters,
                                    isBusy = isBusy,
                                    isCatalogLoading = isCatalogLoading,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onCommitSearch = viewModel::commitSearchToHistory,
                                    onCategorySelect = viewModel::selectCategoryFilter,
                                    onUpdateFilters = viewModel::updateFilters,
                                    onClearFilters = viewModel::clearAllFilters,
                                    onLocationUpdate = { label, lat, lon ->
                                        viewModel.updateLocation(label, lat, lon, silent = false)
                                    },
                                    onSilentLocationUpdate = { label, lat, lon ->
                                        viewModel.updateLocation(label, lat, lon, silent = true)
                                    },
                                    onProductClick = { subScreen = SubScreen.ProductDetail(it.product.id) },
                                    onShopClick = { subScreen = SubScreen.ShopDetail(it.shop.id) },
                                    onToggleWishlist = viewModel::toggleWishlist,
                                    onOpenNotifications = { subScreen = SubScreen.Notifications },
                                    onOpenLanguageSelector = { showLanguageSheet = true },
                                    onSeedStarterData = viewModel::seedStarterData
                                )
                                CustomerTab.SHOPS -> NearbyShopsScreen(
                                    profile = profile,
                                    categories = categories,
                                    shops = enrichedShops,
                                    onLocationUpdate = { label, lat, lon ->
                                        viewModel.updateLocation(label, lat, lon, silent = false)
                                    },
                                    onShopClick = { subScreen = SubScreen.ShopDetail(it.shop.id) }
                                )
                                CustomerTab.SAVED -> {
                                    val savedProducts = remember(allProducts, enrichedShops, wishlistIds, profile) {
                                        val shopsById = enrichedShops.associate { it.shop.id to it }
                                        allProducts.filter { it.id in wishlistIds }.map { p ->
                                            val s = shopsById[p.shopId]
                                            ProductWithDistance(p, s?.shop, s?.distanceKm ?: 0.0, p.effectiveStockStatus())
                                        }
                                    }
                                    SavedProductsScreen(
                                        savedProducts = savedProducts,
                                        onProductClick = { subScreen = SubScreen.ProductDetail(it.product.id) },
                                        onRemoveWishlist = viewModel::toggleWishlist
                                    )
                                }
                                CustomerTab.PICKUPS -> CustomerReservationsScreen(
                                    reservations = customerReservations,
                                    onCancelReservation = { res ->
                                        viewModel.updateReservation(res, ReservationStatus.CANCELLED, "Cancelled by customer")
                                    }
                                )
                                CustomerTab.PROFILE -> ProfileAndSettingsScreen(
                                    profile = profile,
                                    userEmail = currentUser.email,
                                    currentLanguage = selectedLanguage,
                                    savedCount = wishlist.size,
                                    reservationCount = customerReservations.size,
                                    myReviews = allReviews.filter { it.customerId == currentUser.uid },
                                    isBusy = isBusy,
                                    onSaveProfile = viewModel::saveProfileDetails,
                                    onSelectLanguage = handleSelectLanguage,
                                    onSeedStarterData = viewModel::seedStarterData,
                                    onSignOut = {
                                        onPreselectAuthRoleOnSignOut(AppMode.CUSTOMER)
                                        signOutFromFindIt(credentialManager, scope)
                                    },
                                    isOwnerAdmin = isOwnerAdmin,
                                    onOpenAdminPanel = {
                                        if (isOwnerAdmin) subScreen = SubScreen.AdminPanel
                                    },
                                    onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                                    onRemoveProfilePhoto = viewModel::removeProfilePhoto
                                )
                            }
                        }
                    } else {
                        AnimatedContent(
                            targetState = shopkeeperTab,
                            transitionSpec = {
                                (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(210, easing = FastOutSlowInEasing)))
                                    .togetherWith(fadeOut(tween(140)))
                            },
                            label = "shopkeeper_tab_transition"
                        ) { activeTab ->
                            when (activeTab) {
                                ShopkeeperTab.DASHBOARD -> {
                                    val myShopIds = remember(myShops) { myShops.map { it.id }.toSet() }
                                    ShopkeeperDashboardScreen(
                                        myShops = myShops,
                                        myProducts = myProducts,
                                        incomingReservations = shopkeeperReservations,
                                        shopReviews = allReviews.filter { it.shopId in myShopIds },
                                        unreadNotificationCount = unreadNotifCount,
                                        onAddProductClick = { subScreen = SubScreen.ProductEditor(null) },
                                        onManageShopClick = { shopkeeperTab = ShopkeeperTab.MY_SHOP },
                                        onOpenRequestsTab = { shopkeeperTab = ShopkeeperTab.REQUESTS },
                                        onOpenNotifications = { subScreen = SubScreen.Notifications },
                                        onOpenLanguageSelector = { showLanguageSheet = true },
                                        onSignOut = {
                                            onPreselectAuthRoleOnSignOut(AppMode.SHOPKEEPER)
                                            signOutFromFindIt(credentialManager, scope)
                                        },
                                        onReplyToReview = viewModel::replyToReview,
                                        isOwnerAdmin = isOwnerAdmin,
                                        onOpenAdminPanel = {
                                            if (isOwnerAdmin) subScreen = SubScreen.AdminPanel
                                        }
                                    )
                                }
                                ShopkeeperTab.PRODUCTS -> ShopkeeperInventoryScreen(
                                    myShops = myShops,
                                    myProducts = myProducts,
                                    categories = categories,
                                    onAddProduct = { subScreen = SubScreen.ProductEditor(null) },
                                    onEditProduct = { product -> subScreen = SubScreen.ProductEditor(product) },
                                    onQuickStockUpdate = viewModel::quickUpdateStock,
                                    onDeleteProduct = viewModel::deleteProduct
                                )
                                ShopkeeperTab.REQUESTS -> ShopkeeperReservationsScreen(
                                    reservations = shopkeeperReservations,
                                    isBusy = isBusy,
                                    onUpdateStatus = viewModel::updateReservation
                                )
                                ShopkeeperTab.MY_SHOP -> ShopManagementScreen(
                                    profile = profile,
                                    myShop = myShops.firstOrNull(),
                                    categories = categories,
                                    isBusy = isBusy,
                                    onSaveShop = { existingId, ownerName, ownerPhone, shopName, catId, addr, lat, lon, hrs, phone, email, photo, googleListed, googleUrl ->
                                        viewModel.registerOrUpdateShop(
                                            existingId, ownerName, ownerPhone, shopName, catId, addr, lat, lon,
                                            hrs, phone, email, photo, googleListed, googleUrl
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        LanguageSelectorSheet(
            currentLanguage = selectedLanguage,
            onSelectLanguage = handleSelectLanguage,
            onDismiss = { showLanguageSheet = false }
        )
    }
}
