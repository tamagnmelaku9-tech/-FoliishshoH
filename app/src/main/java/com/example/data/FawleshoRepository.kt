package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.DriverProfile
import com.example.domain.EatTimeUtils
import com.example.domain.FuelStatus
import com.example.domain.FuelType
import com.example.domain.HawassaStationsSeed
import com.example.domain.IssueCategory
import com.example.domain.IssueReport
import com.example.domain.QueueTicket
import com.example.domain.RefillLog
import com.example.domain.Station
import com.example.domain.StationOperationalStatus
import com.example.domain.SyncEvent
import com.example.domain.TicketStatus
import com.example.domain.VehicleType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

class FawleshoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Driver must be signed in with Google before accessing Foliishsho.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in account changed; refusing cross-user operation.")
        }
        return uid
    }

    fun observeDriverProfile(userId: String): Flow<DriverProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        DriverProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeStations(userId: String): Flow<List<Station>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/stations"
        emitAll(
            db.collection("users").document(uid).collection("stations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Station::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<Station> { it.parsedStationStatus != StationOperationalStatus.OPEN }
                            .thenBy { it.parsedFuelStatus == FuelStatus.OUT }
                            .thenBy { it.estimatedWaitMinutes }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTickets(userId: String): Flow<List<QueueTicket>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/queue_tickets"
        emitAll(
            db.collection("users").document(uid).collection("queue_tickets")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QueueTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRefillLogs(userId: String): Flow<List<RefillLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/refill_logs"
        emitAll(
            db.collection("users").document(uid).collection("refill_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RefillLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSyncEvents(userId: String): Flow<List<SyncEvent>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/sync_events"
        emitAll(
            db.collection("users").document(uid).collection("sync_events")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SyncEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDriverAndStationsSeeded(userId: String, defaultName: String): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val todayEat = EatTimeUtils.todayDateEat()

            if (!userSnap.exists()) {
                val safeName = defaultName.trim().takeIf { it.length >= 2 }?.take(60) ?: "Hawassa Driver"
                val driverPayload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "phoneNumber" to "+251900000000",
                    "plateNumber" to "ET-3-PENDING",
                    "vehicleType" to VehicleType.SEDAN.name,
                    "dailyQuotaDateEat" to todayEat,
                    "dailyRefillUsed" to false,
                    "coordinatorOverrideActive" to false,
                    "onboardingCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(driverPayload).await()
            } else {
                val existingDate = userSnap.getString("dailyQuotaDateEat") ?: todayEat
                val used = userSnap.getBoolean("dailyRefillUsed") ?: false
                if (existingDate != todayEat && used) {
                    userRef.update(
                        mapOf(
                            "dailyQuotaDateEat" to todayEat,
                            "dailyRefillUsed" to false,
                            "coordinatorOverrideActive" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            path = "users/$uid/stations"
            val stationsSnap = userRef.collection("stations").limit(1).get().await()
            if (stationsSnap.isEmpty) {
                val batch = db.batch()
                HawassaStationsSeed.stations.forEach { seed ->
                    val stationRef = userRef.collection("stations").document(seed.id)
                    val stationPayload = mapOf(
                        "userId" to uid,
                        "name" to seed.name,
                        "brand" to seed.brand.name,
                        "area" to seed.area,
                        "landmark" to seed.landmark,
                        "plusCode" to seed.plusCode,
                        "latitude" to seed.latitude,
                        "longitude" to seed.longitude,
                        "fuelStatus" to seed.fuelStatus.name,
                        "stationStatus" to seed.stationStatus.name,
                        "carsInQueue" to seed.carsInQueue,
                        "estimatedWaitMinutes" to seed.estimatedWaitMinutes,
                        "currentServingNumber" to seed.currentServingNumber,
                        "nextTicketNumber" to seed.nextTicketNumber,
                        "twentyFourHours" to seed.twentyFourHours,
                        "coordinatorNote" to seed.coordinatorNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    batch.set(stationRef, stationPayload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDriverProfile(
        userId: String,
        fullName: String,
        phoneNumber: String,
        plateNumber: String,
        vehicleType: VehicleType
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = fullName.trim()
            val cleanPhone = phoneNumber.trim()
            val cleanPlate = plateNumber.trim().uppercase(Locale.US)
            require(cleanName.length in 2..60) { "Driver name must be 2–60 characters." }
            require(cleanPhone.length in 9..20 && cleanPhone.startsWith("+251")) {
                "Enter a valid Ethiopian phone number starting with +251."
            }
            require(cleanPlate.length in 3..20) { "Enter a valid vehicle plate number." }

            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to cleanName,
                    "phoneNumber" to cleanPhone,
                    "plateNumber" to cleanPlate,
                    "vehicleType" to vehicleType.name,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinQueue(
        userId: String,
        station: Station,
        fuelType: FuelType,
        driver: DriverProfile
    ): Result<QueueTicket> {
        var path = "users/$userId/queue_tickets"
        return try {
            val uid = requireUserId(userId)
            require(driver.isEligibleToday) {
                "Daily refill limit reached (0/1 remaining today). Resets at midnight EAT."
            }
            require(station.canJoinQueue) {
                "${station.name} is currently ${station.parsedStationStatus.label.lowercase()}."
            }

            val todayEat = EatTimeUtils.todayDateEat()
            val ticketNum = station.nextTicketNumber.coerceIn(1L, 9999L)
            val ticketCode = String.format(Locale.US, "#Q-%03d", ticketNum)
            val waitMins = (station.estimatedWaitMinutes + 3L).coerceIn(5L, 600L)
            val arrivalWindow = EatTimeUtils.computeArrivalWindow(waitMins.toInt())
            val ticketId = "t_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            path = "users/$uid/queue_tickets/$ticketId"

            val userRef = db.collection("users").document(uid)
            val ticketRef = userRef.collection("queue_tickets").document(ticketId)
            val stationRef = userRef.collection("stations").document(station.id)
            val eventRef = userRef.collection("sync_events").document("evt_${System.currentTimeMillis()}")

            val ticketPayload = mapOf(
                "userId" to uid,
                "stationId" to station.id,
                "stationName" to station.name,
                "stationArea" to station.area,
                "ticketCode" to ticketCode,
                "queueNumber" to ticketNum,
                "currentServingNumber" to station.currentServingNumber,
                "arrivalWindow" to arrivalWindow,
                "fuelType" to fuelType.name,
                "estimatedWaitMinutes" to waitMins,
                "status" to TicketStatus.WAITING.name,
                "quotaDateEat" to todayEat,
                "plateNumber" to driver.plateNumber,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(ticketRef, ticketPayload)
            batch.update(
                stationRef,
                mapOf(
                    "carsInQueue" to (station.carsInQueue + 1L).coerceAtMost(500L),
                    "estimatedWaitMinutes" to waitMins,
                    "nextTicketNumber" to (ticketNum + 1L).coerceAtMost(9999L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                eventRef,
                mapOf(
                    "userId" to uid,
                    "actor" to "DRIVER",
                    "eventType" to "JOIN_QUEUE",
                    "summary" to "Driver ${driver.plateNumber} joined ${station.name} ($ticketCode)",
                    "stationId" to station.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                QueueTicket(
                    id = ticketId,
                    userId = uid,
                    stationId = station.id,
                    stationName = station.name,
                    stationArea = station.area,
                    ticketCode = ticketCode,
                    queueNumber = ticketNum,
                    currentServingNumber = station.currentServingNumber,
                    arrivalWindow = arrivalWindow,
                    fuelType = fuelType.name,
                    estimatedWaitMinutes = waitMins,
                    status = TicketStatus.WAITING.name,
                    quotaDateEat = todayEat,
                    plateNumber = driver.plateNumber
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceTicketStatus(
        userId: String,
        ticket: QueueTicket,
        newStatus: TicketStatus,
        station: Station?,
        driver: DriverProfile
    ): Result<Unit> {
        val path = "users/$userId/queue_tickets/${ticket.id}"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val ticketRef = userRef.collection("queue_tickets").document(ticket.id)
            val eventRef = userRef.collection("sync_events").document("evt_${System.currentTimeMillis()}")
            val batch = db.batch()

            batch.update(
                ticketRef,
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            when (newStatus) {
                TicketStatus.COMPLETED -> {
                    val todayEat = EatTimeUtils.todayDateEat()
                    val receiptCode = "FOL-${todayEat.replace("-", "").takeLast(4)}-${ticket.queueNumber}"
                    val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                    val logRef = userRef.collection("refill_logs").document(logId)

                    batch.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "stationId" to ticket.stationId,
                            "stationName" to ticket.stationName,
                            "fuelType" to ticket.fuelType,
                            "ticketCode" to ticket.ticketCode,
                            "receiptCode" to receiptCode,
                            "plateNumber" to ticket.plateNumber,
                            "refillDateEat" to todayEat,
                            "litersEstimate" to driver.parsedVehicleType.defaultLiters.toLong(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        userRef,
                        mapOf(
                            "dailyQuotaDateEat" to todayEat,
                            "dailyRefillUsed" to true,
                            "lastRefillStationName" to ticket.stationName,
                            "lastRefillReceiptCode" to receiptCode,
                            "coordinatorOverrideActive" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (station != null) {
                        val stationRef = userRef.collection("stations").document(station.id)
                        batch.update(
                            stationRef,
                            mapOf(
                                "carsInQueue" to (station.carsInQueue - 1L).coerceAtLeast(0L),
                                "estimatedWaitMinutes" to (station.estimatedWaitMinutes - 2L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.set(
                        eventRef,
                        mapOf(
                            "userId" to uid,
                            "actor" to "DRIVER",
                            "eventType" to "REFILL_COMPLETED",
                            "summary" to "Refill completed at ${ticket.stationName} • Daily quota locked (0/1)",
                            "stationId" to ticket.stationId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                TicketStatus.CANCELLED -> {
                    if (station != null) {
                        val stationRef = userRef.collection("stations").document(station.id)
                        batch.update(
                            stationRef,
                            mapOf(
                                "carsInQueue" to (station.carsInQueue - 1L).coerceAtLeast(0L),
                                "estimatedWaitMinutes" to (station.estimatedWaitMinutes - 2L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.set(
                        eventRef,
                        mapOf(
                            "userId" to uid,
                            "actor" to "DRIVER",
                            "eventType" to "QUEUE_CANCELLED",
                            "summary" to "Driver cancelled ${ticket.ticketCode} at ${ticket.stationName}",
                            "stationId" to ticket.stationId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                else -> {
                    batch.set(
                        eventRef,
                        mapOf(
                            "userId" to uid,
                            "actor" to "DRIVER",
                            "eventType" to "STATUS_${newStatus.name}",
                            "summary" to "Driver ${ticket.ticketCode} marked ${newStatus.label}",
                            "stationId" to ticket.stationId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportIssue(
        userId: String,
        station: Station,
        category: IssueCategory,
        notes: String
    ): Result<Unit> {
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$userId/issue_reports/$reportId"
        return try {
            val uid = requireUserId(userId)
            val cleanNotes = notes.trim()
            require(cleanNotes.length in 3..300) { "Report notes must be 3–300 characters." }

            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.set(
                userRef.collection("issue_reports").document(reportId),
                mapOf(
                    "userId" to uid,
                    "stationId" to station.id,
                    "stationName" to station.name,
                    "category" to category.name,
                    "notes" to cleanNotes,
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("sync_events").document("evt_${System.currentTimeMillis()}"),
                mapOf(
                    "userId" to uid,
                    "actor" to "DRIVER",
                    "eventType" to "ISSUE_REPORT",
                    "summary" to "Reported ${category.label} at ${station.name}",
                    "stationId" to station.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun simulateCoordinatorStationUpdate(
        userId: String,
        station: Station,
        newStationStatus: StationOperationalStatus,
        newFuelStatus: FuelStatus,
        carsInQueue: Long,
        estimatedWaitMinutes: Long,
        advanceServingBy: Long,
        note: String?
    ): Result<Unit> {
        val path = "users/$userId/stations/${station.id}"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val newServing = (station.currentServingNumber + advanceServingBy).coerceIn(1L, 9999L)
            val payload = mapOf(
                "fuelStatus" to newFuelStatus.name,
                "stationStatus" to newStationStatus.name,
                "carsInQueue" to carsInQueue.coerceIn(0L, 500L),
                "estimatedWaitMinutes" to estimatedWaitMinutes.coerceIn(0L, 600L),
                "currentServingNumber" to newServing,
                "nextTicketNumber" to maxOf(station.nextTicketNumber, newServing + 1L).coerceAtMost(9999L),
                "coordinatorNote" to note?.take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.update(userRef.collection("stations").document(station.id), payload)
            batch.set(
                userRef.collection("sync_events").document("evt_${System.currentTimeMillis()}"),
                mapOf(
                    "userId" to uid,
                    "actor" to "COORDINATOR",
                    "eventType" to "STATION_SYNC",
                    "summary" to "Coordinator set ${station.name}: ${newStationStatus.label} • ${newFuelStatus.label}",
                    "stationId" to station.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun simulateCoordinatorCallTicket(
        userId: String,
        ticket: QueueTicket,
        station: Station?
    ): Result<Unit> {
        val path = "users/$userId/queue_tickets/${ticket.id}"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.update(
                userRef.collection("queue_tickets").document(ticket.id),
                mapOf(
                    "status" to TicketStatus.CALLED.name,
                    "currentServingNumber" to ticket.queueNumber,
                    "estimatedWaitMinutes" to 2L,
                    "arrivalWindow" to "Proceed Now (Within 10 min)",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (station != null) {
                batch.update(
                    userRef.collection("stations").document(station.id),
                    mapOf(
                        "currentServingNumber" to ticket.queueNumber,
                        "coordinatorNote" to "Now serving ${ticket.ticketCode} — proceed to pump lane.",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                userRef.collection("sync_events").document("evt_${System.currentTimeMillis()}"),
                mapOf(
                    "userId" to uid,
                    "actor" to "COORDINATOR",
                    "eventType" to "TICKET_CALLED",
                    "summary" to "Coordinator called ${ticket.ticketCode} at ${ticket.stationName}",
                    "stationId" to ticket.stationId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun simulateCoordinatorResetQuota(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "dailyQuotaDateEat" to EatTimeUtils.todayDateEat(),
                    "dailyRefillUsed" to false,
                    "coordinatorOverrideActive" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("sync_events").document("evt_${System.currentTimeMillis()}"),
                mapOf(
                    "userId" to uid,
                    "actor" to "COORDINATOR",
                    "eventType" to "QUOTA_OVERRIDE",
                    "summary" to "Coordinator dashboard granted daily refill quota override (1/1 Eligible)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
