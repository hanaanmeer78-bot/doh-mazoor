package com.dohmazoor.app.location

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder
import java.util.Locale

data class NearbyPlaceCategory(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val emoji: String,
    val searchQuery: String,
    val description: String
)

/**
 * GPS-aware Google Maps nearby search launcher for live, real-time best-rated places
 * (restaurants, Wazwan, cafes, hotels, Srinagar artisan markets, pharmacies, etc.).
 *
 * Uses official Google Maps URLs / `geo:` intents so users always see live verified
 * ratings, reviews, open-now status, and turn-by-turn directions with zero hardcoded
 * or stale place data and zero exposed server API keys.
 */
object NearbyPlacesHelper {

    const val SRINAGAR_LAT = 34.0837
    const val SRINAGAR_LNG = 74.7973

    val categories: List<NearbyPlaceCategory> = listOf(
        NearbyPlaceCategory(
            id = "restaurants",
            titleEn = "Best Restaurants",
            titleHi = "बेस्ट रेस्टोरेंट",
            emoji = "🍽️",
            searchQuery = "best rated restaurants",
            description = "Top-rated family & local dining nearby with live Google reviews."
        ),
        NearbyPlaceCategory(
            id = "wazwan",
            titleEn = "Kashmiri Wazwan",
            titleHi = "कश्मीरी वाज़वान",
            emoji = "🥘",
            searchQuery = "best kashmiri wazwan restaurant",
            description = "Authentic Gushtaba, Rogan Josh, Rista & Yakhni spots."
        ),
        NearbyPlaceCategory(
            id = "cafes",
            titleEn = "Cafes & Kahwa",
            titleHi = "कैफे और कहवा",
            emoji = "☕",
            searchQuery = "top rated cafe kahwa",
            description = "Cozy coffee shops, Kahwa lounges & Nun Chai spots."
        ),
        NearbyPlaceCategory(
            id = "hotels",
            titleEn = "Hotels & Houseboats",
            titleHi = "होटल / हाउसबोट",
            emoji = "🏨",
            searchQuery = "best rated hotels houseboats",
            description = "Highly rated stays, resorts & Dal Lake houseboats."
        ),
        NearbyPlaceCategory(
            id = "bakeries",
            titleEn = "Bakeries & Kandur",
            titleHi = "बेकरी और मिठाई",
            emoji = "🥐",
            searchQuery = "best bakery sweets",
            description = "Fresh local bakeries, Kashmiri breads & desserts."
        ),
        NearbyPlaceCategory(
            id = "artisans",
            titleEn = "Artisan & Craft Markets",
            titleHi = "कारीगर / हस्तशिल्प बाज़ार",
            emoji = "🧶",
            searchQuery = "best rated kashmiri handicrafts artisan market",
            description = "Pashmina, carpets, walnut wood, papier-mâché & copperware."
        ),
        NearbyPlaceCategory(
            id = "clinics",
            titleEn = "Clinics & Pharmacies",
            titleHi = "क्लिनिक / मेडिकल स्टोर",
            emoji = "💊",
            searchQuery = "best rated clinic pharmacy open now",
            description = "Nearby doctors, medical stores & diagnostic labs."
        ),
        NearbyPlaceCategory(
            id = "hardware",
            titleEn = "Hardware & Tools",
            titleHi = "हार्डवेयर / सामान",
            emoji = "🔩",
            searchQuery = "hardware electrical plumbing store",
            description = "Building supplies, paint, wiring & plumbing parts."
        ),
        NearbyPlaceCategory(
            id = "fuel",
            titleEn = "Fuel & Auto Repair",
            titleHi = "पेट्रोल / ऑटो रिपेयर",
            emoji = "⛽",
            searchQuery = "petrol pump car mechanic",
            description = "Petrol pumps, puncture repair & vehicle workshops."
        ),
        NearbyPlaceCategory(
            id = "atm",
            titleEn = "ATMs & Banks",
            titleHi = "एटीएम / बैंक",
            emoji = "🏧",
            searchQuery = "ATM bank",
            description = "Closest cash ATMs and bank branches."
        )
    )

    fun buildMapsWebUrl(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null,
        defaultCity: String = "Srinagar"
    ): String {
        val cleanQuery = query.trim().ifBlank { "best rated restaurants" }
        val fullQuery = if (latitude != null && longitude != null) {
            "$cleanQuery near ${formatCoord(latitude)},${formatCoord(longitude)}"
        } else if (cleanQuery.contains("near me", ignoreCase = true) ||
            cleanQuery.contains(defaultCity, ignoreCase = true)
        ) {
            cleanQuery
        } else {
            "$cleanQuery near me"
        }
        val encoded = URLEncoder.encode(fullQuery, "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun buildGeoUriString(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): String {
        val cleanQuery = query.trim().ifBlank { "best rated restaurants" }
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        return if (latitude != null && longitude != null) {
            "geo:${formatCoord(latitude)},${formatCoord(longitude)}?q=$encoded"
        } else {
            "geo:0,0?q=$encoded"
        }
    }

    fun openNearbyInMaps(
        context: Context,
        query: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Boolean {
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGeoUriString(query, latitude, longitude))).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (runCatching { context.startActivity(geoIntent) }.isSuccess) return true

        val genericGeo = Intent(Intent.ACTION_VIEW, Uri.parse(buildGeoUriString(query, latitude, longitude)))
        if (runCatching { context.startActivity(genericGeo) }.isSuccess) return true

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildMapsWebUrl(query, latitude, longitude)))
        return runCatching { context.startActivity(webIntent) }.isSuccess
    }

    private fun formatCoord(value: Double): String = String.format(Locale.US, "%.5f", value)
}
