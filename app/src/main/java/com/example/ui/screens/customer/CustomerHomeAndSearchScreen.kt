package com.example.ui.screens.customer

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.auth.SessionPrefs
import com.example.data.model.Category
import com.example.data.model.DEFAULT_RETAIL_CATEGORIES
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.util.LocationHelper
import com.example.ui.components.FindzoBrandLogoBadge
import com.example.ui.components.LocationSelectorSheet
import com.example.ui.components.ProductCard
import com.example.ui.components.ShopCard
import com.example.ui.components.categoryIconForKey
import com.example.ui.components.premiumClickable
import com.example.ui.components.premiumShimmerSweep
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FindzoAmber
import com.example.ui.theme.FindzoBlue
import com.example.ui.theme.FindzoBlueDeep
import com.example.ui.theme.FindzoBlueSoft
import com.example.ui.theme.FindzoChampagneGold
import com.example.ui.theme.FindzoChampagneSoft
import com.example.ui.theme.FindzoCoralRed
import com.example.ui.theme.FindzoDarkBlueTint
import com.example.ui.theme.FindzoDarkRedTint
import com.example.ui.theme.FindzoDarkYellowTint
import com.example.ui.theme.FindzoMidnight
import com.example.ui.theme.FindzoMidnightElevated
import com.example.ui.theme.FindzoRed
import com.example.ui.theme.FindzoRedSoft
import com.example.ui.theme.FindzoSapphireGlow
import com.example.ui.theme.FindzoWarmCanvas
import com.example.ui.theme.FindzoYellow
import com.example.ui.theme.FindzoYellowInk
import com.example.ui.theme.FindzoYellowSoft
import com.example.ui.viewmodel.ProductSortOption
import com.example.ui.viewmodel.ProductWithDistance
import com.example.ui.viewmodel.SearchFilterState
import com.example.ui.viewmodel.ShopWithDistance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
    profile: UserProfile,
    categories: List<Category>,
    shops: List<ShopWithDistance>,
    filteredProducts: List<ProductWithDistance>,
    allProducts: List<Product>,
    wishlistIds: Set<String>,
    unreadNotificationCount: Int,
    filters: SearchFilterState,
    isBusy: Boolean,
    isCatalogLoading: Boolean = false,
    onSearchChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onUpdateFilters: (Double?, Double?, Boolean, ProductSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onLocationUpdate: (String, Double, Double) -> Unit,
    onSilentLocationUpdate: (String, Double, Double) -> Unit = onLocationUpdate,
    onProductClick: (ProductWithDistance) -> Unit,
    onShopClick: (ShopWithDistance) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLanguageSelector: () -> Unit,
    onSeedStarterData: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showLocationSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var isAutoLocating by remember { mutableStateOf(false) }

    val homeLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            coroutineScope.launch {
                isAutoLocating = true
                val detected = LocationHelper.fetchCurrentLocation(context)
                isAutoLocating = false
                if (detected != null) {
                    onSilentLocationUpdate(detected.label, detected.latitude, detected.longitude)
                }
            }
        }
    }

    // Automatically detect and show the user's real current GPS location on Home launch
    LaunchedEffect(profile.userId) {
        if (LocationHelper.hasLocationPermission(context)) {
            if (LocationHelper.isLocationEnabled(context)) {
                isAutoLocating = true
                val detected = LocationHelper.fetchCurrentLocation(context)
                isAutoLocating = false
                if (detected != null) {
                    onSilentLocationUpdate(detected.label, detected.latitude, detected.longitude)
                }
            }
        } else if (!SessionPrefs.hasAskedLocationOnce(context)) {
            SessionPrefs.setAskedLocationOnce(context, true)
            homeLocationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val submitSearch: (String) -> Unit = { rawQuery ->
        val trimmed = rawQuery.trim()
        if (trimmed.isNotEmpty()) {
            onCommitSearch(trimmed)
        }
        keyboardController?.hide()
        focusManager.clearFocus()
        coroutineScope.launch {
            listState.animateScrollToItem(0)
        }
    }

    val displayCategories = remember(categories) {
        if (categories.isNotEmpty()) categories
        else DEFAULT_RETAIL_CATEGORIES.map {
            Category(id = it.id, name = it.name, iconKey = it.iconKey, sortOrder = it.sortOrder, active = true)
        }
    }
    val categoryNameMap = remember(displayCategories) { displayCategories.associate { it.id to it.name } }

    val isSearchingOrFiltering = filters.query.isNotBlank() ||
        filters.selectedCategoryId != null ||
        filters.maxPrice != null ||
        filters.maxDistanceKm != null ||
        filters.onlyAvailable

    BackHandler(enabled = isSearchingOrFiltering) {
        onClearFilters()
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    // Dynamic search suggestions based on real Firestore products & alternative names
    val liveSuggestions = remember(filters.query, allProducts) {
        val q = filters.query.trim().lowercase()
        if (q.length < 2) emptyList()
        else {
            buildSet {
                allProducts.forEach { p ->
                    if (p.name.lowercase().contains(q)) add(p.name)
                    if (p.brand.lowercase().contains(q)) add(p.brand)
                    if (p.modelNumber.lowercase().contains(q)) add("${p.brand} ${p.modelNumber}")
                    p.alternativeNames.filter { it.lowercase().contains(q) }.forEach { add(it) }
                }
            }.filterNot { it.equals(filters.query.trim(), ignoreCase = true) }.take(5)
        }
    }

    val quickExampleSearches = remember(allProducts) {
        allProducts
            .mapNotNull { product ->
                product.name.trim().split(Regex("\\s+")).take(2).joinToString(" ").takeIf { it.isNotBlank() }
            }
            .distinct()
            .take(5)
    }

    val featuredShops = remember(shops) { shops.filter { it.shop.featured } }
    val recentlyAdded = remember(filteredProducts) {
        filteredProducts.sortedByDescending { it.product.createdAt?.toDate()?.time ?: 0L }.take(6)
    }

    val isDark = isSystemInDarkTheme()
    val canvasColor = MaterialTheme.colorScheme.background
    val luxuryHeaderGradient = remember {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to FindzoMidnight,
                0.55f to FindzoMidnightElevated,
                1.0f to FindzoBlue
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasColor)
            .drawBehind {
                // Ultra-subtle ambient sapphire mist at the top of the porcelain/obsidian canvas
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            FindzoSapphireGlow.copy(alpha = if (isDark) 0.12f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.22f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.85f, size.height * 0.22f)
                )
            }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Luxury Midnight Sapphire Executive Header with Brand Emblem, Location & Search
            item {
                Surface(
                    shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp),
                    color = Color.Transparent,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(luxuryHeaderGradient)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            FindzoChampagneGold.copy(alpha = 0.22f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.88f, size.height * 0.14f),
                                        radius = size.width * 0.45f
                                    ),
                                    radius = size.width * 0.45f,
                                    center = Offset(size.width * 0.88f, size.height * 0.14f)
                                )
                            }
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showLocationSheet = true }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("location_selector_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                FindzoBrandLogoBadge(
                                    size = 44.dp,
                                    cornerRadius = 13.dp,
                                    showSpecularSheen = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = "Select location",
                                            tint = FindzoChampagneGold,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = strings.findzoNearby,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FindzoChampagneSoft,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (isAutoLocating && profile.locationLabel == "Central Market Area") {
                                                "Detecting current location..."
                                            } else {
                                                profile.locationLabel
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = FindzoChampagneGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable(onClick = onOpenLanguageSelector)
                                        .testTag("home_language_selector_button"),
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Language,
                                            contentDescription = strings.languageLabel,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = currentLanguage.shortBadge,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                ) {
                                    IconButton(
                                        onClick = onOpenNotifications,
                                        modifier = Modifier.testTag("notifications_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotificationCount > 0) {
                                                    Badge(
                                                        containerColor = FindzoRed,
                                                        contentColor = Color.White
                                                    ) {
                                                        Text(unreadNotificationCount.coerceAtMost(99).toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Notifications,
                                                contentDescription = "Notifications",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Search Bar ("What are you looking for?")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = filters.query,
                                onValueChange = onSearchChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("product_search_input"),
                                placeholder = {
                                    Text(
                                        text = strings.searchPlaceholder,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    IconButton(
                                        onClick = { submitSearch(filters.query) },
                                        modifier = Modifier.testTag("search_submit_icon_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Search,
                                            contentDescription = "Search products",
                                            tint = FindzoBlue
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (filters.query.isNotEmpty()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onSearchChange("") },
                                                modifier = Modifier.testTag("clear_search_button")
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                            }
                                            IconButton(
                                                onClick = { submitSearch(filters.query) },
                                                modifier = Modifier.testTag("search_go_button")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(FindzoBlue),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                        contentDescription = "Run search",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.7f),
                                    focusedBorderColor = FindzoYellow
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { submitSearch(filters.query) },
                                    onDone = { submitSearch(filters.query) }
                                )
                            )

                            val hasActiveFilter = filters.maxPrice != null || filters.maxDistanceKm != null || filters.onlyAvailable
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (hasActiveFilter) FindzoRed else FindzoYellow,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (hasActiveFilter) Color.White else FindzoYellowSoft
                                )
                            ) {
                                IconButton(
                                    onClick = { showFilterSheet = true },
                                    modifier = Modifier.testTag("open_filters_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = "Filter and sort products",
                                        tint = if (hasActiveFilter) Color.White else FindzoBlueDeep
                                    )
                                }
                            }
                        }

                        // Live Search Suggestions
                        if (liveSuggestions.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(liveSuggestions) { suggestion ->
                                    SuggestionChip(
                                        onClick = {
                                            onSearchChange(suggestion)
                                            submitSearch(suggestion)
                                        },
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                            labelColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        label = { Text(suggestion, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category Strip: keep visible on discovery feed or when browsing by category,
            // and collapse during text-only search so search results appear immediately above the fold
            if (filters.query.isBlank() || filters.selectedCategoryId != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(20.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(FindzoBlue, FindzoYellow, FindzoRed)
                                            )
                                        )
                                )
                                Text(
                                    text = strings.categoriesTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (filters.selectedCategoryId != null) {
                                TextButton(onClick = { onCategorySelect(null) }) {
                                    Text(strings.allCategories, color = FindzoBlue)
                                }
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(displayCategories, key = { _, cat -> cat.id }) { _, category ->
                                val selected = filters.selectedCategoryId == category.id
                                val chipBg by animateColorAsState(
                                    targetValue = if (selected) FindzoMidnight else MaterialTheme.colorScheme.surface,
                                    animationSpec = tween(200),
                                    label = "cat_chip_bg"
                                )
                                val chipBorder by animateColorAsState(
                                    targetValue = if (selected) FindzoChampagneGold else MaterialTheme.colorScheme.outlineVariant,
                                    animationSpec = tween(200),
                                    label = "cat_chip_border"
                                )
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .premiumClickable {
                                            onCategorySelect(if (selected) null else category.id)
                                        }
                                        .testTag("category_chip_${category.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = chipBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = chipBorder
                                    ),
                                    shadowElevation = if (selected) 4.dp else 1.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) FindzoChampagneGold.copy(alpha = 0.22f)
                                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = categoryIconForKey(category.iconKey),
                                                contentDescription = null,
                                                tint = if (selected) FindzoChampagneGold else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = strings.categoryNames[category.id] ?: category.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recently Searched Chips
            if (profile.recentSearches.isNotEmpty() && !isSearchingOrFiltering) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.recentlySearched,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(profile.recentSearches) { term ->
                                SuggestionChip(
                                    onClick = {
                                        onSearchChange(term)
                                        submitSearch(term)
                                    },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                    ),
                                    icon = {
                                        Icon(
                                            Icons.Filled.History,
                                            contentDescription = null,
                                            tint = FindzoBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(term) }
                                )
                            }
                        }
                    }
                }
            }

            // ALWAYS handle active Search / Filter FIRST so searching immediately responds even if catalog is empty
            if (isSearchingOrFiltering) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("search_results_header"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, FindzoBlue.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val headerTitle = when {
                                    filters.query.isNotBlank() ->
                                        "Results for \"${filters.query.trim()}\""
                                    filters.selectedCategoryId != null -> {
                                        val catName = strings.categoryNames[filters.selectedCategoryId]
                                            ?: categoryNameMap[filters.selectedCategoryId]
                                            ?: "Selected Category"
                                        catName
                                    }
                                    else -> "Filtered Nearby Products"
                                }
                                Text(
                                    text = headerTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isCatalogLoading && allProducts.isEmpty()) {
                                        "Searching nearby shops..."
                                    } else {
                                        "${filteredProducts.size} matching product${if (filteredProducts.size == 1) "" else "s"} • ${filters.sortBy.label}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    onClearFilters()
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.testTag("reset_search_filters_button")
                            ) {
                                Text(strings.reset, color = FindzoRed, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (isCatalogLoading && filteredProducts.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = FindzoBlue)
                                Text(
                                    text = "Searching nearby shops...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (filteredProducts.isEmpty() && allProducts.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("search_empty_catalog_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            ),
                            border = BorderStroke(1.dp, FindzoAmber.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = FindzoBlue,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = if (filters.query.isNotBlank()) {
                                        "No products found for \"${filters.query.trim()}\""
                                    } else {
                                        strings.noMatchesFound
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Your local Findzo marketplace catalog is currently empty. Load starter nearby shops & products to see instant search results.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onSeedStarterData,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("search_empty_seed_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FindzoBlue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(if (isBusy) "Loading into Firestore..." else strings.loadStarterData)
                                }
                                OutlinedButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("search_empty_clear_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(strings.reset)
                                }
                            }
                        }
                    }
                } else if (filteredProducts.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("search_no_matches_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = FindzoBlue,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (filters.query.isNotBlank()) {
                                        "No nearby matches for \"${filters.query.trim()}\""
                                    } else {
                                        strings.noMatchesFound
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Try a different product name, brand, model number, or widen your distance and price filters.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (quickExampleSearches.isNotEmpty()) {
                                    Text(
                                        text = "Available nearby — tap to search:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FindzoBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(quickExampleSearches) { sample ->
                                            SuggestionChip(
                                                onClick = {
                                                    onClearFilters()
                                                    onSearchChange(sample)
                                                    submitSearch(sample)
                                                },
                                                label = { Text(sample, maxLines = 1) }
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("search_no_match_reset_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(strings.reset)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.product.id }) { item ->
                        ProductCard(
                            item = item,
                            isWishlisted = item.product.id in wishlistIds,
                            onClick = { onProductClick(item) },
                            onToggleWishlist = { onToggleWishlist(item.product) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            } else {
                // Brand-new Findzo Spotlight Hero Banner (replaces the old empty-catalog setup banner)
                item {
                    val hasCatalog = shops.isNotEmpty() || allProducts.isNotEmpty()
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("findzo_spotlight_banner"),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        border = BorderStroke(1.dp, FindzoYellow.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(206.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_findzo_promo_banner_1797490495765),
                                contentDescription = "Findzo local shopping spotlight banner",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0.0f to FindzoBlueDeep.copy(alpha = 0.94f),
                                                0.54f to FindzoBlueDeep.copy(alpha = 0.72f),
                                                1.0f to Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = FindzoYellow
                                ) {
                                    Text(
                                        text = strings.spotlightBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = FindzoBlueDeep,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(0.68f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.spotlightTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = strings.spotlightSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (hasCatalog) {
                                            onUpdateFilters(
                                                filters.maxPrice,
                                                filters.maxDistanceKm,
                                                true,
                                                ProductSortOption.NEAREST
                                            )
                                        } else {
                                            onSeedStarterData()
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("spotlight_cta_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FindzoYellow,
                                        contentColor = FindzoBlueDeep
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isBusy -> "Loading nearby shops..."
                                            hasCatalog -> strings.browseInStockNow
                                            else -> strings.discoverNearbyShops
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // When catalog has no shops yet, show vibrant tri-color Findzo benefits + Popular Local Searches
                if (shops.isEmpty() && allProducts.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FindzoBenefitTile(
                                icon = Icons.Filled.CompareArrows,
                                title = strings.perkCompareTitle,
                                subtitle = strings.perkCompareDesc,
                                accentColor = FindzoBlue,
                                softColor = FindzoBlueSoft,
                                modifier = Modifier.weight(1f)
                            )
                            FindzoBenefitTile(
                                icon = Icons.Filled.Verified,
                                title = strings.perkStockTitle,
                                subtitle = strings.perkStockDesc,
                                accentColor = FindzoAmber,
                                softColor = FindzoYellowSoft,
                                modifier = Modifier.weight(1f)
                            )
                            FindzoBenefitTile(
                                icon = Icons.Filled.ShoppingBag,
                                title = strings.perkPickupTitle,
                                subtitle = strings.perkPickupDesc,
                                accentColor = FindzoRed,
                                softColor = FindzoRedSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        val trendingTerms = listOf("Ghee", "Power Bank", "Earbuds", "Coffee", "Kettle", "USB-C Cable")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = FindzoRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.trendingSearchesTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(trendingTerms) { term ->
                                    SuggestionChip(
                                        onClick = {
                                            onSearchChange(term)
                                            submitSearch(term)
                                        },
                                        modifier = Modifier.testTag("trending_chip_${term.lowercase().replace(" ", "_")}"),
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                            labelColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        icon = {
                                            Icon(
                                                Icons.Filled.Search,
                                                contentDescription = null,
                                                tint = FindzoBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(term, fontWeight = FontWeight.Medium) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Discovery Home Feed
                if (featuredShops.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = strings.featuredShops,
                            subtitle = strings.featuredShopsSubtitle,
                            accentColor = FindzoAmber
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(featuredShops, key = { it.shop.id }) { shopItem ->
                                ShopCard(
                                    item = shopItem,
                                    categoryName = strings.categoryNames[shopItem.shop.categoryId]
                                        ?: categoryNameMap[shopItem.shop.categoryId]
                                        ?: "Local Store",
                                    onClick = { onShopClick(shopItem) },
                                    modifier = Modifier.width(290.dp)
                                )
                            }
                        }
                    }
                }

                if (shops.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = strings.nearbyPopularShops,
                            subtitle = strings.nearbyPopularShopsSubtitle,
                            accentColor = FindzoBlue
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(shops.take(8), key = { it.shop.id }) { shopItem ->
                                ShopCard(
                                    item = shopItem,
                                    categoryName = strings.categoryNames[shopItem.shop.categoryId]
                                        ?: categoryNameMap[shopItem.shop.categoryId]
                                        ?: "Local Store",
                                    onClick = { onShopClick(shopItem) },
                                    modifier = Modifier.width(290.dp)
                                )
                            }
                        }
                    }
                }

                if (filteredProducts.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = strings.popularProducts,
                            subtitle = strings.popularProductsSubtitle,
                            accentColor = FindzoRed
                        )
                    }
                    items(filteredProducts.take(10), key = { it.product.id }) { item ->
                        ProductCard(
                            item = item,
                            isWishlisted = item.product.id in wishlistIds,
                            onClick = { onProductClick(item) },
                            onToggleWishlist = { onToggleWishlist(item.product) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                if (recentlyAdded.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = strings.recentlyAddedProducts,
                            subtitle = strings.recentlyAddedSubtitle,
                            accentColor = FindzoBlue
                        )
                    }
                    items(recentlyAdded, key = { "recent_${it.product.id}" }) { item ->
                        ProductCard(
                            item = item,
                            isWishlisted = item.product.id in wishlistIds,
                            onClick = { onProductClick(item) },
                            onToggleWishlist = { onToggleWishlist(item.product) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showLocationSheet) {
        LocationSelectorSheet(
            currentLabel = profile.locationLabel,
            onLocationSelected = onLocationUpdate,
            onDismiss = { showLocationSheet = false }
        )
    }

    if (showFilterSheet) {
        FilterAndSortBottomSheet(
            current = filters,
            onApply = { maxPrice, maxDist, avail, sort ->
                onUpdateFilters(maxPrice, maxDist, avail, sort)
                showFilterSheet = false
            },
            onReset = {
                onClearFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

private data class QuadColor(
    val accent: Color,
    val soft: Color,
    val tint: Color,
    val onAccent: Color
)

@Composable
private fun FindzoBenefitTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    softColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(softColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    accentColor: Color = FindzoBlue
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accentColor)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterAndSortBottomSheet(
    current: SearchFilterState,
    onApply: (Double?, Double?, Boolean, ProductSortOption) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSort by remember { mutableStateOf(current.sortBy) }
    var maxPrice by remember { mutableStateOf(current.maxPrice) }
    var maxDistance by remember { mutableStateOf(current.maxDistanceKm) }
    var onlyAvailable by remember { mutableStateOf(current.onlyAvailable) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.FilterList, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Sort & Filter", style = MaterialTheme.typography.titleLarge)
                }
                TextButton(onClick = onReset) { Text("Reset All") }
            }

            Text("Sort By", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProductSortOption.entries.forEach { option ->
                    FilterChip(
                        selected = selectedSort == option,
                        onClick = { selectedSort = option },
                        label = { Text(option.label) }
                    )
                }
            }

            Text("Max Distance", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "Any", 1.0 to "1 km", 3.0 to "3 km", 10.0 to "10 km").forEach { (km, label) ->
                    FilterChip(
                        selected = maxDistance == km,
                        onClick = { maxDistance = km },
                        label = { Text(label) }
                    )
                }
            }

            Text("Max Price", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "Any", 500.0 to "≤ ₹500", 2000.0 to "≤ ₹2,000", 5000.0 to "≤ ₹5,000").forEach { (price, label) ->
                    FilterChip(
                        selected = maxPrice == price,
                        onClick = { maxPrice = price },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Confirmed In-Stock Only", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Hide out-of-stock and stale unconfirmed items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = onlyAvailable, onCheckedChange = { onlyAvailable = it })
            }

            Button(
                onClick = { onApply(maxPrice, maxDistance, onlyAvailable, selectedSort) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_filters_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Apply Filters")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
