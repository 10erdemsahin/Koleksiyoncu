package com.koleksiyoncu.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude

/*
 * Firestore veri modelleri.
 * Firestore'un toObject() fonksiyonu nesneleri yansıma ile oluşturduğu için
 * her alanın varsayılan değeri olmalıdır (parametresiz kurucu gerekir).
 *
 * Koleksiyon yapısı:
 *   users/{uid}                    -> AppUser
 *   products/{productId}           -> Product
 *   carts/{uid}/items/{productId}  -> CartItem
 *   orders/{orderId}               -> Order (içinde OrderItem listesi)
 */

object Roles {
    const val ADMIN = "admin"
    const val USER = "user"
}

object Categories {
    const val COIN = "Madeni Para"
    const val BANKNOTE = "Kağıt Para"
    const val STAMP = "Pul"
    val all = listOf(COIN, BANKNOTE, STAMP)
}

object Conditions {
    // Nümismatik/filateli dünyasında kullanılan kondisyon dereceleri
    val all = listOf("Çil (UNC)", "Çok Temiz (XF)", "Temiz (VF)", "İyi (F)", "Orta (VG)")
}

object OrderStatus {
    const val PENDING = "Onay Bekliyor"
    const val APPROVED = "Onaylandı"
    const val REJECTED = "Reddedildi"
}

/** Uygulama kullanıcısı (users koleksiyonu). Firebase Auth hesabıyla aynı uid'yi kullanır. */
data class AppUser(
    val uid: String = "",
    val name: String = "",
    val surname: String = "",
    val email: String = "",
    val role: String = Roles.USER,
    /** false ise hesap pasif (dondurulmuş) demektir. */
    val active: Boolean = true,
    /** Hesabı kim pasifleştirdi: "self" (kullanıcının kendisi) veya "admin". */
    val deactivatedBy: String? = null,
    val createdAt: Timestamp? = null
) {
    @get:Exclude
    val fullName: String get() = "$name $surname".trim()

    @get:Exclude
    val isAdmin: Boolean get() = role == Roles.ADMIN
}

/** Satılan koleksiyon ürünü: eski para, kağıt para veya pul. */
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = Categories.COIN,
    /** Ürünün ait olduğu ülkenin Türkçe adı (REST Countries API ile sorgulanır). */
    val country: String = "",
    val year: Int = 0,
    val condition: String = "",
    /** Türk lirası cinsinden fiyat */
    val price: Double = 0.0,
    /** Stok adedi */
    val stock: Int = 0,
    /** Satışta mı? Stok 0 iken satışa açılamaz. */
    val onSale: Boolean = false,
    /** Ürün fotoğrafı: sıkıştırılmış JPEG'in Base64 metni (boş ise fotoğraf yok). */
    val imageBase64: String = "",
    val createdAt: Timestamp? = null
)

/** Sepetteki bir satır. Belge kimliği ürün kimliğiyle aynıdır. */
data class CartItem(
    @DocumentId val productId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Int = 0
) {
    @get:Exclude
    val lineTotal: Double get() = price * quantity
}

/** Siparişteki bir ürün satırı (sipariş anındaki fiyatla saklanır). */
data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Int = 0
)

data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val items: List<OrderItem> = emptyList(),
    val total: Double = 0.0,
    val address: String = "",
    val phone: String = "",
    val status: String = OrderStatus.PENDING,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
