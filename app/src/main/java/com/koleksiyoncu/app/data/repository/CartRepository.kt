package com.koleksiyoncu.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.koleksiyoncu.app.data.model.CartItem
import com.koleksiyoncu.app.data.model.Product
import com.koleksiyoncu.app.util.AppException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Sepet işlemleri. Sepet Firestore'da tutulur: carts/{uid}/items/{productId}
 * Böylece kullanıcı farklı bir cihazdan girdiğinde de sepeti korunur.
 */
class CartRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun items(uid: String) = db.collection("carts").document(uid).collection("items")

    fun observeCart(uid: String): Flow<List<CartItem>> = callbackFlow {
        val registration = items(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snap?.toObjects(CartItem::class.java).orEmpty())
        }
        awaitClose { registration.remove() }
    }

    /**
     * Ürünü sepete ekler. Ürün zaten sepetteyse adedi bir artırılır.
     * Sepetteki adet, ürünün stoğunu geçemez.
     */
    suspend fun addToCart(uid: String, product: Product) {
        if (!product.onSale) throw AppException("Bu ürün şu an satışta değil.")
        val ref = items(uid).document(product.id)
        db.runTransaction { tx ->
            val current = tx.get(ref).getLong("quantity")?.toInt() ?: 0
            if (current + 1 > product.stock) {
                throw AppException("Stokta yalnızca ${product.stock} adet var.")
            }
            tx.set(
                ref,
                mapOf("name" to product.name, "price" to product.price, "quantity" to current + 1)
            )
        }.await()
    }

    /** Sepetteki adedi değiştirir; 0 veya altı verilirse ürün sepetten çıkarılır. */
    suspend fun setQuantity(uid: String, productId: String, quantity: Int, maxStock: Int) {
        val ref = items(uid).document(productId)
        when {
            quantity <= 0 -> ref.delete().await()
            quantity > maxStock -> throw AppException("Stokta yalnızca $maxStock adet var.")
            else -> ref.update("quantity", quantity).await()
        }
    }

    /** Ürünü sepetten çıkarır */
    suspend fun removeFromCart(uid: String, productId: String) {
        items(uid).document(productId).delete().await()
    }

    /** Sepeti tamamen boşaltır (sipariş sonrası). */
    suspend fun clearCart(uid: String) {
        val snap = items(uid).get().await()
        val batch = db.batch()
        snap.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }
}
