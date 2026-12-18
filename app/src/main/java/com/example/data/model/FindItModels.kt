package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppMode {
    CUSTOMER,
    SHOPKEEPER;

    companion object {
        fun fromRaw(raw: String?): AppMode =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

object OwnerAdminPolicy {
    const val OWNER_ADMIN_EMAIL = "debrinku628@gmail.com"

    fun isOwnerAdmin(email: String?, isEmailVerified: Boolean): Boolean =
        isEmailVerified && email.equals(OWNER_ADMIN_EMAIL, ignoreCase = true)
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending Verification"),
    VERIFIED("Verified Shop"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class StockStatus(val label: String) {
    AVAILABLE("Available"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock"),
    UNCONFIRMED("Unconfirmed");

    companion object {
        fun fromRaw(raw: String?): StockStatus =
            entries.firstOrNull { it.name == raw } ?: UNCONFIRMED
    }
}

enum class PhotoSource(val label: String) {
    SHOP_UPLOAD("Actual Shop Photo"),
    CATALOG_APPROVED("Approved Catalog Image");

    companion object {
        fun fromRaw(raw: String?): PhotoSource =
            entries.firstOrNull { it.name == raw } ?: CATALOG_APPROVED
    }
}

enum class ReservationStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    READY_FOR_PICKUP("Ready for Pickup"),
    COLLECTED("Collected"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired");

    fun isTerminal(): Boolean =
        this == COLLECTED || this == REJECTED || this == CANCELLED || this == EXPIRED

    companion object {
        fun fromRaw(raw: String?): ReservationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotificationType {
    RESERVATION_REQUEST,
    RESERVATION_ACCEPTED,
    RESERVATION_REJECTED,
    RESERVATION_READY,
    RESERVATION_COLLECTED,
    RESERVATION_CANCELLED,
    STOCK_UPDATED;

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: RESERVATION_REQUEST
    }
}

enum class ReportTargetType {
    REVIEW,
    SHOP,
    PRODUCT;

    companion object {
        fun fromRaw(raw: String?): ReportTargetType =
            entries.firstOrNull { it.name == raw } ?: REVIEW
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val phoneNumber: String = "",
    val photoUrl: String? = null,
    val activeMode: String = AppMode.CUSTOMER.name,
    val preferredLanguage: String? = null,
    val locationLabel: String = "Central Market Area",
    val latitude: Double = 22.5726,
    val longitude: Double = 88.3639,
    val recentSearches: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mode(): AppMode = AppMode.fromRaw(activeMode)
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val iconKey: String = "store",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    val seededBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val name: String = "",
    val categoryId: String = "",
    val address: String = "",
    val latitude: Double = 22.5726,
    val longitude: Double = 88.3639,
    val openingHours: String = "9:00 AM - 9:00 PM",
    val contactPhone: String = "",
    val contactEmail: String? = null,
    val photoUrl: String? = null,
    val verificationStatus: String = VerificationStatus.PENDING.name,
    val featured: Boolean = false,
    val googleListed: Boolean = false,
    val googleMapsUrl: String? = null,
    val googleRating: Double? = null,
    val googleReviewCount: Long? = null,
    val findItAverageRating: Double = 0.0,
    val findItReviewCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun verification(): VerificationStatus = VerificationStatus.fromRaw(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopOwnerId: String = "",
    val shopName: String = "",
    val categoryId: String = "",
    val name: String = "",
    val brand: String = "",
    val modelNumber: String = "",
    val canonicalModelKey: String = "",
    val alternativeNames: List<String> = emptyList(),
    val description: String = "",
    val price: Double = 0.0,
    val stockQuantity: Long = 0L,
    val stockStatus: String = StockStatus.AVAILABLE.name,
    val staleAfterHours: Long = 48L,
    val imageUrls: List<String> = emptyList(),
    val photoSource: String = PhotoSource.CATALOG_APPROVED.name,
    val popularityCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val stockConfirmedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun rawStatus(): StockStatus = StockStatus.fromRaw(stockStatus)

    /**
     * Automatically marks stale stock as UNCONFIRMED after the configurable staleness period.
     * Never represents stale stock as guaranteed available.
     */
    fun effectiveStockStatus(nowMillis: Long = System.currentTimeMillis()): StockStatus {
        val raw = rawStatus()
        if (raw == StockStatus.OUT_OF_STOCK || raw == StockStatus.UNCONFIRMED) return raw
        if (stockQuantity <= 0L) return StockStatus.OUT_OF_STOCK
        val confirmedMillis = stockConfirmedAt?.toDate()?.time ?: return StockStatus.UNCONFIRMED
        val maxAgeMillis = staleAfterHours.coerceIn(1L, 720L) * 3_600_000L
        return if (nowMillis - confirmedMillis > maxAgeMillis) {
            StockStatus.UNCONFIRMED
        } else {
            raw
        }
    }

    fun source(): PhotoSource = PhotoSource.fromRaw(photoSource)
}

@Keep
@IgnoreExtraProperties
data class Reservation(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val shopId: String = "",
    val shopOwnerId: String = "",
    val shopName: String = "",
    val productId: String = "",
    val productName: String = "",
    val productPrice: Double = 0.0,
    val quantity: Long = 1L,
    val status: String = ReservationStatus.PENDING.name,
    val pickupNote: String? = null,
    val statusNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): ReservationStatus = ReservationStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopOwnerId: String = "",
    val shopName: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val reviewSource: String = "FINDIT",
    val verifiedInteraction: Boolean = false,
    val shopkeeperReply: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val shopId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val type: String = NotificationType.RESERVATION_REQUEST.name,
    val title: String = "",
    val message: String = "",
    val relatedId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun typeEnum(): NotificationType = NotificationType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = ReportTargetType.REVIEW.name,
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Approved standard catalog image presets backed by bundled local drawables.
 */
object CatalogPresetImages {
    const val PRESET_ELECTRONICS = "preset://electronics"
    const val PRESET_HOME_GROCERIES = "preset://home_groceries"
    const val PRESET_HARDWARE_TOOLS = "preset://hardware_tools"
    const val PRESET_LOCAL_SHOP = "preset://local_shop"

    val allPresets: List<Pair<String, String>> = listOf(
        PRESET_ELECTRONICS to "Electronics & Mobile",
        PRESET_HOME_GROCERIES to "Groceries & Home",
        PRESET_HARDWARE_TOOLS to "Hardware & Tools",
        PRESET_LOCAL_SHOP to "Neighborhood Storefront"
    )

    @DrawableRes
    fun drawableForKey(key: String?): Int = when (key) {
        PRESET_ELECTRONICS -> R.drawable.img_catalog_electronics_1797487350679
        PRESET_HOME_GROCERIES -> R.drawable.img_catalog_home_groceries_1797487354859
        PRESET_HARDWARE_TOOLS -> R.drawable.img_catalog_hardware_tools_1797487378388
        PRESET_LOCAL_SHOP -> R.drawable.img_hero_local_market_1797487349896
        else -> R.drawable.img_hero_local_market_1797487349896
    }

    fun defaultPresetForCategory(categoryId: String): String = when (categoryId) {
        "cat_electronics", "cat_computers" -> PRESET_ELECTRONICS
        "cat_hardware", "cat_auto" -> PRESET_HARDWARE_TOOLS
        else -> PRESET_HOME_GROCERIES
    }
}

/**
 * The 10 official FindIt legal retail categories (manageable via Firestore / Admin Web Dashboard).
 */
data class StarterCategorySpec(
    val id: String,
    val name: String,
    val iconKey: String,
    val sortOrder: Long
)

val DEFAULT_RETAIL_CATEGORIES = listOf(
    StarterCategorySpec("cat_groceries", "Groceries & Food", "groceries", 1L),
    StarterCategorySpec("cat_electronics", "Electronics & Mobile", "electronics", 2L),
    StarterCategorySpec("cat_computers", "Computer Hardware", "computers", 3L),
    StarterCategorySpec("cat_hardware", "Hardware & Tools", "hardware", 4L),
    StarterCategorySpec("cat_stationery", "Stationery & Education", "stationery", 5L),
    StarterCategorySpec("cat_clothing", "Clothing & Fashion", "clothing", 6L),
    StarterCategorySpec("cat_home", "Home & Kitchen", "home", 7L),
    StarterCategorySpec("cat_auto", "Auto Accessories & Parts", "auto", 8L),
    StarterCategorySpec("cat_books", "Books & Toys", "books", 9L),
    StarterCategorySpec("cat_sports", "Sports & Misc", "sports", 10L)
)
