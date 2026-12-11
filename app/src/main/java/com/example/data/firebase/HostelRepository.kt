package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AllocationApplication
import com.example.data.model.AuditLog
import com.example.data.model.Hostel
import com.example.data.model.Room
import com.example.data.model.RoommateProfile
import com.example.data.model.StudentNotification
import com.example.data.model.StudentProfile
import com.example.data.seed.CampusCatalog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class HostelRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isCurrentUserAdmin(): Boolean {
        val email = auth.currentUser?.email.orEmpty()
        val verified = auth.currentUser?.isEmailVerified ?: false
        return verified && email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    fun observeStudentProfile(userId: String): Flow<StudentProfile?> = flow {
        if (userId.isBlank()) return@flow
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(StudentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, userId) }
        )
    }.flowOn(Dispatchers.Default)

    fun observeHostels(): Flow<List<Hostel>> = flow {
        val uid = requireUserId()
        val path = "hostels"
        emitAll(
            db.collection("hostels")
                .snapshots()
                .map { snapshot ->
                    val live = snapshot.toObjects(Hostel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    live.ifEmpty { CampusCatalog.sampleHostels }.sortedBy { it.code }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }.flowOn(Dispatchers.Default)

    fun observeRooms(): Flow<List<Room>> = flow {
        val uid = requireUserId()
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .snapshots()
                .map { snapshot ->
                    val live = snapshot.toObjects(Room::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    live.ifEmpty { CampusCatalog.sampleRooms }.sortedWith(
                        compareBy(
                            { it.hostelCode },
                            { it.floor },
                            { it.roomNumber.toIntOrNull() ?: Int.MAX_VALUE },
                            { it.roomNumber }
                        )
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }.flowOn(Dispatchers.Default)

    fun observeMyApplications(userId: String): Flow<List<AllocationApplication>> = flow {
        if (userId.isBlank()) return@flow
        val path = "applications"
        emitAll(
            db.collection("applications")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AllocationApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }.flowOn(Dispatchers.Default)

    fun observeAllApplicationsForAdmin(): Flow<List<AllocationApplication>> = flow {
        val uid = requireUserId()
        val path = "applications"
        emitAll(
            db.collection("applications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AllocationApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }.flowOn(Dispatchers.Default)

    fun observeNotifications(userId: String): Flow<List<StudentNotification>> = flow {
        if (userId.isBlank()) return@flow
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudentNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }.flowOn(Dispatchers.Default)

    fun observeRoommateProfiles(): Flow<List<RoommateProfile>> = flow {
        val uid = requireUserId()
        val path = "roommateProfiles"
        emitAll(
            db.collection("roommateProfiles")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    val live = snapshot.toObjects(RoommateProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    val merged = (live + CampusCatalog.sampleRoommates)
                        .distinctBy { it.userId.ifBlank { it.id } }
                    merged
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }.flowOn(Dispatchers.Default)

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val path = "auditLogs"
        emitAll(
            db.collection("auditLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }.flowOn(Dispatchers.Default)

    suspend fun saveStudentProfile(
        fullName: String,
        email: String,
        phone: String,
        registrationId: String,
        gender: String,
        program: String,
        department: String = "",
        year: String = "",
        bio: String = "",
        studyEnvironment: String,
        sleepSchedule: String,
        cleanlinessLevel: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Full name is required." }
            val cleanEmail = email.trim().take(160)
            require(cleanEmail.length >= 3) { "Valid email is required." }
            val validGender = if (gender == "Girls") "Girls" else "Boys"

            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()

            if (existing.exists()) {
                val updates = mapOf(
                    "fullName" to cleanName,
                    "phone" to phone.trim().take(30),
                    "registrationId" to registrationId.trim().take(40),
                    "gender" to validGender,
                    "program" to program.trim().take(100),
                    "department" to department.trim().take(100),
                    "year" to year.trim().take(30),
                    "bio" to bio.trim().take(300),
                    "studyEnvironment" to studyEnvironment,
                    "sleepSchedule" to sleepSchedule,
                    "cleanlinessLevel" to cleanlinessLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "phone" to phone.trim().take(30),
                    "registrationId" to registrationId.trim().take(40),
                    "gender" to validGender,
                    "program" to program.trim().take(100),
                    "department" to department.trim().take(100),
                    "year" to year.trim().take(30),
                    "bio" to bio.trim().take(300),
                    "studyEnvironment" to studyEnvironment,
                    "sleepSchedule" to sleepSchedule,
                    "cleanlinessLevel" to cleanlinessLevel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishRoommateProfile(
        displayName: String,
        gender: String,
        program: String,
        acPreference: String,
        seaterPreference: Int,
        studyEnvironment: String,
        sleepSchedule: String,
        cleanlinessLevel: String,
        bio: String
    ): Result<Unit> {
        var path = "roommateProfiles/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name is required." }
            val validGender = if (gender == "Girls") "Girls" else "Boys"
            val validAc = if (acPreference == "Non-AC") "Non-AC" else "AC"
            val validSeater = seaterPreference.coerceIn(1, 6).toLong()

            val docRef = db.collection("roommateProfiles").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "gender" to validGender,
                        "program" to program.trim().take(100),
                        "acPreference" to validAc,
                        "seaterPreference" to validSeater,
                        "studyEnvironment" to studyEnvironment,
                        "sleepSchedule" to sleepSchedule,
                        "cleanlinessLevel" to cleanlinessLevel,
                        "bio" to bio.trim().take(240),
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "gender" to validGender,
                        "program" to program.trim().take(100),
                        "acPreference" to validAc,
                        "seaterPreference" to validSeater,
                        "studyEnvironment" to studyEnvironment,
                        "sleepSchedule" to sleepSchedule,
                        "cleanlinessLevel" to cleanlinessLevel,
                        "bio" to bio.trim().take(240),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitApplication(application: AllocationApplication): Result<Unit> {
        var path = "applications"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("applications").document()
            path = docRef.path

            val safeStatus = if (application.matchTier == "waitlist") "waitlisted" else "pending_review"
            val payload = mapOf(
                "userId" to uid,
                "studentName" to application.studentName.trim().ifBlank { "Student" }.take(100),
                "studentEmail" to application.studentEmail.trim().ifBlank { auth.currentUser?.email ?: "student@campus.edu" }.take(160),
                "registrationId" to application.registrationId.trim().take(40),
                "gender" to if (application.gender == "Girls") "Girls" else "Boys",
                "acPreference" to if (application.acPreference == "Non-AC") "Non-AC" else "AC",
                "seaterPreference" to application.seaterPreference.coerceIn(1L, 6L),
                "preferredFloor" to application.preferredFloor.coerceIn(0L, 20L),
                "studyEnvironment" to application.studyEnvironment.take(40),
                "sleepSchedule" to application.sleepSchedule.take(40),
                "cleanlinessLevel" to application.cleanlinessLevel.take(40),
                "roommatePreference" to application.roommatePreference.take(200),
                "specialRequirements" to application.specialRequirements.take(400),
                "recommendedRoomId" to application.recommendedRoomId.take(128),
                "recommendedHostelCode" to application.recommendedHostelCode.take(20),
                "recommendedRoomNumber" to application.recommendedRoomNumber.take(20),
                "matchScore" to application.matchScore.coerceIn(0L, 100L),
                "aiExplanation" to application.aiExplanation.take(1000),
                "matchTier" to application.matchTier,
                "alternativeNote" to application.alternativeNote.take(500),
                "status" to safeStatus,
                "assignedRoomId" to "",
                "assignedHostelCode" to "",
                "assignedRoomNumber" to "",
                "assignedBedNumber" to "",
                "adminNotes" to "",
                "reviewedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            notifRef.set(
                mapOf(
                    "title" to if (safeStatus == "waitlisted") "Added to Priority Waitlist" else "SmartMatch Application Submitted",
                    "message" to if (safeStatus == "waitlisted") {
                        "Your preferences have been queued on the waitlist for Admin review."
                    } else {
                        "SmartMatch recommended ${application.recommendedHostelCode} Room ${application.recommendedRoomNumber} (${application.matchScore}% match). Awaiting Admin approval."
                    },
                    "category" to "application",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestRoomChange(applicationId: String, reason: String): Result<Unit> {
        val path = "applications/$applicationId"
        return try {
            val uid = requireUserId()
            require(applicationId.isNotBlank()) { "Application ID is required." }
            val cleanReason = reason.trim().take(400)
            require(cleanReason.isNotEmpty()) { "Please describe your room change reason." }

            db.collection("applications").document(applicationId).update(
                mapOf(
                    "status" to "change_requested",
                    "specialRequirements" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(uid).collection("notifications").document().set(
                mapOf(
                    "title" to "Room Change Request Sent",
                    "message" to "Your room transfer request has been submitted for Warden/Admin review.",
                    "category" to "transfer",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notifications").document(notificationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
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

    suspend fun adminApproveOrModifyApplication(
        application: AllocationApplication,
        selectedRoom: Room,
        bedNumber: String,
        adminNotes: String
    ): Result<Unit> {
        val path = "applications/${application.id}"
        return try {
            val adminUid = requireUserId()
            val adminEmail = auth.currentUser?.email ?: ADMIN_EMAIL
            require(application.id.isNotBlank()) { "Application ID missing." }
            require(selectedRoom.availableBeds > 0L && selectedRoom.status == "available") {
                "Selected room ${selectedRoom.hostelCode} ${selectedRoom.roomNumber} has no available beds."
            }

            db.collection("applications").document(application.id).update(
                mapOf(
                    "status" to "approved",
                    "assignedRoomId" to selectedRoom.id,
                    "assignedHostelCode" to selectedRoom.hostelCode,
                    "assignedRoomNumber" to selectedRoom.roomNumber,
                    "assignedBedNumber" to bedNumber.trim().ifBlank { "Bed-A" }.take(20),
                    "adminNotes" to adminNotes.trim().ifBlank { "Approved by Hostel Administration." }.take(500),
                    "reviewedBy" to adminEmail.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Decrement live bed availability if room exists in Firestore
            val roomDocRef = db.collection("rooms").document(selectedRoom.id)
            val roomSnap = roomDocRef.get().await()
            if (roomSnap.exists()) {
                val currOccupied = (roomSnap.getLong("occupiedBeds") ?: selectedRoom.occupiedBeds)
                val totalBeds = (roomSnap.getLong("totalBeds") ?: selectedRoom.totalBeds)
                val newOccupied = (currOccupied + 1L).coerceAtMost(totalBeds)
                val newAvailable = (totalBeds - newOccupied).coerceAtLeast(0L)
                roomDocRef.update(
                    mapOf(
                        "occupiedBeds" to newOccupied,
                        "availableBeds" to newAvailable,
                        "status" to if (newAvailable == 0L) "full" else "available",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Notify student
            db.collection("users").document(application.userId).collection("notifications").document().set(
                mapOf(
                    "title" to "Hostel Room Confirmed!",
                    "message" to "Admin approved your allocation: ${selectedRoom.hostelCode} Room ${selectedRoom.roomNumber} (${bedNumber.ifBlank { "Bed-A" }}).",
                    "category" to "approved",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Audit log
            db.collection("auditLogs").document().set(
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "APPROVED_ALLOCATION",
                    "applicationId" to application.id,
                    "targetUserId" to application.userId,
                    "details" to "Allocated ${selectedRoom.hostelCode} Room ${selectedRoom.roomNumber} (${bedNumber.ifBlank { "Bed-A" }}) to ${application.studentName}",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun adminRejectApplication(
        application: AllocationApplication,
        reason: String
    ): Result<Unit> {
        val path = "applications/${application.id}"
        return try {
            val adminUid = requireUserId()
            val adminEmail = auth.currentUser?.email ?: ADMIN_EMAIL
            val cleanReason = reason.trim().ifBlank { "Application declined by Hostel Admin." }.take(500)

            db.collection("applications").document(application.id).update(
                mapOf(
                    "status" to "rejected",
                    "assignedRoomId" to "",
                    "assignedHostelCode" to "",
                    "assignedRoomNumber" to "",
                    "assignedBedNumber" to "",
                    "adminNotes" to cleanReason,
                    "reviewedBy" to adminEmail.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(application.userId).collection("notifications").document().set(
                mapOf(
                    "title" to "Application Status Updated",
                    "message" to "Hostel Admin reviewed your request: $cleanReason",
                    "category" to "alert",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("auditLogs").document().set(
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "REJECTED_APPLICATION",
                    "applicationId" to application.id,
                    "targetUserId" to application.userId,
                    "details" to "Declined request for ${application.studentName}: $cleanReason",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun seedCampusCatalogIfAdmin(): Result<Unit> {
        return try {
            requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(IllegalStateException("Only Hostel Administrators can sync the campus catalog."))
            }
            val chunks = withContext(Dispatchers.Default) {
                val operations = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
                CampusCatalog.sampleHostels.forEach { hostel ->
                    val ref = db.collection("hostels").document(hostel.id)
                    operations += ref to mapOf(
                        "code" to hostel.code,
                        "name" to hostel.name,
                        "category" to hostel.category,
                        "wardenName" to hostel.wardenName,
                        "wardenPhone" to hostel.wardenPhone,
                        "location" to hostel.location,
                        "totalRooms" to hostel.totalRooms,
                        "availableRooms" to hostel.availableRooms,
                        "totalBeds" to hostel.totalBeds,
                        "availableBeds" to hostel.availableBeds,
                        "facilities" to hostel.facilities,
                        "rules" to hostel.rules,
                        "roomCategories" to hostel.roomCategories,
                        "imageKey" to hostel.imageKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                CampusCatalog.sampleRooms.forEach { room ->
                    val ref = db.collection("rooms").document(room.id)
                    operations += ref to mapOf(
                        "hostelId" to room.hostelId,
                        "hostelCode" to room.hostelCode,
                        "hostelName" to room.hostelName,
                        "category" to room.category,
                        "roomNumber" to room.roomNumber,
                        "floor" to room.floor,
                        "acType" to room.acType,
                        "seater" to room.seater,
                        "totalBeds" to room.totalBeds,
                        "occupiedBeds" to room.occupiedBeds,
                        "availableBeds" to room.availableBeds,
                        "facilities" to room.facilities,
                        "quietZone" to room.quietZone,
                        "monthlyFee" to room.monthlyFee,
                        "status" to room.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                operations.chunked(450)
            }
            chunks.forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, data) -> batch.set(ref, data) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "hostels/rooms")
            Result.failure(e)
        }
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    companion object {
        const val ADMIN_EMAIL = "dunnanikhitha15@gmail.com"
    }
}
