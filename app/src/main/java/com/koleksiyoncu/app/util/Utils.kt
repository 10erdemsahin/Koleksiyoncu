package com.koleksiyoncu.app.util

import android.util.Patterns
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

/** Uygulamanın kendi hata sınıfı: kullanıcıya doğrudan gösterilecek Türkçe mesaj taşır. */
class AppException(message: String) : Exception(message)

private val trLocale = Locale.forLanguageTag("tr-TR")

/** 1250.5 -> "₺1.250,50" */
fun Double.toTl(): String = NumberFormat.getCurrencyInstance(trLocale).format(this)

/** Döviz gibi diğer para birimleri için: 12.3456 -> "12,35" */
fun Double.format2(): String = String.format(trLocale, "%,.2f", this)

fun Double.format4(): String = String.format(trLocale, "%,.4f", this)

fun Timestamp?.toDateText(): String {
    if (this == null) return "-"
    return SimpleDateFormat("dd.MM.yyyy HH:mm", trLocale).format(toDate())
}

fun isValidEmail(email: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

/**
 * Firebase ve ağ hatalarını kullanıcıya gösterilecek Türkçe mesajlara çevirir.
 * Ekranlarda her yerde aynı mesajların görünmesi için tek bir fonksiyonda toplanmıştır.
 */
fun Throwable.toUserMessage(): String = when {
    // Transaction içinde fırlatılan AppException, Firestore tarafından sarmalanabilir
    this !is AppException && cause is AppException -> cause!!.toUserMessage()
    else -> toUserMessageInternal()
}

private fun Throwable.toUserMessageInternal(): String = when (this) {
    is AppException -> message ?: "Bir hata oluştu"
    is FirebaseAuthWeakPasswordException -> "Şifre çok zayıf. En az 6 karakter kullanın."
    is FirebaseAuthUserCollisionException -> "Bu e-posta adresi zaten kayıtlı."
    is FirebaseAuthInvalidUserException -> "Bu e-posta ile kayıtlı aktif bir hesap bulunamadı."
    is FirebaseAuthInvalidCredentialsException -> "E-posta veya şifre hatalı."
    is FirebaseAuthRecentLoginRequiredException -> "Güvenlik için lütfen çıkış yapıp tekrar giriş yapın."
    is FirebaseTooManyRequestsException -> "Çok fazla deneme yapıldı. Lütfen biraz sonra tekrar deneyin."
    is FirebaseNetworkException, is IOException -> "İnternet bağlantısı yok veya sunucuya ulaşılamıyor."
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Bu işlem için yetkiniz yok."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Veritabanına şu an ulaşılamıyor."
        else -> "Veritabanı hatası: ${message ?: code.name}"
    }
    else -> message ?: "Beklenmeyen bir hata oluştu"
}
