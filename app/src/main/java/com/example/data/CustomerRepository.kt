package com.example.data

import com.example.core.model.CustomerAddress
import com.example.core.model.CustomerProfile
import com.example.core.model.Product
import com.example.core.model.RecentlyViewedItem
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

class CustomerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCustomerProfile(userId: String): Flow<CustomerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val docRef = db.collection("users").document(uid)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CustomerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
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

    suspend fun saveCustomerProfile(
        displayName: String,
        email: String,
        phone: String,
        defaultAddress: String,
        city: String,
        postalCode: String,
        photoUrl: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            val cleanEmail = email.trim().take(160)
            val cleanPhone = phone.trim().take(30)
            val cleanAddress = defaultAddress.trim().take(240)
            val cleanCity = city.trim().take(80)
            val cleanPostal = postalCode.trim().take(24)
            val cleanPhoto = photoUrl?.trim()?.take(80000)

            require(cleanName.length >= 2) { "Full name must be at least 2 characters." }
            require(cleanEmail.length >= 3) { "Valid email address is required." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "defaultAddress" to cleanAddress,
                    "city" to cleanCity,
                    "postalCode" to cleanPostal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto != null) {
                    updates["photoUrl"] = cleanPhoto
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "defaultAddress" to cleanAddress,
                    "city" to cleanCity,
                    "postalCode" to cleanPostal,
                    "role" to UserRole.CUSTOMER.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!cleanPhoto.isNullOrBlank()) {
                    payload["photoUrl"] = cleanPhoto
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePhoto(photoDataUri: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanPhoto = photoDataUri.trim().take(80000)
            require(cleanPhoto.isNotBlank()) { "Please select an image first." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "photoUrl" to cleanPhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val fallbackName = auth.currentUser?.displayName?.takeIf { it.length >= 2 } ?: "Rong Kart Shopper"
                val fallbackEmail = auth.currentUser?.email?.takeIf { it.length >= 3 } ?: "shopper@rongkart.com"
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to fallbackName.take(80),
                        "email" to fallbackEmail.take(160),
                        "photoUrl" to cleanPhoto,
                        "role" to UserRole.CUSTOMER.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAddresses(userId: String): Flow<List<CustomerAddress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user address observation." }
        val colRef = db.collection("users").document(uid).collection("addresses")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(CustomerAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<CustomerAddress> { it.isDefault }
                                .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveAddress(address: CustomerAddress): Result<Unit> {
        val addrId = address.id.takeIf { it.isNotBlank() }
            ?: "addr_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/addresses/$addrId"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("addresses")
            val docRef = colRef.document(addrId)
            docPath = docRef.path

            val cleanLabel = address.label.trim().ifBlank { "Home" }.take(40)
            val cleanRecipient = address.recipientName.trim().take(80)
            val cleanPhone = address.phone.trim().take(30)
            val cleanStreet = address.streetAddress.trim().take(240)
            val cleanCity = address.city.trim().take(80)
            val cleanPostal = address.postalCode.trim().take(24)

            require(cleanRecipient.length >= 2) { "Recipient name must be at least 2 characters." }
            require(cleanPhone.length >= 5) { "Valid phone number is required." }
            require(cleanStreet.length >= 5) { "Street address must be at least 5 characters." }
            require(cleanCity.length >= 2) { "City is required." }

            val existing = docRef.get().await()
            val allExisting = colRef.get().await()
            val batch = db.batch()
            if (address.isDefault) {
                allExisting.documents.forEach { doc ->
                    if (doc.id != addrId && doc.getBoolean("isDefault") == true) {
                        batch.update(
                            doc.reference,
                            mapOf("isDefault" to false, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                }
                val userDoc = db.collection("users").document(uid)
                if (userDoc.get().await().exists()) {
                    batch.update(
                        userDoc,
                        mapOf(
                            "defaultAddress" to cleanStreet,
                            "city" to cleanCity,
                            "postalCode" to cleanPostal,
                            "phone" to cleanPhone,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            if (existing.exists()) {
                val createdAt = existing.getTimestamp("createdAt")
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "label" to cleanLabel,
                    "recipientName" to cleanRecipient,
                    "phone" to cleanPhone,
                    "streetAddress" to cleanStreet,
                    "city" to cleanCity,
                    "postalCode" to cleanPostal,
                    "isDefault" to address.isDefault,
                    "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
            } else {
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "label" to cleanLabel,
                        "recipientName" to cleanRecipient,
                        "phone" to cleanPhone,
                        "streetAddress" to cleanStreet,
                        "city" to cleanCity,
                        "postalCode" to cleanPostal,
                        "isDefault" to address.isDefault,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/addresses/$addressId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("addresses").document(addressId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeRecentlyViewed(userId: String): Flow<List<RecentlyViewedItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user recentlyViewed observation." }
        val colRef = db.collection("users").document(uid).collection("recentlyViewed")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(RecentlyViewedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewedAt ?: Timestamp(0, 0) }
                        .take(16)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordRecentlyViewed(product: Product): Result<Unit> {
        if (product.id.isBlank()) return Result.success(Unit)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recentlyViewed/${product.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("recentlyViewed").document(product.id)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "title" to product.title.take(160),
                    "price" to product.price.coerceAtLeast(0.0),
                    "imageUrl" to product.imageUrl.take(80000),
                    "category" to product.category.take(60),
                    "viewedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomerAccountData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            docPath = userDoc.path

            val subCollections = listOf("addresses", "recentlyViewed", "cartItems", "wishlist")
            val batch = db.batch()
            subCollections.forEach { sub ->
                val docs = userDoc.collection(sub).get().await()
                docs.documents.forEach { batch.delete(it.reference) }
            }
            if (userDoc.get().await().exists()) {
                batch.delete(userDoc)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
