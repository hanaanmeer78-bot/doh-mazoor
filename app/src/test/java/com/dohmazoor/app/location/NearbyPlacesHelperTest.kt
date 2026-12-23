package com.dohmazoor.app.location

import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyPlacesHelperTest {

    @Test
    fun buildsValidMapsAndGeoUris() {
        val geo = NearbyPlacesHelper.buildGeoUriString("best rated restaurants", 34.0837, 74.7973)
        assertTrue(geo.startsWith("geo:34.08370,74.79730?q="))

        val webGps = NearbyPlacesHelper.buildMapsWebUrl("best kashmiri wazwan restaurant", 34.0837, 74.7973)
        assertTrue(webGps.startsWith("https://www.google.com/maps/search/?api=1&query="))
        assertTrue(webGps.contains("34.08370"))

        val webFallback = NearbyPlacesHelper.buildMapsWebUrl("top rated cafe")
        assertTrue(webFallback.contains("near+me"))
    }
}
