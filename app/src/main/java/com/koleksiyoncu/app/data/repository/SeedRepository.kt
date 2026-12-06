package com.koleksiyoncu.app.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.koleksiyoncu.app.data.model.Categories
import com.koleksiyoncu.app.data.model.Roles
import kotlinx.coroutines.tasks.await

/**
 * Proje isterlerindeki "en az 10'ar kayıt" şartı için örnek veri yükleyici.
 * Admin panelindeki butonlardan çağrılır.
 */
class SeedRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        /** Demo kullanıcıların ortak şifresi (sadece test amaçlı). */
        const val DEMO_PASSWORD = "Demo123!"
        const val DEMO_DOMAIN = "koleksiyoncu.test"
    }

    private data class SeedProduct(
        val name: String, val description: String, val category: String, val country: String,
        val year: Int, val condition: String, val price: Double, val stock: Int, val onSale: Boolean
    )

    private val sampleProducts = listOf(
        SeedProduct(
            "Osmanlı 20 Kuruş Gümüş Sikke", "Sultan Abdülmecid dönemine ait, tuğralı gümüş 20 kuruş. Kenar tırtılları belirgin.",
            Categories.COIN, "Osmanlı İmparatorluğu", 1844, "Temiz (VF)", 1850.0, 3, true
        ),
        SeedProduct(
            "Atatürk Portreli 1 Lira Gümüş", "Türkiye Cumhuriyeti dönemi, ön yüzünde Atatürk portresi bulunan gümüş 1 lira.",
            Categories.COIN, "Türkiye", 1938, "Çok Temiz (XF)", 2400.0, 2, true
        ),
        SeedProduct(
            "Türkiye 10 Kuruş", "Cumhuriyet dönemi bozuk para. Başlangıç seviyesi koleksiyonlar için ideal.",
            Categories.COIN, "Türkiye", 1949, "İyi (F)", 120.0, 10, true
        ),
        SeedProduct(
            "2. Emisyon 1 Lira Banknot", "İsmet İnönü portreli 2. emisyon 1 Türk lirası. Hafif katlanma izi var.",
            Categories.BANKNOTE, "Türkiye", 1942, "Temiz (VF)", 950.0, 2, true
        ),
        SeedProduct(
            "7. Emisyon 5 Lira Banknot", "Hiç dolaşıma girmemiş, çil durumda 5 Türk lirası.",
            Categories.BANKNOTE, "Türkiye", 1970, "Çil (UNC)", 180.0, 6, true
        ),
        SeedProduct(
            "1 Milyon Mark (Hiperenflasyon)", "1923 Alman hiperenflasyonu döneminden 1 milyon marklık banknot. Tarihi bir belge.",
            Categories.BANKNOTE, "Almanya", 1923, "Temiz (VF)", 220.0, 5, true
        ),
        SeedProduct(
            "Morgan Dolar Gümüş", "ABD'nin ünlü gümüş Morgan doları. %90 gümüş, 26,73 gram.",
            Categories.COIN, "Amerika Birleşik Devletleri", 1921, "Temiz (VF)", 2750.0, 4, true
        ),
        SeedProduct(
            "Penny Black Pul", "Dünyanın ilk yapışkanlı posta pulu. Kraliçe Victoria profili, damgalı.",
            Categories.STAMP, "Birleşik Krallık", 1840, "İyi (F)", 18500.0, 1, true
        ),
        SeedProduct(
            "Atatürk Yas Pulları Serisi", "Atatürk'ün vefatı anısına basılan yas pulları serisi, damgasız.",
            Categories.STAMP, "Türkiye", 1939, "Çil (UNC)", 650.0, 3, true
        ),
        SeedProduct(
            "Osmanlı Tuğralı Pul", "Osmanlı Devleti'nin ilk posta pulları olan tuğralı pullardan bir örnek.",
            Categories.STAMP, "Osmanlı İmparatorluğu", 1863, "İyi (F)", 3200.0, 1, true
        ),
        SeedProduct(
            "Fransa 5 Frank Gümüş (Semeuse)", "Tohum eken kadın (Semeuse) figürlü gümüş 5 frank.",
            Categories.COIN, "Fransa", 1962, "Çok Temiz (XF)", 900.0, 5, true
        ),
        SeedProduct(
            "Japonya 1000 Yen Banknot", "Itō Hirobumi portreli eski seri 1000 yen.",
            Categories.BANKNOTE, "Japonya", 1963, "Temiz (VF)", 300.0, 4, true
        ),
        SeedProduct(
            "İtalya 500 Lira Gümüş (Karavel)", "Kolomb'un gemilerini tasvir eden gümüş 500 lira.",
            Categories.COIN, "İtalya", 1961, "Çok Temiz (XF)", 750.0, 3, true
        ),
        SeedProduct(
            "Çarlık Rusyası 1 Ruble Gümüş", "II. Nikolay portreli gümüş ruble. Stokta yok (stok kontrolü örneği).",
            Categories.COIN, "Rusya", 1898, "İyi (F)", 2200.0, 0, false
        )
    )

    /** Örnek ürünleri tek bir toplu yazma (batch) işlemiyle ekler. */
    suspend fun seedProducts(): Int {
        val batch = db.batch()
        sampleProducts.forEachIndexed { index, p ->
            // Sabit kimlik: tekrar basilirsa kopya olusmaz, ayni kayitlar yeniden yazilir.
            val ref = db.collection("products").document("ornek_%02d".format(java.util.Locale.ROOT, index + 1))
            batch.set(
                ref, mapOf(
                    "name" to p.name, "description" to p.description, "category" to p.category,
                    "country" to p.country, "year" to p.year, "condition" to p.condition,
                    "price" to p.price, "stock" to p.stock, "onSale" to p.onSale,
                    "imageBase64" to "", "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        return sampleProducts.size
    }

    private val demoNames = listOf(
        "Ahmet" to "Yılmaz", "Ayşe" to "Kaya", "Mehmet" to "Demir", "Zeynep" to "Çelik",
        "Mustafa" to "Şahin", "Elif" to "Yıldız", "Ali" to "Öztürk", "Fatma" to "Aydın",
        "Emre" to "Arslan", "Selin" to "Koç"
    )

    /**
     * 10 demo kullanıcı oluşturur. Admin'in oturumu kapanmasın diye hesaplar
     * ikinci bir FirebaseApp örneği ("seeder") üzerinden açılır.
     * Profil belgeleri ise admin yetkisiyle ana veritabanı bağlantısından yazılır.
     */
    suspend fun seedUsers(context: Context): Int {
        val seederApp = FirebaseApp.getApps(context).firstOrNull { it.name == "seeder" }
            ?: FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, "seeder")
        val seederAuth = FirebaseAuth.getInstance(seederApp)

        var created = 0
        demoNames.forEachIndexed { index, (name, surname) ->
            val email = "demo%02d@%s".format(index + 1, DEMO_DOMAIN)
            try {
                val uid = seederAuth.createUserWithEmailAndPassword(email, DEMO_PASSWORD).await().user!!.uid
                db.collection("users").document(uid).set(
                    mapOf(
                        "uid" to uid, "name" to name, "surname" to surname, "email" to email,
                        "role" to Roles.USER, "active" to true, "deactivatedBy" to null,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                created++
            } catch (e: FirebaseAuthUserCollisionException) {
                // Bu demo kullanıcı daha önce oluşturulmuş; atla.
            } finally {
                seederAuth.signOut()
            }
        }
        return created
    }
}
