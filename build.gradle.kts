// Proje seviyesi Gradle dosyası: sadece eklenti (plugin) sürümlerini tanımlar.
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.3.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.0" apply false
    // Firebase yapılandırması (google-services.json) için gerekli eklenti
    id("com.google.gms.google-services") version "4.4.4" apply false
}
