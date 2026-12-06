package com.koleksiyoncu.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.repository.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Uygulamanın oturum durumu */
sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val user: AppUser) : SessionState
}

/**
 * Oturumu yöneten ViewModel. Firebase Auth durumunu ve kullanıcının profil belgesini
 * birlikte dinler. Rol (admin/user) bu belgeden okunur ve hangi ekranların
 * gösterileceğine burada karar verilir (rol tabanlı erişim kontrolü).
 */
class SessionViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<SessionState> = authRepository.authState()
        .flatMapLatest { firebaseUser ->
            if (firebaseUser == null) {
                flowOf(SessionState.LoggedOut)
            } else {
                authRepository.observeUser(firebaseUser.uid).map { user ->
                    when {
                        user == null -> SessionState.LoggedOut
                        !user.active -> {
                            // Admin oturum açıkken hesabı dondurursa kullanıcı anında çıkarılır.
                            if (user.deactivatedBy == "admin") authRepository.logout()
                            SessionState.LoggedOut
                        }
                        else -> SessionState.LoggedIn(user)
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    fun logout() = authRepository.logout()
}
