package com.example.ui.screens.shopkeeper

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import kotlinx.coroutines.launch

@Composable
fun ShopkeeperInventoryScreen(
    myShops: List<Shop>,
    myProducts: List<Product>,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onQuickStockUpdate: (Product, Long, StockStatus) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    Scaffold(
        floatingActionButton = {
            if (myShops.isNotEmpty()) {
                FloatingActionButton(
                    onClick = onAddProduct,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_product")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add product")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text("Products & Stock Control", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Keep stock fresh so customers never see Unconfirmed warnings",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                        Text("No products listed yet", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = onAddProduct, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add First Product")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(myProducts, key = { it.id }) { product ->
                        val effective = product.effectiveStockStatus()
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FindItImage(
                                        imageRef = product.imageUrls.firstOrNull(),
                                        contentDescription = product.name,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        fallbackPreset = CatalogPresetImages.defaultPresetForCategory(product.categoryId)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(product.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${product.brand}${if (product.modelNumber.isNotBlank()) " • ${product.modelNumber}" else ""} • ${SearchAndGeoUtils.formatPrice(product.price)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StockStatusBadge(status = effective)
                                            Text(
                                                "Qty ${product.stockQuantity} • ${SearchAndGeoUtils.formatRelativeTime(product.stockConfirmedAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { onEditProduct(product) }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit product")
                                        }
                                        IconButton(onClick = { onDeleteProduct(product) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }

                                // Quick 4-Status Stock Freshness Actions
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
                                            leadingIcon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Confirm Available") }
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
        photoSource: PhotoSource
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    var qtyInput by remember { mutableStateOf(if (existingProduct != null) existingProduct.stockQuantity.toString() else "5") }
    var stockStatus by remember { mutableStateOf(existingProduct?.rawStatus() ?: StockStatus.AVAILABLE) }
    var staleHours by remember { mutableStateOf(existingProduct?.staleAfterHours ?: 48L) }
    var photoSource by remember { mutableStateOf(existingProduct?.source() ?: PhotoSource.CATALOG_APPROVED) }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingProduct == null) "Add New Product" else "Edit Product") },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            // Product Photos (up to 5 — Photo Picker OR Approved Catalog Images)
            Text("Product Photos (${imageUrls.size}/5)", style = MaterialTheme.typography.titleSmall)
            if (imageUrls.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(imageUrls.indices.toList()) { idx ->
                        Box(modifier = Modifier.size(86.dp)) {
                            FindItImage(
                                imageRef = imageUrls[idx],
                                contentDescription = "Product image ${idx + 1}",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = { imageUrls.removeAt(idx) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove image", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = imageUrls.size < 5,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Photos")
                }
            }
            Text("Or add approved standard catalog photo:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                label = { Text("Product Name *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input"),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it.take(80) },
                    label = { Text("Brand *") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_brand_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = modelNumber,
                    onValueChange = { modelNumber = it.take(80) },
                    label = { Text("Model Number") },
                    placeholder = { Text("For price compare") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            OutlinedTextField(
                value = altNamesInput,
                onValueChange = { altNamesInput = it.take(250) },
                label = { Text("Alternative Names (comma-separated)") },
                placeholder = { Text("e.g., powerbank, charger, battery pack") },
                modifier = Modifier.fillMaxWidth(),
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

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(1000) },
                label = { Text("Description & Specifications") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            val priceVal = priceInput.toDoubleOrNull()
            val qtyVal = qtyInput.toLongOrNull() ?: 0L
            val canSave = !isBusy && selectedShop != null && name.trim().length >= 2 && brand.trim().isNotEmpty() && priceVal != null

            Button(
                onClick = {
                    val shop = selectedShop ?: return@Button
                    val finalImages = if (imageUrls.isNotEmpty()) imageUrls.toList()
                    else listOf(CatalogPresetImages.defaultPresetForCategory(selectedCategoryId))
                    val alts = altNamesInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
                    onSave(
                        existingProduct?.id,
                        shop,
                        selectedCategoryId,
                        name,
                        brand,
                        modelNumber,
                        alts,
                        description,
                        priceVal ?: 0.0,
                        qtyVal,
                        stockStatus,
                        staleHours,
                        finalImages,
                        photoSource
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (existingProduct == null) "Publish Product" else "Save Changes")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
