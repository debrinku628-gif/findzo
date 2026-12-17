package com.example.data.repository

import com.example.data.model.CatalogPresetImages
import com.example.data.model.DEFAULT_RETAIL_CATEGORIES
import com.example.data.model.PhotoSource
import com.example.data.model.StockStatus
import com.example.data.model.VerificationStatus
import com.example.data.util.OperationType
import com.example.data.util.SearchAndGeoUtils
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Optional user-triggered Firestore seeder for testing FindIt end-to-end.
 * Writes real documents into the user's provisioned Cloud Firestore database
 * around their current selected coordinates (never used as hardcoded offline backend).
 */
class StarterMarketplaceSeeder(private val db: FirebaseFirestore) {

    suspend fun seedStarterMarketplace(
        baseLat: Double,
        baseLon: Double,
        ownerDisplayName: String
    ): Result<Int> {
        return try {
            val uid = Firebase.auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Sign in first to load starter data."))

            // 1. Seed all 10 official retail categories if missing
            for (cat in DEFAULT_RETAIL_CATEGORIES) {
                val catRef = db.collection("categories").document(cat.id)
                val snap = catRef.get().await()
                if (!snap.exists()) {
                    catRef.set(
                        mapOf(
                            "name" to cat.name,
                            "iconKey" to cat.iconKey,
                            "sortOrder" to cat.sortOrder,
                            "active" to true,
                            "seededBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // 2. Seed 3 nearby physical local shops (mix of Google-listed and FindIt-reviewed!)
            data class ShopSeed(
                val id: String,
                val name: String,
                val categoryId: String,
                val address: String,
                val dLat: Double,
                val dLon: Double,
                val hours: String,
                val phone: String,
                val photoPreset: String,
                val googleListed: Boolean,
                val googleUrl: String?,
                val googleRating: Double?,
                val googleCount: Long?
            )

            val shopSeeds = listOf(
                ShopSeed(
                    id = "seed_shop_metro_tech_${uid.take(8)}",
                    name = "Metro Tech & Mobile Hub",
                    categoryId = "cat_electronics",
                    address = "14B Park Plaza Arcade, Ground Floor",
                    dLat = 0.0042,
                    dLon = 0.0031,
                    hours = "10:00 AM - 9:30 PM",
                    phone = "+91 98300 44120",
                    photoPreset = CatalogPresetImages.PRESET_ELECTRONICS,
                    googleListed = true,
                    googleUrl = "https://maps.google.com/?q=Metro+Tech+Mobile+Hub",
                    googleRating = 4.6,
                    googleCount = 128L
                ),
                ShopSeed(
                    id = "seed_shop_green_basket_${uid.take(8)}",
                    name = "Green Basket Neighbourhood Mart",
                    categoryId = "cat_groceries",
                    address = "28 Lake View Road, Near Bus Stand",
                    dLat = -0.0029,
                    dLon = 0.0054,
                    hours = "7:30 AM - 10:00 PM",
                    phone = "+91 98301 55210",
                    photoPreset = CatalogPresetImages.PRESET_HOME_GROCERIES,
                    googleListed = false,
                    googleUrl = null,
                    googleRating = null,
                    googleCount = null
                ),
                ShopSeed(
                    id = "seed_shop_sharma_tools_${uid.take(8)}",
                    name = "Sharma Hardware & Electro Mart",
                    categoryId = "cat_hardware",
                    address = "9 Station Road, Main Market Lane",
                    dLat = 0.0068,
                    dLon = -0.0046,
                    hours = "9:00 AM - 8:30 PM",
                    phone = "+91 98302 66340",
                    photoPreset = CatalogPresetImages.PRESET_HARDWARE_TOOLS,
                    googleListed = false,
                    googleUrl = null,
                    googleRating = null,
                    googleCount = null
                )
            )

            val createdShopNames = mutableMapOf<String, String>()
            for (seed in shopSeeds) {
                val ref = db.collection("shops").document(seed.id)
                createdShopNames[seed.id] = seed.name
                val snap = ref.get().await()
                if (!snap.exists()) {
                    val payload = buildMap<String, Any> {
                        put("ownerId", uid)
                        put("ownerName", ownerDisplayName.ifBlank { "Local Merchant" }.take(80))
                        put("ownerPhone", seed.phone)
                        put("name", seed.name)
                        put("categoryId", seed.categoryId)
                        put("address", seed.address)
                        put("latitude", (baseLat + seed.dLat).coerceIn(-90.0, 90.0))
                        put("longitude", (baseLon + seed.dLon).coerceIn(-180.0, 180.0))
                        put("openingHours", seed.hours)
                        put("contactPhone", seed.phone)
                        put("photoUrl", seed.photoPreset)
                        put("verificationStatus", VerificationStatus.PENDING.name)
                        put("featured", false)
                        put("googleListed", seed.googleListed)
                        if (seed.googleListed && seed.googleUrl != null) put("googleMapsUrl", seed.googleUrl)
                        if (seed.googleListed && seed.googleRating != null) put("googleRating", seed.googleRating)
                        if (seed.googleListed && seed.googleCount != null) put("googleReviewCount", seed.googleCount)
                        put("findItAverageRating", 0.0)
                        put("findItReviewCount", 0L)
                        put("active", true)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    ref.set(payload).await()
                }
            }

            // 3. Seed products including exact matching models across two shops to showcase Price Comparison!
            data class ProductSeed(
                val id: String,
                val shopId: String,
                val categoryId: String,
                val name: String,
                val brand: String,
                val model: String,
                val aliases: List<String>,
                val desc: String,
                val price: Double,
                val qty: Long,
                val status: StockStatus,
                val image: String
            )

            val s1 = shopSeeds[0].id
            val s2 = shopSeeds[1].id
            val s3 = shopSeeds[2].id

            val productSeeds = listOf(
                ProductSeed(
                    "seed_prod_anker_pb_1_${uid.take(8)}", s1, "cat_electronics",
                    "Anker PowerCore 20000mAh PD Power Bank", "Anker", "A1287",
                    listOf("powerbank", "portable charger", "fast charger", "battery pack"),
                    "20,000mAh high-speed USB-C PD 20W portable power bank with dual output ports and trickle-charging mode.",
                    2499.0, 11L, StockStatus.AVAILABLE, CatalogPresetImages.PRESET_ELECTRONICS
                ),
                ProductSeed(
                    "seed_prod_anker_pb_2_${uid.take(8)}", s3, "cat_electronics",
                    "Anker PowerCore 20000mAh PD Power Bank", "Anker", "A1287",
                    listOf("powerbank", "portable charger", "battery bank"),
                    "Genuine sealed-box Anker A1287 20,000mAh fast charging power bank with 18-month brand warranty.",
                    2349.0, 3L, StockStatus.LOW_STOCK, CatalogPresetImages.PRESET_ELECTRONICS
                ),
                ProductSeed(
                    "seed_prod_earbuds_${uid.take(8)}", s1, "cat_electronics",
                    "OnePlus Nord Buds 3 ANC Earbuds", "OnePlus", "E512A",
                    listOf("earphones", "tws", "bluetooth earbuds", "headphones"),
                    "Active noise cancellation wireless earbuds with 12.4mm titanized drivers and 43 hours total playback.",
                    2199.0, 7L, StockStatus.AVAILABLE, CatalogPresetImages.PRESET_ELECTRONICS
                ),
                ProductSeed(
                    "seed_prod_usb_cable_${uid.take(8)}", s1, "cat_computers",
                    "Braided USB-C 60W Fast Charging Cable 2m", "UGREEN", "US286",
                    listOf("type c wire", "charger cable", "laptop cable"),
                    "Nylon braided 60W PD USB-C to USB-C data and fast charging cable compatible with laptops and smartphones.",
                    499.0, 18L, StockStatus.AVAILABLE, CatalogPresetImages.PRESET_ELECTRONICS
                ),
                ProductSeed(
                    "seed_prod_kettle_${uid.take(8)}", s2, "cat_home",
                    "Prestige Matte Electric Kettle 1.5L", "Prestige", "PKOSS-15",
                    listOf("water boiler", "tea kettle", "chai maker"),
                    "1500W stainless-steel concealed element kettle with auto shut-off and cool-touch handle.",
                    1195.0, 6L, StockStatus.AVAILABLE, CatalogPresetImages.PRESET_HOME_GROCERIES
                ),
                ProductSeed(
                    "seed_prod_coffee_${uid.take(8)}", s2, "cat_groceries",
                    "Arabica Medium Roast Ground Coffee 250g", "Blue Tokai", "BT-MR250",
                    listOf("filter coffee", "coffee powder", "roasted beans"),
                    "Freshly ground single-estate medium roast coffee with notes of dark chocolate and toasted almond.",
                    520.0, 14L, StockStatus.AVAILABLE, CatalogPresetImages.PRESET_HOME_GROCERIES
                ),
                ProductSeed(
                    "seed_prod_ghee_${uid.take(8)}", s2, "cat_groceries",
                    "Amul Pure Cow Ghee 500ml", "Amul", "AMUL-CG500",
                    listOf("ghee", "desi ghee", "cow ghee", "clarified butter"),
                    "Rich aromatic 100% pure cow ghee sourced fresh for everyday cooking and festive sweets.",
                    345.0, 16L, StockStatus.AVAILABLE, CatalogPresetImages.PRESET_HOME_GROCERIES
                ),
                ProductSeed(
                    "seed_prod_drill_${uid.take(8)}", s3, "cat_hardware",
                    "Bosch GSB 180-LI Cordless Impact Drill", "Bosch", "GSB180LI",
                    listOf("drill machine", "power drill", "screwdriver machine"),
                    "18V cordless impact drill driver with dual battery pack, carrying case, and changeable carbon brushes.",
                    6850.0, 2L, StockStatus.LOW_STOCK, CatalogPresetImages.PRESET_HARDWARE_TOOLS
                ),
                ProductSeed(
                    "seed_prod_precision_kit_${uid.take(8)}", s3, "cat_hardware",
                    "Mi 24-in-1 Precision Screwdriver Kit", "Xiaomi", "MJJXLSD002QW",
                    listOf("tool kit", "mobile repair kit", "mini screwdrivers"),
                    "Magnetic aluminum case with 24 S2 steel precision bits for electronics, laptops, watches, and eyewear.",
                    999.0, 9L, StockStatus.AVAILABLE, CatalogPresetImages.PRESET_HARDWARE_TOOLS
                )
            )

            var seededCount = 0
            for (p in productSeeds) {
                val ref = db.collection("products").document(p.id)
                val snap = ref.get().await()
                if (!snap.exists()) {
                    ref.set(
                        mapOf(
                            "shopId" to p.shopId,
                            "shopOwnerId" to uid,
                            "shopName" to (createdShopNames[p.shopId] ?: "Local Shop"),
                            "categoryId" to p.categoryId,
                            "name" to p.name,
                            "brand" to p.brand,
                            "modelNumber" to p.model,
                            "canonicalModelKey" to SearchAndGeoUtils.buildCanonicalModelKey(p.brand, p.model),
                            "alternativeNames" to p.aliases,
                            "description" to p.desc,
                            "price" to p.price,
                            "stockQuantity" to p.qty,
                            "stockStatus" to p.status.name,
                            "staleAfterHours" to 48L,
                            "imageUrls" to listOf(p.image),
                            "photoSource" to PhotoSource.CATALOG_APPROVED.name,
                            "popularityCount" to 12L,
                            "active" to true,
                            "stockConfirmedAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    seededCount++
                }
            }

            Result.success(seededCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "starter_seed")
            Result.failure(e)
        }
    }
}
