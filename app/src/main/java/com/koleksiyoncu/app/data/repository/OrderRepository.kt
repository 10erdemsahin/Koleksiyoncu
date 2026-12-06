package com.koleksiyoncu.app.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.CartItem
import com.koleksiyoncu.app.data.model.Order
import com.koleksiyoncu.app.data.model.OrderStatus
import com.koleksiyoncu.app.util.AppException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** orders koleksiyonu: sipariş verme, listeleme, onaylama */
class OrderRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val cartRepository: CartRepository = CartRepository(db)
) {
    private val orders = db.collection("orders")
    private val products = db.collection("products")

    /**
     * Sipariş verme. Tüm işlem tek bir Firestore TRANSACTION içinde yapılır:
     *  1) Sepetteki her ürünün güncel stoğu okunur.
     *  2) Ürün satışta değilse veya stok yetmiyorsa sipariş iptal edilir.
     *  3) Stoklar düşülür; stoğu biten ürün otomatik olarak satıştan kaldırılır.
     *  4) Sipariş belgesi oluşturulur.
     * Transaction sayesinde aynı anda iki kişi son ürünü alamaz (yarış durumu önlenir).
     */
    suspend fun placeOrder(user: AppUser, cart: List<CartItem>, address: String, phone: String): String {
        if (cart.isEmpty()) throw AppException("Sepetiniz boş.")
        if (address.isBlank()) throw AppException("Teslimat adresi girin.")
        if (phone.isBlank()) throw AppException("Telefon numarası girin.")

        val orderRef = orders.document()
        db.runTransaction { tx ->
            // Transaction kuralı: önce tüm okumalar, sonra tüm yazmalar yapılır.
            val snapshots = cart.map { item -> item to tx.get(products.document(item.productId)) }

            var total = 0.0
            val orderItems = snapshots.map { (item, snap) ->
                if (!snap.exists()) throw AppException("\"${item.name}\" artık mevcut değil.")
                val stock = snap.getLong("stock")?.toInt() ?: 0
                val onSale = snap.getBoolean("onSale") ?: false
                val price = snap.getDouble("price") ?: item.price
                if (!onSale) throw AppException("\"${item.name}\" satıştan kaldırılmış.")
                if (stock < item.quantity) {
                    throw AppException("\"${item.name}\" için stok yetersiz (kalan: $stock).")
                }
                total += price * item.quantity
                mapOf(
                    "productId" to item.productId,
                    "name" to item.name,
                    "price" to price,
                    "quantity" to item.quantity
                )
            }

            snapshots.forEach { (item, snap) ->
                val newStock = (snap.getLong("stock")?.toInt() ?: 0) - item.quantity
                val updates = mutableMapOf<String, Any>("stock" to newStock)
                if (newStock == 0) updates["onSale"] = false   // stok bitti -> satıştan kaldır
                tx.update(snap.reference, updates)
            }

            tx.set(
                orderRef, mapOf(
                    "userId" to user.uid,
                    "userName" to user.fullName,
                    "userEmail" to user.email,
                    "items" to orderItems,
                    "total" to total,
                    "address" to address.trim(),
                    "phone" to phone.trim(),
                    "status" to OrderStatus.PENDING,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        cartRepository.clearCart(user.uid)
        return orderRef.id
    }

    /** Kullanıcının kendi siparişleri (yeniden eskiye). */
    fun observeMyOrders(uid: String): Flow<List<Order>> = callbackFlow {
        // whereEqualTo + orderBy birlikte bileşik indeks istediği için sıralama uygulamada yapılır.
        val registration = orders.whereEqualTo("userId", uid).addSnapshotListener { snap, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val list = snap?.toObjects(Order::class.java).orEmpty()
                .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            trySend(list)
        }
        awaitClose { registration.remove() }
    }

    /** Admin: tüm siparişler */
    fun observeAllOrders(): Flow<List<Order>> = callbackFlow {
        val registration = orders.orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snap?.toObjects(Order::class.java).orEmpty())
            }
        awaitClose { registration.remove() }
    }

    /** Admin: siparişe onay verir */
    suspend fun approveOrder(orderId: String) {
        orders.document(orderId).update(
            mapOf("status" to OrderStatus.APPROVED, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    /**
     * Admin: siparişi reddeder. Reddedilen siparişteki ürünler stoğa geri eklenir.
     * Bu da transaction ile yapılır.
     */
    suspend fun rejectOrder(order: Order) {
        if (order.status != OrderStatus.PENDING) throw AppException("Sadece bekleyen siparişler reddedilebilir.")
        db.runTransaction { tx ->
            val snaps = order.items.map { it to tx.get(products.document(it.productId)) }
            snaps.forEach { (item, snap) ->
                if (snap.exists()) {
                    tx.update(snap.reference, "stock", FieldValue.increment(item.quantity.toLong()))
                }
            }
            tx.update(
                orders.document(order.id),
                mapOf("status" to OrderStatus.REJECTED, "updatedAt" to FieldValue.serverTimestamp())
            )
        }.await()
    }
}
