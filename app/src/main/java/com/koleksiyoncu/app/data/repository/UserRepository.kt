package com.koleksiyoncu.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.Roles
import com.koleksiyoncu.app.util.AppException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Admin'in kullanıcı yönetimi işlemleri (users koleksiyonu) */
class UserRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val users = db.collection("users")

    /** Tüm kullanıcıları görüntüleme */
    fun observeAllUsers(): Flow<List<AppUser>> = callbackFlow {
        val registration = users.orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snap?.toObjects(AppUser::class.java).orEmpty())
            }
        awaitClose { registration.remove() }
    }

    suspend fun getUser(uid: String): AppUser? =
        users.document(uid).get().await().toObject(AppUser::class.java)

    /** Kullanıcı bilgilerini güncelleme (ad, soyad, rol) */
    suspend fun updateUser(uid: String, name: String, surname: String, role: String) {
        if (name.isBlank() || surname.isBlank()) throw AppException("Ad ve soyad boş olamaz.")
        if (role != Roles.ADMIN && role != Roles.USER) throw AppException("Geçersiz rol.")
        users.document(uid).update(
            mapOf("name" to name.trim(), "surname" to surname.trim(), "role" to role)
        ).await()
    }

    /** Hesabı dondurma (pasifleştirme) veya tekrar aktifleştirme */
    suspend fun setActive(uid: String, active: Boolean) {
        users.document(uid).update(
            mapOf("active" to active, "deactivatedBy" to if (active) null else "admin")
        ).await()
    }

    /**
     * Kullanıcı hesabını silme: profil belgesi ve sepeti silinir.
     * Not: Firebase Auth hesabını istemciden silmek yalnızca Admin SDK ile mümkündür.
     * Profil belgesi silinen kullanıcı giriş yapamaz (bkz. AuthRepository.login).
     * Siparişler muhasebe kaydı olduğu için silinmez.
     */
    suspend fun deleteUser(uid: String) {
        val cartItems = db.collection("carts").document(uid).collection("items").get().await()
        val batch = db.batch()
        cartItems.documents.forEach { batch.delete(it.reference) }
        batch.delete(users.document(uid))
        batch.commit().await()
    }
}
