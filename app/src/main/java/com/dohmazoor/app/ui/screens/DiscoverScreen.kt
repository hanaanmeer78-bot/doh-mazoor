package com.dohmazoor.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.intelligence.KaushalIqEngine
import com.dohmazoor.app.media.LocalPlayClick
import com.dohmazoor.app.media.VoiceInputHelper
import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.WorkerProfile
import com.dohmazoor.app.ui.components.WorkerMatchCard

@Composable
fun DiscoverScreen(
    workers: List<WorkerProfile>,
    savedIds: Set<String>,
    query: String,
    selectedTrade: Trade?,
    hindiLabels: Boolean,
    onQueryChange: (String) -> Unit,
    onTradeChange: (Trade?) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenWorker: (WorkerProfile) -> Unit,
    onGoCreate: () -> Unit,
    isSignedIn: Boolean = true,
    onRequireSignIn: () -> Unit = {},
    onShareApp: () -> Unit = {},
    onOpenRepairRequest: () -> Unit = {}
) {
    val playClick = LocalPlayClick.current
    var repairOnly by remember { mutableStateOf(false) }
    val ranked = remember(query, workers, selectedTrade, repairOnly) {
        val base = if (repairOnly) workers.filter { it.acceptsRepair } else workers
        KaushalIqEngine.rankWorkers(query, base, selectedTrade)
    }
    var voiceError by remember { mutableStateOf("") }
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            VoiceInputHelper.extractTopTranscript(result.data)?.let {
                onQueryChange(it)
                voiceError = ""
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isSignedIn) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (hindiLabels) "आप गेस्ट मोड में हैं"
                                else "You're browsing as Guest",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (hindiLabels) "लाइव कारीगर, बुकिंग और सेव के लिए Google से साइन इन करें।"
                                else "Sign in with Google to view live workers, save helpers & book directly.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = { playClick(); onRequireSignIn() },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (hindiLabels) "साइन इन" else "Sign In",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x26F59E0B))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (hindiLabels) "🔧 मरम्मत बुकिंग अनुरोध" else "🔧 Need a Repair?",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color(0xFF92400E)
                        )
                        Text(
                            text = if (hindiLabels) "कारीगर को सीधा अप्रूवल मैसेज भेजें — बुकिंग राशि ओनर UPI पर।"
                            else "Book shawls, wiring, plumbing, wood or auto repair with direct approval.",
                            fontSize = 11.sp,
                            color = Color(0xFF92400E).copy(alpha = 0.88f)
                        )
                    }
                    Button(
                        onClick = { playClick(); onOpenRepairRequest() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (hindiLabels) "मरम्मत बुक" else "Request",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { onQueryChange(it); voiceError = "" },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            if (hindiLabels) "पूछें: \"राजमिस्त्री\", \"शिक्षक\", \"मरम्मत\" या \"ड्राइवर\""
                            else "Ask IQ: \"mason\", \"teacher\", \"repair\", \"lab tech\"",
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    },
                    trailingIcon = {
                        Row {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { playClick(); onQueryChange("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                                }
                            }
                            IconButton(
                                onClick = {
                                    playClick()
                                    val intent = VoiceInputHelper.buildSpeechIntent(
                                        hindiPreferred = hindiLabels,
                                        promptText = if (hindiLabels) "कारीगर का नाम या काम बोलें"
                                        else "Speak trade or budget (e.g. mason under 900)"
                                    )
                                    val ok = runCatching { speechLauncher.launch(intent) }.isSuccess
                                    voiceError = if (ok) "" else "Voice input is not available on this device."
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = "Voice search",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                )
                if (voiceError.isNotBlank()) {
                    Text(voiceError, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTrade == null && !repairOnly,
                    onClick = { onTradeChange(null); repairOnly = false },
                    label = { Text(if (hindiLabels) "सभी" else "All") }
                )
                FilterChip(
                    selected = repairOnly,
                    onClick = { playClick(); repairOnly = !repairOnly },
                    label = { Text(if (hindiLabels) "🔧 मरम्मत" else "🔧 Repair") }
                )
                Trade.entries.forEach { trade ->
                    val label = when {
                        trade == Trade.OTHER && hindiLabels -> "${trade.emoji} अन्य / कस्टम"
                        trade == Trade.OTHER -> "${trade.emoji} Other / Custom"
                        hindiLabels -> "${trade.emoji} ${trade.hindiName}"
                        else -> "${trade.emoji} ${trade.displayName}"
                    }
                    FilterChip(
                        selected = selectedTrade == trade,
                        onClick = { onTradeChange(if (selectedTrade == trade) null else trade) },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF4F46E5), Color(0xFF0891B2)))
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hindiLabels) "किसी कारीगर को जानते हैं?" else "Know a skilled worker without an app?",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (hindiLabels) "30 सेकंड में प्रोफ़ाइल बनाएँ — IQ बायो और सही रेट सेट करेगा।"
                            else "Build their profile in 30s — IQ writes the bio & checks fair pay.",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = onGoCreate,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF4338CA)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (hindiLabels) "मदद करें" else "Help",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (query.isNotBlank()) "IQ Smart Match (${ranked.size})" else "Top local profiles (${ranked.size})",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (query.isNotBlank()) "AI Ranked" else "Offline Ready",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (ranked.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🛠️", fontSize = 32.sp)
                        Text(
                            text = if (hindiLabels) "अभी कोई कारीगर प्रोफ़ाइल नहीं है"
                            else "No worker profiles yet",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (hindiLabels) "पहली राजमिस्त्री, नाई या प्लंबर प्रोफ़ाइल अभी बनाएँ!"
                            else "Create the first real profile for a mason, barber, plumber, or tailor.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onGoCreate, shape = RoundedCornerShape(12.dp)) {
                            Text(
                                text = if (hindiLabels) "+ पहली प्रोफ़ाइल बनाएँ" else "+ Create First Profile",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            items(ranked, key = { it.worker.id }) { match ->
                WorkerMatchCard(
                    match = match,
                    isSaved = match.worker.id in savedIds,
                    hindiLabels = hindiLabels,
                    onToggleSave = { onToggleSave(match.worker.id) },
                    onClick = { onOpenWorker(match.worker) }
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF065F46))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (hindiLabels) "DOH MAZOOR दोस्तों के साथ शेयर करें"
                            else "Invite neighbors & workers",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (hindiLabels) "WhatsApp पर भेजें ताकि ज़्यादा कारीगर जुड़ सकें।"
                            else "Share on WhatsApp so more local workers get discovered.",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = { playClick(); onShareApp() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF065F46)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (hindiLabels) "शेयर करें" else "WhatsApp",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
