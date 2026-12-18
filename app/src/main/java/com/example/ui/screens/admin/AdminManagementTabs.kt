package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.ReportItem
import com.example.data.model.Reservation
import com.example.data.model.ReservationStatus
import com.example.data.model.Review
import com.example.data.util.SearchAndGeoUtils
import com.example.ui.components.ReservationStatusBadge
import com.example.ui.theme.FindzoBlue
import com.example.ui.theme.FindzoRed
import com.example.ui.theme.FindzoRedSoft
import com.example.ui.theme.StockAvailableBg
import com.example.ui.theme.StockAvailableGreen
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.ui.theme.StockUnconfirmedBg
import com.example.ui.theme.StockUnconfirmedSlate

private val AVAILABLE_ICON_KEYS = listOf(
    "groceries" to "Groceries",
    "electronics" to "Electronics",
    "computers" to "Computers",
    "hardware" to "Hardware",
    "stationery" to "Stationery",
    "clothing" to "Clothing",
    "home" to "Home",
    "auto" to "Auto",
    "books" to "Books",
    "sports" to "Sports",
    "store" to "General"
)

@Composable
internal fun AdminCategoriesTab(
    categories: List<Category>,
    isBusy: Boolean,
    onCreateCategory: (String, String, Long) -> Unit,
    onToggleCategoryActive: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = { showAddDialog = true },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_add_category_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FindzoBlue)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add New Retail Category")
            }
        }

        if (categories.isEmpty()) {
            item {
                AdminEmptyBox(
                    icon = Icons.Filled.Category,
                    title = "No categories yet",
                    subtitle = "Create retail categories so customers and shopkeepers can organize local products."
                )
            }
        } else {
            items(categories, key = { it.id }) { cat ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Order #${cat.sortOrder} • Icon: ${cat.iconKey} • ${if (cat.active) "Active" else "Hidden"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = cat.active,
                                onCheckedChange = { onToggleCategoryActive(cat) },
                                modifier = Modifier.testTag("admin_toggle_category_${cat.id}")
                            )
                            IconButton(
                                onClick = { categoryToDelete = cat },
                                modifier = Modifier.testTag("admin_delete_category_${cat.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete ${cat.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var nameInput by remember { mutableStateOf("") }
        var iconKeyInput by remember { mutableStateOf("store") }
        var sortInput by remember { mutableStateOf(((categories.maxOfOrNull { it.sortOrder } ?: 10L) + 1L).coerceAtMost(100L).toString()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(80) },
                        label = { Text("Category Name") },
                        placeholder = { Text("e.g., Pharmacy & Wellness") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_category_name_input")
                    )
                    OutlinedTextField(
                        value = sortInput,
                        onValueChange = { sortInput = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Sort Order (0-100)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Icon Style", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AVAILABLE_ICON_KEYS) { (key, label) ->
                            FilterChip(
                                selected = iconKeyInput == key,
                                onClick = { iconKeyInput = key },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val order = sortInput.toLongOrNull()?.coerceIn(0L, 100L) ?: 11L
                        onCreateCategory(nameInput.trim(), iconKeyInput, order)
                        showAddDialog = false
                    },
                    enabled = nameInput.trim().length >= 2,
                    modifier = Modifier.testTag("admin_confirm_create_category")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    categoryToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Delete Category?") },
            text = { Text("Remove \"${target.name}\" from Findzo categories?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(target)
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun AdminModerationTab(
    reports: List<ReportItem>,
    reviews: List<Review>,
    onUpdateReportStatus: (ReportItem, String) -> Unit,
    onDeleteReport: (ReportItem) -> Unit,
    onToggleReviewActive: (Review) -> Unit,
    onDeleteReview: (Review) -> Unit
) {
    var showReviews by remember { mutableStateOf(false) }
    var reviewToDelete by remember { mutableStateOf<Review?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showReviews,
                    onClick = { showReviews = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_subtab_reports"),
                    leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Reports (${reports.size})") }
                )
                FilterChip(
                    selected = showReviews,
                    onClick = { showReviews = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_subtab_reviews"),
                    leadingIcon = { Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Reviews (${reviews.size})") }
                )
            }
        }

        if (!showReviews) {
            if (reports.isEmpty()) {
                item {
                    AdminEmptyBox(
                        icon = Icons.Filled.Flag,
                        title = "No abuse reports",
                        subtitle = "Flagged reviews, shops, or products reported by users will appear here."
                    )
                }
            } else {
                items(reports, key = { it.id }) { report ->
                    val statusBg = when (report.status) {
                        "OPEN" -> FindzoRedSoft
                        "REVIEWED" -> StockAvailableBg
                        else -> StockUnconfirmedBg
                    }
                    val statusFg = when (report.status) {
                        "OPEN" -> FindzoRed
                        "REVIEWED" -> StockAvailableGreen
                        else -> StockUnconfirmedSlate
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${report.targetType}: ${report.reason}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(color = statusBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = report.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusFg,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (report.details.isNotBlank()) {
                                Text(report.details, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = "Target ID: ${report.targetId} • ${SearchAndGeoUtils.formatRelativeTime(report.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (report.status != "REVIEWED") {
                                        TextButton(
                                            onClick = { onUpdateReportStatus(report, "REVIEWED") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_mark_report_reviewed_${report.id}")
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reviewed")
                                        }
                                    }
                                    if (report.status != "DISMISSED") {
                                        TextButton(
                                            onClick = { onUpdateReportStatus(report, "DISMISSED") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_dismiss_report_${report.id}")
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Dismiss")
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteReport(report) },
                                    modifier = Modifier.testTag("admin_delete_report_${report.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Report", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (reviews.isEmpty()) {
                item {
                    AdminEmptyBox(
                        icon = Icons.Filled.RateReview,
                        title = "No native reviews yet",
                        subtitle = "Customer reviews on local shops will appear here for moderation."
                    )
                }
            } else {
                items(reviews, key = { it.id }) { rev ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (rev.active) MaterialTheme.colorScheme.outlineVariant else StockOutRed.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${rev.customerName} → ${rev.shopName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${rev.rating} ★",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FindzoBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (rev.comment.isNotBlank()) {
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!rev.active) {
                                Surface(color = StockOutBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "Hidden by Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StockOutRed,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onToggleReviewActive(rev) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_toggle_review_${rev.id}")
                                ) {
                                    Icon(
                                        if (rev.active) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (rev.active) "Hide Review" else "Restore Review")
                                }
                                IconButton(
                                    onClick = { reviewToDelete = rev },
                                    modifier = Modifier.testTag("admin_delete_review_${rev.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Review", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { reviewToDelete = null },
            title = { Text("Delete Review Permanently?") },
            text = { Text("Delete review by ${target.customerName} on ${target.shopName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReview(target)
                        reviewToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun AdminCatalogAndOrdersTab(
    products: List<Product>,
    reservations: List<Reservation>,
    onToggleProductActive: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onUpdateReservationStatus: (Reservation, ReservationStatus) -> Unit
) {
    var showOrders by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var productToDelete by remember { mutableStateOf<Product?>(null) }

    val filteredProducts = remember(products, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) products else products.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.shopName.contains(q, ignoreCase = true) ||
                it.brand.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showOrders,
                    onClick = { showOrders = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_subtab_products"),
                    leadingIcon = { Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Products (${products.size})") }
                )
                FilterChip(
                    selected = showOrders,
                    onClick = { showOrders = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_subtab_pickups"),
                    leadingIcon = { Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Pickups (${reservations.size})") }
                )
            }
        }

        if (!showOrders) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search products or shop names...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (filteredProducts.isEmpty()) {
                item {
                    AdminEmptyBox(
                        icon = Icons.Filled.Inventory2,
                        title = "No products found",
                        subtitle = "All local shop listings appear here so you can hide or remove policy violations."
                    )
                }
            } else {
                items(filteredProducts, key = { it.id }) { prod ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (prod.active) MaterialTheme.colorScheme.outlineVariant else StockOutRed.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${prod.shopName} • ${prod.brand} • Stock: ${prod.stockQuantity}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = SearchAndGeoUtils.formatPrice(prod.price),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FindzoBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onToggleProductActive(prod) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_toggle_product_${prod.id}")
                                ) {
                                    Icon(
                                        if (prod.active) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (prod.active) "Hide Listing" else "Activate Listing")
                                }
                                IconButton(
                                    onClick = { productToDelete = prod },
                                    modifier = Modifier.testTag("admin_delete_product_${prod.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete ${prod.name}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (reservations.isEmpty()) {
                item {
                    AdminEmptyBox(
                        icon = Icons.Filled.ShoppingBag,
                        title = "No pickup reservations yet",
                        subtitle = "Live platform-wide customer pickup requests will appear here."
                    )
                }
            } else {
                items(reservations, key = { it.id }) { res ->
                    val status = res.statusEnum()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${res.quantity}x ${res.productName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                ReservationStatusBadge(status = status)
                            }
                            Text(
                                text = "Shop: ${res.shopName} • Customer: ${res.customerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${SearchAndGeoUtils.formatPrice(res.productPrice * res.quantity)} • ${SearchAndGeoUtils.formatRelativeTime(res.updatedAt ?: res.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!status.isTerminal()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onUpdateReservationStatus(res, ReservationStatus.CANCELLED) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_cancel_reservation_${res.id}")
                                    ) {
                                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                                    }
                                    OutlinedButton(
                                        onClick = { onUpdateReservationStatus(res, ReservationStatus.EXPIRED) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_expire_reservation_${res.id}")
                                    ) {
                                        Text("Mark Expired")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    productToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Remove Product Listing?") },
            text = { Text("Permanently remove \"${target.name}\" from ${target.shopName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target)
                        productToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) { Text("Cancel") }
            }
        )
    }
}
