package com.koleksiyoncu.app.data.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.Roles
import com.koleksiyoncu.app.util.AppException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Giriş denemesinin sonucu */
sealed interface LoginResult {
    data object Success : LoginResult
    /** Kullanıcı hesabını kendisi pasifleştirmiş; yeniden etkinleştirmesi sorulur. */
    data object SelfDeactivated : LoginResult
}

/**
 * Kimlik doğrulama işlemleri (Firebase Authentication) ve kullanıcının kendi
 * profil belgesi (users/{uid}) üzerindeki işlemler.
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val users = db.collection("users")

    val currentUser: FirebaseUser? get() = auth.currentUser

    /** Oturum açma/kapama değişikliklerini Flow olarak yayınlar. */
    fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /** users/{uid} belgesini canlı dinler; belge yoksa null yayınlar. */
    fun observeUser(uid: String): Flow<AppUser?> = callbackFlow {
        val registration = users.document(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            trySend(snap?.takeIf { it.exists() }?.toObject(AppUser::class.java))
        }
        awaitClose { registration.remove() }
    }

    /** Yeni kullanıcı kaydı: önce Auth hesabı açılır, sonra Firestore'a profil belgesi yazılır. */
    suspend fun register(name: String, surname: String, email: String, password: String) {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = result.user?.uid ?: throw AppException("Kayıt tamamlanamadı.")
        val data = mapOf(
            "uid" to uid,
            "name" to name.trim(),
            "surname" to surname.trim(),
            "email" to email.trim(),
            "role" to Roles.USER,          // Herkes "user" olarak kaydolur; admin konsoldan atanır.
            "active" to true,
            "deactivatedBy" to null,
            "createdAt" to FieldValue.serverTimestamp()
        )
        users.document(uid).set(data).await()
    }

    /**
     * Giriş: Auth ile doğrulandıktan sonra profil belgesi kontrol edilir.
     * - Belge yoksa (admin hesabı silmişse) giriş reddedilir.
     * - Admin hesabı dondurmuşsa giriş reddedilir.
     * - Kullanıcı kendisi pasifleştirmişse yeniden etkinleştirme sorulur.
     */
    suspend fun login(email: String, password: String): LoginResult {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val firebaseUser = result.user ?: throw AppException("Giriş yapılamadı.")
        val snap = users.document(firebaseUser.uid).get().await()
        val user = snap.toObject(AppUser::class.java)

        if (user == null) {
            auth.signOut()
            throw AppException("Bu hesap sistemden silinmiş. Yönetici ile iletişime geçin.")
        }
        if (!user.active) {
            if (user.deactivatedBy == "self") return LoginResult.SelfDeactivated
            auth.signOut()
            throw AppException("Hesabınız yönetici tarafından dondurulmuştur.")
        }

        // E-posta değişikliği doğrulandıysa Firestore'daki kopyayı da güncelle
        val authEmail = firebaseUser.email
        if (authEmail != null && authEmail != user.email) {
            users.document(firebaseUser.uid).update("email", authEmail).await()
        }
        return LoginResult.Success
    }

    /** Kendi pasifleştirdiği hesabı tekrar aktif hale getirir. */
    suspend fun reactivateSelf() {
        val uid = currentUser?.uid ?: throw AppException("Oturum bulunamadı.")
        users.document(uid).update(mapOf("active" to true, "deactivatedBy" to null)).await()
    }

    /** Şifre sıfırlama bağlantısını e-posta ile gönderir (güvenli sıfırlama mekanizması). */
    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    /** Hassas işlemlerden önce kullanıcının mevcut şifresiyle yeniden doğrulanması gerekir. */
    private suspend fun reauthenticate(currentPassword: String): FirebaseUser {
        val user = currentUser ?: throw AppException("Oturum bulunamadı.")
        val email = user.email ?: throw AppException("Hesapta e-posta bulunamadı.")
        user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
        return user
    }

    suspend fun updateName(name: String, surname: String) {
        val uid = currentUser?.uid ?: throw AppException("Oturum bulunamadı.")
        users.document(uid).update(mapOf("name" to name.trim(), "surname" to surname.trim())).await()
    }

    /**
     * E-posta değiştirme: Firebase yeni adrese doğrulama bağlantısı gönderir.
     * Kullanıcı bağlantıya tıklayınca e-posta değişir; bir sonraki girişte
     * Firestore'daki e-posta otomatik güncellenir (bkz. login()).
     */
    suspend fun changeEmail(currentPassword: String, newEmail: String) {
        val user = reauthenticate(currentPassword)
        user.verifyBeforeUpdateEmail(newEmail.trim()).await()
    }

    suspend fun changePassword(currentPassword: String, newPassword: String) {
        val user = reauthenticate(currentPassword)
        user.updatePassword(newPassword).await()
    }

    /** Üyeliği pasifleştirme: hesap silinmez, sadece "active=false" yapılır ve oturum kapanır. */
    suspend fun deactivateSelf() {
        val uid = currentUser?.uid ?: throw AppException("Oturum bulunamadı.")
        users.document(uid).update(mapOf("active" to false, "deactivatedBy" to "self")).await()
        auth.signOut()
    }

    fun logout() = auth.signOut()
}
