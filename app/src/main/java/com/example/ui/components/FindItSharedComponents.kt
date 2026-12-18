package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.model.CatalogPresetImages
import com.example.data.model.ReservationStatus
import com.example.data.model.Shop
import com.example.data.model.StockStatus
import com.example.data.model.VerificationStatus
import com.example.data.util.AreaPreset
import com.example.data.util.GpsFetchResult
import com.example.data.util.LocationHelper
import com.example.data.util.SearchAndGeoUtils
import com.example.ui.theme.FeaturedGold
import com.example.ui.theme.FeaturedGoldBg
import com.example.ui.theme.StarYellow
import com.example.ui.theme.StockAvailableBg
import com.example.ui.theme.StockAvailableGreen
import com.example.ui.theme.StockLowAmber
import com.example.ui.theme.StockLowBg
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.ui.theme.StockUnconfirmedBg
import com.example.ui.theme.StockUnconfirmedSlate
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueBg
import com.example.ui.viewmodel.ProductWithDistance
import com.example.ui.viewmodel.ShopWithDistance
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun FindItImage(
    imageRef: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackPreset: String = CatalogPresetImages.PRESET_LOCAL_SHOP
) {
    when {
        imageRef.isNullOrBlank() || imageRef.startsWith("preset://") -> {
            val resId = CatalogPresetImages.drawableForKey(imageRef ?: fallbackPreset)
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }
        imageRef.startsWith("data:image") -> {
            val bitmap = remember(imageRef) { SearchAndGeoUtils.decodeDataUriToBitmap(imageRef) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = CatalogPresetImages.drawableForKey(fallbackPreset)),
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = ContentScale.Crop
                )
            }
        }
        else -> {
            AsyncImage(
                model = imageRef,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = CatalogPresetImages.drawableForKey(fallbackPreset)),
                error = painterResource(id = CatalogPresetImages.drawableForKey(fallbackPreset))
            )
        }
    }
}

fun categoryIconForKey(iconKey: String): ImageVector = when (iconKey) {
    "groceries" -> Icons.Filled.ShoppingBasket
    "electronics" -> Icons.Filled.PhoneAndroid
    "computers" -> Icons.Filled.Computer
    "hardware" -> Icons.Filled.Build
    "stationery" -> Icons.Filled.Edit
    "clothing" -> Icons.Filled.Checkroom
    "home" -> Icons.Filled.Kitchen
    "auto" -> Icons.Filled.DirectionsCar
    "books" -> Icons.Filled.MenuBook
    "sports" -> Icons.Filled.SportsBasketball
    else -> Icons.Filled.Storefront
}

@Composable
fun StockStatusBadge(
    status: StockStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        StockStatus.AVAILABLE -> Triple(StockAvailableBg, StockAvailableGreen, Icons.Filled.CheckCircle)
        StockStatus.LOW_STOCK -> Triple(StockLowBg, StockLowAmber, Icons.Filled.Warning)
        StockStatus.OUT_OF_STOCK -> Triple(StockOutBg, StockOutRed, Icons.Filled.Warning)
        StockStatus.UNCONFIRMED -> Triple(StockUnconfirmedBg, StockUnconfirmedSlate, Icons.Filled.HelpOutline)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun VerificationBadge(
    status: VerificationStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        VerificationStatus.VERIFIED -> Triple(VerifiedBlueBg, VerifiedBlue, Icons.Filled.Verified)
        VerificationStatus.PENDING -> Triple(StockLowBg, StockLowAmber, Icons.Filled.HourglassTop)
        VerificationStatus.SUSPENDED -> Triple(StockOutBg, StockOutRed, Icons.Filled.Warning)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ReservationStatusBadge(status: ReservationStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ReservationStatus.PENDING -> StockLowBg to StockLowAmber
        ReservationStatus.ACCEPTED -> VerifiedBlueBg to VerifiedBlue
        ReservationStatus.READY_FOR_PICKUP -> StockAvailableBg to StockAvailableGreen
        ReservationStatus.COLLECTED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ReservationStatus.REJECTED, ReservationStatus.CANCELLED -> StockOutBg to StockOutRed
        ReservationStatus.EXPIRED -> StockUnconfirmedBg to StockUnconfirmedSlate
    }
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ProductCard(
    item: ProductWithDistance,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val product = item.product
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .premiumClickable(onClick = onClick)
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                FindItImage(
                    imageRef = product.imageUrls.firstOrNull(),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    fallbackPreset = CatalogPresetImages.defaultPresetForCategory(product.categoryId)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.brand,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedWishlistHeartButton(
                        isWishlisted = isWishlisted,
                        onClick = onToggleWishlist,
                        testTag = "wishlist_toggle_${product.id}"
                    )
                }

                val shop = item.shop
                val cardRating = when {
                    shop == null -> null
                    shop.googleListed -> shop.googleRating?.takeIf { it > 0.0 }
                    shop.findItReviewCount > 0L -> shop.findItAverageRating.takeIf { it > 0.0 }
                    else -> null
                }
                val cardReviewCount = when {
                    shop == null -> 0L
                    shop.googleListed -> shop.googleReviewCount ?: 0L
                    else -> shop.findItReviewCount
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = SearchAndGeoUtils.formatPrice(product.price),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (cardRating != null) {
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
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = StarYellow,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", cardRating) +
                                        if (cardReviewCount > 0L) " ($cardReviewCount)" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${product.shopName} • ${SearchAndGeoUtils.formatDistance(item.distanceKm)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StockStatusBadge(status = item.effectiveStock)
                    Text(
                        text = "Stock: ${SearchAndGeoUtils.formatRelativeTime(product.stockConfirmedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ShopCard(
    item: ShopWithDistance,
    categoryName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shop = item.shop
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .premiumClickable(onClick = onClick)
            .testTag("shop_card_${shop.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                FindItImage(
                    imageRef = shop.photoUrl,
                    contentDescription = shop.name,
                    modifier = Modifier.fillMaxSize(),
                    fallbackPreset = CatalogPresetImages.PRESET_LOCAL_SHOP
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VerificationBadge(status = shop.verification())
                    if (shop.featured) {
                        Surface(color = FeaturedGoldBg, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "Featured",
                                style = MaterialTheme.typography.labelSmall,
                                color = FeaturedGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = SearchAndGeoUtils.formatDistance(item.distanceKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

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
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    RatingSourceChip(shop = shop)
                }

                Text(
                    text = "$categoryName • ${item.productCount} products listed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = shop.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = shop.openingHours,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Strictly separates Google rating attribution from FindIt native rating.
 * Never combines Google and FindIt ratings into one average.
 */
@Composable
fun RatingSourceChip(shop: Shop) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = StarYellow,
                modifier = Modifier.size(14.dp)
            )
            val text = if (shop.googleListed) {
                val r = shop.googleRating
                if (r != null && r > 0.0) {
                    "Google ${String.format(Locale.US, "%.1f", r)}"
                } else {
                    "Google Listed"
                }
            } else {
                if (shop.findItReviewCount > 0L) {
                    "Findzo ${String.format(Locale.US, "%.1f", shop.findItAverageRating)} (${shop.findItReviewCount})"
                } else {
                    "New on Findzo"
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StarRatingSelector(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (star in 1..5) {
            IconButton(
                onClick = { onRatingSelected(star) },
                modifier = Modifier.testTag("star_rating_$star")
            ) {
                Icon(
                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = "$star stars",
                    tint = if (star <= rating) StarYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSelectorSheet(
    currentLabel: String,
    onLocationSelected: (label: String, lat: Double, lon: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLocatingGps by remember { mutableStateOf(false) }
    var isPreviewLocating by remember { mutableStateOf(false) }
    var detectedCurrentLocation by remember { mutableStateOf<AreaPreset?>(null) }
    var gpsErrorMessage by remember { mutableStateOf<String?>(null) }
    var showOpenLocationSettings by remember { mutableStateOf(false) }
    var showOpenAppSettings by remember { mutableStateOf(false) }

    // Automatically detect & display the user's live current GPS location inside the Location sheet
    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context) && LocationHelper.isLocationEnabled(context)) {
            isPreviewLocating = true
            val result = LocationHelper.fetchCurrentLocationResult(context)
            isPreviewLocating = false
            if (result is GpsFetchResult.Success) {
                detectedCurrentLocation = result.preset
            }
        }
    }

    fun fetchGpsNow() {
        scope.launch {
            isLocatingGps = true
            gpsErrorMessage = null
            showOpenLocationSettings = false
            showOpenAppSettings = false
            when (val result = LocationHelper.fetchCurrentLocationResult(context)) {
                is GpsFetchResult.Success -> {
                    isLocatingGps = false
                    detectedCurrentLocation = result.preset
                    onLocationSelected(
                        result.preset.label,
                        result.preset.latitude,
                        result.preset.longitude
                    )
                    onDismiss()
                }
                GpsFetchResult.PermissionDenied -> {
                    isLocatingGps = false
                    showOpenAppSettings = true
                    gpsErrorMessage = "Location permission is required to detect your current GPS area."
                }
                GpsFetchResult.LocationServicesDisabled -> {
                    isLocatingGps = false
                    showOpenLocationSettings = true
                    gpsErrorMessage = "Device GPS / Location is turned off. Turn it on to auto-detect your area."
                }
                is GpsFetchResult.Error -> {
                    isLocatingGps = false
                    gpsErrorMessage = result.message
                }
            }
        }
    }

    val gpsSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK || LocationHelper.isLocationEnabled(context)) {
            fetchGpsNow()
        } else {
            isLocatingGps = false
            showOpenLocationSettings = true
            gpsErrorMessage = "Please turn on device Location (GPS) to detect your neighborhood."
        }
    }

    fun startGpsDetectionFlow() {
        scope.launch {
            isLocatingGps = true
            gpsErrorMessage = null
            showOpenLocationSettings = false
            showOpenAppSettings = false
            if (!LocationHelper.isLocationEnabled(context)) {
                val resolution = LocationHelper.checkLocationSettingsResolution(context)
                if (resolution != null) {
                    isLocatingGps = false
                    gpsSettingsLauncher.launch(resolution)
                    return@launch
                } else {
                    isLocatingGps = false
                    showOpenLocationSettings = true
                    gpsErrorMessage = "Device GPS / Location is turned off. Tap below to turn it on."
                    return@launch
                }
            }
            fetchGpsNow()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val hasFine = granted[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val hasCoarse = granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasFine || hasCoarse) {
            startGpsDetectionFlow()
        } else {
            showOpenAppSettings = true
            gpsErrorMessage = "Location permission was denied. Allow location access in App Settings or pick an area below."
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Choose Your Neighborhood",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Active area: $currentLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live Current GPS Location Preview Card
            if (isPreviewLocating || detectedCurrentLocation != null) {
                val live = detectedCurrentLocation
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = live != null) {
                            if (live != null) {
                                onLocationSelected(live.label, live.latitude, live.longitude)
                                onDismiss()
                            }
                        }
                        .testTag("detected_current_location_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPreviewLocating && live == null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    Icons.Filled.GpsFixed,
                                    contentDescription = "Detected current GPS location",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YOUR CURRENT GPS LOCATION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = live?.label ?: "Detecting your live GPS area...",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (live != null) {
                                Text(
                                    text = String.format(Locale.US, "%.4f, %.4f • Tap to apply", live.latitude, live.longitude),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val live = detectedCurrentLocation
                    if (live != null && !isLocatingGps) {
                        onLocationSelected(live.label, live.latitude, live.longitude)
                        onDismiss()
                    } else if (LocationHelper.hasLocationPermission(context)) {
                        startGpsDetectionFlow()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                enabled = !isLocatingGps,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("use_device_gps_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isLocatingGps) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Detecting GPS Location...")
                } else {
                    Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (detectedCurrentLocation != null) "Use Detected Current Location" else "Use My Current GPS Location")
                }
            }

            if (gpsErrorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = gpsErrorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (showOpenLocationSettings) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("open_location_settings_button")
                            ) {
                                Text("Open GPS / Location Settings", fontWeight = FontWeight.SemiBold)
                            }
                        } else if (showOpenAppSettings) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("open_app_permission_settings_button")
                            ) {
                                Text("Open App Settings", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Or pick a local market area",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyColumn(
                modifier = Modifier.height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LocationHelper.areaPresets) { preset ->
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLocationSelected(preset.label, preset.latitude, preset.longitude)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(preset.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = String.format(Locale.US, "%.4f, %.4f", preset.latitude, preset.longitude),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
