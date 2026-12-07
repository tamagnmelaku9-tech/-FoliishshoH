package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DriverProfile
import com.example.domain.QueueTicket
import com.example.domain.RefillLog
import com.example.domain.Station
import com.example.domain.TicketStatus
import com.example.ui.components.DailyQuotaBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CoralHeavy
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanInfo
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
fun PassScreen(
    driver: DriverProfile,
    activeTicket: QueueTicket?,
    stations: List<Station>,
    refillLogs: List<RefillLog>,
    eatCountdown: String,
    isMutating: Boolean,
    onAdvanceTicket: (QueueTicket, TicketStatus, Station?) -> Unit,
    onBrowseStations: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DailyQuotaBannerCard(
            driver = driver,
            eatCountdown = eatCountdown,
            activeTicket = activeTicket
        )

        if (activeTicket != null) {
            val station = stations.firstOrNull { it.id == activeTicket.stationId }
            val liveServing = station?.currentServingNumber ?: activeTicket.currentServingNumber
            val ticketStatus = activeTicket.parsedStatus

            val (statusTextColor, statusBgColor) = when (ticketStatus) {
                TicketStatus.WAITING -> AmberModerate to AmberContainer
                TicketStatus.CALLED -> EmeraldSoft to EmeraldContainer
                TicketStatus.CHECKED_IN -> CyanInfo to CyanContainer
                TicketStatus.REFUELING -> EmeraldSoft to EmeraldContainer
                else -> TextSecondary to ForestCardElevated
            }

            // Digital Queue Pass Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(listOf(ForestCardElevated, ForestCard))
                    )
                    .border(1.5.dp, EmeraldPrimary.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
                    .testTag("digital_queue_pass_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DIGITAL QUEUE PASS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSoft,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeTicket.ticketCode,
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary
                            )
                        }
                        StatusPill(
                            text = ticketStatus.label,
                            textColor = statusTextColor,
                            containerColor = statusBgColor
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = activeTicket.stationName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${activeTicket.stationArea} • ${activeTicket.parsedFuelType.label} • Plate ${activeTicket.plateNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PassStatTile(
                            label = "Current Serving",
                            value = "#Q-${liveServing.toString().padStart(3, '0')}",
                            modifier = Modifier.weight(1f)
                        )
                        PassStatTile(
                            label = "Arrival Window",
                            value = activeTicket.arrivalWindow,
                            modifier = Modifier.weight(1.5f)
                        )
                    }

                    // Lifecycle Progress Steps
                    TicketLifecycleStepper(currentStatus = ticketStatus)

                    // Anti-Congestion Road Guidance
                    Surface(
                        color = ForestVoid.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ForestBorder, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = CyanInfo,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (ticketStatus) {
                                    TicketStatus.WAITING ->
                                        "Keep Hawassa roads clear! Wait away from the station until your turn window or when #Q-${(activeTicket.queueNumber - 3).coerceAtLeast(1)} is called."
                                    TicketStatus.CALLED ->
                                        "Your turn window is OPEN. Proceed to ${activeTicket.stationName} and tap Check In upon arrival."
                                    TicketStatus.CHECKED_IN ->
                                        "Checked in with station coordinator. Move to pump lane when directed."
                                    TicketStatus.REFUELING ->
                                        "Tap 'Complete Refill' once fueling finishes to issue your receipt and lock today's 1/1 quota."
                                    else -> ""
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    // Action buttons based on lifecycle state
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (ticketStatus == TicketStatus.WAITING || ticketStatus == TicketStatus.CALLED) {
                            Button(
                                onClick = {
                                    onAdvanceTicket(activeTicket, TicketStatus.CHECKED_IN, station)
                                },
                                enabled = !isMutating,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = ForestVoid
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("pass_check_in_button")
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("I'm Heading / Checked In", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (ticketStatus == TicketStatus.CHECKED_IN) {
                            Button(
                                onClick = {
                                    onAdvanceTicket(activeTicket, TicketStatus.REFUELING, station)
                                },
                                enabled = !isMutating,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanInfo,
                                    contentColor = ForestVoid
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("pass_start_refueling_button")
                            ) {
                                Icon(Icons.Filled.LocalGasStation, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Start Refueling at Pump", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (ticketStatus == TicketStatus.CHECKED_IN || ticketStatus == TicketStatus.REFUELING) {
                            Button(
                                onClick = {
                                    onAdvanceTicket(activeTicket, TicketStatus.COMPLETED, station)
                                },
                                enabled = !isMutating,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = ForestVoid
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("pass_complete_refill_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Complete Refill & Lock Daily Quota", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (ticketStatus == TicketStatus.WAITING || ticketStatus == TicketStatus.CALLED) {
                            OutlinedButton(
                                onClick = {
                                    onAdvanceTicket(activeTicket, TicketStatus.CANCELLED, station)
                                },
                                enabled = !isMutating,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pass_cancel_button")
                            ) {
                                Text("Leave Queue & Release Slot", color = CoralHeavy)
                            }
                        }
                    }
                }
            }
        } else if (!driver.isEligibleToday) {
            val latestReceipt = refillLogs.firstOrNull()
            Card(
                colors = CardDefaults.cardColors(containerColor = ForestCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ForestBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = CoralHeavy)
                        Text(
                            text = "Today's Digital Refill Receipt",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "Station: ${latestReceipt?.stationName ?: driver.lastRefillStationName ?: "Hawassa Station"}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Receipt: ${latestReceipt?.receiptCode ?: driver.lastRefillReceiptCode ?: "Verified"} • Plate ${driver.plateNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldSoft
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = AmberModerate, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Quota resets at midnight EAT ($eatCountdown)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberModerate
                        )
                    }
                }
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = ForestCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ForestBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = EmeraldContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ConfirmationNumber,
                                contentDescription = null,
                                tint = EmeraldSoft,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = "No Active Queue Pass",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Your 1/1 daily quota is eligible. Choose an open Hawassa station to reserve a staggered queue token.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onBrowseStations,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = ForestVoid
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_pass_browse_button")
                    ) {
                        Text("Browse Hawassa Stations", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PassStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ForestVoid.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, ForestBorder, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TicketLifecycleStepper(currentStatus: TicketStatus) {
    val steps = listOf(
        TicketStatus.WAITING to "Waiting",
        TicketStatus.CALLED to "Called",
        TicketStatus.CHECKED_IN to "Checked In",
        TicketStatus.REFUELING to "Refueling"
    )
    val currentIndex = steps.indexOfFirst { it.first == currentStatus }.coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEachIndexed { index, (_, label) ->
            val reached = index <= currentIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (reached) EmeraldPrimary else ForestBorder)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) EmeraldSoft else TextSecondary
                )
            }
        }
    }
}
