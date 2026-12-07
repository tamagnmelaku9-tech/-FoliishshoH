package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FawleshoRepository
import com.example.data.MapsGroundingService
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.data.signOut
import com.example.domain.Station
import com.example.ui.FawleshoViewModel
import com.example.ui.MainTab
import com.example.ui.MapsLookupState
import com.example.ui.UiState
import com.example.ui.components.CoordinatorSyncSimulatorSheet
import com.example.ui.components.StationDetailSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DailyLimitScreen
import com.example.ui.screens.DriverOnboardingScreen
import com.example.ui.screens.PassScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StationsScreen
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ForestCard
import com.example.ui.theme.ForestSlate
import com.example.ui.theme.ForestVoid
import com.example.ui.theme.FawleshoTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mandatory App Check wiring with launch intent BEFORE setContent or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            FawleshoTheme {
                FawleshoRootApp()
            }
        }
    }
}

@Composable
fun FawleshoRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (!autoSignInChecked && user == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ForestVoid),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = EmeraldPrimary)
        }
    } else if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            FawleshoDriverScaffold(
                currentUserId = uid,
                defaultDisplayName = user.displayName.orEmpty(),
                userEmail = user.email,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FawleshoDriverScaffold(
    currentUserId: String,
    defaultDisplayName: String,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val viewModel: FawleshoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FawleshoViewModel(
                    repository = FawleshoRepository(db),
                    mapsGroundingService = MapsGroundingService(),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedArea by viewModel.selectedArea.collectAsStateWithLifecycle()
    val isMapView by viewModel.isMapView.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val mapsLookupStates by viewModel.mapsLookupStates.collectAsStateWithLifecycle()
    val eatCountdown by viewModel.eatMidnightCountdown.collectAsStateWithLifecycle()

    val driverState by viewModel.driverState.collectAsStateWithLifecycle()
    val stationsState by viewModel.stationsState.collectAsStateWithLifecycle()
    val ticketsState by viewModel.ticketsState.collectAsStateWithLifecycle()
    val refillLogsState by viewModel.refillLogsState.collectAsStateWithLifecycle()
    val syncEventsState by viewModel.syncEventsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedStationForSheet by remember { mutableStateOf<Station?>(null) }
    var showSyncSimulator by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Ensure Back press on secondary tabs returns cleanly to Stations home tab
    BackHandler(enabled = selectedTab != MainTab.STATIONS && selectedStationForSheet == null) {
        viewModel.selectTab(MainTab.STATIONS)
    }

    when (val dState = driverState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ForestVoid),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                    Text(
                        text = "Syncing Hawassa Driver Pass...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ForestVoid)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Unable to sync driver data",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = dState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = ForestVoid
                        )
                    ) {
                        Text("Return to Sign In")
                    }
                }
            }
        }

        is UiState.Success -> {
            val driver = dState.data
            if (driver == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ForestVoid),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            } else if (!driver.onboardingCompleted) {
                DriverOnboardingScreen(
                    existingProfile = driver,
                    isSaving = isMutating,
                    onSaveProfile = { name, phone, plate, type ->
                        viewModel.saveDriverProfile(name, phone, plate, type)
                    }
                )
            } else {
                val stations = (stationsState as? UiState.Success)?.data.orEmpty()
                val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
                val refillLogs = (refillLogsState as? UiState.Success)?.data.orEmpty()
                val syncEvents = (syncEventsState as? UiState.Success)?.data.orEmpty()
                val activeTicket = tickets.firstOrNull { it.parsedStatus.isActive }

                // Keep selectedStationForSheet refreshed from live Firestore stream
                val liveSelectedStation = selectedStationForSheet?.let { sel ->
                    stations.firstOrNull { it.id == sel.id } ?: sel
                }

                Scaffold(
                    containerColor = ForestVoid,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ForestSlate,
                                titleContentColor = TextPrimary
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "ፎሊሾ",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSoft
                                    )
                                    Surface(
                                        color = ForestCard,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Hawassa Drivers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showSyncSimulator = true },
                                    modifier = Modifier.testTag("topbar_sync_simulator_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = "Open Coordinator Sync Simulator",
                                        tint = CyanInfo
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = ForestSlate,
                            contentColor = TextPrimary
                        ) {
                            val navColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldSoft,
                                selectedTextColor = EmeraldSoft,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )

                            NavigationBarItem(
                                selected = selectedTab == MainTab.STATIONS,
                                onClick = { viewModel.selectTab(MainTab.STATIONS) },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == MainTab.STATIONS) {
                                            Icons.Filled.LocalGasStation
                                        } else {
                                            Icons.Outlined.LocalGasStation
                                        },
                                        contentDescription = "Stations"
                                    )
                                },
                                label = { Text("Stations") },
                                colors = navColors,
                                modifier = Modifier.testTag("nav_stations")
                            )

                            NavigationBarItem(
                                selected = selectedTab == MainTab.PASS,
                                onClick = { viewModel.selectTab(MainTab.PASS) },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == MainTab.PASS) {
                                            Icons.Filled.ConfirmationNumber
                                        } else {
                                            Icons.Outlined.ConfirmationNumber
                                        },
                                        contentDescription = "My Pass"
                                    )
                                },
                                label = { Text("My Pass") },
                                colors = navColors,
                                modifier = Modifier.testTag("nav_pass")
                            )

                            NavigationBarItem(
                                selected = selectedTab == MainTab.RULES,
                                onClick = { viewModel.selectTab(MainTab.RULES) },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == MainTab.RULES) {
                                            Icons.AutoMirrored.Filled.Rule
                                        } else {
                                            Icons.AutoMirrored.Outlined.Rule
                                        },
                                        contentDescription = "Daily Limit"
                                    )
                                },
                                label = { Text("Daily Limit") },
                                colors = navColors,
                                modifier = Modifier.testTag("nav_rules")
                            )

                            NavigationBarItem(
                                selected = selectedTab == MainTab.PROFILE,
                                onClick = { viewModel.selectTab(MainTab.PROFILE) },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == MainTab.PROFILE) {
                                            Icons.Filled.Person
                                        } else {
                                            Icons.Outlined.Person
                                        },
                                        contentDescription = "Profile"
                                    )
                                },
                                label = { Text("Profile") },
                                colors = navColors,
                                modifier = Modifier.testTag("nav_profile")
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            MainTab.STATIONS -> StationsScreen(
                                driver = driver,
                                stations = stations,
                                activeTicket = activeTicket,
                                eatCountdown = eatCountdown,
                                searchQuery = searchQuery,
                                selectedArea = selectedArea,
                                isMapView = isMapView,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectArea = viewModel::selectArea,
                                onSetMapView = viewModel::setMapView,
                                onSelectStation = { selectedStationForSheet = it },
                                onViewPassClick = { viewModel.selectTab(MainTab.PASS) }
                            )

                            MainTab.PASS -> PassScreen(
                                driver = driver,
                                activeTicket = activeTicket,
                                stations = stations,
                                refillLogs = refillLogs,
                                eatCountdown = eatCountdown,
                                isMutating = isMutating,
                                onAdvanceTicket = { ticket, newStatus, st ->
                                    viewModel.advanceTicketStatus(ticket, newStatus, st, driver)
                                },
                                onBrowseStations = { viewModel.selectTab(MainTab.STATIONS) }
                            )

                            MainTab.RULES -> DailyLimitScreen(
                                driver = driver,
                                activeTicket = activeTicket,
                                refillLogs = refillLogs,
                                syncEvents = syncEvents,
                                eatCountdown = eatCountdown
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                driver = driver,
                                userEmail = userEmail,
                                isSaving = isMutating,
                                onSaveProfile = { name, phone, plate, type ->
                                    viewModel.saveDriverProfile(name, phone, plate, type)
                                },
                                onOpenSyncSimulator = { showSyncSimulator = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }

                if (liveSelectedStation != null) {
                    StationDetailSheet(
                        station = liveSelectedStation,
                        driver = driver,
                        activeTicket = activeTicket,
                        isMutating = isMutating,
                        mapsLookupState = mapsLookupStates[liveSelectedStation.id] ?: MapsLookupState.Idle,
                        onDismiss = { selectedStationForSheet = null },
                        onJoinQueue = { fuelType ->
                            viewModel.joinQueue(
                                station = liveSelectedStation,
                                fuelType = fuelType,
                                driver = driver,
                                activeTicket = activeTicket,
                                onJoined = { selectedStationForSheet = null }
                            )
                        },
                        onLookupMapsInfo = {
                            viewModel.lookupStationMapsInfo(liveSelectedStation)
                        },
                        onReportIssue = { category, notes ->
                            viewModel.reportIssue(liveSelectedStation, category, notes) {
                                selectedStationForSheet = null
                            }
                        },
                        onNavigateToPass = {
                            viewModel.selectTab(MainTab.PASS)
                        }
                    )
                }

                if (showSyncSimulator) {
                    CoordinatorSyncSimulatorSheet(
                        stations = stations,
                        activeTicket = activeTicket,
                        driver = driver,
                        onDismiss = { showSyncSimulator = false },
                        onSimulateStationUpdate = { station, stStatus, fuelStatus, cars, wait, advance, note ->
                            viewModel.simulateCoordinatorStationUpdate(
                                station, stStatus, fuelStatus, cars, wait, advance, note
                            )
                        },
                        onSimulateCallTicket = { ticket, station ->
                            viewModel.simulateCoordinatorCallTicket(ticket, station)
                        },
                        onSimulateResetQuota = {
                            viewModel.simulateCoordinatorResetQuota()
                        }
                    )
                }
            }
        }
    }
}
