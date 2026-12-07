package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DriverProfile
import com.example.domain.EatTimeUtils
import com.example.domain.FuelType
import com.example.domain.IssueCategory
import com.example.domain.QueueTicket
import com.example.domain.Station
import com.example.ui.MapsLookupState
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CoralContainer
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StationDetailSheet(
    station: Station,
    driver: DriverProfile,
    activeTicket: QueueTicket?,
    isMutating: Boolean,
    mapsLookupState: MapsLookupState,
    onDismiss: () -> Unit,
    onJoinQueue: (FuelType) -> Unit,
    onLookupMapsInfo: () -> Unit,
    onReportIssue: (IssueCategory, String) -> Unit,
    onNavigateToPass: () -> Unit
) {
    val context = LocalContext.current
    var selectedFuelType by remember { mutableStateOf(FuelType.BENZINE) }
    var showReportDialog by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = station.parsedBrand.displayName,
                        textColor = CyanInfo,
                        containerColor = CyanContainer
                    )
                    StatusPill(
                        text = station.parsedStationStatus.label,
                        textColor = if (station.canJoinQueue) EmeraldSoft else CoralHeavy,
                        containerColor = if (station.canJoinQueue) EmeraldContainer else CoralContainer
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${station.area} • ${station.landmark}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Metrics grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    label = "Cars Waiting",
                    value = "${station.carsInQueue}",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "Est. Wait",
                    value = "~${station.estimatedWaitMinutes}m",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "Now Serving",
                    value = "#Q-${station.currentServingNumber.toString().padStart(3, '0')}",
                    modifier = Modifier.weight(1f)
                )
            }

            if (!station.coordinatorNote.isNullOrBlank()) {
                Surface(
                    color = ForestCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ForestBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "Coordinator Note: ${station.coordinatorNote}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberModerate,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Fuel selector & staggered arrival preview
            if (station.canJoinQueue && driver.isEligibleToday && activeTicket == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select Fuel Type",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FuelType.entries.forEach { fuel ->
                            val selected = fuel == selectedFuelType
                            FilterChip(
                                selected = selected,
                                onClick = { selectedFuelType = fuel },
                                label = { Text(fuel.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldSoft,
                                    containerColor = ForestCardElevated,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("fuel_chip_${fuel.name}")
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldContainer.copy(alpha = 0.55f))
                            .padding(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = EmeraldSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Estimated arrival window: ${EatTimeUtils.computeArrivalWindow(station.estimatedWaitMinutes.toInt() + 3)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Primary Queue CTA
            when {
                activeTicket != null && activeTicket.stationId == station.id -> {
                    Button(
                        onClick = {
                            onDismiss()
                            onNavigateToPass()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = ForestVoid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sheet_open_active_pass")
                    ) {
                        Text("Open Active Pass ${activeTicket.ticketCode}", fontWeight = FontWeight.Bold)
                    }
                }

                activeTicket != null -> {
                    Surface(
                        color = ForestCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "You already hold an active queue pass (${activeTicket.ticketCode}) at ${activeTicket.stationName}. Complete or cancel it first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberModerate,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                !driver.isEligibleToday -> {
                    Surface(
                        color = CoralContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Daily Quota Used (0/1 Remaining Today). You can join a queue again after midnight EAT.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                !station.canJoinQueue -> {
                    Surface(
                        color = CoralContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Queue unavailable: ${station.parsedStationStatus.label} • ${station.parsedFuelStatus.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                else -> {
                    Button(
                        onClick = { onJoinQueue(selectedFuelType) },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = ForestVoid
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("join_virtual_queue_button")
                    ) {
                        if (isMutating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ForestVoid,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.LocalGasStation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Join Virtual Queue (#Q-${station.nextTicketNumber.toString().padStart(3, '0')})",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Secondary actions: Google Maps Directions + Report Issue
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val geoUri = Uri.parse(
                            "geo:${station.latitude},${station.longitude}?q=${station.latitude},${station.longitude}(${Uri.encode(station.name)})"
                        )
                        val intent = Intent(Intent.ACTION_VIEW, geoUri)
                        if (intent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(intent)
                        } else {
                            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${station.latitude},${station.longitude}")
                            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("station_directions_button")
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, tint = EmeraldSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Directions", color = TextPrimary)
                }

                OutlinedButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("station_report_issue_button")
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = AmberModerate, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Report Issue", color = TextPrimary)
                }
            }

            // Google Maps Grounding via Gemini 4 Hydrogen (Tool.googleMaps())
            Surface(
                color = ForestVoid.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ForestBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, tint = CyanInfo, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Live Place & Corridor Context",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Google Maps",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }

                    when (mapsLookupState) {
                        MapsLookupState.Idle -> {
                            OutlinedButton(
                                onClick = onLookupMapsInfo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("verify_maps_grounding_button")
                            ) {
                                Text("Check Live Place & Road Info", color = CyanInfo)
                            }
                        }

                        MapsLookupState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = CyanInfo,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Querying live Google Maps grounding...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        is MapsLookupState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = mapsLookupState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoralHeavy
                                )
                                TextButton(onClick = onLookupMapsInfo) {
                                    Text("Retry Maps Grounding", color = CyanInfo)
                                }
                            }
                        }

                        is MapsLookupState.Success -> {
                            Text(
                                text = mapsLookupState.result.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            if (mapsLookupState.result.sources.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Sources from Google Maps:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    mapsLookupState.result.sources.forEach { source ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ForestCardElevated)
                                                .clickable {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(source.uri))
                                                    )
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = source.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = CyanInfo
                                                )
                                                Text(
                                                    text = "Google Maps",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Normal
                                                    ),
                                                    color = TextSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Open in Google Maps",
                                                tint = CyanInfo,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showReportDialog) {
        ReportIssueDialog(
            stationName = station.name,
            onDismiss = { showReportDialog = false },
            onSubmit = { category, notes ->
                showReportDialog = false
                onReportIssue(category, notes)
            }
        )
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ForestCardElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, ForestBorder, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportIssueDialog(
    stationName: String,
    onDismiss: () -> Unit,
    onSubmit: (IssueCategory, String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(IssueCategory.ROAD_BLOCKED) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ForestCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Report Field Issue") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sync an alert for $stationName to the Coordinator dashboard:",
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IssueCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Brief details") },
                    placeholder = { Text("e.g. Right lane spilling into main intersection") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (notes.trim().length >= 3) {
                        onSubmit(selectedCategory, notes.trim())
                    }
                },
                enabled = notes.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = ForestVoid
                )
            ) {
                Text("Send to Coordinator")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
