package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppMode
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.PhotoSource
import com.example.data.model.Product
import com.example.data.model.ReportTargetType
import com.example.data.model.Reservation
import com.example.data.model.ReservationStatus
import com.example.data.model.Review
import com.example.data.model.Shop
import com.example.data.model.StockStatus
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.FindItRepository
import com.example.data.repository.StarterMarketplaceSeeder
import com.example.data.util.SearchAndGeoUtils
import com.example.data.util.extractFirestoreRootError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProductSortOption(val label: String) {
    NEAREST("Nearest Shop"),
    LOWEST_PRICE("Lowest Price"),
    POPULAR("Popular")
}

data class SearchFilterState(
    val query: String = "",
    val selectedCategoryId: String? = null,
    val maxPrice: Double? = null,
    val maxDistanceKm: Double? = null,
    val onlyAvailable: Boolean = false,
    val sortBy: ProductSortOption = ProductSortOption.NEAREST
)

data class ProductWithDistance(
    val product: Product,
    val shop: Shop?,
    val distanceKm: Double,
    val effectiveStock: StockStatus
)

data class ShopWithDistance(
    val shop: Shop,
    val distanceKm: Double,
    val productCount: Int
)

sealed interface LoadableState<out T> {
    data object Loading : LoadableState<Nothing>
    data class Success<T>(val data: T) : LoadableState<T>
    data class Error(val message: String) : LoadableState<Nothing>
}

class FindItViewModel(
    private val repository: FindItRepository,
    val currentUserId: String,
    initialDisplayName: String,
    initialPhotoUrl: String?,
    initialMode: AppMode = AppMode.CUSTOMER,
    initialLanguageCode: String = "en"
) : ViewModel() {

    private val seeder = StarterMarketplaceSeeder(repository.db)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _filterState = MutableStateFlow(SearchFilterState())
    val filterState: StateFlow<SearchFilterState> = _filterState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists(
                displayName = initialDisplayName,
                photoUrl = initialPhotoUrl,
                initialMode = initialMode,
                initialLanguageCode = initialLanguageCode
            )
                .onSuccess { resolvedMode ->
                    if (resolvedMode == AppMode.CUSTOMER && initialMode == AppMode.SHOPKEEPER) {
                        _snackbarMessage.value =
                            "This account is registered as a Customer. Sign out and use another account for Shopkeeper mode."
                    } else if (resolvedMode == AppMode.SHOPKEEPER && initialMode == AppMode.CUSTOMER) {
                        _snackbarMessage.value =
                            "This account is registered as a Shopkeeper. Sign out and use another account for Customer mode."
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Unable to sync user profile"
                }
        }
    }

    private fun <T> Flow<T>.toLoadableStateFlow(tag: String): StateFlow<LoadableState<T>> =
        map<T, LoadableState<T>> { LoadableState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = extractFirestoreRootError(error)
                Log.w("FindItVM", "Stream error [$tag]", root)
                emit(LoadableState.Error(root.message ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = LoadableState.Loading
            )

    val userProfileState: StateFlow<LoadableState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toLoadableStateFlow("profile")

    val categoriesState: StateFlow<LoadableState<List<Category>>> =
        repository.observeCategories(currentUserId).toLoadableStateFlow("categories")

    val activeShopsState: StateFlow<LoadableState<List<Shop>>> =
        repository.observeActiveShops(currentUserId).toLoadableStateFlow("shops")

    val myShopsState: StateFlow<LoadableState<List<Shop>>> =
        repository.observeMyShops(currentUserId).toLoadableStateFlow("my_shops")

    val activeProductsState: StateFlow<LoadableState<List<Product>>> =
        repository.observeActiveProducts(currentUserId).toLoadableStateFlow("products")

    val myProductsState: StateFlow<LoadableState<List<Product>>> =
        repository.observeMyProducts(currentUserId).toLoadableStateFlow("my_products")

    val customerReservationsState: StateFlow<LoadableState<List<Reservation>>> =
        repository.observeCustomerReservations(currentUserId).toLoadableStateFlow("customer_reservations")

    val shopkeeperReservationsState: StateFlow<LoadableState<List<Reservation>>> =
        repository.observeShopkeeperReservations(currentUserId).toLoadableStateFlow("shop_reservations")

    val activeReviewsState: StateFlow<LoadableState<List<Review>>> =
        repository.observeActiveReviews(currentUserId).toLoadableStateFlow("reviews")

    val wishlistState: StateFlow<LoadableState<List<WishlistItem>>> =
        repository.observeWishlist(currentUserId).toLoadableStateFlow("wishlist")

    val notificationsState: StateFlow<LoadableState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).toLoadableStateFlow("notifications")

    val userProfile: UserProfile
        get() = (userProfileState.value as? LoadableState.Success)?.data
            ?: UserProfile(id = currentUserId, userId = currentUserId, displayName = "Findzo User")

    val enrichedShops: StateFlow<List<ShopWithDistance>> = combine(
        userProfileState,
        activeShopsState,
        activeProductsState
    ) { profileLoad, shopsLoad, productsLoad ->
        val profile = (profileLoad as? LoadableState.Success)?.data
            ?: UserProfile(latitude = 22.5726, longitude = 88.3639)
        val shops = (shopsLoad as? LoadableState.Success)?.data.orEmpty()
        val products = (productsLoad as? LoadableState.Success)?.data.orEmpty()
        val countsByShop = products.groupingBy { it.shopId }.eachCount()

        shops.map { shop ->
            ShopWithDistance(
                shop = shop,
                distanceKm = SearchAndGeoUtils.distanceKm(
                    profile.latitude,
                    profile.longitude,
                    shop.latitude,
                    shop.longitude
                ),
                productCount = countsByShop[shop.id] ?: 0
            )
        }.sortedBy { it.distanceKm }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val isCatalogLoading: StateFlow<Boolean> = combine(
        activeShopsState,
        activeProductsState
    ) { shopsLoad, productsLoad ->
        shopsLoad is LoadableState.Loading || productsLoad is LoadableState.Loading
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val filteredProducts: StateFlow<List<ProductWithDistance>> = combine(
        userProfileState,
        categoriesState,
        activeShopsState,
        activeProductsState,
        filterState
    ) { profileLoad, catLoad, shopsLoad, productsLoad, filters ->
        val profile = (profileLoad as? LoadableState.Success)?.data
            ?: UserProfile(latitude = 22.5726, longitude = 88.3639)
        val categoriesById = (catLoad as? LoadableState.Success)?.data.orEmpty().associateBy { it.id }
        val shopsById = (shopsLoad as? LoadableState.Success)?.data.orEmpty().associateBy { it.id }
        val products = (productsLoad as? LoadableState.Success)?.data.orEmpty()
        val nowMillis = System.currentTimeMillis()
        val hasQuery = filters.query.isNotBlank()

        val scored = products.mapNotNull { product ->
            val shop = shopsById[product.shopId]
            val distKm = if (shop != null) {
                SearchAndGeoUtils.distanceKm(profile.latitude, profile.longitude, shop.latitude, shop.longitude)
            } else {
                99.9
            }
            val effectiveStock = product.effectiveStockStatus(nowMillis)
            val score = SearchAndGeoUtils.productSearchScore(product, filters.query, categoriesById)
            if (hasQuery && score <= 0) return@mapNotNull null
            if (filters.selectedCategoryId != null && product.categoryId != filters.selectedCategoryId) return@mapNotNull null
            if (filters.maxPrice != null && product.price > filters.maxPrice) return@mapNotNull null
            if (filters.maxDistanceKm != null && distKm > filters.maxDistanceKm) return@mapNotNull null
            if (filters.onlyAvailable && effectiveStock != StockStatus.AVAILABLE && effectiveStock != StockStatus.LOW_STOCK) {
                return@mapNotNull null
            }
            Pair(
                ProductWithDistance(product, shop, distKm, effectiveStock),
                score
            )
        }

        when (filters.sortBy) {
            ProductSortOption.NEAREST -> if (hasQuery) {
                scored.sortedWith(
                    compareBy<Pair<ProductWithDistance, Int>> { if (it.second >= 60) 0 else 1 }
                        .thenBy { it.first.distanceKm }
                        .thenByDescending { it.second }
                )
            } else {
                scored.sortedWith(
                    compareBy<Pair<ProductWithDistance, Int>> { it.first.distanceKm }
                        .thenByDescending { it.second }
                )
            }
            ProductSortOption.LOWEST_PRICE -> if (hasQuery) {
                scored.sortedWith(
                    compareBy<Pair<ProductWithDistance, Int>> { if (it.second >= 60) 0 else 1 }
                        .thenBy { it.first.product.price }
                        .thenBy { it.first.distanceKm }
                )
            } else {
                scored.sortedWith(
                    compareBy<Pair<ProductWithDistance, Int>> { it.first.product.price }
                        .thenBy { it.first.distanceKm }
                )
            }
            ProductSortOption.POPULAR -> scored.sortedWith(
                compareByDescending<Pair<ProductWithDistance, Int>> { it.second }
                    .thenByDescending { it.first.product.popularityCount }
                    .thenBy { it.first.distanceKm }
            )
        }.map { it.first }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun commitSearchToHistory(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        val updated = (listOf(trimmed) + userProfile.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(15)
        viewModelScope.launch {
            repository.updateUserProfile(recentSearches = updated)
        }
    }

    fun selectCategoryFilter(categoryId: String?) {
        _filterState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun updateFilters(
        maxPrice: Double? = _filterState.value.maxPrice,
        maxDistanceKm: Double? = _filterState.value.maxDistanceKm,
        onlyAvailable: Boolean = _filterState.value.onlyAvailable,
        sortBy: ProductSortOption = _filterState.value.sortBy
    ) {
        _filterState.update {
            it.copy(
                maxPrice = maxPrice,
                maxDistanceKm = maxDistanceKm,
                onlyAvailable = onlyAvailable,
                sortBy = sortBy
            )
        }
    }

    fun clearAllFilters() {
        _filterState.value = SearchFilterState()
    }

    fun updatePreferredLanguage(languageCode: String, confirmationMessage: String) {
        viewModelScope.launch {
            repository.updateUserProfile(preferredLanguage = languageCode)
                .onSuccess { _snackbarMessage.value = confirmationMessage }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update language" }
        }
    }

    fun updateLocation(label: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            repository.updateUserProfile(locationLabel = label, latitude = lat, longitude = lon)
                .onSuccess { _snackbarMessage.value = "Location updated to $label" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update location" }
        }
    }

    fun saveProfileDetails(displayName: String, phoneNumber: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserProfile(displayName = displayName, phoneNumber = phoneNumber)
                .onSuccess { _snackbarMessage.value = "Profile saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update profile" }
            _isBusy.value = false
        }
    }

    fun seedStarterData() {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = userProfile
            seeder.seedStarterMarketplace(profile.latitude, profile.longitude, profile.displayName)
                .onSuccess { count ->
                    _snackbarMessage.value = if (count > 0) {
                        "Loaded 10 retail categories, 3 nearby shops & $count products to Firestore!"
                    } else {
                        "Starter shops and products are already in Firestore."
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to load starter data" }
            _isBusy.value = false
        }
    }

    fun toggleWishlist(product: Product) {
        val saved = (wishlistState.value as? LoadableState.Success)?.data.orEmpty()
            .any { it.productId == product.id }
        viewModelScope.launch {
            repository.toggleWishlist(product, saved)
                .onSuccess {
                    _snackbarMessage.value = if (saved) "Removed from Wishlist" else "Saved to Wishlist"
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update wishlist" }
        }
    }

    fun reserveProduct(shop: Shop, product: Product, quantity: Long, pickupNote: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createReservation(userProfile, shop, product, quantity, pickupNote)
                .onSuccess {
                    _snackbarMessage.value = "Reservation sent to ${shop.name}. Awaiting shopkeeper stock confirmation."
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Reservation failed" }
            _isBusy.value = false
        }
    }

    fun updateReservation(reservation: Reservation, status: ReservationStatus, note: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateReservationStatus(reservation, status, note)
                .onSuccess { _snackbarMessage.value = "Reservation marked as ${status.label}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update reservation" }
            _isBusy.value = false
        }
    }

    fun registerOrUpdateShop(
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
        googleMapsUrl: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val existingShops = (activeShopsState.value as? LoadableState.Success)?.data.orEmpty()
            val result = if (existingShopId.isNullOrBlank()) {
                repository.registerShop(
                    ownerName, ownerPhone, shopName, categoryId, address, latitude, longitude,
                    openingHours, contactPhone, contactEmail, photoUrl, googleListed, googleMapsUrl,
                    existingShops
                ).map { Unit }
            } else {
                repository.updateShop(
                    existingShopId, ownerName, ownerPhone, shopName, categoryId, address, latitude,
                    longitude, openingHours, contactPhone, contactEmail, photoUrl, googleListed, googleMapsUrl
                )
            }
            result
                .onSuccess {
                    _snackbarMessage.value = if (existingShopId == null) {
                        "Shop registered! Status: Pending Admin Verification."
                    } else {
                        "Shop details updated."
                    }
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save shop" }
            _isBusy.value = false
        }
    }

    fun saveProduct(
        existingProductId: String?,
        shop: Shop,
        categoryId: String,
        name: String,
        brand: String,
        modelNumber: String,
        alternativeNames: List<String>,
        description: String,
        price: Double,
        stockQuantity: Long,
        stockStatus: StockStatus,
        staleAfterHours: Long,
        imageUrls: List<String>,
        photoSource: PhotoSource,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveProduct(
                existingProductId, shop, categoryId, name, brand, modelNumber, alternativeNames,
                description, price, stockQuantity, stockStatus, staleAfterHours, imageUrls, photoSource
            )
                .onSuccess {
                    _snackbarMessage.value = if (existingProductId == null) "Product added to ${shop.name}" else "Product updated"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save product" }
            _isBusy.value = false
        }
    }

    fun quickUpdateStock(product: Product, newQuantity: Long, newStatus: StockStatus) {
        viewModelScope.launch {
            repository.updateProductStock(product, newQuantity, newStatus)
                .onSuccess { _snackbarMessage.value = "Stock confirmed for ${product.name}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update stock" }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
                .onSuccess { _snackbarMessage.value = "Deleted ${product.name}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete product" }
        }
    }

    fun submitReview(shop: Shop, rating: Long, comment: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val allReviews = (activeReviewsState.value as? LoadableState.Success)?.data.orEmpty()
            val shopReviews = allReviews.filter { it.shopId == shop.id }
            val myReservations = (customerReservationsState.value as? LoadableState.Success)?.data.orEmpty()
            val hasVerifiedPickup = myReservations.any {
                it.shopId == shop.id && it.statusEnum() == ReservationStatus.COLLECTED
            }
            repository.submitOrEditReview(
                shop = shop,
                customerName = userProfile.displayName,
                rating = rating,
                comment = comment,
                verifiedInteraction = hasVerifiedPickup,
                existingReviewsForShop = shopReviews
            )
                .onSuccess { _snackbarMessage.value = "Findzo review saved!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to submit review" }
            _isBusy.value = false
        }
    }

    fun replyToReview(review: Review, reply: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.replyToReview(review, reply)
                .onSuccess { _snackbarMessage.value = "Public response posted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to post response" }
            _isBusy.value = false
        }
    }

    fun reportContent(targetType: ReportTargetType, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            repository.reportEntity(targetType, targetId, reason, details)
                .onSuccess { _snackbarMessage.value = "Report submitted for admin moderation review." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to submit report" }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    /**
     * Exact-model price comparison: groups ONLY products matching the exact normalized
     * brand+model canonical key so incompatible models are never mixed.
     */
    fun compareExactMatches(target: Product): List<ProductWithDistance> {
        val key = target.canonicalModelKey.trim()
        if (key.isEmpty()) return emptyList()
        val shopsById = (activeShopsState.value as? LoadableState.Success)?.data.orEmpty().associateBy { it.id }
        val products = (activeProductsState.value as? LoadableState.Success)?.data.orEmpty()
        val profile = userProfile
        val now = System.currentTimeMillis()
        return products
            .filter { it.canonicalModelKey.equals(key, ignoreCase = true) && it.active }
            .map { product ->
                val shop = shopsById[product.shopId]
                val dist = if (shop != null) {
                    SearchAndGeoUtils.distanceKm(profile.latitude, profile.longitude, shop.latitude, shop.longitude)
                } else 99.9
                ProductWithDistance(product, shop, dist, product.effectiveStockStatus(now))
            }
            .sortedWith(compareBy<ProductWithDistance> { it.product.price }.thenBy { it.distanceKm })
    }
}
