package com.kaushaliq.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaushaliq.app.R
import com.kaushaliq.app.data.WorkerRepository
import com.kaushaliq.app.model.Trade
import com.kaushaliq.app.ui.screens.CreateProfileScreen
import com.kaushaliq.app.ui.screens.DiscoverScreen
import com.kaushaliq.app.ui.screens.HelpDialog
import com.kaushaliq.app.ui.screens.InsightsScreen
import com.kaushaliq.app.ui.screens.SavedScreen
import com.kaushaliq.app.ui.screens.WorkerDetailDialog

private enum class AppTab(val labelEn: String, val labelHi: String, val icon: ImageVector) {
    DISCOVER("Match", "खोजें", Icons.Rounded.Search),
    CREATE("Create", "बनाएँ", Icons.Rounded.AutoAwesome),
    INSIGHTS("IQ Stats", "आँकड़े", Icons.Rounded.Insights),
    SAVED("Saved", "सेव किए", Icons.Rounded.Bookmark)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaushalIqApp(repository: WorkerRepository) {
    val state by repository.state.collectAsState()
    var activeTab by remember { mutableStateOf(AppTab.DISCOVER) }
    var hindiLabels by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTrade by remember { mutableStateOf<Trade?>(null) }
    var openWorkerId by remember { mutableStateOf<String?>(null) }
    var showHelp by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.doh_mazoor_logo),
                            contentDescription = "DOH MAZOOR Logo",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                        Text(
                            text = "DOH MAZOOR",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { hindiLabels = !hindiLabels }) {
                        Text(if (hindiLabels) "EN" else "हिन्दी", fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showHelp = true }) {
                        Text("Help", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.labelEn) },
                        label = { Text(if (hindiLabels) tab.labelHi else tab.labelEn) }
                    )
                }
            }
        }
    ) { innerPadding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(innerPadding)) {
            when (activeTab) {
                AppTab.DISCOVER -> DiscoverScreen(
                    workers = state.workers,
                    savedIds = state.savedIds,
                    query = searchQuery,
                    selectedTrade = selectedTrade,
                    hindiLabels = hindiLabels,
                    onQueryChange = { searchQuery = it },
                    onTradeChange = { selectedTrade = it },
                    onToggleSave = { repository.toggleSaved(it) },
                    onOpenWorker = { openWorkerId = it.id },
                    onGoCreate = { activeTab = AppTab.CREATE }
                )

                AppTab.CREATE -> CreateProfileScreen(
                    hindiLabels = hindiLabels,
                    onCreateProfile = { newWorker ->
                        repository.addWorker(newWorker)
                        openWorkerId = newWorker.id
                        activeTab = AppTab.DISCOVER
                    }
                )

                AppTab.INSIGHTS -> InsightsScreen(workers = state.workers)

                AppTab.SAVED -> SavedScreen(
                    workers = state.workers,
                    savedIds = state.savedIds,
                    bookings = state.bookings,
                    onOpenWorker = { openWorkerId = it.id },
                    onDeleteWorker = { repository.deleteWorker(it) }
                )
            }
        }
    }

    val openWorker = state.workers.firstOrNull { it.id == openWorkerId }
    if (openWorker != null) {
        WorkerDetailDialog(
            worker = openWorker,
            onDismiss = { openWorkerId = null },
            onBook = { booking ->
                repository.addBooking(booking)
                activeTab = AppTab.SAVED
            },
            onAddReview = { review ->
                repository.addReview(openWorker.id, review)
            }
        )
    }

    if (showHelp) {
        HelpDialog(
            onDismiss = { showHelp = false },
            onCreateProfile = { activeTab = AppTab.CREATE }
        )
    }
}
