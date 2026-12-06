# Koleksiyoncu — Eski Para ve Pul Alım Satım Uygulaması

TBL223 Mobil Uygulama Geliştirme dersi projesi. Kotlin + Jetpack Compose ile yazılmış,
Firebase Authentication ve Cloud Firestore kullanan bir Android e-ticaret uygulaması.

## Kullanılan teknolojiler

| Alan | Teknoloji |
|---|---|
| Dil / IDE | Kotlin 2.3, Android Studio |
| Arayüz | Jetpack Compose, Material 3, Navigation Compose |
| Mimari | MVVM (ViewModel + Repository), Kotlin Coroutines / Flow |
| Kimlik doğrulama | Firebase Authentication (e-posta + şifre) |
| Veritabanı | Cloud Firestore (NoSQL) |
| Web API 1 | Frankfurter (`api.frankfurter.dev`): Avrupa Merkez Bankası döviz kurları |
| Web API 2 | Wikipedia REST API (`tr.wikipedia.org`): ülke bilgisi ve bayrak |
| Ağ | Retrofit 2, OkHttp, Gson, Coil (resim yükleme) |
| Sensör | İvmeölçer: "Salla-Keşfet" (telefon sallanınca rastgele ürün önerir) |

## Kurulum (adım adım)

### 1. Android Studio
1. [Android Studio](https://developer.android.com/studio)'yu kurun.
2. **File > Open** ile bu `Koleksiyoncu` klasörünü açın. Gradle senkronizasyonu kendiliğinden başlar.
   - Uyarı: Windows'ta proje klasörünün yolu kısa olmalıdır (ör. `C:\Projeler\Koleksiyoncu`). Çok uzun yollarda derleme hata verebilir.

### 2. Firebase projesi
1. <https://console.firebase.google.com> adresinde **Proje ekle** deyin ve adını `Koleksiyoncu` koyun.
2. **Android uygulaması ekle**:
   - Paket adı: `com.koleksiyoncu.app`
   - İndirilen **`google-services.json`** dosyasını projedeki `app/` klasörüne kopyalayın.
3. **Authentication > Sign-in method** bölümünde **E-posta/Şifre** yöntemini etkinleştirin.
4. **Firestore Database > Veritabanı oluştur** deyin (bölge: `eur3` veya `europe-west1`).
5. **Firestore > Rules** sekmesine projedeki [`firestore.rules`](firestore.rules) dosyasının içeriğini yapıştırıp **Publish** deyin.

> Firebase Storage kullanılmaz. Ürün fotoğrafları sıkıştırılıp Base64 olarak Firestore'da saklanır, bu yüzden ücretsiz (Spark) plan yeterlidir.

### 3. İlk admin hesabı
1. Uygulamayı çalıştırın ve **Kayıt Ol** ekranından kendinize bir hesap açın.
2. Firebase Console > Firestore > `users` koleksiyonunda kendi belgenizi açın ve `role` alanını `user` yerine **`admin`** yapın.
3. Uygulamada çıkış yapıp tekrar giriş yapın. Admin paneli açılır.

### 4. Örnek veriler (isterlerdeki en az 10'ar kayıt)
Admin panelinde:
- **Örnek ürünleri yükle**: 14 ürün ekler (madeni para, kağıt para, pul).
- **Demo kullanıcıları oluştur**: 10 kullanıcı açar.
  - E-postalar: `demo01@koleksiyoncu.test` … `demo10@koleksiyoncu.test`
  - Şifre: `Demo123!`

### 5. Veritabanı yedeği
Admin paneli > **Veritabanı yedeği al (JSON)**. Tüm koleksiyonlar (`users`, `products`, `orders`, `carts`)
belge kimlikleriyle birlikte tek bir JSON dosyasına aktarılır. Teslim paketine bu dosyayı ekleyin.

## Ekranlar (17)

| # | Ekran | Rol |
|---|---|---|
| 1 | Açılış (oturum kontrolü) | Herkes |
| 2 | Giriş | Herkes |
| 3 | Kayıt Ol | Herkes |
| 4 | Şifre Sıfırlama | Herkes |
| 5 | Ürün Listesi (arama, kategori filtresi, Salla-Keşfet) | User |
| 6 | Ürün Detay (**Frankfurter** ile döviz karşılığı + **Wikipedia** ile menşe ülke) | User |
| 7 | Sepet | User |
| 8 | Sipariş Onayı (adres, telefon) | User |
| 9 | Siparişlerim | User |
| 10 | Döviz Kurları (**Frankfurter**: kur listesi, çevirici, 30 günlük grafik) | User |
| 11 | Profil (bilgi güncelleme, e-posta/şifre değiştirme, pasifleştirme) | User + Admin |
| 12 | Admin Paneli (istatistik, örnek veri, yedek) | Admin |
| 13 | Ürün Yönetimi (listele, satışa sun/kaldır, sil) | Admin |
| 14 | Ürün Ekle / Düzenle (fotoğraf ekle/değiştir/sil) | Admin |
| 15 | Kullanıcı Yönetimi (listele, ara) | Admin |
| 16 | Kullanıcı Detay (güncelle, rol, dondur, sil) | Admin |
| 17 | Sipariş Takibi (onayla / reddet) | Admin |

## İsterlerin karşılanması

| İster | Nerede |
|---|---|
| Kayıt / Giriş (e-posta, ad-soyad, şifre) | `ui/auth/AuthScreens.kt`, `data/repository/AuthRepository.kt` |
| E-posta değiştirme (doğrulamalı) | `AuthRepository.changeEmail()`: `verifyBeforeUpdateEmail` |
| Şifre sıfırlama (e-posta ile) | `AuthRepository.sendPasswordReset()` |
| Ad-soyad güncelleme | `AuthRepository.updateName()` |
| Üyeliği pasifleştirme | `AuthRepository.deactivateSelf()` (girişte yeniden etkinleştirilebilir) |
| Rol tabanlı erişim (Admin / User) | `MainActivity` + `SessionViewModel` + `firestore.rules` |
| Admin ürün CRUD + fotoğraf + satış durumu (stok kontrolü) | `ProductRepository`, `ui/admin/*` |
| Admin kullanıcı yönetimi (görüntüle, güncelle, sil, dondur) | `UserRepository`, `AdminUsersScreen`, `UserEditScreen` |
| Admin sipariş takibi ve onay | `OrderRepository.approveOrder()`, `AdminOrdersScreen` |
| User sepet (ekle, çıkar, toplam) ve sipariş | `CartRepository`, `OrderRepository.placeOrder()` (transaction) |
| En az 2 Web API, 2 farklı ekranda | Frankfurter → Döviz + Ürün Detay; Wikipedia → Ürün Detay |
| En az 7 ekran | 17 ekran |
| NoSQL veritabanı, CRUD | Cloud Firestore |
| En az 10'ar kayıt | `SeedRepository` (14 ürün, 10 kullanıcı) |
| Sensör (isteğe bağlı) | `util/ShakeDetector.kt` (ivmeölçer) |
| Veritabanı yedeği | `BackupRepository` (JSON dışa aktarma) |

## Ek (yenilikçi) özellikler
- **Salla-Keşfet**: Ana ekranda telefonu sallayınca rastgele bir koleksiyon parçası açılır.
- **Transaction ile güvenli sipariş**: Stok kontrolü ve düşümü tek bir atomik işlemde yapılır. Aynı anda iki kişi son ürünü alamaz. Stoğu biten ürün otomatik olarak satıştan kalkar.
- **Sipariş reddetme**: Reddedilen siparişin ürünleri stoğa geri eklenir.
- **30 günlük kur grafiği**: Canvas ile çizilen çizgi grafik.
- **Sunucu tarafı güvenlik kuralları**: Yetkiler yalnızca arayüzde değil, Firestore kurallarında da denetlenir.
- **Kondisyon dereceleri**: Nümismatik standartlarında (UNC, XF, VF, F, VG).

## Veri modeli (ERD)

```mermaid
erDiagram
    USERS ||--o{ ORDERS : "verir"
    USERS ||--o{ CART_ITEMS : "sepetinde"
    PRODUCTS ||--o{ CART_ITEMS : "eklenir"
    PRODUCTS ||--o{ ORDER_ITEMS : "satılır"
    ORDERS ||--|{ ORDER_ITEMS : "içerir"

    USERS {
        string uid PK
        string name
        string surname
        string email
        string role "admin | user"
        boolean active
        string deactivatedBy "self | admin | null"
        timestamp createdAt
    }
    PRODUCTS {
        string id PK
        string name
        string description
        string category "Madeni Para | Kağıt Para | Pul"
        string country
        int year
        string condition
        double price
        int stock
        boolean onSale
        string imageBase64
        timestamp createdAt
    }
    CART_ITEMS {
        string productId PK "carts/{uid}/items/{productId}"
        string name
        double price
        int quantity
    }
    ORDERS {
        string id PK
        string userId FK
        string userName
        string userEmail
        double total
        string address
        string phone
        string status "Onay Bekliyor | Onaylandı | Reddedildi"
        timestamp createdAt
    }
    ORDER_ITEMS {
        string productId FK "orders.items dizisi içinde"
        string name
        double price
        int quantity
    }
```

## Sipariş verme akışı

```mermaid
flowchart TD
    A[Sepet ekranı] --> B[Siparişi Tamamla]
    B --> C{Adres ve telefon dolu mu?}
    C -- Hayır --> B
    C -- Evet --> D[Firestore Transaction başlat]
    D --> E[Sepetteki her ürünü oku]
    E --> F{Satışta mı ve stok yeterli mi?}
    F -- Hayır --> G[Hata mesajı, işlem iptal]
    F -- Evet --> H[Stokları düş; stok 0 ise satıştan kaldır]
    H --> I[Sipariş belgesini 'Onay Bekliyor' durumuyla yaz]
    I --> J[Sepeti boşalt]
    J --> K[Siparişlerim ekranı]
    K --> L{Admin kararı}
    L -- Onayla --> M[Durum: Onaylandı]
    L -- Reddet --> N[Durum: Reddedildi, stok iade]
```

## Proje yapısı

```
app/src/main/java/com/koleksiyoncu/app/
├── MainActivity.kt              # Tek Activity; role göre arayüz seçimi
├── data/
│   ├── model/Models.kt          # Firestore veri sınıfları
│   ├── remote/                  # Retrofit API arayüzleri ve DTO'lar
│   └── repository/              # Auth, Product, Cart, Order, User, Api, Seed, Backup
├── ui/
│   ├── SessionViewModel.kt      # Oturum + rol durumu
│   ├── auth/                    # Giriş, Kayıt, Şifre sıfırlama
│   ├── shop/                    # Ürün listesi, detay, sepet, siparişler, döviz
│   ├── profile/                 # Profil
│   ├── admin/                   # Admin paneli ve yönetim ekranları
│   ├── navigation/              # Rotalar, alt menü, NavHost'lar
│   ├── components/              # Ortak arayüz bileşenleri
│   └── theme/                   # Renk ve yazı tipleri
└── util/                        # Biçimlendirme, hata mesajları, resim, sensör
```

## Play Store'a hazırlık
1. **Build > Generate Signed App Bundle / APK** > **Android App Bundle** seçin.
2. Yeni bir anahtar deposu (`.jks`) oluşturun ve güvenli bir yerde saklayın (GitHub'a yüklemeyin).
3. `release` derlemesinde kod küçültme (R8) açıktır. Çıkan `app-release.aab` dosyası Play Console'a yüklenebilir.
