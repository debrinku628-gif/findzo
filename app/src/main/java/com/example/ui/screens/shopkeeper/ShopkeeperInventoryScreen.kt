package com.example.ui.screens.shopkeeper

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogPresetImages
import com.example.data.model.Category
import com.example.data.model.DEFAULT_RETAIL_CATEGORIES
import com.example.data.model.PhotoSource
import com.example.data.model.Product
import com.example.data.model.Shop
import com.example.data.model.StockStatus
import com.example.data.util.SearchAndGeoUtils
import com.example.ui.components.FindItImage
import com.example.ui.components.StockStatusBadge
import com.example.ui.theme.FeaturedGoldBg
import com.example.ui.theme.StarYellow
import com.example.ui.theme.StockAvailableBg
import com.example.ui.theme.StockAvailableGreen
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ShopkeeperInventoryScreen(
    myShops: List<Shop>,
    myProducts: List<Product>,
    categories: List<Category> = emptyList(),
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onQuickStockUpdate: (Product, Long, StockStatus) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }

    val shopsById = remember(myShops) { myShops.associateBy { it.id } }
    val categoryNameMap = remember(categories) {
        val base = DEFAULT_RETAIL_CATEGORIES.associate { it.id to it.name }.toMutableMap()
        categories.forEach { base[it.id] = it.name }
        base
    }
    val usedCategoryIds = remember(myProducts) {
        myProducts.map { it.categoryId }.distinct()
    }
    val filteredProducts = remember(myProducts, selectedCategoryId) {
        if (selectedCategoryId == null) myProducts
        else myProducts.filter { it.categoryId == selectedCategoryId }
    }
    val primaryShop = myShops.firstOrNull()

    Scaffold(
        floatingActionButton = {
            if (myShops.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddProduct,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add Item", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_product")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Zomato/Swiggy-Style Store Menu Header
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = primaryShop?.let { "${it.name} Catalog" } ?: "Store Menu & Items",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${myProducts.size} item${if (myProducts.size == 1) "" else "s"} listed • Add items one by one with photo & price",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (primaryShop != null) {
                            val ratingVal = if (primaryShop.googleListed) primaryShop.googleRating else primaryShop.findItAverageRating
                            val ratingCnt = if (primaryShop.googleListed) primaryShop.googleReviewCount ?: 0L else primaryShop.findItReviewCount
                            if (ratingVal != null && ratingVal > 0.0) {
                                Surface(
                                    color = FeaturedGoldBg,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = String.format(Locale.US, "%.1f", ratingVal),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (ratingCnt > 0L) {
                                            Text(
                                                text = "($ratingCnt)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (usedCategoryIds.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { selectedCategoryId = null },
                                    label = { Text("All (${myProducts.size})") }
                                )
                            }
                            items(usedCategoryIds, key = { it }) { catId ->
                                val count = myProducts.count { it.categoryId == catId }
                                FilterChip(
                                    selected = selectedCategoryId == catId,
                                    onClick = { selectedCategoryId = catId },
                                    label = { Text("${categoryNameMap[catId] ?: "Items"} ($count)") }
                                )
                            }
                        }
                    }
                }
            }

            if (myShops.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Register your physical shop in the My Shop tab first before adding products.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (myProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(52.dp)
                        )
                        Text("Build Your Shop Menu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Add your items one by one with pictures, prices, and stock so customers can browse your shop like Zomato or Swiggy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onAddProduct,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add First Item")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        val effective = product.effectiveStockStatus()
                        val shop = shopsById[product.shopId]
                        val ratingValue = when {
                            shop == null -> null
                            shop.googleListed -> shop.googleRating?.takeIf { it > 0.0 }
                            shop.findItReviewCount > 0L -> shop.findItAverageRating.takeIf { it > 0.0 }
                            else -> null
                        }
                        val ratingCount = when {
                            shop == null -> 0L
                            shop.googleListed -> shop.googleReviewCount ?: 0L
                            else -> shop.findItReviewCount
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Zomato / Swiggy horizontal menu item row: Details + Price + Rating on left, Item Picture on right
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            StockStatusBadge(status = effective)
                                            Text(
                                                text = categoryNameMap[product.categoryId] ?: "Item",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Text(
                                            text = product.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = SearchAndGeoUtils.formatPrice(product.price),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            if (ratingValue != null) {
                                                Surface(
                                                    color = FeaturedGoldBg,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Star,
                                                            contentDescription = null,
                                                            tint = StarYellow,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = String.format(Locale.US, "%.1f", ratingValue) +
                                                                if (ratingCount > 0L) " ($ratingCount)" else "",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (product.description.isNotBlank()) {
                                            Text(
                                                text = product.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Text(
                                            text = "${product.brand}${if (product.modelNumber.isNotBlank()) " • ${product.modelNumber}" else ""} • Qty ${product.stockQuantity}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FindItImage(
                                            imageRef = product.imageUrls.firstOrNull(),
                                            contentDescription = product.name,
                                            modifier = Modifier
                                                .size(96.dp)
                                                .clip(RoundedCornerShape(16.dp)),
                                            fallbackPreset = CatalogPresetImages.defaultPresetForCategory(product.categoryId)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(onClick = { onEditProduct(product) }) {
                                                Icon(
                                                    Icons.Filled.Edit,
                                                    contentDescription = "Edit ${product.name}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { onDeleteProduct(product) }) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = "Delete ${product.name}",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                                // Quick 1-Tap Stock Freshness Controls
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = effective == StockStatus.AVAILABLE,
                                            onClick = {
                                                onQuickStockUpdate(
                                                    product,
                                                    product.stockQuantity.coerceAtLeast(5L),
                                                    StockStatus.AVAILABLE
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            },
                                            label = { Text("In Stock") }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = effective == StockStatus.LOW_STOCK,
                                            onClick = {
                                                onQuickStockUpdate(
                                                    product,
                                                    product.stockQuantity.coerceIn(1L, 3L),
                                                    StockStatus.LOW_STOCK
                                                )
                                            },
                                            label = { Text("Low Stock") }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = effective == StockStatus.OUT_OF_STOCK,
                                            onClick = { onQuickStockUpdate(product, 0L, StockStatus.OUT_OF_STOCK) },
                                            label = { Text("Out of Stock") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorScreen(
    existingProduct: Product?,
    myShops: List<Shop>,
    categories: List<Category>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
        existingId: String?,
        shop: Shop,
        categoryId: String,
        name: String,
        brand: String,
        modelNumber: String,
        altNames: List<String>,
        description: String,
        price: Double,
        stockQty: Long,
        stockStatus: StockStatus,
        staleAfterHours: Long,
        imageUrls: List<String>,
        photoSource: PhotoSource,
        addAnother: Boolean,
        onSavedCallback: () -> Unit
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val displayCategories = remember(categories) {
        if (categories.isNotEmpty()) categories
        else DEFAULT_RETAIL_CATEGORIES.map { Category(id = it.id, name = it.name, iconKey = it.iconKey, sortOrder = it.sortOrder) }
    }

    var selectedShopId by remember { mutableStateOf(existingProduct?.shopId ?: myShops.firstOrNull()?.id.orEmpty()) }
    var selectedCategoryId by remember { mutableStateOf(existingProduct?.categoryId ?: displayCategories.first().id) }
    var name by remember { mutableStateOf(existingProduct?.name.orEmpty()) }
    var brand by remember { mutableStateOf(existingProduct?.brand.orEmpty()) }
    var modelNumber by remember { mutableStateOf(existingProduct?.modelNumber.orEmpty()) }
    var altNamesInput by remember { mutableStateOf(existingProduct?.alternativeNames?.joinToString(", ").orEmpty()) }
    var description by remember { mutableStateOf(existingProduct?.description.orEmpty()) }
    var priceInput by remember { mutableStateOf(if (existingProduct != null) existingProduct.price.toString() else "") }
    var qtyInput by remember { mutableStateOf(if (existingProduct != null) existingProduct.stockQuantity.toString() else "10") }
    var stockStatus by remember { mutableStateOf(existingProduct?.rawStatus() ?: StockStatus.AVAILABLE) }
    var staleHours by remember { mutableStateOf(existingProduct?.staleAfterHours ?: 48L) }
    var photoSource by remember { mutableStateOf(existingProduct?.source() ?: PhotoSource.CATALOG_APPROVED) }
    var itemsAddedInSession by remember { mutableIntStateOf(0) }

    val imageUrls = remember {
        mutableStateListOf<String>().apply {
            if (existingProduct != null && existingProduct.imageUrls.isNotEmpty()) {
                addAll(existingProduct.imageUrls.take(5))
            }
        }
    }

    // Zero-permission Android Photo Picker (up to 5 real shopkeeper product photos)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val remaining = (5 - imageUrls.size).coerceAtLeast(0)
                uris.take(remaining).forEach { uri ->
                    val encoded = SearchAndGeoUtils.compressUriToDataUri(context, uri)
                    if (encoded != null) {
                        imageUrls.add(encoded)
                        photoSource = PhotoSource.SHOP_UPLOAD
                    }
                }
            }
        }
    }

    val selectedShop = myShops.firstOrNull { it.id == selectedShopId } ?: myShops.firstOrNull()

    fun resetFormForNextItem() {
        name = ""
        brand = ""
        modelNumber = ""
        altNamesInput = ""
        description = ""
        priceInput = ""
        qtyInput = "10"
        stockStatus = StockStatus.AVAILABLE
        photoSource = PhotoSource.CATALOG_APPROVED
        imageUrls.clear()
        itemsAddedInSession += 1
        scope.launch {
            scrollState.animateScrollTo(0)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (existingProduct == null) "Add Menu Items" else "Edit Item")
                        if (existingProduct == null && selectedShop != null) {
                            Text(
                                text = "Adding to ${selectedShop.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (itemsAddedInSession > 0 && existingProduct == null) {
                Surface(
                    color = StockAvailableBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StockAvailableGreen, modifier = Modifier.size(20.dp))
                        Text(
                            text = "$itemsAddedInSession item${if (itemsAddedInSession == 1) "" else "s"} added! Add your next item below or tap Back when done.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StockAvailableGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (myShops.size > 1) {
                Text("Select Shop", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(myShops, key = { it.id }) { shop ->
                        FilterChip(
                            selected = selectedShopId == shop.id,
                            onClick = { selectedShopId = shop.id },
                            label = { Text(shop.name) }
                        )
                    }
                }
            }

            // Prominent Zomato/Swiggy-Style Item Picture Upload Card
            Text("Item Pictures (${imageUrls.size}/5)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (imageUrls.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("upload_item_photo_box"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Upload item picture",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tap to Upload Item Photo",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Add up to 5 clear photos customers will see on your menu",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(imageUrls.indices.toList()) { idx ->
                        Box(modifier = Modifier.size(96.dp)) {
                            FindItImage(
                                imageRef = imageUrls[idx],
                                contentDescription = "Product image ${idx + 1}",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            IconButton(
                                onClick = { imageUrls.removeAt(idx) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove image", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = imageUrls.size < 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add More Photos (${imageUrls.size}/5)")
                }
            }

            Text("Or pick a quick catalog photo:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CatalogPresetImages.allPresets) { (presetKey, label) ->
                    FilterChip(
                        selected = presetKey in imageUrls,
                        onClick = {
                            if (presetKey !in imageUrls && imageUrls.size < 5) {
                                imageUrls.add(presetKey)
                                if (imageUrls.none { it.startsWith("data:image") }) {
                                    photoSource = PhotoSource.CATALOG_APPROVED
                                }
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(displayCategories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(120) },
                label = { Text("Item / Product Name *") },
                placeholder = { Text("e.g., Samsung 25W Charger or Paneer Tikka") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input"),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Price (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Stock Qty *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it.take(80) },
                    label = { Text("Brand (optional)") },
                    placeholder = { Text(selectedShop?.name ?: "Shop brand") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_brand_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = modelNumber,
                    onValueChange = { modelNumber = it.take(80) },
                    label = { Text("Model / Size") },
                    placeholder = { Text("e.g., 500g / M34") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(1000) },
                label = { Text("Item Description") },
                placeholder = { Text("Short details customers see on your menu") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            OutlinedTextField(
                value = altNamesInput,
                onValueChange = { altNamesInput = it.take(250) },
                label = { Text("Search Keywords (comma-separated, optional)") },
                placeholder = { Text("e.g., charger, fast adapter, c-type") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text("Stock Status", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StockStatus.entries) { status ->
                    FilterChip(
                        selected = stockStatus == status,
                        onClick = { stockStatus = status },
                        label = { Text(status.label) }
                    )
                }
            }

            Text("Auto-mark Unconfirmed if not updated within:", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(24L to "24 hrs", 48L to "48 hrs", 72L to "72 hrs").forEach { (hrs, label) ->
                    FilterChip(
                        selected = staleHours == hrs,
                        onClick = { staleHours = hrs },
                        label = { Text(label) }
                    )
                }
            }

            val priceVal = priceInput.toDoubleOrNull()
            val qtyVal = qtyInput.toLongOrNull() ?: 0L
            val canSave = !isBusy && selectedShop != null && name.trim().length >= 2 && priceVal != null

            fun triggerSave(addAnother: Boolean) {
                val shop = selectedShop ?: return
                val finalImages = if (imageUrls.isNotEmpty()) imageUrls.toList()
                else listOf(CatalogPresetImages.defaultPresetForCategory(selectedCategoryId))
                val alts = altNamesInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
                val resolvedBrand = brand.trim().ifBlank { shop.name.trim().ifBlank { "Local Store" } }
                onSave(
                    existingProduct?.id,
                    shop,
                    selectedCategoryId,
                    name,
                    resolvedBrand,
                    modelNumber,
                    alts,
                    description,
                    priceVal ?: 0.0,
                    qtyVal,
                    stockStatus,
                    staleHours,
                    finalImages,
                    photoSource,
                    addAnother
                ) {
                    if (addAnother) {
                        resetFormForNextItem()
                    }
                }
            }

            if (existingProduct == null) {
                Button(
                    onClick = { triggerSave(addAnother = true) },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_and_add_next_product_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save & Add Next Item", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { triggerSave(addAnother = false) },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_product_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save & Finish", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = { triggerSave(addAnother = false) },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_product_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
