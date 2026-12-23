package com.dohmazoor.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.dohmazoor.app.location.NearbyPlaceCategory
import com.dohmazoor.app.location.NearbyPlacesHelper
import com.dohmazoor.app.media.LocalPlayClick
import java.util.Locale

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
    return providers
        .mapNotNull { provider -> runCatching { lm.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull { it.time }
}

@Composable
fun NearbyPlacesSection(hindiLabels: Boolean) {
    val context = LocalContext.current
    val playClick = LocalPlayClick.current

    var customQuery by remember { mutableStateOf("") }
    var latLng by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var locationStatus by remember {
        mutableStateOf("Using live Google Maps search (tap GPS for exact nearby coordinates).")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = readLastKnownLocation(context)
            if (loc != null) {
                latLng = loc.latitude to loc.longitude
                locationStatus = "GPS locked: ${
                    String.format(Locale.US, "%.4f", loc.latitude)
                }, ${
                    String.format(Locale.US, "%.4f", loc.longitude)
                }"
            } else {
                latLng = NearbyPlacesHelper.SRINAGAR_LAT to NearbyPlacesHelper.SRINAGAR_LNG
                locationStatus = "No cached GPS fix yet — defaulting near Srinagar center."
            }
        } else {
            locationStatus = "Location permission skipped — Maps will use your current area."
        }
    }

    fun requestGps() {
        playClick()
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            val loc = readLastKnownLocation(context)
            if (loc != null) {
                latLng = loc.latitude to loc.longitude
                locationStatus = "GPS locked: ${
                    String.format(Locale.US, "%.4f", loc.latitude)
                }, ${
                    String.format(Locale.US, "%.4f", loc.longitude)
                }"
            } else {
                latLng = NearbyPlacesHelper.SRINAGAR_LAT to NearbyPlacesHelper.SRINAGAR_LNG
                locationStatus = "No cached GPS fix yet — defaulting near Srinagar center."
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (hindiLabels) "नज़दीकी बेस्ट-रेटेड जगहें (लाइव मैप्स)"
                        else "Best-Rated Places Near You",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = locationStatus,
                        fontSize = 11.sp,
                        color = if (latLng != null) Color(0xFF059669)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { requestGps() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (hindiLabels) "मेरा GPS" else "Use My GPS", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                playClick()
                                latLng = NearbyPlacesHelper.SRINAGAR_LAT to NearbyPlacesHelper.SRINAGAR_LNG
                                locationStatus = "Focused on Srinagar center (34.0837, 74.7973)"
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Srinagar", fontSize = 12.sp)
                        }
                    }
                    OutlinedTextField(
                        value = customQuery,
                        onValueChange = { customQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        placeholder = {
                            Text(
                                if (hindiLabels) "जैसे: Wazwan restaurant, bakery, hardware..."
                                else "Search: Wazwan, cafe, pharmacy, electrician shop...",
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }
                    )
                    Button(
                        onClick = {
                            playClick()
                            NearbyPlacesHelper.openNearbyInMaps(
                                context = context,
                                query = customQuery.ifBlank { "best rated restaurants" },
                                latitude = latLng?.first,
                                longitude = latLng?.second
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Find Best-Rated Nearby in Google Maps", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        items(NearbyPlacesHelper.categories, key = { it.id }) { cat ->
            NearbyCategoryCard(
                category = cat,
                hindiLabels = hindiLabels,
                onClick = {
                    playClick()
                    NearbyPlacesHelper.openNearbyInMaps(
                        context = context,
                        query = cat.searchQuery,
                        latitude = latLng?.first,
                        longitude = latLng?.second
                    )
                }
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Live Google ratings, reviews, open-now status, photos & directions open directly in Google Maps — zero stale/fake ratings and zero API key exposure inside the app.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun NearbyCategoryCard(
    category: NearbyPlaceCategory,
    hindiLabels: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(category.emoji, fontSize = 22.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hindiLabels) category.titleHi else category.titleEn,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = category.description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Rounded.OpenInNew,
                contentDescription = "Open in Maps",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
