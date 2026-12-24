package com.dohmazoor.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.intelligence.KaushalIqEngine
import com.dohmazoor.app.media.ImageUtils
import com.dohmazoor.app.media.LocalPlayClick
import com.dohmazoor.app.media.VoiceInputHelper
import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.WorkerProfile
import com.dohmazoor.app.ui.components.IqScoreRing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val magicSamples = listOf(
    "Pashmina" to "Fayaz Ahmad, pashmina sozni artisan in Nowshera Srinagar, 15 yrs exp, ₹1200/job, Kashmiri Urdu, hand embroidery shawl repair, 9419012345",
    "Mason" to "Ramesh Kumar, rajmistri mason in Srinagar, 12 years exp, ₹900/day, Kashmiri Hindi, marble tile & plaster expert, 9829012345",
    "Teacher" to "Sana Mir, home tutor teacher in Srinagar, 6 yrs exp, ₹600/session, English Urdu Kashmiri, maths science exam prep, 9419022334",
    "Cyber Sec" to "Aamir Khan, cyber security specialist in Bengaluru, 5 yrs exp, ₹2000/job, English Hindi, network security pentest firewall, 9880011223",
    "Lab Tech" to "Rohit Verma, lab technician in Jammu, 4 yrs exp, ₹700/visit, Hindi English, blood test sample collection pathology, 9419055667"
)

private val customTradeSuggestions = listOf(
    "Driver", "Chef", "Nurse", "AC Technician", "Photographer",
    "Security Guard", "Beautician", "Accountant", "Graphic Designer", "Welder"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateProfileScreen(
    hindiLabels: Boolean,
    isSignedIn: Boolean = false,
    defaultHelperName: String = "Community Helper",
    onRequireSignIn: () -> Unit = {},
    onBulkImport: (List<WorkerProfile>) -> Int = { 0 },
    onCreateProfile: (WorkerProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playClick = LocalPlayClick.current

    if (!isSignedIn) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Sign-in required",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = if (hindiLabels) "प्रोफ़ाइल बनाने के लिए लॉगिन ज़रूरी है"
                        else "Sign In Required to Post",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (hindiLabels) "बिना Google लॉगिन के कोई भी प्रोफ़ाइल या पोस्ट नहीं जोड़ सकता ताकि स्पैम रुके और बुकिंग SMS सही यूज़र को जाए।"
                        else "To prevent fake listings and deliver real booking alerts, please sign in with Google before adding a worker profile, posting, or importing Srinagar artisans.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { playClick(); onRequireSignIn() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (hindiLabels) "Google से साइन इन करें" else "Sign In with Google",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        return
    }

    var rawInput by remember { mutableStateOf("") }
    var parsedSummary by remember { mutableStateOf("") }
    var bulkText by remember { mutableStateOf("") }
    var bulkStatus by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var trade by remember { mutableStateOf(Trade.MASON) }
    var customTradeText by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsappPhone by remember { mutableStateOf("") }
    var approvalChannel by remember { mutableStateOf("WhatsApp") }
    var craftCategory by remember { mutableStateOf("") }
    var yearsExpText by remember { mutableStateOf("5") }
    var rateText by remember { mutableStateOf(trade.baseRate.toString()) }
    var skillsText by remember { mutableStateOf("") }
    var selectedLanguages by remember { mutableStateOf(setOf("Kashmiri", "Urdu", "Hindi")) }
    var serviceModes by remember { mutableStateOf(setOf("Home Visit")) }
    var workingDays by remember { mutableStateOf(setOf("Mon–Sat")) }
    var workingHours by remember { mutableStateOf("9 AM – 6 PM") }
    var serviceRadius by remember { mutableStateOf("Within 5 km") }
    var availableNow by remember { mutableStateOf(true) }
    var acceptsRepair by remember { mutableStateOf(true) }
    var repairTypes by remember { mutableStateOf(setOf<String>()) }
    var ownTools by remember { mutableStateOf(true) }
    var offersWarranty by remember { mutableStateOf(false) }
    var freeEstimate by remember { mutableStateOf(false) }
    var bio by remember { mutableStateOf("") }
    var helpingOther by remember { mutableStateOf(true) }
    var helperName by remember(defaultHelperName) { mutableStateOf(defaultHelperName) }
    var photoBase64 by remember { mutableStateOf("") }
    var photoBusy by remember { mutableStateOf(false) }
    var photoNote by remember { mutableStateOf("") }
    var voiceNote by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    val previewBitmap = remember(photoBase64) {
        ImageUtils.decodePhotoBitmap(photoBase64)
    }

    val yearsExp = yearsExpText.toIntOrNull()?.coerceIn(0, 50) ?: 5
    val rate = rateText.toIntOrNull()?.coerceAtLeast(50) ?: trade.baseRate
    val skills = skillsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    val activeLanguages = selectedLanguages.toList().ifEmpty { listOf("Hindi", "English") }
    val iqResult = KaushalIqEngine.computeProfileIq(
        name = name,
        trade = trade,
        city = city,
        yearsExp = yearsExp,
        rate = rate,
        phone = phone,
        languages = activeLanguages,
        skills = skills,
        bio = bio,
        hasHelperOrVerified = helpingOther,
        customTrade = if (trade == Trade.OTHER) customTradeText.trim() else ""
    )
    val rateAssess = KaushalIqEngine.assessRate(trade, yearsExp, rate)

    fun toggleSkillChip(skill: String) {
        val current = skillsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        val existingIdx = current.indexOfFirst { it.equals(skill, ignoreCase = true) }
        if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(skill)
        skillsText = current.joinToString(", ")
    }

    fun applyMagic(text: String) {
        if (text.isBlank()) return
        val parsed = KaushalIqEngine.parseNaturalProfileInput(text)
        name = parsed.name
        trade = parsed.trade
        customTradeText = parsed.customTrade
        city = parsed.city
        phone = parsed.phone
        if (whatsappPhone.isBlank()) whatsappPhone = parsed.phone
        yearsExpText = parsed.yearsExp.toString()
        rateText = parsed.rate.toString()
        skillsText = parsed.skills.joinToString(", ")
        if (parsed.languages.isNotEmpty()) selectedLanguages = parsed.languages.toSet()
        bio = parsed.bio
        parsedSummary = parsed.summaryNote
        errorText = ""
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        photoBusy = true
        photoNote = ""
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                ImageUtils.encodeCompressedPhoto(context, uri)
            }
            photoBusy = false
            if (encoded != null) {
                photoBase64 = encoded
                photoNote = "Compressed (~${ImageUtils.approximateKb(encoded)} KB) — ready to sync"
            } else {
                photoNote = "Could not compress this image. Please try another photo."
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = VoiceInputHelper.extractTopTranscript(result.data)
            if (!spoken.isNullOrBlank()) {
                rawInput = spoken
                applyMagic(spoken)
                voiceNote = "Heard: \"$spoken\""
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hindiLabels) "स्मार्ट कारीगर प्रोफ़ाइल निर्माता" else "Smart Artisan Profile Builder",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (hindiLabels) "बोलें, लिखें या नीचे के विकल्प चुनें — मरम्मत, समय, भाषा और डायरेक्ट अप्रूवल जोड़ें।"
                        else "Speak, type, or customize craft, repair options, schedule, languages & direct approval.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IqScoreRing(score = iqResult.score, size = 46.dp)
            }
        }

        // Magic Auto-Fill + Voice-to-Text Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "✨ Magic AI Auto-Fill (Voice / Text · EN & हिन्दी)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = { rawInput = it; voiceNote = "" },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        placeholder = {
                            Text("e.g. Ramesh, rajmistri in Jaipur, 12 yrs exp, ₹900/day, tile plaster, 9829012345", fontSize = 12.sp)
                        }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        magicSamples.forEach { (label, sample) ->
                            AssistChip(
                                onClick = {
                                    playClick()
                                    rawInput = sample
                                    applyMagic(sample)
                                    voiceNote = ""
                                },
                                label = { Text("Try $label", fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                playClick()
                                val intent = VoiceInputHelper.buildSpeechIntent(
                                    hindiPreferred = hindiLabels,
                                    promptText = if (hindiLabels) "नाम, काम, शहर, अनुभव और फोन नंबर बोलें"
                                    else "Speak name, trade, city, experience, rate & phone"
                                )
                                val ok = runCatching { speechLauncher.launch(intent) }.isSuccess
                                if (!ok) {
                                    voiceNote = "Voice input is not available on this device."
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (hindiLabels) "बोलें" else "Speak", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { playClick(); applyMagic(rawInput) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Auto-Build Profile", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (voiceNote.isNotBlank()) {
                        Text(
                            text = voiceNote,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (parsedSummary.isNotBlank()) {
                        Text(
                            text = "✔ $parsedSummary",
                            fontSize = 12.sp,
                            color = Color(0xFF059669),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // AI Bulk Auto-Add Srinagar Artisan Contacts Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hindiLabels) "🧶 AI बल्क श्रीनगर कारीगर जोड़ें"
                        else "🧶 AI Bulk Add Srinagar Artisans",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD97706)
                    )
                    Text(
                        text = if (hindiLabels) "व्हाट्सऐप लिस्ट या नाम + काम + फोन नंबर एक साथ पेस्ट करें — AI हर लाइन से प्रोफ़ाइल बना देगा।"
                        else "Paste one or more lines with artisan name, craft (Pashmina, carpet, walnut wood, papier-mâché, copperware, mason, etc.) & phone number — AI creates & syncs profiles automatically.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = bulkText,
                        onValueChange = { bulkText = it; bulkStatus = "" },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        placeholder = {
                            Text(
                                "Example (1 per line):\nAli Mohd, Carpet Weaver Nowshera, 15 yrs, 9419011111\nBilal Dar, Walnut Wood Carving Srinagar, 9906022222",
                                fontSize = 11.sp
                            )
                        }
                    )
                    Button(
                        onClick = {
                            playClick()
                            val parsedList = KaushalIqEngine.parseBulkArtisanContacts(
                                rawText = bulkText,
                                defaultCity = "Srinagar",
                                helpedBy = helperName.trim().ifBlank { defaultHelperName }
                            )
                            if (parsedList.isEmpty()) {
                                bulkStatus = "No valid phone numbers found. Include a 10-digit mobile or 0194 landline per line."
                            } else {
                                val added = onBulkImport(parsedList)
                                bulkStatus = if (added > 0) {
                                    "✔ AI added $added Srinagar artisan profile(s) to Cloud Firestore!"
                                } else {
                                    "All ${parsedList.size} parsed contact(s) are already in your directory (duplicates skipped)."
                                }
                                if (added > 0) bulkText = ""
                            }
                        },
                        enabled = bulkText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("AI Auto-Add All Artisans", fontWeight = FontWeight.Bold)
                    }
                    if (bulkStatus.isNotBlank()) {
                        Text(
                            text = bulkStatus,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (bulkStatus.startsWith("✔")) Color(0xFF059669)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Compressed Worker Photo Picker Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val accent = Color(trade.accentHex)
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            photoBusy -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            previewBitmap != null -> Image(
                                bitmap = previewBitmap,
                                contentDescription = "Worker photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            else -> Text(trade.emoji, fontSize = 26.sp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (hindiLabels) "कारीगर की फ़ोटो (वैकल्पिक)" else "Artisan / Worker Photo (optional)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = photoNote.ifBlank { "Auto-compressed for fast cloud sync & offline view." },
                            fontSize = 11.sp,
                            color = if (photoBase64.isNotBlank()) Color(0xFF059669)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    playClick()
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !photoBusy,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (photoBase64.isBlank()) "Add Photo" else "Change",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (photoBase64.isNotBlank()) {
                                TextButton(onClick = { playClick(); photoBase64 = ""; photoNote = "" }) {
                                    Text("Remove", fontSize = 12.sp, color = Color(0xFFE11D48))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Helper switch
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("🤝 Creating profile for someone else", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Adds Community Helper trust badge",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = helpingOther, onCheckedChange = { playClick(); helpingOther = it })
                    }
                    if (helpingOther) {
                        OutlinedTextField(
                            value = helperName,
                            onValueChange = { helperName = it },
                            label = { Text("Your Name (Helper Credit)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }
        }

        // Identity, Trade & Craft Category Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Artisan Identity & Craft",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorText = "" },
                        label = { Text("Full Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text("Primary Trade / Skill", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Trade.entries.forEach { t ->
                            val chipText = when {
                                t == Trade.OTHER && hindiLabels -> "${t.emoji} अन्य / कस्टम"
                                t == Trade.OTHER -> "${t.emoji} Other / Custom"
                                hindiLabels -> "${t.emoji} ${t.hindiName}"
                                else -> "${t.emoji} ${t.displayName}"
                            }
                            FilterChip(
                                selected = trade == t,
                                onClick = {
                                    playClick()
                                    trade = t
                                    errorText = ""
                                    rateText = KaushalIqEngine.estimateFairRate(t, yearsExp).ideal.toString()
                                },
                                label = { Text(chipText, fontSize = 12.sp) }
                            )
                        }
                    }

                    if (trade == Trade.OTHER) {
                        OutlinedTextField(
                            value = customTradeText,
                            onValueChange = {
                                customTradeText = it.take(60)
                                errorText = ""
                            },
                            label = {
                                Text(
                                    if (hindiLabels) "अपना काम / पेशा लिखें *"
                                    else "Custom Trade / Profession *"
                                )
                            },
                            placeholder = {
                                Text("e.g. Driver, Chef, Nurse, AC Technician", fontSize = 12.sp)
                            },
                            supportingText = {
                                Text("Type any skill or profession not listed above (${customTradeText.length}/60)")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            customTradeSuggestions.forEach { suggestion ->
                                AssistChip(
                                    onClick = {
                                        playClick()
                                        customTradeText = suggestion
                                        errorText = ""
                                    },
                                    label = { Text(suggestion, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    Text("Artisan / Craft Category (Optional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KaushalIqEngine.craftCategories.forEach { cat ->
                            FilterChip(
                                selected = craftCategory == cat,
                                onClick = {
                                    playClick()
                                    craftCategory = if (craftCategory == cat) "" else cat
                                },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it; errorText = "" },
                        label = { Text("City *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KaushalIqEngine.quickCities.forEach { c ->
                            AssistChip(
                                onClick = { playClick(); city = c; errorText = "" },
                                label = { Text(c, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text("Area / Locality / Mohalla") },
                        placeholder = { Text("e.g. Nowshera, Lal Chowk, Rajbagh", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KaushalIqEngine.kashmirAreas.forEach { a ->
                            FilterChip(
                                selected = area.equals(a, ignoreCase = true),
                                onClick = {
                                    playClick()
                                    area = if (area.equals(a, ignoreCase = true)) "" else a
                                    if (city.isBlank()) city = "Srinagar"
                                },
                                label = { Text(a, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // Direct Contact & Booking Approval Channel Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Direct Contact & Approval Channel",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = whatsappPhone,
                            onValueChange = { whatsappPhone = it },
                            label = { Text("WhatsApp Number (for approval msg)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                        )
                        OutlinedButton(
                            onClick = { playClick(); whatsappPhone = phone },
                            enabled = phone.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text("Same", fontSize = 11.sp)
                        }
                    }
                    Text("Send Booking Approval Request Via", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KaushalIqEngine.approvalChannelOptions.forEach { ch ->
                            FilterChip(
                                selected = approvalChannel == ch,
                                onClick = { playClick(); approvalChannel = ch },
                                label = {
                                    Text(
                                        when (ch) {
                                            "WhatsApp" -> "💬 WhatsApp"
                                            "SMS" -> "📩 SMS"
                                            else -> "📞 Call"
                                        },
                                        fontSize = 12.sp
                                    )
                                }
                            )
                        }
                    }
                    Text(
                        text = "When a customer books this artisan, a direct approval message goes to them via $approvalChannel, and the booking amount goes to DOH MAZOOR owner UPI.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Experience & Pricing Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3. Experience & Fair Pricing",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yearsExpText,
                            onValueChange = { yearsExpText = it.filter(Char::isDigit) },
                            label = { Text("Exp (yrs)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { rateText = it.filter(Char::isDigit) },
                            label = { Text("Rate (₹/${trade.unit})") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Text("Quick Experience", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1" to "1y Beginner", "3" to "3y Skilled", "5" to "5y Pro", "10" to "10y Expert", "15" to "15y Master", "20" to "20y+ Ustad").forEach { (v, lbl) ->
                            FilterChip(
                                selected = yearsExpText == v,
                                onClick = { playClick(); yearsExpText = v },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "● ${rateAssess.label}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (rateAssess.isFair) Color(0xFF059669)
                                else if (rateAssess.isUnderpriced) Color(0xFFD97706)
                                else Color(0xFF7C3AED)
                            )
                            Text(
                                text = "Fair: ₹${rateAssess.benchmark.min}–₹${rateAssess.benchmark.max}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = { playClick(); rateText = rateAssess.benchmark.min.toString() },
                            label = { Text("Min ₹${rateAssess.benchmark.min}", fontSize = 11.sp) }
                        )
                        AssistChip(
                            onClick = { playClick(); rateText = rateAssess.benchmark.ideal.toString() },
                            label = { Text("Ideal ₹${rateAssess.benchmark.ideal}", fontSize = 11.sp) }
                        )
                        AssistChip(
                            onClick = { playClick(); rateText = rateAssess.benchmark.max.toString() },
                            label = { Text("Premium ₹${rateAssess.benchmark.max}", fontSize = 11.sp) }
                        )
                    }
                }
            }
        }

        // Skills & Specializations Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "4. Skills & Specializations",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = skillsText,
                        onValueChange = { skillsText = it },
                        label = { Text("Specializations (comma separated)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Text("Tap to add/remove ${trade.displayName} skills:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KaushalIqEngine.tradeSkillPresets(trade).forEach { sk ->
                            val selected = skills.any { it.equals(sk, ignoreCase = true) }
                            FilterChip(
                                selected = selected,
                                onClick = { playClick(); toggleSkillChip(sk) },
                                label = { Text(sk, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // Repair Booking Options Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("🔧 5. Repair Booking Requests", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                            Text(
                                "Allow users to send direct repair & emergency fix requests",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = acceptsRepair, onCheckedChange = { playClick(); acceptsRepair = it })
                    }
                    if (acceptsRepair) {
                        Text("Types of Repairs Accepted", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (KaushalIqEngine.repairTypeOptions(trade) + KaushalIqEngine.allRepairCategories)
                                .distinct()
                                .take(10)
                                .forEach { rep ->
                                    val selected = rep in repairTypes
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            playClick()
                                            repairTypes = if (selected) repairTypes - rep else repairTypes + rep
                                        },
                                        label = { Text(rep, fontSize = 11.sp) }
                                    )
                                }
                        }
                    }
                }
            }
        }

        // Service Modes, Schedule & Languages Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "6. Service Mode, Timing & Languages",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Service Modes", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KaushalIqEngine.serviceModeOptions.forEach { mode ->
                            val selected = mode in serviceModes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    playClick()
                                    serviceModes = if (selected) serviceModes - mode else serviceModes + mode
                                },
                                label = { Text(mode, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Working Days", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KaushalIqEngine.workingDaysOptions.forEach { day ->
                            val selected = day in workingDays
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    playClick()
                                    workingDays = if (selected) workingDays - day else workingDays + day
                                },
                                label = { Text(day, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Working Hours", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KaushalIqEngine.workingHoursOptions.forEach { hr ->
                            FilterChip(
                                selected = workingHours == hr,
                                onClick = { playClick(); workingHours = hr },
                                label = { Text(hr, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Service Coverage Radius", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KaushalIqEngine.serviceRadiusOptions.forEach { rad ->
                            FilterChip(
                                selected = serviceRadius == rad,
                                onClick = { playClick(); serviceRadius = rad },
                                label = { Text(rad, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Languages Spoken", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KaushalIqEngine.languageOptions.forEach { lang ->
                            val selected = lang in selectedLanguages
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    playClick()
                                    selectedLanguages = if (selected) selectedLanguages - lang else selectedLanguages + lang
                                },
                                label = { Text(lang, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // Trust & Availability Toggles Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "7. Availability & Quality Guarantees",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Available for Bookings Now", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Shows green Available badge in search", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = availableNow, onCheckedChange = { playClick(); availableNow = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Brings Own Tools & Equipment", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("No need for customer to arrange basic tools", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = ownTools, onCheckedChange = { playClick(); ownTools = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offers Service / Repair Warranty", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Builds strong trust for repair jobs", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = offersWarranty, onCheckedChange = { playClick(); offersWarranty = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Free Inspection / Estimate", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Checks work scope before quoting final extras", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = freeEstimate, onCheckedChange = { playClick(); freeEstimate = it })
                    }
                }
            }
        }

        // Bio & Save Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "8. Professional Bio & Publish",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("One-Tap Bio Templates", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Trusted Local", "Repair Specialist", "Master Artisan", "Fast Home Service").forEach { style ->
                            AssistChip(
                                onClick = {
                                    playClick()
                                    bio = KaushalIqEngine.buildBioTemplate(
                                        style = style,
                                        trade = trade,
                                        city = city.trim(),
                                        area = area.trim(),
                                        yearsExp = yearsExp,
                                        rate = rate,
                                        craftCategory = craftCategory,
                                        acceptsRepair = acceptsRepair,
                                        ownTools = ownTools,
                                        offersWarranty = offersWarranty
                                    )
                                },
                                label = { Text(style, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Professional Bio") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )

                    if (iqResult.tips.isNotEmpty()) {
                        Text(
                            text = "IQ Tips: ${iqResult.tips.take(2).joinToString(" · ")}",
                            fontSize = 11.sp,
                            color = Color(0xFFD97706)
                        )
                    } else {
                        Text(
                            text = "🌟 Super-IQ Artisan Profile Ready!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF059669)
                        )
                    }

                    if (errorText.isNotBlank()) {
                        Text(errorText, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }

                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = {
                            if (name.trim().isEmpty() || city.trim().isEmpty()) {
                                errorText = "Please enter Name and City (or tap Auto-Build)."
                                return@Button
                            }
                            val finalCustomTrade = if (trade == Trade.OTHER) customTradeText.trim().take(60) else ""
                            if (trade == Trade.OTHER && finalCustomTrade.length < 2) {
                                errorText = "Please enter your custom trade / profession (or pick a preset above)."
                                return@Button
                            }
                            val roleLabel = if (trade == Trade.OTHER) finalCustomTrade else trade.displayName
                            val finalBio = bio.trim().ifEmpty {
                                KaushalIqEngine.buildBioTemplate(
                                    style = if (acceptsRepair) "Repair Specialist" else "Trusted Local",
                                    trade = trade,
                                    city = city.trim(),
                                    area = area.trim(),
                                    yearsExp = yearsExp,
                                    rate = rate,
                                    craftCategory = craftCategory,
                                    acceptsRepair = acceptsRepair,
                                    ownTools = ownTools,
                                    offersWarranty = offersWarranty
                                )
                            }
                            val cleanPhone = phone.filter(Char::isDigit).takeLast(10).ifEmpty { "9800000000" }
                            val cleanWhatsapp = whatsappPhone.filter(Char::isDigit).takeLast(10)
                            val worker = WorkerProfile(
                                id = "w_${System.currentTimeMillis()}",
                                name = name.trim(),
                                trade = trade,
                                customTrade = finalCustomTrade,
                                city = city.trim(),
                                area = area.trim().ifEmpty { "Local Area" },
                                yearsExp = yearsExp,
                                rate = rate,
                                phone = cleanPhone,
                                languages = activeLanguages,
                                skills = skills.ifEmpty { listOf("Reliable Service", roleLabel) },
                                bio = finalBio,
                                availableNow = availableNow,
                                verified = false,
                                rating = 0.0,
                                jobsDone = 0,
                                responseMins = 15,
                                helpedBy = if (helpingOther) helperName.trim().ifEmpty { "Community Helper" } else null,
                                createdByUser = true,
                                photoBase64 = photoBase64,
                                whatsappPhone = cleanWhatsapp.ifEmpty { cleanPhone },
                                craftCategory = craftCategory,
                                serviceModes = serviceModes.toList(),
                                workingDays = workingDays.toList(),
                                workingHours = workingHours,
                                serviceRadius = serviceRadius,
                                acceptsRepair = acceptsRepair,
                                repairTypes = if (acceptsRepair) {
                                    repairTypes.toList().ifEmpty { KaushalIqEngine.repairTypeOptions(trade).take(2) }
                                } else emptyList(),
                                ownTools = ownTools,
                                offersWarranty = offersWarranty,
                                freeEstimate = freeEstimate,
                                approvalChannel = approvalChannel
                            )
                            onCreateProfile(worker)
                            rawInput = ""
                            name = ""
                            customTradeText = ""
                            city = ""
                            area = ""
                            phone = ""
                            whatsappPhone = ""
                            craftCategory = ""
                            skillsText = ""
                            repairTypes = emptySet()
                            bio = ""
                            parsedSummary = ""
                            photoBase64 = ""
                            photoNote = ""
                            voiceNote = ""
                        },
                        enabled = !photoBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save & Generate Artisan ID Card", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
