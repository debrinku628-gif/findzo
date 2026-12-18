package com.example.ui.screens.shopkeeper

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.Reservation
import com.example.data.model.ReservationStatus
import com.example.data.model.Review
import com.example.data.model.Shop
import com.example.data.model.StockStatus
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.FindzoBrandLogoBadge
import com.example.ui.components.ReservationStatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.FindzoBlue
import com.example.ui.theme.FindzoChampagneGold
import com.example.ui.theme.FindzoChampagneSoft
import com.example.ui.theme.FindzoMidnight
import com.example.ui.theme.FindzoMidnightElevated
import com.example.ui.theme.StockAvailableBg
import com.example.ui.theme.StockAvailableGreen
import com.example.ui.theme.StockLowAmber
import com.example.ui.theme.StockLowBg
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.ui.theme.StockUnconfirmedBg
import com.example.ui.theme.StockUnconfirmedSlate

import com.example.ui.i18n.LocalAppStrings

@Composable
fun ShopkeeperDashboardScreen(
    myShops: List<Shop>,
    myProducts: List<Product>,
    incomingReservations: List<Reservation>,
    shopReviews: List<Review>,
    unreadNotificationCount: Int,
    onAddProductClick: () -> Unit,
    onManageShopClick: () -> Unit,
    onOpenRequestsTab: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLanguageSelector: () -> Unit,
    onSignOut: () -> Unit,
    onReplyToReview: (Review, String) -> Unit,
    isOwnerAdmin: Boolean = false,
    onOpenAdminPanel: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val now = System.currentTimeMillis()
    val effectiveStatuses = remember(myProducts, now) {
        myProducts.map { it.effectiveStockStatus(now) }
    }
    val totalProducts = myProducts.size
    val availableCount = effectiveStatuses.count { it == StockStatus.AVAILABLE }
    val lowStockCount = effectiveStatuses.count { it == StockStatus.LOW_STOCK }
    val outOfStockCount = effectiveStatuses.count { it == StockStatus.OUT_OF_STOCK }
    val unconfirmedCount = effectiveStatuses.count { it == StockStatus.UNCONFIRMED }
    val pendingReservations = remember(incomingReservations) {
        incomingReservations.filter { it.statusEnum() == ReservationStatus.PENDING }
    }

    var replyingReview by remember { mutableStateOf<Review?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury Midnight Sapphire Executive Header
        item {
            Surface(
                shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
                color = Color.Transparent,
                shadowElevation = 5.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(FindzoMidnight, FindzoMidnightElevated, FindzoBlue)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FindzoBrandLogoBadge(
                            size = 42.dp,
                            cornerRadius = 12.dp,
                            showSpecularSheen = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.shopkeeperHub,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = myShops.firstOrNull()?.name ?: strings.registerMyShop,
                                style = MaterialTheme.typography.bodySmall,
                                color = FindzoChampagneSoft
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOwnerAdmin) {
                            IconButton(
                                onClick = onOpenAdminPanel,
                                modifier = Modifier.testTag("shopkeeper_open_admin_panel_button")
                            ) {
                                Icon(
                                    Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Open Admin Panel",
                                    tint = FindzoChampagneGold
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenLanguageSelector,
                            modifier = Modifier.testTag("shopkeeper_language_button")
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = strings.languageLabel, tint = Color.White)
                        }
                        IconButton(onClick = onOpenNotifications) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge { Text(unreadNotificationCount.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("shopkeeper_sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = strings.signOut,
                                tint = FindzoChampagneGold
                            )
                        }
                    }
                }
            }
        }

        // Owner-Only Private Admin Panel Card in Shopkeeper Mode (Strictly hidden from all other users)
        if (isOwnerAdmin) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FindzoMidnight),
                    border = BorderStroke(1.dp, FindzoChampagneGold.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = FindzoChampagneGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Findzo Admin Panel (Owner Only)",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Verify shops, manage categories, moderate reviews & reports, and inspect all live platform activity.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                        Button(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("shopkeeper_admin_panel_card_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FindzoChampagneGold,
                                contentColor = FindzoMidnight
                            )
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Admin Panel", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // First-Time Shop Registration Callout
        if (myShops.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Text("Bring your physical shop online", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Register your store details, hours, location, and storefront photo. New shops enter Pending Verification for admin review.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onManageShopClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_register_shop_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Register My Shop")
                        }
                    }
                }
            }
        } else {
            // Shop Verification Banner
            item {
                val primaryShop = myShops.first()
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            Text(primaryShop.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            VerificationBadge(status = primaryShop.verification())
                        }
                        Text(
                            text = "${primaryShop.address} • ${primaryShop.openingHours}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onAddProductClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_add_product_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Product")
                            }
                            OutlinedButton(
                                onClick = onManageShopClick,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Edit Shop")
                            }
                        }
                    }
                }
            }

            // KPI Metrics Grid (6 Key Metrics from Spec)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Live Inventory & Request Overview", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile("Total Products", totalProducts.toString(), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
                        KpiTile("Available", availableCount.toString(), StockAvailableBg, StockAvailableGreen, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile("Low Stock", lowStockCount.toString(), StockLowBg, StockLowAmber, Modifier.weight(1f))
                        KpiTile("Out of Stock", outOfStockCount.toString(), StockOutBg, StockOutRed, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile("Unconfirmed", unconfirmedCount.toString(), StockUnconfirmedBg, StockUnconfirmedSlate, Modifier.weight(1f))
                        KpiTile("Pending Pickups", pendingReservations.size.toString(), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
                    }
                }
            }

            // Pending Customer Enquiries & Reservations
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            Text("Recent Customer Requests", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onOpenRequestsTab) { Text("Manage All") }
                        }
                        if (incomingReservations.isEmpty()) {
                            Text(
                                "No customer reservation requests yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            incomingReservations.take(4).forEach { res ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${res.quantity}x ${res.productName}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${res.customerName}${if (res.customerPhone.isNotBlank()) " • ${res.customerPhone}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    ReservationStatusBadge(status = res.statusEnum())
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // Customer Reviews on My Shops (Shopkeepers can respond publicly, NEVER edit/delete ratings)
            if (shopReviews.isNotEmpty()) {
                item {
                    Text(
                        text = "Customer Reviews (${shopReviews.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                items(shopReviews, key = { it.id }) { review ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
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
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${review.customerName} on ${review.shopName}", style = MaterialTheme.typography.titleSmall)
                                Text("${review.rating} ★", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            if (review.comment.isNotBlank()) {
                                Text(review.comment, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!review.shopkeeperReply.isNullOrBlank()) {
                                Text(
                                    "Your public reply: ${review.shopkeeperReply}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            TextButton(onClick = { replyingReview = review }) {
                                Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (review.shopkeeperReply.isNullOrBlank()) "Respond Publicly" else "Update Reply")
                            }
                        }
                    }
                }
            }
        }
    }

    if (replyingReview != null) {
        val target = replyingReview!!
        var replyText by remember(target.id) { mutableStateOf(target.shopkeeperReply.orEmpty()) }
        AlertDialog(
            onDismissRequest = { replyingReview = null },
            title = { Text("Public Shopkeeper Response") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Customer rating (${target.rating} ★) cannot be altered by shopkeepers. Your response appears publicly below their review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it.take(400) },
                        label = { Text("Your public reply") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReplyToReview(target, replyText)
                        replyingReview = null
                    },
                    enabled = replyText.trim().isNotEmpty()
                ) {
                    Text("Post Reply")
                }
            },
            dismissButton = {
                TextButton(onClick = { replyingReview = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = fg, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
        }
    }
}
