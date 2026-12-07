package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DriverProfile
import com.example.domain.FuelStatus
import com.example.domain.QueueTicket
import com.example.domain.Station
import com.example.domain.StationOperationalStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralHeavy
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ForestBorder
import com.example.ui.theme.ForestCard
import com.example.ui.theme.ForestCardElevated
import com.example.ui.theme.ForestVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DailyQuotaBannerCard(
    driver: DriverProfile,
    eatCountdown: String,
    activeTicket: QueueTicket?,
    modifier: Modifier = Modifier,
    onViewPassClick: () -> Unit = {}
) {
    val eligible = driver.isEligibleToday
    val accentColor = if (eligible) EmeraldPrimary else CoralHeavy
    val bgBrush = if (eligible) {
        Brush.horizontalGradient(listOf(EmeraldContainer, ForestCard))
    } else {
        Brush.horizontalGradient(listOf(CoralContainer, ForestCard))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bgBrush)
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(16.dp)
            .testTag("daily_quota_banner")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.18f),
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (eligible) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (eligible) EmeraldSoft else CoralHeavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (eligible) "ELIGIBLE TODAY" else "DAILY QUOTA USED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (eligible) EmeraldSoft else CoralHeavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (eligible) "1/1 Refill Remaining Today" else "0/1 Remaining Today",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    color = ForestVoid.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, ForestBorder, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = driver.plateNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (eligible) {
                val infoText = when {
                    activeTicket != null ->
                        "Active Pass ${activeTicket.ticketCode} at ${activeTicket.stationName}. Tap to view turn window."
                    driver.coordinatorOverrideActive ->
                        "Coordinator override active — you may reserve one queue pass today."
                    else ->
                        "Reserve a virtual queue spot below to keep Hawassa roads clear until your window."
                }
                Text(
                    text = infoText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (activeTicket != null) {
                    Text(
                        text = "View Live Pass ${activeTicket.ticketCode} →",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldSoft,
                        modifier = Modifier
                            .clickable(onClick = onViewPassClick)
                            .padding(vertical = 4.dp)
                            .testTag("banner_view_pass_link")
                    )
                }
            } else {
                Text(
                    text = "Completed at ${driver.lastRefillStationName ?: "Hawassa Station"} • Receipt ${driver.lastRefillReceiptCode ?: "Verified"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = AmberModerate,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Next refill unlocks in $eatCountdown (Midnight EAT)",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberModerate
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StationCard(
    station: Station,
    isQuotaEligible: Boolean,
    hasActiveTicketHere: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val opStatus = station.parsedStationStatus
    val fuelStatus = station.parsedFuelStatus

    val (opLabel, opTextColor, opBgColor) = when (opStatus) {
        StationOperationalStatus.OPEN -> Triple("Open", EmeraldSoft, EmeraldContainer)
        StationOperationalStatus.PAUSED -> Triple("Queue Paused", AmberModerate, AmberContainer)
        StationOperationalStatus.CLOSED -> Triple("Closed", CoralHeavy, CoralContainer)
    }

    val (fuelLabel, fuelTextColor, fuelBgColor) = when (fuelStatus) {
        FuelStatus.AVAILABLE -> Triple("Benzine Available", EmeraldBright, EmeraldContainer)
        FuelStatus.LIMITED -> Triple("Low Fuel", AmberModerate, AmberContainer)
        FuelStatus.OUT -> Triple("Out of Fuel", CoralHeavy, CoralContainer)
    }

    val queueBadge = when {
        !station.canJoinQueue -> Triple("Unavailable", TextSecondary, ForestCardElevated)
        station.carsInQueue <= 8 -> Triple("Light Queue", EmeraldSoft, EmeraldContainer)
        station.carsInQueue <= 16 -> Triple("Moderate Queue", AmberModerate, AmberContainer)
        else -> Triple("Heavy Queue", CoralHeavy, CoralContainer)
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hasActiveTicketHere) ForestCardElevated else ForestCard
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (hasActiveTicketHere) 1.5.dp else 1.dp,
                color = if (hasActiveTicketHere) EmeraldPrimary else ForestBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("station_card_${station.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            text = station.parsedBrand.shortBadge,
                            textColor = CyanInfo,
                            containerColor = CyanContainer
                        )
                        if (station.twentyFourHours) {
                            StatusPill(
                                text = "24H",
                                textColor = EmeraldSoft,
                                containerColor = EmeraldContainer
                            )
                        }
                        if (hasActiveTicketHere) {
                            StatusPill(
                                text = "YOUR PASS",
                                textColor = ForestVoid,
                                containerColor = EmeraldPrimary
                            )
                        }
                    }
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                StatusPill(
                    text = opLabel,
                    textColor = opTextColor,
                    containerColor = opBgColor
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Place,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = buildString {
                        append(station.area)
                        append(" • ")
                        append(station.landmark)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = fuelLabel, textColor = fuelTextColor, containerColor = fuelBgColor)
                    StatusPill(text = queueBadge.first, textColor = queueBadge.second, containerColor = queueBadge.third)
                }

                Text(
                    text = "Serving #Q-${station.currentServingNumber.toString().padStart(3, '0')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ForestVoid.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (station.canJoinQueue) Icons.Filled.DirectionsCar else Icons.Filled.Block,
                        contentDescription = null,
                        tint = if (station.canJoinQueue) EmeraldSoft else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (station.canJoinQueue) {
                            "${station.carsInQueue} cars in queue • ~${station.estimatedWaitMinutes} min"
                        } else {
                            station.coordinatorNote ?: "Queue closed by station coordinator"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = when {
                        hasActiveTicketHere -> "Open Pass"
                        !station.canJoinQueue -> "Details"
                        !isQuotaEligible -> "Locked"
                        else -> "Join →"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (station.canJoinQueue && isQuotaEligible) EmeraldSoft else TextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoordinatorSyncSimulatorSheet(
    stations: List<Station>,
    activeTicket: QueueTicket?,
    driver: DriverProfile?,
    onDismiss: () -> Unit,
    onSimulateStationUpdate: (Station, StationOperationalStatus, FuelStatus, Long, Long, Long, String?) -> Unit,
    onSimulateCallTicket: (QueueTicket, Station?) -> Unit,
    onSimulateResetQuota: () -> Unit
) {
    var selectedStation by remember(stations) { mutableStateOf(stations.firstOrNull()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ForestCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Sync, contentDescription = null, tint = EmeraldSoft)
                Column {
                    Text(
                        text = "Coordinator Cloud Sync Simulator",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Test live Coordinator Web Dashboard updates syncing into this Driver app via Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (activeTicket != null) {
                val ticketStation = stations.firstOrNull { it.id == activeTicket.stationId }
                Button(
                    onClick = {
                        onSimulateCallTicket(activeTicket, ticketStation)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = ForestVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sim_call_ticket_button")
                ) {
                    Text(
                        "Simulate Coordinator Calling ${activeTicket.ticketCode}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (driver != null && !driver.isEligibleToday) {
                OutlinedButton(
                    onClick = {
                        onSimulateResetQuota()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sim_reset_quota_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = EmeraldSoft)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simulate Coordinator Daily Quota Override (1/1)", color = EmeraldSoft)
                }
            }

            if (stations.isNotEmpty()) {
                Text(
                    text = "Select Hawassa Station to Update",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    stations.take(6).forEach { station ->
                        val isSelected = selectedStation?.id == station.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedStation = station },
                            label = {
                                Text(
                                    text = station.name.take(22),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldSoft,
                                containerColor = ForestCardElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                selectedStation?.let { station ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSimulateStationUpdate(
                                    station,
                                    StationOperationalStatus.OPEN,
                                    FuelStatus.AVAILABLE,
                                    5L,
                                    9L,
                                    3L,
                                    "Coordinator opened extra pump lane • Serving advancing fast."
                                )
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldSoft
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.LocalGasStation, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Set OPEN • Fast Flow (+3 Served)")
                        }

                        Button(
                            onClick = {
                                onSimulateStationUpdate(
                                    station,
                                    StationOperationalStatus.OPEN,
                                    FuelStatus.LIMITED,
                                    24L,
                                    42L,
                                    0L,
                                    "Benzine tank under 15% — Coordinator warning."
                                )
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberModerate
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Set LOW FUEL • Heavy Queue (24 cars)")
                        }

                        Button(
                            onClick = {
                                onSimulateStationUpdate(
                                    station,
                                    StationOperationalStatus.CLOSED,
                                    FuelStatus.OUT,
                                    0L,
                                    0L,
                                    0L,
                                    "Closed by Coordinator — fuel depleted."
                                )
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralContainer,
                                contentColor = CoralHeavy
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Set CLOSED • Out of Fuel")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
