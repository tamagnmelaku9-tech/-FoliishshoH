package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DriverProfile
import com.example.domain.QueueTicket
import com.example.domain.RefillLog
import com.example.domain.SyncEvent
import com.example.ui.components.DailyQuotaBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ForestBorder
import com.example.ui.theme.ForestCard
import com.example.ui.theme.ForestCardElevated
import com.example.ui.theme.ForestVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DailyLimitScreen(
    driver: DriverProfile,
    activeTicket: QueueTicket?,
    refillLogs: List<RefillLog>,
    syncEvents: List<SyncEvent>,
    eatCountdown: String
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DailyQuotaBannerCard(
                driver = driver,
                eatCountdown = eatCountdown,
                activeTicket = activeTicket,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ForestCard),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ForestBorder, RoundedCornerShape(18.dp))
                    .testTag("rules_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Rule, contentDescription = null, tint = EmeraldSoft)
                        Text(
                            text = "Hawassa Daily Refill Rules",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    RuleBullet("Maximum 1 fuel refill per calendar day in EAT (Africa/Addis_Ababa).")
                    RuleBullet("Quota resets automatically at 00:00 EAT ($eatCountdown remaining).")
                    RuleBullet("Do not park along A8 / Main Road / Piassa lanes until your #Q window opens.")
                    RuleBullet("Only Station Coordinators can issue an emergency daily quota override.")
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = EmeraldSoft, modifier = Modifier.size(18.dp))
                Text(
                    text = "Digital Refill Receipts (${refillLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        }

        if (refillLogs.isEmpty()) {
            item {
                Surface(
                    color = ForestCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ForestBorder, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "No completed refills yet. Your verified receipts will appear here after refueling.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(refillLogs, key = { it.id }) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ForestCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ForestBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.receiptCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSoft,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = log.refillDateEat,
                                textColor = TextPrimary,
                                containerColor = ForestCardElevated
                            )
                        }
                        Text(
                            text = log.stationName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${log.parsedFuelType.label} • ~${log.litersEstimate}L • Pass ${log.ticketCode} • ${log.plateNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Icon(Icons.Filled.Sync, contentDescription = null, tint = CyanInfo, modifier = Modifier.size(18.dp))
                Text(
                    text = "Driver ↔ Coordinator Cloud Sync Feed",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        }

        items(syncEvents.take(8), key = { it.id }) { event ->
            val isCoordinator = event.actor == "COORDINATOR"
            Surface(
                color = ForestCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ForestBorder, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = event.actor,
                        textColor = if (isCoordinator) AmberModerate else CyanInfo,
                        containerColor = if (isCoordinator) ForestCardElevated else CyanContainer
                    )
                    Text(
                        text = event.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Surface(
                color = ForestCardElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .border(1.dp, ForestBorder, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.closed_station_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleBullet(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("•", color = EmeraldSoft, style = MaterialTheme.typography.bodyLarge)
        Text(text, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}
