package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class VehicleType(val label: String, val defaultLiters: Int) {
    SEDAN("Sedan / Taxi", 35),
    BAJAJ("Bajaj (3-Wheeler)", 10),
    MINIBUS("Minibus / HiAce", 55),
    SUV_PICKUP("Pickup / SUV", 65),
    TRUCK("Commercial Truck", 120),
    MOTORCYCLE("Motorcycle", 8);

    companion object {
        fun safeValueOf(raw: String): VehicleType =
            entries.firstOrNull { it.name == raw } ?: SEDAN
    }
}

enum class StationBrand(val displayName: String, val shortBadge: String) {
    TOTAL_ENERGIES("TotalEnergies", "TOTAL"),
    OLA_ENERGY("OLA Energy / Oilibya", "OLA"),
    YETEBABERUT("Yetebaberut (YBP)", "YBP"),
    GOMEJU("Gomeju Oil", "GOMEJU"),
    NOC("NOC Ethiopia", "NOC"),
    HABESHA("Habesha Oil", "HABESHA"),
    TAF_OIL("TAF Oil Ethiopia", "TAF"),
    GLOBAL_OIL("Global Oil", "GLOBAL");

    companion object {
        fun safeValueOf(raw: String): StationBrand =
            entries.firstOrNull { it.name == raw } ?: TOTAL_ENERGIES
    }
}

enum class FuelStatus(val label: String) {
    AVAILABLE("Benzine & Diesel Available"),
    LIMITED("Low Fuel Remaining"),
    OUT("Fuel Depleted");

    companion object {
        fun safeValueOf(raw: String): FuelStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class StationOperationalStatus(val label: String) {
    OPEN("Open"),
    PAUSED("Queue Paused"),
    CLOSED("Closed");

    companion object {
        fun safeValueOf(raw: String): StationOperationalStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class FuelType(val label: String) {
    BENZINE("Benzine (Gasoline)"),
    DIESEL("Diesel (Nafta)");

    companion object {
        fun safeValueOf(raw: String): FuelType =
            entries.firstOrNull { it.name == raw } ?: BENZINE
    }
}

enum class TicketStatus(val label: String) {
    WAITING("Waiting in Virtual Queue"),
    CALLED("Called • Proceed to Station"),
    CHECKED_IN("Checked In at Forecourt"),
    REFUELING("Refueling in Progress"),
    COMPLETED("Completed Today"),
    CANCELLED("Cancelled");

    val isActive: Boolean
        get() = this == WAITING || this == CALLED || this == CHECKED_IN || this == REFUELING

    companion object {
        fun safeValueOf(raw: String): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class IssueCategory(val label: String) {
    ROAD_BLOCKED("Road Bottleneck / Spillover"),
    PUMP_DOWN("Pump Technical Issue"),
    FUEL_EMPTY("Tank Empty / Discrepancy"),
    QUEUE_MISMATCH("Serving Number Mismatch"),
    OTHER("Other Field Update");

    companion object {
        fun safeValueOf(raw: String): IssueCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class DriverProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phoneNumber: String = "+251",
    val plateNumber: String = "",
    val vehicleType: String = VehicleType.SEDAN.name,
    val dailyQuotaDateEat: String = EatTimeUtils.todayDateEat(),
    val dailyRefillUsed: Boolean = false,
    val lastRefillStationName: String? = null,
    val lastRefillReceiptCode: String? = null,
    val coordinatorOverrideActive: Boolean = false,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedVehicleType: VehicleType
        get() = VehicleType.safeValueOf(vehicleType)

    val isEligibleToday: Boolean
        get() = !dailyRefillUsed || dailyQuotaDateEat != EatTimeUtils.todayDateEat()
}

@Keep
@IgnoreExtraProperties
data class Station(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val brand: String = StationBrand.TOTAL_ENERGIES.name,
    val area: String = "",
    val landmark: String = "",
    val plusCode: String? = null,
    val latitude: Double = 7.0504,
    val longitude: Double = 38.4815,
    val fuelStatus: String = FuelStatus.AVAILABLE.name,
    val stationStatus: String = StationOperationalStatus.OPEN.name,
    val carsInQueue: Long = 0L,
    val estimatedWaitMinutes: Long = 0L,
    val currentServingNumber: Long = 1L,
    val nextTicketNumber: Long = 1L,
    val twentyFourHours: Boolean = false,
    val coordinatorNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedBrand: StationBrand get() = StationBrand.safeValueOf(brand)
    val parsedFuelStatus: FuelStatus get() = FuelStatus.safeValueOf(fuelStatus)
    val parsedStationStatus: StationOperationalStatus get() = StationOperationalStatus.safeValueOf(stationStatus)

    val canJoinQueue: Boolean
        get() = parsedStationStatus == StationOperationalStatus.OPEN &&
            parsedFuelStatus != FuelStatus.OUT
}

@Keep
@IgnoreExtraProperties
data class QueueTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stationId: String = "",
    val stationName: String = "",
    val stationArea: String = "",
    val ticketCode: String = "#Q-001",
    val queueNumber: Long = 1L,
    val currentServingNumber: Long = 1L,
    val arrivalWindow: String = "",
    val fuelType: String = FuelType.BENZINE.name,
    val estimatedWaitMinutes: Long = 0L,
    val status: String = TicketStatus.WAITING.name,
    val quotaDateEat: String = EatTimeUtils.todayDateEat(),
    val plateNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedFuelType: FuelType get() = FuelType.safeValueOf(fuelType)
    val parsedStatus: TicketStatus get() = TicketStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class RefillLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stationId: String = "",
    val stationName: String = "",
    val fuelType: String = FuelType.BENZINE.name,
    val ticketCode: String = "",
    val receiptCode: String = "",
    val plateNumber: String = "",
    val refillDateEat: String = EatTimeUtils.todayDateEat(),
    val litersEstimate: Long = 35L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedFuelType: FuelType get() = FuelType.safeValueOf(fuelType)
}

@Keep
@IgnoreExtraProperties
data class IssueReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stationId: String = "",
    val stationName: String = "",
    val category: String = IssueCategory.OTHER.name,
    val notes: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actor: String = "DRIVER",
    val eventType: String = "",
    val summary: String = "",
    val stationId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

object EatTimeUtils {
    private val eatTz: TimeZone = TimeZone.getTimeZone("Africa/Addis_Ababa")

    fun todayDateEat(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = eatTz
        }
        return formatter.format(Calendar.getInstance(eatTz).time)
    }

    fun formatEatTime(cal: Calendar): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = eatTz
        }
        return formatter.format(cal.time)
    }

    fun computeArrivalWindow(waitMinutes: Int): String {
        val start = Calendar.getInstance(eatTz).apply {
            add(Calendar.MINUTE, (waitMinutes - 5).coerceAtLeast(2))
        }
        val end = Calendar.getInstance(eatTz).apply {
            add(Calendar.MINUTE, waitMinutes + 10)
        }
        return "${formatEatTime(start)} – ${formatEatTime(end)} EAT"
    }

    fun countdownToMidnightEat(): String {
        val now = Calendar.getInstance(eatTz)
        val midnight = Calendar.getInstance(eatTz).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = (midnight.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        val hours = diffMillis / (1000 * 60 * 60)
        val minutes = (diffMillis / (1000 * 60)) % 60
        val seconds = (diffMillis / 1000) % 60
        return String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
    }
}

object HawassaStationsSeed {
    data class SeedStation(
        val id: String,
        val name: String,
        val brand: StationBrand,
        val area: String,
        val landmark: String,
        val plusCode: String?,
        val latitude: Double,
        val longitude: Double,
        val fuelStatus: FuelStatus,
        val stationStatus: StationOperationalStatus,
        val carsInQueue: Long,
        val estimatedWaitMinutes: Long,
        val currentServingNumber: Long,
        val nextTicketNumber: Long,
        val twentyFourHours: Boolean,
        val coordinatorNote: String? = null
    )

    val stations: List<SeedStation> = listOf(
        // 1. TotalEnergies (5 locations)
        SeedStation(
            id = "total_menaheria",
            name = "TotalEnergies Awassa Menaheria Akabai Service Station",
            brand = StationBrand.TOTAL_ENERGIES,
            area = "Menaheria",
            landmark = "Menaheria area, near A8 road",
            plusCode = null,
            latitude = 7.0562,
            longitude = 38.4815,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 14L,
            estimatedWaitMinutes = 25L,
            currentServingNumber = 28L,
            nextTicketNumber = 42L,
            twentyFourHours = false,
            coordinatorNote = "Stay clear of A8 main junction until #Q-038 is called."
        ),
        SeedStation(
            id = "total_piassa",
            name = "TotalEnergies Awassa Piassa Service Station",
            brand = StationBrand.TOTAL_ENERGIES,
            area = "Piassa",
            landmark = "Piassa Street area",
            plusCode = null,
            latitude = 7.0504,
            longitude = 38.4765,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 19L,
            estimatedWaitMinutes = 34L,
            currentServingNumber = 51L,
            nextTicketNumber = 70L,
            twentyFourHours = false,
            coordinatorNote = "Piassa side-lane staging active; no double-parking."
        ),
        SeedStation(
            id = "total_university",
            name = "TotalEnergies Awassa University Road Service Station",
            brand = StationBrand.TOTAL_ENERGIES,
            area = "University Road",
            landmark = "University Road area",
            plusCode = null,
            latitude = 7.0518,
            longitude = 38.4932,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 8L,
            estimatedWaitMinutes = 15L,
            currentServingNumber = 19L,
            nextTicketNumber = 27L,
            twentyFourHours = false
        ),
        SeedStation(
            id = "total_dilla",
            name = "Total Awassa Dilla Road S/S Service Station",
            brand = StationBrand.TOTAL_ENERGIES,
            area = "Dilla Road",
            landmark = "Towards Dilla road",
            plusCode = null,
            latitude = 7.0245,
            longitude = 38.4782,
            fuelStatus = FuelStatus.LIMITED,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 11L,
            estimatedWaitMinutes = 20L,
            currentServingNumber = 34L,
            nextTicketNumber = 45L,
            twentyFourHours = false,
            coordinatorNote = "Benzine low; diesel tank normal."
        ),
        SeedStation(
            id = "total_mobil",
            name = "Total Energies Hawassa Mobil",
            brand = StationBrand.TOTAL_ENERGIES,
            area = "Main Road",
            landmark = "Hawassa Mobil Junction (3F7J+PMW)",
            plusCode = "3F7J+PMW",
            latitude = 7.0643,
            longitude = 38.4817,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 6L,
            estimatedWaitMinutes = 12L,
            currentServingNumber = 14L,
            nextTicketNumber = 20L,
            twentyFourHours = false
        ),
        // 2. OLA Energy / Oilibya (2 locations)
        SeedStation(
            id = "ola_tikurwuha",
            name = "OLA Energy Awassa Tikurwuha",
            brand = StationBrand.OLA_ENERGY,
            area = "Tikurwuha",
            landmark = "Tikurwuha area (24h)",
            plusCode = null,
            latitude = 7.0815,
            longitude = 38.4740,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 5L,
            estimatedWaitMinutes = 10L,
            currentServingNumber = 62L,
            nextTicketNumber = 67L,
            twentyFourHours = true,
            coordinatorNote = "24-hour highway pumps open; fast flow."
        ),
        SeedStation(
            id = "oilibya_main",
            name = "Olibiya (Main Road)",
            brand = StationBrand.OLA_ENERGY,
            area = "Main Road",
            landmark = "Main Road area (24h)",
            plusCode = null,
            latitude = 7.0468,
            longitude = 38.4795,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 22L,
            estimatedWaitMinutes = 38L,
            currentServingNumber = 80L,
            nextTicketNumber = 102L,
            twentyFourHours = true
        ),
        // 3. Yetebaberut Beherawi Petroleum (2 locations)
        SeedStation(
            id = "ybp_loc1",
            name = "Yetebaberut Beherawi Petroleum — Location 1",
            brand = StationBrand.YETEBABERUT,
            area = "Atote",
            landmark = "South Hawassa (2GF2+995)",
            plusCode = "2GF2+995",
            latitude = 7.0234,
            longitude = 38.5009,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 9L,
            estimatedWaitMinutes = 18L,
            currentServingNumber = 21L,
            nextTicketNumber = 30L,
            twentyFourHours = false
        ),
        SeedStation(
            id = "ybp_loc2",
            name = "Yetebaberut Beherawi Petroleum — Location 2",
            brand = StationBrand.YETEBABERUT,
            area = "Tabor",
            landmark = "North-East Hawassa (3FPP+CVH)",
            plusCode = "3FPP+CVH",
            latitude = 7.0861,
            longitude = 38.4872,
            fuelStatus = FuelStatus.LIMITED,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 16L,
            estimatedWaitMinutes = 28L,
            currentServingNumber = 40L,
            nextTicketNumber = 56L,
            twentyFourHours = false
        ),
        // 4. Gomeju Gas Station (2 locations)
        SeedStation(
            id = "gomeju_loc1",
            name = "Gomeju Gas Station — Location 1",
            brand = StationBrand.GOMEJU,
            area = "Tabor",
            landmark = "East Corridor (2FMX+Q8)",
            plusCode = "2FMX+Q8",
            latitude = 7.0344,
            longitude = 38.4983,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 4L,
            estimatedWaitMinutes = 8L,
            currentServingNumber = 11L,
            nextTicketNumber = 15L,
            twentyFourHours = false
        ),
        SeedStation(
            id = "gomeju_loc2",
            name = "Gomeju Gas Station — Location 2",
            brand = StationBrand.GOMEJU,
            area = "Atote",
            landmark = "Atote Junction (2GF2+W67)",
            plusCode = "2GF2+W67",
            latitude = 7.0248,
            longitude = 38.5006,
            fuelStatus = FuelStatus.OUT,
            stationStatus = StationOperationalStatus.CLOSED,
            carsInQueue = 0L,
            estimatedWaitMinutes = 0L,
            currentServingNumber = 18L,
            nextTicketNumber = 18L,
            twentyFourHours = false,
            coordinatorNote = "Awaiting tanker delivery; check back later."
        ),
        // 5. Other Stations (4 locations)
        SeedStation(
            id = "noc_hawassa",
            name = "NOC Gas Station (Hawassa)",
            brand = StationBrand.NOC,
            area = "Main Road",
            landmark = "Central Hawassa Main Road",
            plusCode = null,
            latitude = 7.0432,
            longitude = 38.4841,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 13L,
            estimatedWaitMinutes = 24L,
            currentServingNumber = 45L,
            nextTicketNumber = 58L,
            twentyFourHours = false
        ),
        SeedStation(
            id = "habesha_gas",
            name = "Habesha Gas Station",
            brand = StationBrand.HABESHA,
            area = "Piassa",
            landmark = "Central East (3F3V+89P)",
            plusCode = "3F3V+89P",
            latitude = 7.0533,
            longitude = 38.4934,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 7L,
            estimatedWaitMinutes = 14L,
            currentServingNumber = 23L,
            nextTicketNumber = 30L,
            twentyFourHours = false
        ),
        SeedStation(
            id = "taf_oil",
            name = "TAF Oil Ethiopia / ታፍ ኦይል ኢትዮጵያ",
            brand = StationBrand.TAF_OIL,
            area = "University Road",
            landmark = "University Corridor (3F4V+V96)",
            plusCode = "3F4V+V96",
            latitude = 7.0572,
            longitude = 38.4934,
            fuelStatus = FuelStatus.LIMITED,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 18L,
            estimatedWaitMinutes = 32L,
            currentServingNumber = 31L,
            nextTicketNumber = 49L,
            twentyFourHours = false,
            coordinatorNote = "Limited Benzine allocation; keep side road clear."
        ),
        SeedStation(
            id = "global_oil",
            name = "Global Oil",
            brand = StationBrand.GLOBAL_OIL,
            area = "Menaheria",
            landmark = "North Corridor (3FFQ+VPF)",
            plusCode = "3FFQ+VPF",
            latitude = 7.0747,
            longitude = 38.4893,
            fuelStatus = FuelStatus.AVAILABLE,
            stationStatus = StationOperationalStatus.OPEN,
            carsInQueue = 3L,
            estimatedWaitMinutes = 7L,
            currentServingNumber = 9L,
            nextTicketNumber = 12L,
            twentyFourHours = false
        )
    )
}
