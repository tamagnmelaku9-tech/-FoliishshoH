package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.DriverProfile
import com.example.domain.FuelStatus
import com.example.domain.QueueTicket
import com.example.domain.Station
import com.example.domain.StationOperationalStatus
import com.example.ui.components.DailyQuotaBannerCard
import com.example.ui.components.StationCard
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CoralHeavy
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ForestBorder
import com.example.ui.theme.ForestCard
import com.example.ui.theme.ForestCardElevated
import com.example.ui.theme.ForestSlate
import com.example.ui.theme.ForestVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

private val HawassaAreas = listOf(
    "All",
    "Menaheria",
    "Piassa",
    "University Road",
    "Dilla Road",
    "Tikurwuha",
    "Main Road",
    "Atote",
    "Tabor"
)

@Composable
fun StationsScreen(
    driver: DriverProfile,
    stations: List<Station>,
    activeTicket: QueueTicket?,
    eatCountdown: String,
    searchQuery: String,
    selectedArea: String,
    isMapView: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectArea: (String) -> Unit,
    onSetMapView: (Boolean) -> Unit,
    onSelectStation: (Station) -> Unit,
    onViewPassClick: () -> Unit
) {
    val filteredStations = remember(stations, searchQuery, selectedArea) {
        stations.filter { station ->
            val areaMatches = selectedArea == "All" ||
                station.area.equals(selectedArea, ignoreCase = true)
            val queryMatches = searchQuery.isBlank() ||
                station.name.contains(searchQuery, ignoreCase = true) ||
                station.area.contains(searchQuery, ignoreCase = true) ||
                station.landmark.contains(searchQuery, ignoreCase = true) ||
                (station.plusCode?.contains(searchQuery, ignoreCase = true) == true)
            areaMatches && queryMatches
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DailyQuotaBannerCard(
                driver = driver,
                eatCountdown = eatCountdown,
                activeTicket = activeTicket,
                onViewPassClick = onViewPassClick
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search station, area, or Plus Code") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = ForestBorder,
                        focusedContainerColor = ForestCard,
                        unfocusedContainerColor = ForestCard,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("station_search_input")
                )

                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = !isMapView,
                        onClick = { onSetMapView(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = EmeraldContainer,
                            activeContentColor = EmeraldSoft,
                            inactiveContainerColor = ForestCard,
                            inactiveContentColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("toggle_list_view")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "List view",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SegmentedButton(
                        selected = isMapView,
                        onClick = { onSetMapView(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = EmeraldContainer,
                            activeContentColor = EmeraldSoft,
                            inactiveContainerColor = ForestCard,
                            inactiveContentColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("toggle_map_view")
                    ) {
                        Icon(
                            Icons.Filled.Map,
                            contentDescription = "Map view",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HawassaAreas.forEach { area ->
                    val selected = area == selectedArea
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectArea(area) },
                        label = { Text(area) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldSoft,
                            containerColor = ForestCard,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("area_chip_$area")
                    )
                }
            }
        }

        if (isMapView) {
            HawassaMapSection(
                stations = filteredStations,
                isQuotaEligible = driver.isEligibleToday,
                activeTicket = activeTicket,
                onSelectStation = onSelectStation,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredStations.isEmpty()) {
                    item {
                        EmptyStationsPlaceholder(
                            onResetFilter = {
                                onSearchQueryChange("")
                                onSelectArea("All")
                            }
                        )
                    }
                } else {
                    items(filteredStations, key = { it.id }) { station ->
                        StationCard(
                            station = station,
                            isQuotaEligible = driver.isEligibleToday,
                            hasActiveTicketHere = activeTicket?.stationId == station.id,
                            onClick = { onSelectStation(station) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HawassaMapSection(
    stations: List<Station>,
    isQuotaEligible: Boolean,
    activeTicket: QueueTicket?,
    onSelectStation: (Station) -> Unit,
    modifier: Modifier = Modifier
) {
    var useOpenStreetMap by remember { mutableStateOf(true) }
    var focusedStation by remember(stations) {
        mutableStateOf(stations.firstOrNull())
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (useOpenStreetMap) {
                    "OpenStreetMap • Hawassa (${stations.size})"
                } else {
                    "Hawassa Corridor Radar (${stations.size})"
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            FilterChip(
                selected = useOpenStreetMap,
                onClick = { useOpenStreetMap = !useOpenStreetMap },
                label = { Text(if (useOpenStreetMap) "Street Map (OSM)" else "Corridor Radar") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldContainer,
                    selectedLabelColor = EmeraldSoft,
                    containerColor = ForestCard,
                    labelColor = TextSecondary
                ),
                modifier = Modifier.testTag("toggle_osm_radar")
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, ForestBorder, RoundedCornerShape(20.dp))
                .background(ForestSlate)
        ) {
            if (useOpenStreetMap) {
                HawassaLeafletOsmMap(
                    stations = stations,
                    focusedStation = focusedStation,
                    onPinClick = { focusedStation = it },
                    onFallbackToRadar = { useOpenStreetMap = false },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                HawassaCorridorVectorMap(
                    stations = stations,
                    focusedStation = focusedStation,
                    onPinClick = { focusedStation = it },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        focusedStation?.let { station ->
            StationCard(
                station = station,
                isQuotaEligible = isQuotaEligible,
                hasActiveTicketHere = activeTicket?.stationId == station.id,
                onClick = { onSelectStation(station) }
            )
        }
    }
}

private class FawleshoMapBridge(
    private val onSelectId: (String) -> Unit,
    private val onFallback: () -> Unit
) {
    @JavascriptInterface
    fun onStationSelected(stationId: String) {
        onSelectId(stationId)
    }

    @JavascriptInterface
    fun onLeafletUnavailable() {
        onFallback()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HawassaLeafletOsmMap(
    stations: List<Station>,
    focusedStation: Station?,
    onPinClick: (Station) -> Unit,
    onFallbackToRadar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestStations by rememberUpdatedState(stations)
    val latestOnPinClick by rememberUpdatedState(onPinClick)
    val latestOnFallback by rememberUpdatedState(onFallbackToRadar)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageReady by remember { mutableStateOf(false) }

    val stationsJson = remember(stations) {
        JSONArray().apply {
            stations.forEach { station ->
                val colorHex = when {
                    !station.canJoinQueue -> "#EF4444"
                    station.parsedFuelStatus == FuelStatus.LIMITED || station.carsInQueue > 14 -> "#F59E0B"
                    else -> "#10B981"
                }
                val badge = if (station.parsedStationStatus == StationOperationalStatus.CLOSED ||
                    station.parsedFuelStatus == FuelStatus.OUT
                ) {
                    "OUT"
                } else {
                    station.carsInQueue.toString()
                }
                put(
                    JSONObject().apply {
                        put("id", station.id)
                        put("name", station.name)
                        put("area", station.area)
                        put("lat", station.latitude)
                        put("lng", station.longitude)
                        put("wait", station.estimatedWaitMinutes)
                        put("cars", station.carsInQueue)
                        put("color", colorHex)
                        put("badge", badge)
                        put("canJoin", station.canJoinQueue)
                    }
                )
            }
        }.toString()
    }

    LaunchedEffect(pageReady, stationsJson, focusedStation?.id) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady) return@LaunchedEffect
        val selectedArg = JSONObject.quote(focusedStation?.id ?: "")
        wv.evaluateJavascript(
            "if (window.updateStations) { window.updateStations($stationsJson, $selectedArg); }",
            null
        )
    }

    AndroidView(
        modifier = modifier.testTag("hawassa_osm_webview"),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(AndroidColor.parseColor("#0B1411"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.setSupportZoom(true)
                settings.builtInZoomControls = false

                addJavascriptInterface(
                    FawleshoMapBridge(
                        onSelectId = { stationId ->
                            post {
                                latestStations.firstOrNull { it.id == stationId }?.let {
                                    latestOnPinClick(it)
                                }
                            }
                        },
                        onFallback = {
                            post { latestOnFallback() }
                        }
                    ),
                    "FawleshoMap"
                )

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        pageReady = true
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            latestOnFallback()
                        }
                    }
                }

                loadDataWithBaseURL(
                    "https://www.openstreetmap.org",
                    buildLeafletMapHtml(),
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        },
        onRelease = { wv ->
            wv.stopLoading()
            wv.removeJavascriptInterface("FawleshoMap")
            wv.destroy()
        }
    )
}

private fun buildLeafletMapHtml(): String = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
  <style>
    html, body, #map {
      margin: 0;
      padding: 0;
      width: 100%;
      height: 100%;
      background: #0B1411;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    }
    .leaflet-container {
      background: #0B1411;
    }
    .fawlesho-pin {
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: 999px;
      font-weight: 700;
      font-size: 11px;
      color: #0B1411;
      box-shadow: 0 3px 10px rgba(0, 0, 0, 0.55);
      transition: transform 0.15s ease;
    }
    .fawlesho-pin.selected {
      transform: scale(1.22);
      box-shadow: 0 0 0 4px rgba(16, 185, 129, 0.35), 0 4px 12px rgba(0,0,0,0.65);
    }
    .leaflet-popup-content-wrapper, .leaflet-popup-tip {
      background: #172922;
      color: #F4FAF6;
      border: 1px solid #264237;
    }
    .leaflet-control-attribution {
      background: rgba(11, 20, 17, 0.78) !important;
      color: #9FB5AA !important;
      font-size: 10px !important;
    }
    .leaflet-control-attribution a {
      color: #34D399 !important;
    }
  </style>
</head>
<body>
  <div id="map"></div>
  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <script>
    (function() {
      if (typeof L === 'undefined') {
        if (window.FawleshoMap) {
          window.FawleshoMap.onLeafletUnavailable();
        }
        return;
      }

      var map = L.map('map', {
        zoomControl: true,
        attributionControl: true
      }).setView([7.0504, 38.4840], 13);

      var darkTiles = L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
        maxZoom: 19,
        subdomains: 'abcd',
        attribution: '&copy; OpenStreetMap &copy; CARTO'
      });

      var osmFallbackAdded = false;
      darkTiles.on('tileerror', function() {
        if (!osmFallbackAdded) {
          osmFallbackAdded = true;
          L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; OpenStreetMap contributors'
          }).addTo(map);
        }
      });
      darkTiles.addTo(map);

      var markersLayer = L.layerGroup().addTo(map);
      var lastIdsKey = '';

      window.updateStations = function(stations, selectedId) {
        if (!Array.isArray(stations)) return;
        markersLayer.clearLayers();
        var bounds = [];
        var idsKey = stations.map(function(s) { return s.id; }).join(',');

        stations.forEach(function(st) {
          var isSelected = st.id === selectedId;
          var size = isSelected ? 34 : 28;
          var html = '<div class="fawlesho-pin' + (isSelected ? ' selected' : '') +
            '" style="width:' + size + 'px;height:' + size + 'px;background:' + st.color +
            ';border:2px solid #F4FAF6;">' + st.badge + '</div>';
          var icon = L.divIcon({
            className: '',
            html: html,
            iconSize: [size, size],
            iconAnchor: [size / 2, size / 2]
          });
          var marker = L.marker([st.lat, st.lng], { icon: icon });
          marker.on('click', function() {
            if (window.FawleshoMap) {
              window.FawleshoMap.onStationSelected(st.id);
            }
          });
          marker.addTo(markersLayer);
          bounds.push([st.lat, st.lng]);
        });

        if (idsKey !== lastIdsKey) {
          if (bounds.length > 1) {
            map.fitBounds(bounds, { padding: [32, 32], maxZoom: 14 });
          } else if (bounds.length === 1) {
            map.setView(bounds[0], 14);
          }
          lastIdsKey = idsKey;
        }
      };
    })();
  </script>
</body>
</html>
""".trimIndent()

@Composable
private fun HawassaCorridorVectorMap(
    stations: List<Station>,
    focusedStation: Station?,
    onPinClick: (Station) -> Unit,
    modifier: Modifier = Modifier
) {
    val minLat = 7.018
    val maxLat = 7.092
    val minLng = 38.465
    val maxLng = 38.508

    BoxWithConstraints(modifier = modifier.background(ForestVoid)) {
        val mapWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val mapHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle coordinate grid
            val stepX = size.width / 6f
            val stepY = size.height / 6f
            for (i in 1..5) {
                drawLine(
                    color = ForestBorder.copy(alpha = 0.35f),
                    start = Offset(stepX * i, 0f),
                    end = Offset(stepX * i, size.height),
                    strokeWidth = 1f
                )
                drawLine(
                    color = ForestBorder.copy(alpha = 0.35f),
                    start = Offset(0f, stepY * i),
                    end = Offset(size.width, stepY * i),
                    strokeWidth = 1f
                )
            }

            // Lake Hawassa shoreline along West edge
            val lakePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.22f, 0f)
                cubicTo(
                    size.width * 0.16f, size.height * 0.30f,
                    size.width * 0.28f, size.height * 0.62f,
                    size.width * 0.17f, size.height
                )
                lineTo(0f, size.height)
                close()
            }
            drawPath(lakePath, color = Color(0xFF0D2B36))
            drawPath(lakePath, color = CyanInfo.copy(alpha = 0.28f), style = Stroke(width = 3f))

            // Major Hawassa arterial roads (Tikurwuha -> Main Road -> Dilla, and Piassa -> University)
            drawLine(
                color = ForestCardElevated,
                start = Offset(size.width * 0.30f, size.height * 0.06f),
                end = Offset(size.width * 0.38f, size.height * 0.94f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ForestCardElevated,
                start = Offset(size.width * 0.24f, size.height * 0.54f),
                end = Offset(size.width * 0.88f, size.height * 0.44f),
                strokeWidth = 12f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ForestCardElevated,
                start = Offset(size.width * 0.38f, size.height * 0.48f),
                end = Offset(size.width * 0.86f, size.height * 0.88f),
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )
        }

        // Lake Hawassa label
        Text(
            text = "LAKE\nHAWASSA",
            style = MaterialTheme.typography.labelSmall,
            color = CyanInfo.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
        )

        stations.forEach { station ->
            val normX = ((station.longitude - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.18f, 0.92f)
            val normY = (1f - ((station.latitude - minLat) / (maxLat - minLat)).toFloat()).coerceIn(0.08f, 0.92f)
            val isSelected = focusedStation?.id == station.id

            val pinColor = when {
                !station.canJoinQueue -> CoralHeavy
                station.parsedFuelStatus == FuelStatus.LIMITED || station.carsInQueue > 14 -> AmberModerate
                else -> EmeraldPrimary
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (normX * mapWidth).roundToInt() - 36,
                            y = (normY * mapHeight).roundToInt() - 36
                        )
                    }
                    .size(48.dp)
                    .clickable { onPinClick(station) }
                    .testTag("map_pin_${station.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = if (isSelected) pinColor else ForestCard,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(if (isSelected) 38.dp else 30.dp)
                        .border(2.dp, pinColor, CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.LocalGasStation,
                            contentDescription = station.name,
                            tint = if (isSelected) ForestVoid else pinColor,
                            modifier = Modifier.size(if (isSelected) 20.dp else 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStationsPlaceholder(onResetFilter: () -> Unit) {
    Surface(
        color = ForestCard,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ForestBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalGasStation,
                contentDescription = null,
                tint = EmeraldSoft,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No matching Hawassa stations",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "Clear your area filter or search text to view all 15 active Hawassa stations.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = "Show All Stations",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldSoft,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable(onClick = onResetFilter)
                    .padding(8.dp)
            )
        }
    }
}
