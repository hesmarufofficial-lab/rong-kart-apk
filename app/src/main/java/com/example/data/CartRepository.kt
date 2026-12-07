package com.example.data

import com.example.core.model.CartItem
import com.example.core.model.Product
import com.example.core.model.WishlistItem
import com.google.firebase.Firebase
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

class CartRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCartItems(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user cart observation." }
        val path = "users/$uid/cartItems"
        emitAll(
            db.collection("users").document(uid).collection("cartItems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CartItem::class.java,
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

    fun observeWishlistIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user wishlist observation." }
        val path = "users/$uid/wishlist"
        emitAll(
            db.collection("users").document(uid).collection("wishlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WishlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.productId }.toSet()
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

    suspend fun addToCart(
        product: Product,
        selectedVariant: String,
        quantityToAdd: Long = 1L
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cartItems"
        return try {
            val uid = requireUserId()
            val sanitizedVariant = selectedVariant.ifBlank { "Standard" }
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(40)
            val cartItemId = "${product.id}_$sanitizedVariant".take(128)
            val docRef = db.collection("users").document(uid).collection("cartItems").document(cartItemId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentQty = existing.getLong("quantity") ?: 1L
                val nextQty = (currentQty + quantityToAdd).coerceIn(1L, 99L)
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "unitPrice" to product.price,
                        "selectedVariant" to selectedVariant.ifBlank { "Standard" }.take(80),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productId" to product.id.take(128),
                    "productTitle" to product.title.take(160),
                    "productBrand" to product.brand.take(80),
                    "productImageUrl" to product.imageUrl.take(500),
                    "unitPrice" to product.price,
                    "selectedVariant" to selectedVariant.ifBlank { "Standard" }.take(80),
                    "quantity" to quantityToAdd.coerceIn(1L, 99L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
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

    suspend fun updateCartQuantity(cartItemId: String, newQuantity: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cartItems/$cartItemId"
        return try {
            val uid = requireUserId()
            require(cartItemId.isNotBlank()) { "Cart item ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("cartItems").document(cartItemId)
            docPath = docRef.path
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1L, 99L),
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

    suspend fun removeCartItem(cartItemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cartItems/$cartItemId"
        return try {
            val uid = requireUserId()
            require(cartItemId.isNotBlank()) { "Cart item ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("cartItems").document(cartItemId)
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

    suspend fun toggleWishlist(productId: String, isCurrentlySaved: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist/$productId"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank()) { "Product ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("wishlist").document(productId)
            docPath = docRef.path
            if (isCurrentlySaved) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to productId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
