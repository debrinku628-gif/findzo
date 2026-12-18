package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppMode
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationType
import com.example.data.model.PhotoSource
import com.example.data.model.Product
import com.example.data.model.ReportItem
import com.example.data.model.ReportTargetType
import com.example.data.model.Reservation
import com.example.data.model.ReservationStatus
import com.example.data.model.Review
import com.example.data.model.Shop
import com.example.data.model.StockStatus
import com.example.data.model.UserProfile
import com.example.data.model.VerificationStatus
import com.example.data.model.WishlistItem
import com.example.data.util.AreaPreset
import com.example.data.util.OperationType
import com.example.data.util.SearchAndGeoUtils
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FindItRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- REALTIME OBSERVATION FLOWS (All aligned with firestore.rules allow list predicates) ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeCategories(uid: String): Flow<List<Category>> =
        db.collection("categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "categories", uid)

    fun observeActiveShops(uid: String): Flow<List<Shop>> =
        db.collection("shops")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "shops", uid)

    fun observeMyShops(uid: String): Flow<List<Shop>> =
        db.collection("shops")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "shops", uid)

    fun observeActiveProducts(uid: String): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "products", uid)

    fun observeMyProducts(uid: String): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("shopOwnerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "products", uid)

    fun observeCustomerReservations(uid: String): Flow<List<Reservation>> =
        db.collection("reservations")
            .whereEqualTo("customerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Reservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reservations", uid)

    fun observeShopkeeperReservations(uid: String): Flow<List<Reservation>> =
        db.collection("reservations")
            .whereEqualTo("shopOwnerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Reservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reservations", uid)

    fun observeActiveReviews(uid: String): Flow<List<Review>> =
        db.collection("reviews")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reviews", uid)

    fun observeWishlist(uid: String): Flow<List<WishlistItem>> =
        db.collection("wishlists")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "wishlists", uid)

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications", uid)

    // --- USER PROFILE MUTATIONS ---

    suspend fun ensureUserProfileExists(
        displayName: String,
        photoUrl: String?,
        initialMode: AppMode = AppMode.CUSTOMER,
        explicitRequestedMode: AppMode? = null,
        initialLanguageCode: String = "en",
        initialLocation: AreaPreset? = null
    ): Result<AppMode> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val desiredMode = explicitRequestedMode ?: initialMode
            if (!snap.exists()) {
                val cleanName = displayName.trim().take(80).ifBlank { "Findzo Shopper" }
                val validLang = initialLanguageCode.takeIf { it in setOf("en", "hi", "bn", "ta", "es") } ?: "en"
                val locLabel = initialLocation?.label?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
                    ?: "Central Market Area"
                val locLat = initialLocation?.latitude?.takeIf { it in -90.0..90.0 } ?: 22.5726
                val locLon = initialLocation?.longitude?.takeIf { it in -180.0..180.0 } ?: 88.3639
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    put("phoneNumber", "")
                    if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl.take(2000))
                    put("activeMode", desiredMode.name)
                    put("preferredLanguage", validLang)
                    put("locationLabel", locLabel)
                    put("latitude", locLat)
                    put("longitude", locLon)
                    put("recentSearches", emptyList<String>())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
                Result.success(desiredMode)
            } else {
                val existingMode = AppMode.fromRaw(snap.getString("activeMode"))
                if (explicitRequestedMode != null && existingMode != explicitRequestedMode) {
                    docRef.update(
                        mapOf(
                            "activeMode" to explicitRequestedMode.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    Result.success(explicitRequestedMode)
                } else {
                    Result.success(existingMode)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String? = null,
        phoneNumber: String? = null,
        photoUrl: String? = null,
        clearPhoto: Boolean = false,
        activeMode: AppMode? = null,
        preferredLanguage: String? = null,
        locationLabel: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        recentSearches: List<String>? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val updates = buildMap<String, Any> {
                displayName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let { put("displayName", it) }
                phoneNumber?.trim()?.take(30)?.let { put("phoneNumber", it) }
                when {
                    clearPhoto -> put("photoUrl", "")
                    !photoUrl.isNullOrBlank() -> put("photoUrl", photoUrl.take(120_000))
                }
                activeMode?.let { put("activeMode", it.name) }
                preferredLanguage?.takeIf { it in setOf("en", "hi", "bn", "ta", "es") }?.let { put("preferredLanguage", it) }
                locationLabel?.trim()?.take(120)?.takeIf { it.isNotEmpty() }?.let { put("locationLabel", it) }
                if (latitude != null && latitude in -90.0..90.0) put("latitude", latitude)
                if (longitude != null && longitude in -180.0..180.0) put("longitude", longitude)
                recentSearches?.let { list ->
                    put("recentSearches", list.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(15))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val basePayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName?.trim()?.take(80)?.ifBlank { "Findzo User" } ?: "Findzo User")
                    put("phoneNumber", phoneNumber?.trim()?.take(30) ?: "")
                    put("activeMode", (activeMode ?: AppMode.CUSTOMER).name)
                    put("preferredLanguage", preferredLanguage?.takeIf { it in setOf("en", "hi", "bn", "ta", "es") } ?: "en")
                    put("locationLabel", locationLabel?.trim()?.take(120)?.takeIf { it.isNotEmpty() } ?: "Central Market Area")
                    put("latitude", latitude?.takeIf { it in -90.0..90.0 } ?: 22.5726)
                    put("longitude", longitude?.takeIf { it in -180.0..180.0 } ?: 88.3639)
                    put("recentSearches", recentSearches ?: emptyList<String>())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (!clearPhoto && !photoUrl.isNullOrBlank()) {
                        put("photoUrl", photoUrl.take(120_000))
                    }
                }
                docRef.set(basePayload).await()
            } else {
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SHOPKEEPER SHOP MANAGEMENT (With Duplicate Shop Detection) ---

    suspend fun registerShop(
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
        existingShops: List<Shop>
    ): Result<String> {
        var path = "shops"
        return try {
            val uid = requireUserId()
            val cleanShopName = shopName.trim()
            val cleanContactPhone = contactPhone.trim()
            require(cleanShopName.length in 2..100) { "Shop name must be 2–100 characters." }
            require(ownerName.trim().length in 1..80) { "Owner name is required." }
            require(ownerPhone.trim().length in 5..30) { "Valid owner phone number is required." }
            require(cleanContactPhone.length in 5..30) { "Valid business contact phone is required." }
            require(address.trim().length in 4..240) { "Shop address must be at least 4 characters." }

            // Duplicate shop detection: same normalized name within 300m OR identical contact phone
            val normalizedNewName = cleanShopName.lowercase(Locale.US)
            val normalizedNewPhone = cleanContactPhone.replace(Regex("[^0-9+]"), "")
            val duplicate = existingShops.firstOrNull { shop ->
                val samePhone = normalizedNewPhone.length >= 7 &&
                    shop.contactPhone.replace(Regex("[^0-9+]"), "") == normalizedNewPhone
                val closeSameName = shop.name.trim().lowercase(Locale.US) == normalizedNewName &&
                    SearchAndGeoUtils.distanceKm(latitude, longitude, shop.latitude, shop.longitude) < 0.3
                samePhone || closeSameName
            }
            if (duplicate != null) {
                return Result.failure(
                    IllegalStateException("A similar shop (\"${duplicate.name}\") is already registered nearby or with this phone number.")
                )
            }

            val docRef = db.collection("shops").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("ownerId", uid)
                put("ownerName", ownerName.trim().take(80))
                put("ownerPhone", ownerPhone.trim().take(30))
                put("name", cleanShopName.take(100))
                put("categoryId", categoryId.trim().ifBlank { "cat_groceries" })
                put("address", address.trim().take(240))
                put("latitude", latitude.coerceIn(-90.0, 90.0))
                put("longitude", longitude.coerceIn(-180.0, 180.0))
                put("openingHours", openingHours.trim().ifBlank { "9:00 AM - 9:00 PM" }.take(120))
                put("contactPhone", cleanContactPhone.take(30))
                if (!contactEmail.isNullOrBlank()) put("contactEmail", contactEmail.trim().take(120))
                if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl.take(120_000))
                put("verificationStatus", VerificationStatus.PENDING.name)
                put("featured", false)
                put("googleListed", googleListed)
                if (googleListed && !googleMapsUrl.isNullOrBlank()) {
                    put("googleMapsUrl", googleMapsUrl.trim().take(500))
                }
                put("findItAverageRating", 0.0)
                put("findItReviewCount", 0L)
                put("active", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShop(
        shopId: String,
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
    ): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            require(shopId.isNotBlank()) { "Shop ID required" }
            val updates = buildMap<String, Any> {
                put("ownerName", ownerName.trim().take(80))
                put("ownerPhone", ownerPhone.trim().take(30))
                put("name", shopName.trim().take(100))
                put("categoryId", categoryId.trim().ifBlank { "cat_groceries" })
                put("address", address.trim().take(240))
                put("latitude", latitude.coerceIn(-90.0, 90.0))
                put("longitude", longitude.coerceIn(-180.0, 180.0))
                put("openingHours", openingHours.trim().ifBlank { "9:00 AM - 9:00 PM" }.take(120))
                put("contactPhone", contactPhone.trim().take(30))
                put("contactEmail", contactEmail?.trim()?.take(120) ?: "")
                if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl.take(120_000))
                put("googleListed", googleListed)
                put("googleMapsUrl", if (googleListed) googleMapsUrl?.trim()?.take(500).orEmpty() else "")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("shops").document(shopId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRODUCT & STOCK MANAGEMENT ---

    suspend fun saveProduct(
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
        active: Boolean = true
    ): Result<String> {
        var path = "products"
        return try {
            val uid = requireUserId()
            require(shop.ownerId == uid) { "You can only manage products for your own registered shop." }
            require(name.trim().length in 2..120) { "Product name must be 2–120 characters." }
            require(brand.trim().length in 1..80) { "Brand is required." }
            require(price >= 0.0 && price <= 10_000_000.0) { "Price must be non-negative." }
            require(stockQuantity in 0L..100_000L) { "Stock quantity out of bounds." }

            val cleanAltNames = alternativeNames.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(10)
            val cleanImages = imageUrls.filter { it.isNotBlank() }.take(5).map { it.take(100_000) }
            val canonicalKey = SearchAndGeoUtils.buildCanonicalModelKey(brand, modelNumber)
            val normalizedStatus = when {
                stockStatus == StockStatus.UNCONFIRMED -> StockStatus.UNCONFIRMED
                stockQuantity <= 0L -> StockStatus.OUT_OF_STOCK
                stockQuantity <= 3L && stockStatus == StockStatus.AVAILABLE -> StockStatus.LOW_STOCK
                else -> stockStatus
            }

            if (existingProductId.isNullOrBlank()) {
                val docRef = db.collection("products").document()
                path = docRef.path
                val payload = mapOf(
                    "shopId" to shop.id,
                    "shopOwnerId" to uid,
                    "shopName" to shop.name.take(100),
                    "categoryId" to categoryId.ifBlank { shop.categoryId },
                    "name" to name.trim().take(120),
                    "brand" to brand.trim().take(80),
                    "modelNumber" to modelNumber.trim().take(80),
                    "canonicalModelKey" to canonicalKey.take(160),
                    "alternativeNames" to cleanAltNames,
                    "description" to description.trim().take(1000),
                    "price" to price,
                    "stockQuantity" to stockQuantity,
                    "stockStatus" to normalizedStatus.name,
                    "staleAfterHours" to staleAfterHours.coerceIn(1L, 720L),
                    "imageUrls" to cleanImages,
                    "photoSource" to photoSource.name,
                    "popularityCount" to 0L,
                    "active" to active,
                    "stockConfirmedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                path = "products/$existingProductId"
                val updates = mapOf(
                    "shopName" to shop.name.take(100),
                    "categoryId" to categoryId.ifBlank { shop.categoryId },
                    "name" to name.trim().take(120),
                    "brand" to brand.trim().take(80),
                    "modelNumber" to modelNumber.trim().take(80),
                    "canonicalModelKey" to canonicalKey.take(160),
                    "alternativeNames" to cleanAltNames,
                    "description" to description.trim().take(1000),
                    "price" to price,
                    "stockQuantity" to stockQuantity,
                    "stockStatus" to normalizedStatus.name,
                    "staleAfterHours" to staleAfterHours.coerceIn(1L, 720L),
                    "imageUrls" to cleanImages,
                    "photoSource" to photoSource.name,
                    "active" to active,
                    "stockConfirmedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("products").document(existingProductId).update(updates).await()
                Result.success(existingProductId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingProductId == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProductStock(
        product: Product,
        newQuantity: Long,
        newStatus: StockStatus
    ): Result<Unit> {
        val path = "products/${product.id}"
        return try {
            val uid = requireUserId()
            require(product.shopOwnerId == uid) { "Only the owning shopkeeper can update stock." }
            val qty = newQuantity.coerceIn(0L, 100_000L)
            val resolvedStatus = when {
                newStatus == StockStatus.OUT_OF_STOCK -> StockStatus.OUT_OF_STOCK
                qty == 0L -> StockStatus.OUT_OF_STOCK
                else -> newStatus
            }
            db.collection("products").document(product.id).update(
                mapOf(
                    "stockQuantity" to qty,
                    "stockStatus" to resolvedStatus.name,
                    "stockConfirmedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- RESERVATION & NOTIFICATION WORKFLOW ---

    suspend fun createReservation(
        profile: UserProfile,
        shop: Shop,
        product: Product,
        quantity: Long,
        pickupNote: String?
    ): Result<String> {
        var path = "reservations"
        return try {
            val uid = requireUserId()
            require(quantity in 1L..99L) { "Quantity must be between 1 and 99." }
            if (product.effectiveStockStatus() == StockStatus.OUT_OF_STOCK) {
                return Result.failure(IllegalStateException("This product is currently out of stock."))
            }

            val docRef = db.collection("reservations").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("customerId", uid)
                put("customerName", profile.displayName.ifBlank { "Customer" }.take(80))
                put("customerPhone", profile.phoneNumber.take(30))
                put("shopId", shop.id)
                put("shopOwnerId", shop.ownerId)
                put("shopName", shop.name.take(100))
                put("productId", product.id)
                put("productName", product.name.take(120))
                put("productPrice", product.price)
                put("quantity", quantity)
                put("status", ReservationStatus.PENDING.name)
                if (!pickupNote.isNullOrBlank()) put("pickupNote", pickupNote.trim().take(300))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()

            sendNotificationSafe(
                recipientId = shop.ownerId,
                type = NotificationType.RESERVATION_REQUEST,
                title = "New Pickup Request",
                message = "${profile.displayName.ifBlank { "A customer" }} requested ${quantity}x ${product.name}. Please confirm stock.",
                relatedId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReservationStatus(
        reservation: Reservation,
        newStatus: ReservationStatus,
        statusNote: String?
    ): Result<Unit> {
        val path = "reservations/${reservation.id}"
        return try {
            val uid = requireUserId()
            val updates = buildMap<String, Any> {
                put("status", newStatus.name)
                if (!statusNote.isNullOrBlank()) put("statusNote", statusNote.trim().take(300))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("reservations").document(reservation.id).update(updates).await()

            val recipient = if (uid == reservation.shopOwnerId) reservation.customerId else reservation.shopOwnerId
            val (notifType, title, body) = when (newStatus) {
                ReservationStatus.ACCEPTED -> Triple(
                    NotificationType.RESERVATION_ACCEPTED,
                    "Reservation Accepted",
                    "${reservation.shopName} confirmed stock for ${reservation.productName}."
                )
                ReservationStatus.REJECTED -> Triple(
                    NotificationType.RESERVATION_REJECTED,
                    "Reservation Declined",
                    "${reservation.shopName} could not fulfill ${reservation.productName}${statusNote?.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}."
                )
                ReservationStatus.READY_FOR_PICKUP -> Triple(
                    NotificationType.RESERVATION_READY,
                    "Ready for In-Store Pickup",
                    "${reservation.productName} is packed and ready for pickup at ${reservation.shopName}."
                )
                ReservationStatus.COLLECTED -> Triple(
                    NotificationType.RESERVATION_COLLECTED,
                    "Pickup Completed",
                    "Thanks for picking up ${reservation.productName} from ${reservation.shopName}!"
                )
                ReservationStatus.CANCELLED -> Triple(
                    NotificationType.RESERVATION_CANCELLED,
                    "Reservation Cancelled",
                    "Reservation for ${reservation.productName} at ${reservation.shopName} was cancelled."
                )
                else -> Triple(
                    NotificationType.RESERVATION_CANCELLED,
                    "Reservation Updated",
                    "Reservation for ${reservation.productName} is now ${newStatus.label}."
                )
            }
            sendNotificationSafe(recipient, notifType, title, body, reservation.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- WISHLIST ---

    suspend fun toggleWishlist(product: Product, currentlySaved: Boolean): Result<Unit> {
        var path = "wishlists"
        return try {
            val uid = requireUserId()
            val docId = "${uid}_${product.id}"
            path = "wishlists/$docId"
            val ref = db.collection("wishlists").document(docId)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to product.id,
                        "shopId" to product.shopId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- FINDIT NATIVE REVIEWS (Strictly for non-Google-listed shops) ---

    suspend fun submitOrEditReview(
        shop: Shop,
        customerName: String,
        rating: Long,
        comment: String,
        verifiedInteraction: Boolean,
        existingReviewsForShop: List<Review>
    ): Result<Unit> {
        var path = "reviews"
        return try {
            val uid = requireUserId()
            if (shop.googleListed) {
                return Result.failure(
                    IllegalStateException("Google-listed shops display Google Business Profile reviews directly and do not accept duplicate Findzo ratings.")
                )
            }
            val cleanRating = rating.coerceIn(1L, 5L)
            val cleanComment = comment.trim().take(600)
            val reviewId = "${shop.id}_$uid"
            path = "reviews/$reviewId"
            val docRef = db.collection("reviews").document(reviewId)
            val existingReview = existingReviewsForShop.firstOrNull { it.customerId == uid }

            if (existingReview == null) {
                docRef.set(
                    mapOf(
                        "shopId" to shop.id,
                        "shopOwnerId" to shop.ownerId,
                        "shopName" to shop.name.take(100),
                        "customerId" to uid,
                        "customerName" to customerName.ifBlank { "Customer" }.take(80),
                        "rating" to cleanRating,
                        "comment" to cleanComment,
                        "reviewSource" to "FINDIT",
                        "verifiedInteraction" to verifiedInteraction,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "rating" to cleanRating,
                        "comment" to cleanComment,
                        "verifiedInteraction" to (existingReview.verifiedInteraction || verifiedInteraction),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Recompute FindIt-only shop average (never blended with Google ratings)
            val updatedList = existingReviewsForShop
                .filter { it.customerId != uid && it.active }
                .map { it.rating.toDouble() } + cleanRating.toDouble()
            val avg = if (updatedList.isEmpty()) 0.0 else updatedList.average()
            db.collection("shops").document(shop.id).update(
                mapOf(
                    "findItAverageRating" to avg,
                    "findItReviewCount" to updatedList.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun replyToReview(review: Review, reply: String): Result<Unit> {
        val path = "reviews/${review.id}"
        return try {
            val uid = requireUserId()
            require(review.shopOwnerId == uid) { "Only the shopkeeper can respond to this review." }
            val cleanReply = reply.trim().take(400)
            require(cleanReply.isNotEmpty()) { "Reply cannot be empty." }
            db.collection("reviews").document(review.id).update(
                mapOf(
                    "shopkeeperReply" to cleanReply,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportEntity(
        targetType: ReportTargetType,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType.name,
                    "targetId" to targetId,
                    "reason" to reason.trim().take(80),
                    "details" to details.trim().take(500),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendNotificationSafe(
        recipientId: String,
        type: NotificationType,
        title: String,
        message: String,
        relatedId: String
    ) {
        if (recipientId.isBlank()) return
        val senderId = auth.currentUser?.uid ?: return
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to recipientId,
                    "senderId" to senderId,
                    "type" to type.name,
                    "title" to title.take(100),
                    "message" to message.take(400),
                    "relatedId" to relatedId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    // --- PRIVATE OWNER ADMIN STREAMS & MODERATION ACTIONS (Enforced by firestore.rules isAdmin()) ---

    fun observeAllShopsAdmin(uid: String): Flow<List<Shop>> =
        db.collection("shops")
            .snapshots()
            .map { snap ->
                snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<Shop> {
                            when (it.verification()) {
                                VerificationStatus.PENDING -> 0
                                VerificationStatus.VERIFIED -> 1
                                VerificationStatus.SUSPENDED -> 2
                            }
                        }.thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "shops", uid)

    fun observeAllCategoriesAdmin(uid: String): Flow<List<Category>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "categories", uid)

    fun observeAllProductsAdmin(uid: String): Flow<List<Product>> =
        db.collection("products")
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "products", uid)

    fun observeAllReservationsAdmin(uid: String): Flow<List<Reservation>> =
        db.collection("reservations")
            .snapshots()
            .map { snap ->
                snap.toObjects(Reservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reservations", uid)

    fun observeAllReviewsAdmin(uid: String): Flow<List<Review>> =
        db.collection("reviews")
            .snapshots()
            .map { snap ->
                snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reviews", uid)

    fun observeAllReportsAdmin(uid: String): Flow<List<ReportItem>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<ReportItem> { if (it.status == "OPEN") 0 else 1 }
                            .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "reports", uid)

    fun observeAllUsersAdmin(uid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "users", uid)

    suspend fun adminUpdateShop(
        shopId: String,
        verificationStatus: VerificationStatus? = null,
        featured: Boolean? = null,
        active: Boolean? = null
    ): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                verificationStatus?.let { put("verificationStatus", it.name) }
                featured?.let { put("featured", it) }
                active?.let { put("active", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("shops").document(shopId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteShop(shopId: String): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateCategory(
        name: String,
        iconKey: String,
        sortOrder: Long
    ): Result<Unit> {
        var path = "categories"
        return try {
            requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..80) { "Category name must be 2–80 characters." }
            val cleanIcon = iconKey.trim().ifBlank { "store" }.take(40)
            val safeSort = sortOrder.coerceIn(0L, 100L)
            val slug = cleanName.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(36)
                .ifBlank { "custom" }
            val docId = "cat_${slug}_${(System.currentTimeMillis() % 10000L)}"
            path = "categories/$docId"
            db.collection("categories").document(docId).set(
                mapOf(
                    "name" to cleanName,
                    "iconKey" to cleanIcon,
                    "sortOrder" to safeSort,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetCategoryActive(categoryId: String, active: Boolean): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).update("active", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            require(status in setOf("OPEN", "REVIEWED", "DISMISSED")) { "Invalid report status" }
            db.collection("reports").document(reportId).update("status", status).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetReviewActive(reviewId: String, active: Boolean): Result<Unit> {
        val path = "reviews/$reviewId"
        return try {
            requireUserId()
            db.collection("reviews").document(reviewId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteReview(reviewId: String): Result<Unit> {
        val path = "reviews/$reviewId"
        return try {
            requireUserId()
            db.collection("reviews").document(reviewId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetProductActive(productId: String, active: Boolean): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReservationStatus(
        reservationId: String,
        newStatus: ReservationStatus,
        statusNote: String?
    ): Result<Unit> {
        val path = "reservations/$reservationId"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                put("status", newStatus.name)
                if (!statusNote.isNullOrBlank()) put("statusNote", statusNote.trim().take(300))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("reservations").document(reservationId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
