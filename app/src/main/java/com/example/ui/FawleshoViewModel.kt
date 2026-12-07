package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FawleshoRepository
import com.example.data.MapsGroundingResult
import com.example.data.MapsGroundingService
import com.example.domain.DriverProfile
import com.example.domain.EatTimeUtils
import com.example.domain.FuelStatus
import com.example.domain.FuelType
import com.example.domain.IssueCategory
import com.example.domain.QueueTicket
import com.example.domain.RefillLog
import com.example.domain.Station
import com.example.domain.StationOperationalStatus
import com.example.domain.SyncEvent
import com.example.domain.TicketStatus
import com.example.domain.VehicleType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface MapsLookupState {
    data object Idle : MapsLookupState
    data object Loading : MapsLookupState
    data class Success(val result: MapsGroundingResult) : MapsLookupState
    data class Error(val message: String) : MapsLookupState
}

enum class MainTab(val route: String) {
    STATIONS("stations"),
    PASS("my_pass"),
    RULES("daily_limit"),
    PROFILE("profile")
}

class FawleshoViewModel(
    private val repository: FawleshoRepository,
    private val mapsGroundingService: MapsGroundingService,
    private val currentUserId: String,
    defaultDisplayName: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.STATIONS)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedArea = MutableStateFlow("All")
    val selectedArea: StateFlow<String> = _selectedArea.asStateFlow()

    private val _isMapView = MutableStateFlow(false)
    val isMapView: StateFlow<Boolean> = _isMapView.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _mapsLookupStates = MutableStateFlow<Map<String, MapsLookupState>>(emptyMap())
    val mapsLookupStates: StateFlow<Map<String, MapsLookupState>> = _mapsLookupStates.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val eatMidnightCountdown: StateFlow<String> = flow {
        while (true) {
            emit(EatTimeUtils.countdownToMidnightEat())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = EatTimeUtils.countdownToMidnightEat()
    )

    val driverState: StateFlow<UiState<DriverProfile?>> = repository.observeDriverProfile(currentUserId)
        .map<DriverProfile?, UiState<DriverProfile?>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError("driver profile", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val stationsState: StateFlow<UiState<List<Station>>> = repository.observeStations(currentUserId)
        .map<List<Station>, UiState<List<Station>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError("Hawassa stations", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ticketsState: StateFlow<UiState<List<QueueTicket>>> = repository.observeTickets(currentUserId)
        .map<List<QueueTicket>, UiState<List<QueueTicket>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError("queue tickets", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val refillLogsState: StateFlow<UiState<List<RefillLog>>> = repository.observeRefillLogs(currentUserId)
        .map<List<RefillLog>, UiState<List<RefillLog>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError("refill receipts", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val syncEventsState: StateFlow<UiState<List<SyncEvent>>> = repository.observeSyncEvents(currentUserId)
        .map<List<SyncEvent>, UiState<List<SyncEvent>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError("sync feed", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val res = repository.ensureDriverAndStationsSeeded(currentUserId, defaultDisplayName)
            res.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to sync Hawassa stations.")
            }
        }
    }

    private fun unwrapFirestoreUiError(label: String, error: Throwable): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return UiState.Error(rootError.localizedMessage ?: "Failed to load $label")
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectArea(area: String) {
        _selectedArea.value = area
    }

    fun setMapView(enabled: Boolean) {
        _isMapView.value = enabled
    }

    fun saveDriverProfile(
        fullName: String,
        phoneNumber: String,
        plateNumber: String,
        vehicleType: VehicleType,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveDriverProfile(
                currentUserId, fullName, phoneNumber, plateNumber, vehicleType
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("Driver profile saved & synced.")
                onComplete()
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Could not save profile.")
            }
        }
    }

    fun joinQueue(
        station: Station,
        fuelType: FuelType,
        driver: DriverProfile,
        activeTicket: QueueTicket?,
        onJoined: () -> Unit = {}
    ) {
        if (activeTicket != null) {
            _snackbarMessages.tryEmit("You already have an active queue pass (${activeTicket.ticketCode}).")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.joinQueue(currentUserId, station, fuelType, driver)
            _isMutating.value = false
            result.onSuccess { ticket ->
                _snackbarMessages.tryEmit("Queue Pass ${ticket.ticketCode} issued for ${station.name}")
                _selectedTab.value = MainTab.PASS
                onJoined()
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Could not join queue.")
            }
        }
    }

    fun advanceTicketStatus(
        ticket: QueueTicket,
        newStatus: TicketStatus,
        station: Station?,
        driver: DriverProfile
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.advanceTicketStatus(currentUserId, ticket, newStatus, station, driver)
            _isMutating.value = false
            result.onSuccess {
                val msg = when (newStatus) {
                    TicketStatus.CHECKED_IN -> "Checked in! Station coordinator notified."
                    TicketStatus.REFUELING -> "Marked as refueling at pump."
                    TicketStatus.COMPLETED -> "Refill completed! Daily quota marked 0/1 until midnight EAT."
                    TicketStatus.CANCELLED -> "Queue pass cancelled; slot released."
                    else -> "Status updated."
                }
                _snackbarMessages.tryEmit(msg)
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to update pass status.")
            }
        }
    }

    fun reportIssue(station: Station, category: IssueCategory, notes: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.reportIssue(currentUserId, station, category, notes)
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("Field report synced to Coordinator dashboard.")
                onDone()
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to send report.")
            }
        }
    }

    fun lookupStationMapsInfo(station: Station) {
        val current = _mapsLookupStates.value[station.id]
        if (current is MapsLookupState.Loading) return
        _mapsLookupStates.value = _mapsLookupStates.value + (station.id to MapsLookupState.Loading)
        viewModelScope.launch {
            val result = mapsGroundingService.lookupStationMapsContext(station)
            result.onSuccess { data ->
                _mapsLookupStates.value = _mapsLookupStates.value + (station.id to MapsLookupState.Success(data))
            }.onFailure { err ->
                _mapsLookupStates.value = _mapsLookupStates.value + (
                    station.id to MapsLookupState.Error(
                        err.localizedMessage ?: "Google Maps Grounding unavailable right now."
                    )
                )
            }
        }
    }

    fun simulateCoordinatorStationUpdate(
        station: Station,
        stationStatus: StationOperationalStatus,
        fuelStatus: FuelStatus,
        carsInQueue: Long,
        estimatedWaitMinutes: Long,
        advanceServingBy: Long,
        note: String?
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.simulateCoordinatorStationUpdate(
                currentUserId,
                station,
                stationStatus,
                fuelStatus,
                carsInQueue,
                estimatedWaitMinutes,
                advanceServingBy,
                note
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("Synced Coordinator update for ${station.name}")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Sync simulation failed.")
            }
        }
    }

    fun simulateCoordinatorCallTicket(ticket: QueueTicket, station: Station?) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.simulateCoordinatorCallTicket(currentUserId, ticket, station)
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("Coordinator called ${ticket.ticketCode}! Proceed to station.")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to simulate ticket call.")
            }
        }
    }

    fun simulateCoordinatorResetQuota() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.simulateCoordinatorResetQuota(currentUserId)
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("Coordinator override applied: 1/1 daily refill restored.")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to reset quota.")
            }
        }
    }

    private companion object {
        const val TAG = "FawleshoVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
