package com.kaushaliq.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaushaliq.app.intelligence.KaushalIqEngine
import com.kaushaliq.app.model.Trade
import com.kaushaliq.app.model.WorkerProfile
import com.kaushaliq.app.ui.components.IqScoreRing

private val magicSamples = listOf(
    "Mason" to "Ramesh Kumar, rajmistri mason in Jaipur, 12 years exp, ₹900/day, Hindi, marble tile & plaster expert, 9829012345",
    "Barber" to "Imran Ali, barber nai in Lucknow, 9 years exp, ₹350/visit, Hindi Urdu, wedding grooming beard fade home service, 9415022334",
    "Tailor" to "Kavita Devi, darzi tailor in Indore, 7 yrs exp, ₹400/job, Hindi English, bridal blouse suit fitting alteration, 9893044556"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateProfileScreen(
    hindiLabels: Boolean,
    defaultHelperName: String = "Community Helper",
    onCreateProfile: (WorkerProfile) -> Unit
) {
    var rawInput by remember { mutableStateOf("") }
    var parsedSummary by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var trade by remember { mutableStateOf(Trade.MASON) }
    var city by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var yearsExpText by remember { mutableStateOf("5") }
    var rateText by remember { mutableStateOf(trade.baseRate.toString()) }
    var skillsText by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var helpingOther by remember { mutableStateOf(true) }
    var helperName by remember(defaultHelperName) { mutableStateOf(defaultHelperName) }
    var errorText by remember { mutableStateOf("") }

    val yearsExp = yearsExpText.toIntOrNull()?.coerceIn(0, 50) ?: 5
    val rate = rateText.toIntOrNull()?.coerceAtLeast(50) ?: trade.baseRate
    val skills = skillsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    val iqResult = KaushalIqEngine.computeProfileIq(
        name = name,
        trade = trade,
        city = city,
        yearsExp = yearsExp,
        rate = rate,
        phone = phone,
        languages = listOf("Hindi", "English"),
        skills = skills,
        bio = bio,
        hasHelperOrVerified = helpingOther
    )
    val rateAssess = KaushalIqEngine.assessRate(trade, yearsExp, rate)

    fun applyMagic(text: String) {
        if (text.isBlank()) return
        val parsed = KaushalIqEngine.parseNaturalProfileInput(text)
        name = parsed.name
        trade = parsed.trade
        city = parsed.city
        phone = parsed.phone
        yearsExpText = parsed.yearsExp.toString()
        rateText = parsed.rate.toString()
        skillsText = parsed.skills.joinToString(", ")
        bio = parsed.bio
        parsedSummary = parsed.summaryNote
        errorText = ""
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
                        text = if (hindiLabels) "स्मार्ट प्रोफ़ाइल निर्माता" else "Smart Profile Builder",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (hindiLabels) "एक लाइन लिखें — IQ पूरी प्रोफ़ाइल बना देगा।"
                        else "Type one sentence — IQ auto-builds everything.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IqScoreRing(score = iqResult.score, size = 46.dp)
            }
        }

        // Magic Auto-Fill Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "✨ Magic AI Auto-Fill (EN / Hindi terms)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = { rawInput = it },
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
                                    rawInput = sample
                                    applyMagic(sample)
                                },
                                label = { Text("Try $label", fontSize = 12.sp) }
                            )
                        }
                    }
                    Button(
                        onClick = { applyMagic(rawInput) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Auto-Build Profile with IQ", fontWeight = FontWeight.Bold)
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

        // Helper switch
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                    Switch(checked = helpingOther, onCheckedChange = { helpingOther = it })
                }
            }
        }

        // Guided Form
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorText = "" },
                        label = { Text("Full Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text("Trade / Skill", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Trade.entries.forEach { t ->
                            FilterChip(
                                selected = trade == t,
                                onClick = {
                                    trade = t
                                    rateText = KaushalIqEngine.estimateFairRate(t, yearsExp).ideal.toString()
                                },
                                label = { Text("${t.emoji} ${t.displayName}", fontSize = 12.sp) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it; errorText = "" },
                            label = { Text("City *") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                        )
                    }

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

                    OutlinedTextField(
                        value = skillsText,
                        onValueChange = { skillsText = it },
                        label = { Text("Specializations (comma separated)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Professional Bio") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    if (helpingOther) {
                        OutlinedTextField(
                            value = helperName,
                            onValueChange = { helperName = it },
                            label = { Text("Your Name (Helper Credit)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }

                    if (iqResult.tips.isNotEmpty()) {
                        Text(
                            text = "IQ Tips: ${iqResult.tips.take(2).joinToString(" · ")}",
                            fontSize = 11.sp,
                            color = Color(0xFFD97706)
                        )
                    } else {
                        Text(
                            text = "🌟 Super-IQ Profile Ready!",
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
                            val finalBio = bio.trim().ifEmpty {
                                "Skilled ${trade.displayName.lowercase()} in ${city.trim()} with $yearsExp years experience."
                            }
                            val worker = WorkerProfile(
                                id = "w_${System.currentTimeMillis()}",
                                name = name.trim(),
                                trade = trade,
                                city = city.trim(),
                                yearsExp = yearsExp,
                                rate = rate,
                                phone = phone.filter(Char::isDigit).takeLast(10).ifEmpty { "9800000000" },
                                languages = listOf("Hindi", "English"),
                                skills = skills.ifEmpty { listOf("Reliable Service", trade.displayName) },
                                bio = finalBio,
                                availableNow = true,
                                verified = helpingOther,
                                rating = 5.0,
                                jobsDone = 0,
                                responseMins = 10,
                                helpedBy = if (helpingOther) helperName.trim().ifEmpty { "Community Helper" } else null,
                                createdByUser = true
                            )
                            onCreateProfile(worker)
                            rawInput = ""
                            name = ""
                            city = ""
                            phone = ""
                            skillsText = ""
                            bio = ""
                            parsedSummary = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save & Generate Worker ID Card", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
