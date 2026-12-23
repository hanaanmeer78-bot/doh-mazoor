package com.dohmazoor.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.data.KashmirCategory
import com.dohmazoor.app.data.KashmirContact
import com.dohmazoor.app.data.KashmirDirectory
import com.dohmazoor.app.media.LocalPlayClick

@Composable
fun KashmirDirectoryScreen(
    hindiLabels: Boolean,
    onOpenAiImporter: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val playClick = LocalPlayClick.current

    var showNearby by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<KashmirCategory?>(null) }
    var search by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf("") }

    val filtered = remember(selectedCategory, search) {
        val q = search.trim().lowercase()
        KashmirDirectory.contacts.filter { c ->
            val catOk = selectedCategory == null || c.category == selectedCategory
            val qOk = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.specialty.lowercase().contains(q) ||
                c.city.lowercase().contains(q) ||
                c.note.lowercase().contains(q) ||
                c.phone.lowercase().contains(q) ||
                c.email.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showNearby,
                onClick = { playClick(); showNearby = false },
                label = {
                    Text(
                        if (hindiLabels) "संपर्क (${KashmirDirectory.contacts.size})"
                        else "📇 Directory (${KashmirDirectory.contacts.size})",
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = showNearby,
                onClick = { playClick(); showNearby = true },
                label = {
                    Text(
                        if (hindiLabels) "📍 नज़दीकी बेस्ट"
                        else "📍 Nearby Best-Rated",
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (showNearby) {
            NearbyPlacesSection(hindiLabels = hindiLabels)
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (hindiLabels) "कश्मीर कारीगर, डॉक्टर, इंजीनियर"
                        else "Kashmir Artisans, Doctors & Engineers",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (hindiLabels) "सीधे कॉल, ईमेल या शेयर करें (सार्वजनिक आधिकारिक संपर्क)।"
                        else "Verified public phone numbers & emails for Srinagar craft hubs, hospitals, engineers & helplines.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x1FD97706),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hindiLabels) "AI श्रीनगर कारीगर जोड़ें" else "✨ AI Auto-Add Srinagar Artisans",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = if (hindiLabels) "लिस्ट पेस्ट करें — AI प्रोफ़ाइल बना देगा (लॉगिन ज़रूरी)।"
                                else "Paste artisan numbers/text to bulk-add profiles (Sign-In required).",
                                fontSize = 10.sp,
                                color = Color(0xFF78350F)
                            )
                        }
                        Button(
                            onClick = { playClick(); onOpenAiImporter() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Import", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                placeholder = {
                    Text(
                        if (hindiLabels) "खोजें: SKIMS, NIT, Srinagar, Anantnag..."
                        else "Search: SKIMS, NIT, hospital, civil, Srinagar...",
                        fontSize = 13.sp
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { playClick(); search = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                        }
                    }
                }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { playClick(); selectedCategory = null },
                    label = { Text(if (hindiLabels) "सभी" else "All (${KashmirDirectory.contacts.size})") }
                )
                KashmirCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            playClick()
                            selectedCategory = if (selectedCategory == cat) null else cat
                        },
                        label = {
                            Text("${cat.emoji} ${if (hindiLabels) cat.labelHi else cat.labelEn}")
                        }
                    )
                }
            }
        }

        if (copiedNotice.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x1F10B981),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = copiedNotice,
                        fontSize = 11.sp,
                        color = Color(0xFF047857),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = "No matching Kashmir contacts found.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            }
        } else {
            items(filtered, key = { it.id }) { contact ->
                KashmirContactCard(
                    contact = contact,
                    onCall = { phone ->
                        playClick()
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        runCatching { context.startActivity(intent) }
                    },
                    onEmail = { email ->
                        playClick()
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                        runCatching { context.startActivity(intent) }
                    },
                    onCopy = { label, value ->
                        playClick()
                        clipboard.setText(AnnotatedString(value))
                        copiedNotice = "Copied $label: $value"
                    },
                    onShare = {
                        playClick()
                        val shareText = buildString {
                            appendLine("${contact.category.emoji} ${contact.name}")
                            appendLine(contact.specialty)
                            appendLine("City: ${contact.city}")
                            appendLine("Phone: ${contact.phone}")
                            if (contact.alternatePhone.isNotBlank()) appendLine("Alt Phone: ${contact.alternatePhone}")
                            if (contact.email.isNotBlank()) appendLine("Email: ${contact.email}")
                            appendLine("Source: ${contact.source}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Share Contact")) }
                    }
                )
            }
        }

        item {
            Text(
                text = "Note: These are publicly listed official artisan craft hubs, hospitals, engineering institutes & helpline contacts in Jammu & Kashmir. Confirm timings and availability directly before visiting.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
        }
        }
    }
}

@Composable
private fun KashmirContactCard(
    contact: KashmirContact,
    onCall: (String) -> Unit,
    onEmail: (String) -> Unit,
    onCopy: (String, String) -> Unit,
    onShare: () -> Unit
) {
    val accent = when (contact.category) {
        KashmirCategory.ARTISAN -> Color(0xFFD97706)
        KashmirCategory.DOCTOR -> Color(0xFF059669)
        KashmirCategory.ENGINEER -> Color(0xFF4F46E5)
        KashmirCategory.EMERGENCY -> Color(0xFFE11D48)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(contact.category.emoji, fontSize = 21.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        contact.specialty,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Text(
                        "📍 ${contact.city} · Source: ${contact.source}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                contact.note,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "📞 ${contact.phone}" +
                                if (contact.alternatePhone.isNotBlank()) "  /  ${contact.alternatePhone}" else "",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onCopy("phone", contact.phone) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy phone", modifier = Modifier.size(15.dp))
                        }
                    }
                    if (contact.email.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "✉️ ${contact.email}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onCopy("email", contact.email) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy email", modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onCall(contact.phone) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Call", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (contact.email.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onEmail(contact.email) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Email", fontSize = 12.sp)
                    }
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
