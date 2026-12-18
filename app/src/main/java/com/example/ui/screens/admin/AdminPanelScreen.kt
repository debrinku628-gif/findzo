package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppMode
import com.example.data.model.Category
import com.example.data.model.OwnerAdminPolicy
import com.example.data.model.Product
import com.example.data.model.ReportItem
import com.example.data.model.Reservation
import com.example.data.model.ReservationStatus
import com.example.data.model.Review
import com.example.data.model.Shop
import com.example.data.model.UserProfile
import com.example.data.model.VerificationStatus
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.FeaturedGold
import com.example.ui.theme.FeaturedGoldBg
import com.example.ui.theme.FindzoBlue
import com.example.ui.theme.FindzoBlueDeep
import com.example.ui.theme.FindzoBlueSoft
import com.example.ui.theme.FindzoRed
import com.example.ui.theme.FindzoRedSoft
import com.example.ui.theme.FindzoYellow
import com.example.ui.theme.StockAvailableBg
import com.example.ui.theme.StockAvailableGreen
import com.example.ui.theme.StockLowAmber
import com.example.ui.theme.StockLowBg
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueBg

enum class AdminTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Filled.AdminPanelSettings),
    SHOPS("Shops", Icons.Filled.Storefront),
    CATEGORIES("Categories", Icons.Filled.Category),
    MODERATION("Reports", Icons.Filled.Flag),
    CATALOG("Catalog & Orders", Icons.Filled.Inventory2)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    ownerEmail: String,
    shops: List<Shop>,
    categories: List<Category>,
    products: List<Product>,
    reservations: List<Reservation>,
    reviews: List<Review>,
    reports: List<ReportItem>,
    users: List<UserProfile>,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSetShopVerification: (Shop, VerificationStatus) -> Unit,
    onToggleShopFeatured: (Shop) -> Unit,
    onToggleShopActive: (Shop) -> Unit,
    onDeleteShop: (Shop) -> Unit,
    onCreateCategory: (String, String, Long) -> Unit,
    onToggleCategoryActive: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onUpdateReportStatus: (ReportItem, String) -> Unit,
    onDeleteReport: (ReportItem) -> Unit,
    onToggleReviewActive: (Review) -> Unit,
    onDeleteReview: (Review) -> Unit,
    onToggleProductActive: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onUpdateReservationStatus: (Reservation, ReservationStatus) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    val pendingShopsCount = remember(shops) { shops.count { it.verification() == VerificationStatus.PENDING } }
    val openReportsCount = remember(reports) { reports.count { it.status == "OPEN" } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = FindzoBlueDeep,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Findzo Admin Panel",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = FindzoYellow,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "OWNER ONLY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FindzoBlueDeep,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = ownerEmail.ifBlank { OwnerAdminPolicy.OWNER_ADMIN_EMAIL },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit Admin Panel")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = FindzoBlue
                )
            }

            // Tab Strip
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AdminTab.entries) { tab ->
                        val badgeCount = when (tab) {
                            AdminTab.SHOPS -> pendingShopsCount
                            AdminTab.MODERATION -> openReportsCount
                            else -> 0
                        }
                        val label = if (badgeCount > 0) "${tab.label} ($badgeCount)" else tab.label
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_tab_${tab.name.lowercase()}"),
                            leadingIcon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }

            when (selectedTab) {
                AdminTab.OVERVIEW -> AdminOverviewTab(
                    shops = shops,
                    products = products,
                    reservations = reservations,
                    reports = reports,
                    users = users,
                    categories = categories,
                    onJumpToPendingShops = { selectedTab = AdminTab.SHOPS },
                    onJumpToReports = { selectedTab = AdminTab.MODERATION }
                )
                AdminTab.SHOPS -> AdminShopsTab(
                    shops = shops,
                    categories = categories,
                    isBusy = isBusy,
                    onSetVerification = onSetShopVerification,
                    onToggleFeatured = onToggleShopFeatured,
                    onToggleActive = onToggleShopActive,
                    onDeleteShop = onDeleteShop
                )
                AdminTab.CATEGORIES -> AdminCategoriesTab(
                    categories = categories,
                    isBusy = isBusy,
                    onCreateCategory = onCreateCategory,
                    onToggleCategoryActive = onToggleCategoryActive,
                    onDeleteCategory = onDeleteCategory
                )
                AdminTab.MODERATION -> AdminModerationTab(
                    reports = reports,
                    reviews = reviews,
                    onUpdateReportStatus = onUpdateReportStatus,
                    onDeleteReport = onDeleteReport,
                    onToggleReviewActive = onToggleReviewActive,
                    onDeleteReview = onDeleteReview
                )
                AdminTab.CATALOG -> AdminCatalogAndOrdersTab(
                    products = products,
                    reservations = reservations,
                    onToggleProductActive = onToggleProductActive,
                    onDeleteProduct = onDeleteProduct,
                    onUpdateReservationStatus = onUpdateReservationStatus
                )
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    shops: List<Shop>,
    products: List<Product>,
    reservations: List<Reservation>,
    reports: List<ReportItem>,
    users: List<UserProfile>,
    categories: List<Category>,
    onJumpToPendingShops: () -> Unit,
    onJumpToReports: () -> Unit
) {
    val pendingShops = remember(shops) { shops.count { it.verification() == VerificationStatus.PENDING } }
    val verifiedShops = remember(shops) { shops.count { it.verification() == VerificationStatus.VERIFIED } }
    val openReports = remember(reports) { reports.count { it.status == "OPEN" } }
    val activeProducts = remember(products) { products.count { it.active } }
    val activePickups = remember(reservations) { reservations.count { !it.statusEnum().isTerminal() } }
    val shopkeeperUsers = remember(users) { users.count { it.mode() == AppMode.SHOPKEEPER } }
    val customerUsers = remember(users) { users.count { it.mode() == AppMode.CUSTOMER } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Private Access Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(listOf(FindzoBlueDeep, FindzoBlue))
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = FindzoYellow,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Private Control Center",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Secured by Firestore server rules. Only your verified owner Google account can view or moderate Findzo marketplace data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Urgent Attention Cards
        if (pendingShops > 0 || openReports > 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Action Required", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (pendingShops > 0) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = StockLowBg),
                            border = BorderStroke(1.dp, StockLowAmber.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$pendingShops Shop${if (pendingShops == 1) "" else "s"} Awaiting Verification",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StockLowAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Review and approve new local shops.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StockLowAmber.copy(alpha = 0.9f)
                                    )
                                }
                                Button(
                                    onClick = onJumpToPendingShops,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_jump_pending_shops"),
                                    colors = ButtonDefaults.buttonColors(containerColor = StockLowAmber)
                                ) {
                                    Text("Review")
                                }
                            }
                        }
                    }
                    if (openReports > 0) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = FindzoRedSoft),
                            border = BorderStroke(1.dp, FindzoRed.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$openReports Open Moderation Report${if (openReports == 1) "" else "s"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = FindzoRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Inspect flagged shops, listings, or reviews.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FindzoRed.copy(alpha = 0.9f)
                                    )
                                }
                                Button(
                                    onClick = onJumpToReports,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_jump_open_reports"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FindzoRed)
                                ) {
                                    Text("Inspect")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Live Marketplace Metrics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        label = "Total Shops",
                        value = shops.size.toString(),
                        subtitle = "$verifiedShops verified",
                        bg = FindzoBlueSoft,
                        fg = FindzoBlueDeep,
                        icon = Icons.Filled.Storefront,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        label = "Pending Shops",
                        value = pendingShops.toString(),
                        subtitle = "Need approval",
                        bg = StockLowBg,
                        fg = StockLowAmber,
                        icon = Icons.Filled.VerifiedUser,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        label = "Products",
                        value = products.size.toString(),
                        subtitle = "$activeProducts active",
                        bg = StockAvailableBg,
                        fg = StockAvailableGreen,
                        icon = Icons.Filled.Inventory2,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        label = "Pickups",
                        value = reservations.size.toString(),
                        subtitle = "$activePickups in progress",
                        bg = VerifiedBlueBg,
                        fg = VerifiedBlue,
                        icon = Icons.Filled.ShoppingBag,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        label = "Users",
                        value = users.size.toString(),
                        subtitle = "$customerUsers cust • $shopkeeperUsers shop",
                        bg = FeaturedGoldBg,
                        fg = FeaturedGold,
                        icon = Icons.Filled.People,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        label = "Open Reports",
                        value = openReports.toString(),
                        subtitle = "${categories.size} categories",
                        bg = FindzoRedSoft,
                        fg = FindzoRed,
                        icon = Icons.Filled.Flag,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Registered Users Directory Preview
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Registered Accounts (${users.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (users.isEmpty()) {
                        Text(
                            text = "No user profiles recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        users.take(15).forEachIndexed { index, u ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = u.displayName.ifBlank { "Findzo User" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            u.locationLabel.takeIf { it.isNotBlank() },
                                            u.phoneNumber.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ").ifBlank { u.userId.take(12) },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (u.mode() == AppMode.SHOPKEEPER) FindzoBlueSoft else StockAvailableBg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (u.mode() == AppMode.SHOPKEEPER) "Shopkeeper" else "Customer",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (u.mode() == AppMode.SHOPKEEPER) FindzoBlueDeep else StockAvailableGreen,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (index < users.take(15).lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    subtitle: String,
    bg: Color,
    fg: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(18.dp)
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
                Text(value, style = MaterialTheme.typography.headlineMedium, color = fg, fontWeight = FontWeight.ExtraBold)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                }
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = fg, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun AdminShopsTab(
    shops: List<Shop>,
    categories: List<Category>,
    isBusy: Boolean,
    onSetVerification: (Shop, VerificationStatus) -> Unit,
    onToggleFeatured: (Shop) -> Unit,
    onToggleActive: (Shop) -> Unit,
    onDeleteShop: (Shop) -> Unit
) {
    var statusFilter by remember { mutableStateOf<VerificationStatus?>(null) }
    var searchText by remember { mutableStateOf("") }
    var shopPendingDelete by remember { mutableStateOf<Shop?>(null) }
    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }

    val filteredShops = remember(shops, statusFilter, searchText) {
        shops.filter { shop ->
            val matchesStatus = statusFilter == null || shop.verification() == statusFilter
            val q = searchText.trim()
            val matchesQuery = q.isEmpty() ||
                shop.name.contains(q, ignoreCase = true) ||
                shop.ownerName.contains(q, ignoreCase = true) ||
                shop.address.contains(q, ignoreCase = true) ||
                shop.contactPhone.contains(q, ignoreCase = true)
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Search shops by name, owner, phone...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_shops_search_input"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text("All (${shops.size})") }
                    )
                }
                items(VerificationStatus.entries) { st ->
                    val count = shops.count { it.verification() == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text("${st.label.substringBefore(" ")} ($count)") }
                    )
                }
            }
        }

        if (filteredShops.isEmpty()) {
            item {
                AdminEmptyBox(
                    icon = Icons.Filled.Storefront,
                    title = "No matching shops",
                    subtitle = "Shops registered by local shopkeepers will appear here for verification and moderation."
                )
            }
        } else {
            items(filteredShops, key = { it.id }) { shop ->
                val status = shop.verification()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        when {
                            !shop.active -> StockOutRed.copy(alpha = 0.45f)
                            status == VerificationStatus.PENDING -> StockLowAmber.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shop.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${categoryNames[shop.categoryId] ?: shop.categoryId} • Owner: ${shop.ownerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            VerificationBadge(status = status)
                        }

                        Text(
                            text = "${shop.address}\nPhone: ${shop.contactPhone} • Hours: ${shop.openingHours}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (shop.featured) {
                                Surface(color = FeaturedGoldBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "★ Featured",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FeaturedGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (!shop.active) {
                                Surface(color = StockOutBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "Hidden from App",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StockOutRed,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        // Primary Verification Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (status != VerificationStatus.VERIFIED) {
                                Button(
                                    onClick = { onSetVerification(shop, VerificationStatus.VERIFIED) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_verify_shop_${shop.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StockAvailableGreen)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Verify")
                                }
                            }
                            if (status != VerificationStatus.SUSPENDED) {
                                OutlinedButton(
                                    onClick = { onSetVerification(shop, VerificationStatus.SUSPENDED) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_suspend_shop_${shop.id}"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Block, contentDescription = null, tint = StockOutRed, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Suspend", color = StockOutRed)
                                }
                            }
                        }

                        // Secondary Moderation Controls (Feature, Hide/Show, Delete)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onToggleFeatured(shop) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_feature_shop_${shop.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (shop.featured) FeaturedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (shop.featured) "Unfeature" else "Feature")
                            }
                            TextButton(
                                onClick = { onToggleActive(shop) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_toggle_shop_active_${shop.id}")
                            ) {
                                Icon(
                                    if (shop.active) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (shop.active) "Hide" else "Show")
                            }
                            IconButton(
                                onClick = { shopPendingDelete = shop },
                                modifier = Modifier.testTag("admin_delete_shop_${shop.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete ${shop.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    shopPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { shopPendingDelete = null },
            title = { Text("Delete Shop Permanently?") },
            text = { Text("Remove \"${target.name}\" from Findzo Firestore? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteShop(target)
                        shopPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { shopPendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun AdminEmptyBox(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = FindzoBlue, modifier = Modifier.size(40.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
