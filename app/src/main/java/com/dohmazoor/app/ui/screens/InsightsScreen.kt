package com.dohmazoor.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.intelligence.KaushalIqEngine
import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.WorkerProfile
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    workers: List<WorkerProfile>
) {
    var estTrade by remember { mutableStateOf(Trade.MASON) }
    var estExp by remember { mutableFloatStateOf(6f) }

    val benchmark = KaushalIqEngine.estimateFairRate(estTrade, estExp.roundToInt())
    val tradeCounts = Trade.entries.map { t -> t to workers.count { it.trade == t } }
    val maxCount = tradeCounts.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    val leaderboard = workers
        .mapNotNull { it.helpedBy }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Market IQ & Fair Wages", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Live community benchmarks from local profiles.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("💡 Fair Wage Estimator", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Trade.entries.forEach { t ->
                            FilterChip(
                                selected = estTrade == t,
                                onClick = { estTrade = t },
                                label = { Text("${t.emoji} ${t.displayName}", fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Experience", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${estExp.roundToInt()} yrs", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = estExp,
                        onValueChange = { estExp = it },
                        valueRange = 0f..25f
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Recommended fair pay", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "₹${benchmark.ideal}/${benchmark.unit}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "₹${benchmark.min} – ₹${benchmark.max}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF059669)
                            )
                            Text("Healthy range", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Directory Coverage by Trade", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    tradeCounts.forEach { (trade, count) ->
                        val frac = count.toFloat() / maxCount.toFloat()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${trade.emoji} ${trade.displayName}",
                                fontSize = 11.sp,
                                maxLines = 1,
                                modifier = Modifier.width(120.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac.coerceAtLeast(0.05f))
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(Color(trade.accentHex))
                                    )
                                }
                            }
                            Text(
                                count.toString(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                modifier = Modifier.width(20.dp)
                            )
                        }
                    }
                    val customBreakdown = workers
                        .filter { it.trade == Trade.OTHER && it.customTrade.isNotBlank() }
                        .groupingBy { it.customTrade.trim() }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                    if (customBreakdown.isNotEmpty()) {
                        Text(
                            text = "Custom roles: " + customBreakdown.joinToString(", ") { "${it.key} (${it.value})" },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🏆 Community Helper Leaderboard", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (leaderboard.isEmpty()) {
                        Text(
                            text = "No helpers yet — create a profile for a local worker to appear here!",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        leaderboard.forEachIndexed { idx, (helper, count) ->
                            val medal = when (idx) {
                                0 -> "🥇"
                                1 -> "🥈"
                                2 -> "🥉"
                                else -> "🤝"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("$medal $helper", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    "$count ${if (count == 1) "profile" else "profiles"}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
