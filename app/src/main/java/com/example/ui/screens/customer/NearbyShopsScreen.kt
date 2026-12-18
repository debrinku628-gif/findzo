package com.example.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.DEFAULT_RETAIL_CATEGORIES
import com.example.data.model.UserProfile
import com.example.data.util.SearchAndGeoUtils
import com.example.ui.components.LocationSelectorSheet
import com.example.ui.components.RatingSourceChip
import com.example.ui.components.ShopCard
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.FindItEmerald
import com.example.ui.theme.FindItMintSoft
import com.example.ui.theme.FindItOutline
import com.example.ui.viewmodel.ShopWithDistance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun NearbyShopsScreen(
    profile: UserProfile,
    categories: List<Category>,
    shops: List<ShopWithDistance>,
    onLocationUpdate: (String, Double, Double) -> Unit,
    onShopClick: (ShopWithDistance) -> Unit
) {
    var showMapView by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var selectedShopId by remember(shops) { mutableStateOf(shops.firstOrNull()?.shop?.id) }

    val categoryNameMap = remember(categories) {
        val base = DEFAULT_RETAIL_CATEGORIES.associate { it.id to it.name }.toMutableMap()
        categories.forEach { base[it.id] = it.name }
        base
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + List / Map Segmented Switch
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nearby Physical Shops", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${shops.size} local store${if (shops.size == 1) "" else "s"} near ${profile.locationLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = { showLocationSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("nearby_gps_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Update GPS location",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "GPS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = !showMapView,
                        onClick = { showMapView = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("shops_list_view_tab"),
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    ) {
                        Text("List View")
                    }
                    SegmentedButton(
                        selected = showMapView,
                        onClick = { showMapView = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("shops_map_view_tab"),
                        icon = {
                            Icon(
                                Icons.Filled.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    ) {
                        Text("Map View")
                    }
                }
            }
        }

        if (shops.isEmpty()) {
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
                        Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("No nearby shops registered yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Load starter shops from Home or register your store in Shopkeeper Mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (!showMapView) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shops, key = { it.shop.id }) { item ->
                    ShopCard(
                        item = item,
                        categoryName = categoryNameMap[item.shop.categoryId] ?: "Local Store",
                        onClick = { onShopClick(item) }
                    )
                }
            }
        } else {
            // Interactive Native Nearby Shops Map Canvas
            val selectedItem = shops.firstOrNull { it.shop.id == selectedShopId } ?: shops.first()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    NearbyShopsMapCanvas(
                        userLat = profile.latitude,
                        userLon = profile.longitude,
                        shops = shops,
                        selectedShopId = selectedItem.shop.id,
                        onSelectShop = { selectedShopId = it }
                    )
                }

                // Selected Shop Preview Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onShopClick(selectedItem) }
                        .testTag("map_selected_shop_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedItem.shop.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${categoryNameMap[selectedItem.shop.categoryId] ?: "Shop"} • ${SearchAndGeoUtils.formatDistance(selectedItem.distanceKm)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            RatingSourceChip(shop = selectedItem.shop)
                        }
                        Text(
                            text = "${selectedItem.shop.address} • ${selectedItem.shop.openingHours}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(status = selectedItem.shop.verification())
                            Button(
                                onClick = { onShopClick(selectedItem) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("View ${selectedItem.productCount} Products")
                            }
                        }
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
}

@Composable
private fun NearbyShopsMapCanvas(
    userLat: Double,
    userLon: Double,
    shops: List<ShopWithDistance>,
    selectedShopId: String?,
    onSelectShop: (String) -> Unit
) {
    val density = LocalDensity.current
    val maxDelta = remember(userLat, userLon, shops) {
        val latSpan = shops.maxOfOrNull { abs(it.shop.latitude - userLat) } ?: 0.01
        val lonSpan = shops.maxOfOrNull { abs(it.shop.longitude - userLon) } ?: 0.01
        max(max(latSpan, lonSpan) * 1.35, 0.008)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(FindItMintSoft)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val centerX = widthPx / 2f
        val centerY = heightPx / 2f
        val radiusPx = (minOf(widthPx, heightPx) * 0.42f).coerceAtLeast(60f)

        val shopPositions = remember(shops, widthPx, heightPx, maxDelta) {
            shops.map { item ->
                val dx = ((item.shop.longitude - userLon) / maxDelta).toFloat().coerceIn(-0.92f, 0.92f)
                val dy = (-(item.shop.latitude - userLat) / maxDelta).toFloat().coerceIn(-0.92f, 0.92f)
                item to Offset(centerX + dx * radiusPx, centerY + dy * radiusPx)
            }
        }

        // Map Grid, Roads & Distance Rings
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(shopPositions) {
                    detectTapGestures { tapOffset ->
                        val hit = shopPositions.minByOrNull { (_, pos) ->
                            (pos - tapOffset).getDistance()
                        }
                        if (hit != null && (hit.second - tapOffset).getDistance() < 90f) {
                            onSelectShop(hit.first.shop.id)
                        }
                    }
                }
        ) {
            val gridStep = 56.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.65f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                x += gridStep
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.65f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                y += gridStep
            }

            // Concentric neighborhood distance rings
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            listOf(0.45f, 0.85f).forEach { factor ->
                drawCircle(
                    color = FindItEmerald.copy(alpha = 0.25f),
                    radius = radiusPx * factor,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = dash)
                )
            }

            // Soft user location pulse halo
            drawCircle(
                color = FindItEmerald.copy(alpha = 0.16f),
                radius = 28.dp.toPx(),
                center = Offset(centerX, centerY)
            )
            drawCircle(
                color = FindItEmerald,
                radius = 9.dp.toPx(),
                center = Offset(centerX, centerY)
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = Offset(centerX, centerY)
            )
        }

        // Tappable Shop Pin Markers
        shopPositions.forEach { (item, pos) ->
            val isSelected = item.shop.id == selectedShopId
            val pinSizePx = with(density) { 48.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (pos.x - pinSizePx / 2f).roundToInt(),
                            (pos.y - pinSizePx / 2f).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .clickable { onSelectShop(item.shop.id) }
                    .testTag("map_pin_${item.shop.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    shadowElevation = if (isSelected) 6.dp else 2.dp,
                    border = BorderStroke(2.dp, if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = item.shop.name,
                        tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(if (isSelected) 22.dp else 18.dp)
                    )
                }
            }
        }

        // Map Legend Pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, FindItOutline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Filled.MyLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "You • Tap any green pin to inspect shop",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
