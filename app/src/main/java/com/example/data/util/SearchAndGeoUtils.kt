package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.model.Category
import com.example.data.model.DEFAULT_RETAIL_CATEGORIES
import com.example.data.model.Product
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object SearchAndGeoUtils {

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatDistance(distanceKm: Double): String {
        return if (distanceKm < 1.0) {
            val meters = (distanceKm * 1000).toInt().coerceAtLeast(10)
            "${meters}m away"
        } else {
            String.format(Locale.US, "%.1f km away", distanceKm)
        }
    }

    fun formatPrice(amount: Double): String {
        val format = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        return "₹${format.format(amount)}"
    }

    fun formatRelativeTime(timestamp: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
        val time = timestamp?.toDate()?.time ?: return "Just now"
        val diffSeconds = ((nowMillis - time) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 60L -> "Just now"
            diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
            diffSeconds < 86_400L -> "${diffSeconds / 3600L}h ago"
            else -> "${diffSeconds / 86_400L}d ago"
        }
    }

    /**
     * Generates a normalized exact-model key from brand and model number so Price Comparison
     * never mixes incompatible product models or specifications.
     */
    fun buildCanonicalModelKey(brand: String, modelNumber: String): String {
        val cleanBrand = brand.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
        val cleanModel = modelNumber.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
        return if (cleanBrand.isNotBlank() && cleanModel.isNotBlank()) {
            "${cleanBrand}_${cleanModel}"
        } else {
            ""
        }
    }

    /**
     * Typo-tolerant product relevance score across name, brand, modelNumber, category, and alternativeNames.
     * Returns 0 if no match; higher score = stronger match.
     */
    fun productSearchScore(
        product: Product,
        query: String,
        categoriesById: Map<String, Category>
    ): Int {
        val normalizedQuery = query.trim().lowercase(Locale.US)
        if (normalizedQuery.isEmpty()) return 100

        val categoryName = (
            categoriesById[product.categoryId]?.name
                ?: DEFAULT_RETAIL_CATEGORIES.firstOrNull { it.id == product.categoryId }?.name
                ?: ""
            ).lowercase(Locale.US)

        val haystacks = buildList {
            add(product.name.lowercase(Locale.US) to 60)
            add(product.brand.lowercase(Locale.US) to 45)
            add(product.modelNumber.lowercase(Locale.US) to 55)
            add(categoryName to 30)
            add(product.shopName.lowercase(Locale.US) to 30)
            add(product.description.lowercase(Locale.US) to 20)
            product.alternativeNames.forEach { add(it.lowercase(Locale.US) to 50) }
        }

        // Check compact spaceless match (e.g. "powerbank" <-> "Power Bank", "usbc" <-> "USB-C")
        val compactQuery = normalizedQuery.replace(Regex("[^a-z0-9]"), "")
        var compactBonus = 0
        if (compactQuery.length >= 3) {
            for ((field, weight) in haystacks) {
                if (field.isEmpty()) continue
                val compactField = field.replace(Regex("[^a-z0-9]"), "")
                if (compactField == compactQuery) {
                    compactBonus = maxOf(compactBonus, weight + 45)
                } else if (compactField.contains(compactQuery)) {
                    compactBonus = maxOf(compactBonus, weight + 20)
                }
            }
        }

        val queryTokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        var totalScore = 0
        var matchedTokens = 0
        var matchedMeaningfulToken = false

        for (token in queryTokens) {
            var bestTokenScore = 0
            for ((field, weight) in haystacks) {
                if (field.isEmpty()) continue
                when {
                    field == token -> bestTokenScore = maxOf(bestTokenScore, weight + 40)
                    field.startsWith(token) -> bestTokenScore = maxOf(bestTokenScore, weight + 25)
                    field.contains(token) -> bestTokenScore = maxOf(bestTokenScore, weight + 15)
                    token.length >= 4 -> {
                        val words = field.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
                        val maxDist = if (token.length >= 7) 2 else 1
                        val bestDist = words.minOfOrNull { levenshtein(token, it) } ?: Int.MAX_VALUE
                        if (bestDist <= maxDist) {
                            bestTokenScore = maxOf(bestTokenScore, (weight - bestDist * 10).coerceAtLeast(10))
                        }
                    }
                }
            }
            if (bestTokenScore > 0) {
                matchedTokens++
                if (token.length >= 3) matchedMeaningfulToken = true
                totalScore += bestTokenScore
            }
        }

        val allTokensMatched = queryTokens.isNotEmpty() && matchedTokens == queryTokens.size
        return when {
            allTokensMatched -> maxOf(totalScore + 40, compactBonus + 40)
            compactBonus > 0 -> compactBonus + totalScore
            queryTokens.size >= 2 && matchedTokens >= 1 && matchedMeaningfulToken ->
                ((totalScore * matchedTokens) / queryTokens.size).coerceAtLeast(15)
            else -> 0
        }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    /**
     * Compresses an image picked via the zero-permission Android Photo Picker into a compact
     * JPEG data URI (< 65 KB) suitable for fast Firestore storage within document limits.
     */
    suspend fun compressUriToDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = 480
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim * 2 || boundsOpts.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val ratio = min(
                maxDim.toFloat() / decoded.width.coerceAtLeast(1),
                maxDim.toFloat() / decoded.height.coerceAtLeast(1)
            ).coerceAtMost(1f)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            var quality = 76
            val out = ByteArrayOutputStream()
            do {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                quality -= 12
            } while (out.size() > 55_000 && quality >= 28)

            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$encoded"
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDataUriToBitmap(dataUri: String): Bitmap? {
        return try {
            val base64 = dataUri.substringAfter("base64,", "")
            if (base64.isBlank()) return null
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
