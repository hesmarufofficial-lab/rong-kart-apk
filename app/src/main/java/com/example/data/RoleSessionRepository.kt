package com.example.data

import android.os.Build
import com.example.core.model.AdminDeviceSession
import com.example.core.model.AdminRecord
import com.example.core.model.CustomerProfile
import com.example.core.model.DeliveryStaffRecord
import com.example.core.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class ResolvedRoleAccess(
    val role: UserRole,
    val isOwnerAdmin: Boolean,
    val isAdmin: Boolean,
    val isDeliveryStaff: Boolean
)

class RoleSessionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val primaryOwnerEmail = "hesmarufofficial@gmail.com"

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun resolveCurrentUserRole(): Result<ResolvedRoleAccess> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Unauthenticated"))
            val uid = user.uid
            val isVerifiedOwnerEmail = user.email.equals(primaryOwnerEmail, ignoreCase = true) &&
                user.isEmailVerified

            val adminSnap = try {
                db.collection("admins").document(uid).get().await()
            } catch (_: Exception) {
                null
            }
            val adminRecord = adminSnap?.takeIf { it.exists() }?.toObject(AdminRecord::class.java)
            val activeOwnerDoc = adminRecord?.active == true && adminRecord.role == UserRole.OWNER_ADMIN.name
            val activeAdminDoc = adminRecord?.active == true &&
                (adminRecord.role == UserRole.ADMIN.name || adminRecord.role == UserRole.OWNER_ADMIN.name)

            if (isVerifiedOwnerEmail || activeOwnerDoc) {
                if (isVerifiedOwnerEmail && !activeOwnerDoc) {
                    runCatching {
                        db.collection("admins").document(uid).set(
                            mapOf(
                                "userId" to uid,
                                "email" to (user.email ?: primaryOwnerEmail),
                                "displayName" to (user.displayName?.takeIf { it.length >= 2 } ?: "Owner Admin"),
                                "role" to UserRole.OWNER_ADMIN.name,
                                "active" to true,
                                "grantedByUid" to uid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                return Result.success(
                    ResolvedRoleAccess(
                        role = UserRole.OWNER_ADMIN,
                        isOwnerAdmin = true,
                        isAdmin = true,
                        isDeliveryStaff = false
                    )
                )
            }

            if (activeAdminDoc) {
                return Result.success(
                    ResolvedRoleAccess(
                        role = UserRole.ADMIN,
                        isOwnerAdmin = false,
                        isAdmin = true,
                        isDeliveryStaff = false
                    )
                )
            }

            val staffSnap = try {
                db.collection("deliveryStaff").document(uid).get().await()
            } catch (_: Exception) {
                null
            }
            val staffRecord = staffSnap?.takeIf { it.exists() }?.toObject(DeliveryStaffRecord::class.java)
            if (staffRecord?.active == true) {
                return Result.success(
                    ResolvedRoleAccess(
                        role = UserRole.DELIVERY_STAFF,
                        isOwnerAdmin = false,
                        isAdmin = false,
                        isDeliveryStaff = true
                    )
                )
            }

            Result.success(
                ResolvedRoleAccess(
                    role = UserRole.CUSTOMER,
                    isOwnerAdmin = false,
                    isAdmin = false,
                    isDeliveryStaff = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerAdminDeviceSession(sessionId: String): Result<Unit> {
        var path = "adminSessions/$sessionId"
        return try {
            val user = auth.currentUser ?: error("User not signed in")
            val docRef = db.collection("adminSessions").document(sessionId)
            path = docRef.path
            val existing = docRef.get().await()
            val deviceLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".take(120)
            if (existing.exists()) {
                val revoked = existing.getBoolean("revoked") ?: false
                if (!revoked) {
                    docRef.update(
                        mapOf(
                            "deviceName" to deviceLabel,
                            "lastActiveAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                docRef.set(
                    mapOf(
                        "userId" to user.uid,
                        "email" to (user.email ?: primaryOwnerEmail),
                        "deviceName" to deviceLabel,
                        "platform" to "Android ${Build.VERSION.RELEASE}",
                        "revoked" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastActiveAt" to FieldValue.serverTimestamp()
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

    fun observeDeviceSessionRevocation(sessionId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        val docRef = db.collection("adminSessions").document(sessionId)
        emitAll(
            docRef.snapshots()
                .map { snap -> snap.exists() && (snap.getBoolean("revoked") == true) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    emit(false)
                }
        )
    }

    fun observeAdminSessions(): Flow<List<AdminDeviceSession>> = flow {
        val uid = requireUserId()
        val path = "adminSessions"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(AdminDeviceSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastActiveAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun revokeAdminSession(sessionId: String): Result<Unit> {
        val path = "adminSessions/$sessionId"
        return try {
            requireUserId()
            db.collection("adminSessions").document(sessionId)
                .update(
                    mapOf(
                        "revoked" to true,
                        "lastActiveAt" to FieldValue.serverTimestamp()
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

    fun observeAllAdmins(): Flow<List<AdminRecord>> = flow {
        val uid = requireUserId()
        val path = "admins"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun grantAdminAccess(
        targetUid: String,
        email: String,
        displayName: String
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "admins/$cleanUid"
        return try {
            val ownerUid = requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Enter a valid Firebase User UID" }
            require(email.trim().length >= 3) { "Valid email is required" }
            require(displayName.trim().length >= 2) { "Name must be at least 2 characters" }

            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "userId" to cleanUid,
                    "email" to email.trim().take(160),
                    "displayName" to displayName.trim().take(80),
                    "role" to UserRole.ADMIN.name,
                    "active" to true,
                    "grantedByUid" to ownerUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setAdminActive(targetUid: String, active: Boolean): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireUserId()
            db.collection("admins").document(targetUid).update(
                mapOf(
                    "active" to active,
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

    fun observeAllDeliveryStaff(): Flow<List<DeliveryStaffRecord>> = flow {
        val uid = requireUserId()
        val path = "deliveryStaff"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(DeliveryStaffRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyDeliveryStaffProfile(staffUid: String): Flow<DeliveryStaffRecord?> = flow {
        val uid = requireUserId()
        check(uid == staffUid)
        val docRef = db.collection("deliveryStaff").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(DeliveryStaffRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun registerOrUpdateDeliveryStaff(
        targetUid: String,
        email: String,
        displayName: String,
        phone: String,
        vehicleType: String,
        active: Boolean = true
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "deliveryStaff/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Valid User UID is required" }
            require(displayName.trim().length >= 2) { "Name must be at least 2 characters" }
            require(email.trim().length >= 3) { "Email is required" }
            val docRef = db.collection("deliveryStaff").document(cleanUid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "email" to email.trim().take(160),
                        "displayName" to displayName.trim().take(80),
                        "phone" to phone.trim().take(30),
                        "vehicleType" to vehicleType.trim().take(40),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to cleanUid,
                        "email" to email.trim().take(160),
                        "displayName" to displayName.trim().take(80),
                        "phone" to phone.trim().take(30),
                        "vehicleType" to vehicleType.trim().ifBlank { "Scooter" }.take(40),
                        "active" to active,
                        "available" to true,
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

    suspend fun updateOwnStaffAvailability(
        phone: String,
        vehicleType: String,
        available: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val path = "deliveryStaff/$uid"
        return try {
            db.collection("deliveryStaff").document(uid).update(
                mapOf(
                    "phone" to phone.trim().take(30),
                    "vehicleType" to vehicleType.trim().take(40),
                    "available" to available,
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

    fun observeAllCustomers(): Flow<List<CustomerProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(CustomerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun generateLocalDeviceSessionId(uid: String): String {
        val raw = "${uid}_${Build.BRAND}_${Build.MODEL}_${Build.DEVICE}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(96)
        return if (raw.isNotBlank()) raw else "sess_${UUID.randomUUID().toString().take(12)}"
    }
}
