package com.example.ui.screens.customer

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CatalogPresetImages
import com.example.data.model.Product
import com.example.data.model.ReportTargetType
import com.example.data.model.Review
import com.example.data.model.Shop
import com.example.data.model.StockStatus
import com.example.data.util.SearchAndGeoUtils
import com.example.ui.components.AnimatedWishlistHeartButton
import com.example.ui.components.FindItImage
import com.example.ui.components.StarRatingSelector
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.premiumClickable
import com.example.ui.theme.FeaturedGoldBg
import com.example.ui.theme.StarYellow
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueBg
import com.example.ui.viewmodel.ProductWithDistance
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
    shop: Shop,
    distanceKm: Double,
    categoryName: String,
    currentUserId: String,
    shopProducts: List<ProductWithDistance>,
    shopReviews: List<Review>,
    wishlistIds: Set<String>,
    onBack: () -> Unit,
    onProductClick: (ProductWithDistance) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onSubmitReview: (Shop, Long, String) -> Unit,
    onReportReview: (String, String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val myExistingReview = remember(shopReviews, currentUserId) {
        shopReviews.firstOrNull { it.customerId == currentUserId }
    }
    var showReviewDialog by remember { mutableStateOf(false) }
    var reportingReviewId by remember { mutableStateOf<String?>(null) }
    var menuSearchQuery by remember { mutableStateOf("") }

    val filteredShopProducts = remember(shopProducts, menuSearchQuery) {
        val q = menuSearchQuery.trim().lowercase()
        if (q.isEmpty()) shopProducts
        else shopProducts.filter { item ->
            item.product.name.lowercase().contains(q) ||
                item.product.brand.lowercase().contains(q) ||
                item.product.description.lowercase().contains(q) ||
                item.product.alternativeNames.any { it.lowercase().contains(q) }
        }
    }

    val shopRatingValue = remember(shop) {
        if (shop.googleListed) shop.googleRating?.takeIf { it > 0.0 }
        else shop.findItAverageRating.takeIf { shop.findItReviewCount > 0L && it > 0.0 }
    }
    val shopRatingCount = remember(shop) {
        if (shop.googleListed) shop.googleReviewCount ?: 0L else shop.findItReviewCount
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(shop.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("shop_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Shop Hero Image & Verification Info
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                ) {
                    FindItImage(
                        imageRef = shop.photoUrl,
                        contentDescription = shop.name,
                        modifier = Modifier.fillMaxSize(),
                        fallbackPreset = CatalogPresetImages.PRESET_LOCAL_SHOP
                    )
                    VerificationBadge(
                        status = shop.verification(),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    )
                }
            }

            // Storefront Contact & Hours Card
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(shop.name, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "$categoryName • ${SearchAndGeoUtils.formatDistance(distanceKm)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Text(shop.address, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Text("Hours: ${shop.openingHours}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${shop.contactPhone}"))
                                    runCatching { context.startActivity(dialIntent) }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Call Shop")
                            }
                            OutlinedButton(
                                onClick = {
                                    val mapsUri = shop.googleMapsUrl?.takeIf { it.startsWith("http") }
                                        ?: "https://maps.google.com/?q=${shop.latitude},${shop.longitude}"
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsUri))
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Directions")
                            }
                        }
                    }
                }
            }

            // DUAL INDEPENDENT REVIEW SYSTEM
            // Source A: Google-listed shops -> Independent Google attribution & external link (NEVER mixed with FindIt reviews)
            // Source B: Non-Google-listed shops -> FindIt native 1-5 star rating & review system
            item {
                if (shop.googleListed) {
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
                                Text(
                                    text = stringResource(R.string.google_reviews_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Surface(color = VerifiedBlueBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "Google Source",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VerifiedBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (shop.googleRating != null && shop.googleRating > 0.0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f", shop.googleRating),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "(${shop.googleReviewCount ?: 0L} reviews on Google)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.google_reviews_attribution),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    val url = shop.googleMapsUrl?.takeIf { it.startsWith("http") }
                                        ?: "https://maps.google.com/?q=${Uri.encode(shop.name)}"
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_google_business_profile_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.open_in_google_maps))
                            }
                        }
                    }
                } else {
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.findit_reviews_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (shop.findItReviewCount > 0L) {
                                            "${String.format(Locale.US, "%.1f", shop.findItAverageRating)} ★ from ${shop.findItReviewCount} local review${if (shop.findItReviewCount == 1L) "" else "s"}"
                                        } else {
                                            "No reviews yet — be the first to rate this shop"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showReviewDialog = true },
                                    modifier = Modifier.testTag("write_findit_review_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (myExistingReview == null) "Write Review" else "Edit Yours")
                                }
                            }

                            if (shopReviews.isNotEmpty()) {
                                HorizontalDivider()
                                shopReviews.forEach { review ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(review.customerName, style = MaterialTheme.typography.titleSmall)
                                                if (review.verifiedInteraction) {
                                                    Surface(color = VerifiedBlueBg, shape = RoundedCornerShape(6.dp)) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VerifiedBlue, modifier = Modifier.size(12.dp))
                                                            Text("Verified Pickup", style = MaterialTheme.typography.labelSmall, color = VerifiedBlue)
                                                        }
                                                    }
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${review.rating} ★",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (review.customerId != currentUserId) {
                                                    IconButton(onClick = { reportingReviewId = review.id }) {
                                                        Icon(
                                                            Icons.Filled.Flag,
                                                            contentDescription = "Report suspicious review",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (review.comment.isNotBlank()) {
                                            Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        if (!review.shopkeeperReply.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = "Response from ${shop.name}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = review.shopkeeperReply,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Zomato / Swiggy-Style Shop Product Menu Listings
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Menu & Items (${shopProducts.size})",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Browse items sold at ${shop.name} with live prices & ratings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (shopProducts.size > 2) {
                        OutlinedTextField(
                            value = menuSearchQuery,
                            onValueChange = { menuSearchQuery = it },
                            placeholder = { Text("Search items in ${shop.name}...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_menu_search_input")
                        )
                    }
                }
            }
            if (filteredShopProducts.isEmpty()) {
                item {
                    Text(
                        text = if (shopProducts.isEmpty()) {
                            "This shop has not listed any items yet."
                        } else {
                            "No items match \"$menuSearchQuery\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(filteredShopProducts, key = { it.product.id }) { item ->
                    ShopMenuItemCard(
                        item = item,
                        ratingValue = shopRatingValue,
                        ratingCount = shopRatingCount,
                        isWishlisted = item.product.id in wishlistIds,
                        onClick = { onProductClick(item) },
                        onToggleWishlist = { onToggleWishlist(item.product) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf((myExistingReview?.rating ?: 5L).toInt()) }
        var comment by remember { mutableStateOf(myExistingReview?.comment.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(if (myExistingReview == null) "Rate ${shop.name}" else "Edit Your Review") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("One active Findzo review per shop. Verified pickups receive a Verified Pickup badge.", style = MaterialTheme.typography.bodySmall)
                    StarRatingSelector(rating = rating, onRatingSelected = { rating = it })
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it.take(600) },
                        label = { Text("Share your shopping experience") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReview(shop, rating.toLong(), comment)
                        showReviewDialog = false
                    },
                    modifier = Modifier.testTag("submit_review_button")
                ) {
                    Text("Save Review")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (reportingReviewId != null) {
        var reason by remember { mutableStateOf("Suspicious or fake rating") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportingReviewId = null },
            title = { Text("Report Suspicious Review") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reports are reviewed by Findzo administrators.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(80) },
                        label = { Text("Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it.take(500) },
                        label = { Text("Additional details") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportReview(reportingReviewId!!, reason.ifBlank { "Abusive content" }, details)
                        reportingReviewId = null
                    }
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportingReviewId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ShopMenuItemCard(
    item: ProductWithDistance,
    ratingValue: Double?,
    ratingCount: Long,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val product = item.product
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .premiumClickable(onClick = onClick)
            .testTag("shop_menu_item_${product.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StockStatusBadge(status = item.effectiveStock)

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val subtitleParts = buildList {
                    val shopTitle = item.shop?.name ?: product.shopName
                    if (product.brand.isNotBlank() && !product.brand.equals(shopTitle, ignoreCase = true)) {
                        add(product.brand)
                    }
                    if (product.modelNumber.isNotBlank()) {
                        add(product.modelNumber)
                    }
                }
                if (subtitleParts.isNotEmpty()) {
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = SearchAndGeoUtils.formatPrice(product.price),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (ratingValue != null && ratingValue > 0.0) {
                        Surface(
                            color = FeaturedGoldBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Rating",
                                    tint = StarYellow,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (ratingCount > 0L) {
                                        String.format(Locale.US, "%.1f (%d)", ratingValue, ratingCount)
                                    } else {
                                        String.format(Locale.US, "%.1f", ratingValue)
                                    },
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

                val qtySuffix = if (product.stockQuantity > 0L) " • ${product.stockQuantity} left" else ""
                Text(
                    text = "Updated ${SearchAndGeoUtils.formatRelativeTime(product.stockConfirmedAt)}$qtySuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(114.dp)
            ) {
                Box(modifier = Modifier.size(114.dp)) {
                    FindItImage(
                        imageRef = product.imageUrls.firstOrNull().orEmpty(),
                        contentDescription = product.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                    )
                    AnimatedWishlistHeartButton(
                        isWishlisted = isWishlisted,
                        onClick = onToggleWishlist,
                        testTag = "menu_wishlist_${product.id}",
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (item.effectiveStock == StockStatus.OUT_OF_STOCK) {
                    OutlinedButton(
                        onClick = onClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("shop_menu_reserve_${product.id}")
                    ) {
                        Text(
                            text = "DETAILS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("shop_menu_reserve_${product.id}")
                    ) {
                        Text(
                            text = "RESERVE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

