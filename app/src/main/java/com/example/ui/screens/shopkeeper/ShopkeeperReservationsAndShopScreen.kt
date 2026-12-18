package com.example.ui.screens.shopkeeper

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CatalogPresetImages
import com.example.data.model.Category
import com.example.data.model.DEFAULT_RETAIL_CATEGORIES
import com.example.data.model.Reservation
import com.example.data.model.ReservationStatus
import com.example.data.model.Shop
import com.example.data.model.UserProfile
import com.example.data.util.GpsFetchResult
import com.example.data.util.LocationHelper
import com.example.data.util.SearchAndGeoUtils
import com.example.ui.components.FindItImage
import com.example.ui.components.ReservationStatusBadge
import com.example.ui.components.VerificationBadge
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ShopkeeperReservationsScreen(
    reservations: List<Reservation>,
    isBusy: Boolean,
    onUpdateStatus: (Reservation, ReservationStatus, String?) -> Unit
) {
    var rejectingReservation by remember { mutableStateOf<Reservation?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Customer Pickup Requests", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Confirm physical availability before customers travel to your shop",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (reservations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                    Text("No incoming reservation requests", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "When customers reserve your listed products for in-store pickup, their requests appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(reservations, key = { it.id }) { res ->
                    val status = res.statusEnum()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${res.quantity}x ${res.productName}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Total: ${SearchAndGeoUtils.formatPrice(res.productPrice * res.quantity)} • ${res.shopName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                ReservationStatusBadge(status = status)
                            }

                            Text(
                                text = "Customer: ${res.customerName}${if (res.customerPhone.isNotBlank()) " (${res.customerPhone})" else ""}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (!res.pickupNote.isNullOrBlank()) {
                                Text(
                                    text = "Pickup note: ${res.pickupNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            when (status) {
                                ReservationStatus.PENDING -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                onUpdateStatus(res, ReservationStatus.ACCEPTED, "Availability confirmed in store")
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("accept_reservation_${res.id}"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Accept & Confirm")
                                        }
                                        OutlinedButton(
                                            onClick = { rejectingReservation = res },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("reject_reservation_${res.id}"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Reject")
                                        }
                                    }
                                }
                                ReservationStatus.ACCEPTED -> {
                                    Button(
                                        onClick = {
                                            onUpdateStatus(res, ReservationStatus.READY_FOR_PICKUP, "Packed and waiting at the counter")
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ready_reservation_${res.id}"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Mark Ready for Pickup")
                                    }
                                }
                                ReservationStatus.READY_FOR_PICKUP -> {
                                    Button(
                                        onClick = {
                                            onUpdateStatus(res, ReservationStatus.COLLECTED, "Picked up in store")
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("collected_reservation_${res.id}"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Mark Collected")
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    if (rejectingReservation != null) {
        var reason by remember { mutableStateOf("Currently sold out in store") }
        AlertDialog(
            onDismissRequest = { rejectingReservation = null },
            title = { Text("Reject Reservation Request") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = { Text("Reason for customer") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStatus(rejectingReservation!!, ReservationStatus.REJECTED, reason)
                        rejectingReservation = null
                    }
                ) {
                    Text("Reject Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingReservation = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ShopManagementScreen(
    profile: UserProfile,
    myShop: Shop?,
    categories: List<Category>,
    isBusy: Boolean,
    onSaveShop: (
        existingShopId: String?,
        ownerName: String,
        ownerPhone: String,
        shopName: String,
        categoryId: String,
        address: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        contactPhone: String,
        contactEmail: String?,
        photoUrl: String?,
        googleListed: Boolean,
        googleMapsUrl: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val displayCategories = remember(categories) {
        if (categories.isNotEmpty()) categories
        else DEFAULT_RETAIL_CATEGORIES.map { Category(id = it.id, name = it.name, iconKey = it.iconKey, sortOrder = it.sortOrder) }
    }

    var ownerName by remember(myShop?.id) { mutableStateOf(myShop?.ownerName ?: profile.displayName) }
    var ownerPhone by remember(myShop?.id) { mutableStateOf(myShop?.ownerPhone ?: profile.phoneNumber) }
    var shopName by remember(myShop?.id) { mutableStateOf(myShop?.name.orEmpty()) }
    var categoryId by remember(myShop?.id) { mutableStateOf(myShop?.categoryId ?: displayCategories.first().id) }
    var address by remember(myShop?.id) { mutableStateOf(myShop?.address.orEmpty()) }
    var latitude by remember(myShop?.id) { mutableDoubleStateOf(myShop?.latitude ?: profile.latitude) }
    var longitude by remember(myShop?.id) { mutableDoubleStateOf(myShop?.longitude ?: profile.longitude) }
    var openingHours by remember(myShop?.id) { mutableStateOf(myShop?.openingHours ?: "9:30 AM - 9:00 PM") }
    var contactPhone by remember(myShop?.id) { mutableStateOf(myShop?.contactPhone ?: profile.phoneNumber) }
    var contactEmail by remember(myShop?.id) { mutableStateOf(myShop?.contactEmail.orEmpty()) }
    var photoUrl by remember(myShop?.id) { mutableStateOf(myShop?.photoUrl ?: CatalogPresetImages.PRESET_LOCAL_SHOP) }
    var googleListed by remember(myShop?.id) { mutableStateOf(myShop?.googleListed ?: false) }
    var googleMapsUrl by remember(myShop?.id) { mutableStateOf(myShop?.googleMapsUrl.orEmpty()) }

    val shopPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = SearchAndGeoUtils.compressUriToDataUri(context, uri)
                if (encoded != null) photoUrl = encoded
            }
        }
    }

    var isLocatingShopGps by remember { mutableStateOf(false) }
    var shopGpsStatus by remember { mutableStateOf<String?>(null) }
    var shopGpsNeedsSettings by remember { mutableStateOf(false) }

    fun fetchShopGpsNow() {
        scope.launch {
            isLocatingShopGps = true
            shopGpsStatus = null
            shopGpsNeedsSettings = false
            when (val result = LocationHelper.fetchCurrentLocationResult(context)) {
                is GpsFetchResult.Success -> {
                    isLocatingShopGps = false
                    latitude = result.preset.latitude
                    longitude = result.preset.longitude
                    if (address.isBlank() && !result.preset.label.startsWith("Current GPS")) {
                        address = result.preset.label
                    }
                    shopGpsStatus = "Pinned via GPS: ${result.preset.label}"
                }
                GpsFetchResult.PermissionDenied -> {
                    isLocatingShopGps = false
                    shopGpsStatus = "Location permission denied. Allow location access to pin shop via GPS."
                }
                GpsFetchResult.LocationServicesDisabled -> {
                    isLocatingShopGps = false
                    shopGpsNeedsSettings = true
                    shopGpsStatus = "Device GPS is off. Turn on Location to capture shop coordinates."
                }
                is GpsFetchResult.Error -> {
                    isLocatingShopGps = false
                    shopGpsStatus = result.message
                }
            }
        }
    }

    val gpsSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK || LocationHelper.isLocationEnabled(context)) {
            fetchShopGpsNow()
        } else {
            isLocatingShopGps = false
            shopGpsNeedsSettings = true
            shopGpsStatus = "Turn on device Location (GPS) to pin your shop."
        }
    }

    fun startShopGpsFlow() {
        scope.launch {
            isLocatingShopGps = true
            shopGpsStatus = null
            shopGpsNeedsSettings = false
            if (!LocationHelper.isLocationEnabled(context)) {
                val resolution = LocationHelper.checkLocationSettingsResolution(context)
                if (resolution != null) {
                    isLocatingShopGps = false
                    gpsSettingsLauncher.launch(resolution)
                    return@launch
                } else {
                    isLocatingShopGps = false
                    shopGpsNeedsSettings = true
                    shopGpsStatus = "Device GPS is off. Open Location Settings to turn it on."
                    return@launch
                }
            }
            fetchShopGpsNow()
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            startShopGpsFlow()
        } else {
            shopGpsStatus = "Location permission denied. Please grant Location permission."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (myShop == null) "Register Your Shop" else "Manage My Shop",
                style = MaterialTheme.typography.titleLarge
            )
            if (myShop != null) {
                VerificationBadge(status = myShop.verification())
            }
        }

        Text(
            text = "All newly registered shops start as Pending Verification until reviewed on the separate Admin Web Dashboard.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Shop Photo Preview & Picker
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            FindItImage(
                imageRef = photoUrl,
                contentDescription = "Shopfront photograph",
                modifier = Modifier.fillMaxSize(),
                fallbackPreset = CatalogPresetImages.PRESET_LOCAL_SHOP
            )
        }
        OutlinedButton(
            onClick = {
                shopPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Upload Shopfront Photograph")
        }

        OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it.take(100) },
            label = { Text("Shop Name *") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shop_name_input"),
            singleLine = true
        )

        Text("Shop Category", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(displayCategories, key = { it.id }) { cat ->
                FilterChip(
                    selected = categoryId == cat.id,
                    onClick = { categoryId = cat.id },
                    label = { Text(cat.name) }
                )
            }
        }

        OutlinedTextField(
            value = ownerName,
            onValueChange = { ownerName = it.take(80) },
            label = { Text("Owner Full Name *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = ownerPhone,
                onValueChange = { ownerPhone = it.take(30) },
                label = { Text("Owner Phone *") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it.take(30) },
                label = { Text("Shop Phone *") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        OutlinedTextField(
            value = address,
            onValueChange = { address = it.take(240) },
            label = { Text("Physical Shop Address *") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shop_address_input"),
            minLines = 2
        )

        // GPS Coordinates Capture
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shop Pin Coordinates", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = String.format(Locale.US, "%.5f, %.5f", latitude, longitude),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) {
                                startShopGpsFlow()
                            } else {
                                gpsPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isLocatingShopGps,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("shop_use_gps_button")
                    ) {
                        if (isLocatingShopGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Locating...")
                        } else {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Use GPS")
                        }
                    }
                }
                if (shopGpsStatus != null) {
                    Text(
                        text = shopGpsStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (shopGpsStatus?.startsWith("Pinned via GPS") == true) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                    if (shopGpsNeedsSettings) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        ) {
                            Text("Open GPS Settings")
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = openingHours,
            onValueChange = { openingHours = it.take(120) },
            label = { Text("Opening Hours *") },
            placeholder = { Text("Mon–Sat: 9:30 AM – 9:00 PM") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = contactEmail,
            onValueChange = { contactEmail = it.take(120) },
            label = { Text("Business Email (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Google Business Profile Toggle (Dual Review Source Selector)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Listed on Google Business Profile?", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Google-listed shops show Google Reviews independently; others use Findzo native reviews.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = googleListed, onCheckedChange = { googleListed = it })
                }
                if (googleListed) {
                    OutlinedTextField(
                        value = googleMapsUrl,
                        onValueChange = { googleMapsUrl = it.take(500) },
                        label = { Text("Google Maps / Business Profile URL") },
                        placeholder = { Text("https://maps.google.com/?q=...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        }

        val validForm = !isBusy &&
            shopName.trim().length >= 2 &&
            ownerName.trim().isNotEmpty() &&
            ownerPhone.trim().length >= 5 &&
            contactPhone.trim().length >= 5 &&
            address.trim().length >= 4

        Button(
            onClick = {
                onSaveShop(
                    myShop?.id,
                    ownerName,
                    ownerPhone,
                    shopName,
                    categoryId,
                    address,
                    latitude,
                    longitude,
                    openingHours,
                    contactPhone,
                    contactEmail.ifBlank { null },
                    photoUrl,
                    googleListed,
                    googleMapsUrl.ifBlank { null }
                )
            },
            enabled = validForm,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_shop_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(if (myShop == null) "Register Shop" else "Save Shop Details")
        }
        Spacer(Modifier.height(20.dp))
    }
}
