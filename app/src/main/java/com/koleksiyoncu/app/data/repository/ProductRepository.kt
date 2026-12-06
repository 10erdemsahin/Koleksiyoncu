package com.koleksiyoncu.app.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.koleksiyoncu.app.data.model.Product
import com.koleksiyoncu.app.util.AppException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Ürün ekleme / güncelleme formundan gelen alanlar */
data class ProductInput(
    val name: String,
    val description: String,
    val category: String,
    val country: String,
    val year: Int,
    val condition: String,
    val price: Double,
    val stock: Int,
    val onSale: Boolean
)

/** products koleksiyonu üzerindeki CRUD işlemleri */
class ProductRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val products = db.collection("products")

    /** Tüm ürünleri en yeniden eskiye canlı olarak dinler (görüntüleme). */
    fun observeProducts(): Flow<List<Product>> = callbackFlow {
        val registration = products
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snap?.toObjects(Product::class.java).orEmpty())
            }
        awaitClose { registration.remove() }
    }

    /** Tek bir ürünü canlı dinler (detay ekranı). Ürün silinirse null yayınlar. */
    fun observeProduct(id: String): Flow<Product?> = callbackFlow {
        val registration = products.document(id).addSnapshotListener { snap, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snap?.takeIf { it.exists() }?.toObject(Product::class.java))
        }
        awaitClose { registration.remove() }
    }

    suspend fun getProduct(id: String): Product? =
        products.document(id).get().await().toObject(Product::class.java)

    private fun ProductInput.validate() {
        if (name.isBlank()) throw AppException("Ürün adı boş olamaz.")
        if (price <= 0) throw AppException("Fiyat 0'dan büyük olmalıdır.")
        if (stock < 0) throw AppException("Adet negatif olamaz.")
        // Stok kontrolü: stoğu olmayan ürün satışa sunulamaz
        if (onSale && stock == 0) throw AppException("Stokta olmayan ürün satışa sunulamaz.")
    }

    private fun ProductInput.toMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "description" to description.trim(),
        "category" to category,
        "country" to country.trim(),
        "year" to year,
        "condition" to condition,
        "price" to price,
        "stock" to stock,
        "onSale" to onSale
    )

    /** Kayıt ekleme. Oluşan belgenin kimliğini döndürür. */
    suspend fun addProduct(input: ProductInput, imageBase64: String): String {
        input.validate()
        val data = input.toMap() + mapOf(
            "imageBase64" to imageBase64,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return products.add(data).await().id
    }

    /** Kayıt güncelleme */
    suspend fun updateProduct(id: String, input: ProductInput, imageBase64: String) {
        input.validate()
        products.document(id).update(input.toMap() + ("imageBase64" to imageBase64)).await()
    }

    /** Kayıt silme */
    suspend fun deleteProduct(id: String) {
        products.document(id).delete().await()
    }

    /** Ürünü satışa sunma / satıştan kaldırma (stok kontrolü ile). */
    suspend fun setOnSale(product: Product, onSale: Boolean) {
        if (onSale && product.stock <= 0) {
            throw AppException("\"${product.name}\" stokta yok. Önce adet girin.")
        }
        products.document(product.id).update("onSale", onSale).await()
    }

    /** Fotoğraf ekleme/güncelleme (boş metin = fotoğrafı silme) */
    suspend fun setImage(productId: String, imageBase64: String) {
        products.document(productId).update("imageBase64", imageBase64).await()
    }
}
