package com.koleksiyoncu.app.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koleksiyoncu.app.data.repository.AuthRepository
import com.koleksiyoncu.app.data.repository.LoginResult
import com.koleksiyoncu.app.util.isValidEmail
import com.koleksiyoncu.app.util.toUserMessage
import kotlinx.coroutines.launch

/** Giriş, kayıt ve şifre sıfırlama ekranlarının ortak ViewModel'i */
class AuthViewModel : ViewModel() {

    private val repository = AuthRepository()

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var info by mutableStateOf<String?>(null)
        private set
    /** Kullanıcı hesabını kendisi pasifleştirmişse true olur; ekran onay penceresi gösterir. */
    var askReactivate by mutableStateOf(false)
        private set

    fun clearMessages() {
        error = null
        info = null
    }

    /** Ortak yardımcı: yükleniyor durumunu yönetir ve hataları Türkçe mesaja çevirir. */
    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            loading = true
            error = null
            try {
                block()
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                loading = false
            }
        }
    }

    fun login(email: String, password: String) {
        if (!isValidEmail(email)) { error = "Geçerli bir e-posta adresi girin."; return }
        if (password.isEmpty()) { error = "Şifrenizi girin."; return }
        launchAction {
            when (repository.login(email, password)) {
                LoginResult.Success -> Unit  // SessionViewModel oturumu algılayıp ana ekrana geçer
                LoginResult.SelfDeactivated -> askReactivate = true
            }
        }
    }

    fun reactivate() {
        askReactivate = false
        launchAction { repository.reactivateSelf() }
    }

    fun cancelReactivate() {
        askReactivate = false
        repository.logout()
    }

    fun register(name: String, surname: String, email: String, password: String, passwordAgain: String) {
        error = when {
            name.isBlank() || surname.isBlank() -> "Ad ve soyad zorunludur."
            !isValidEmail(email) -> "Geçerli bir e-posta adresi girin."
            password.length < 6 -> "Şifre en az 6 karakter olmalıdır."
            password != passwordAgain -> "Şifreler eşleşmiyor."
            else -> null
        }
        if (error != null) return
        launchAction { repository.register(name, surname, email, password) }
    }

    fun sendReset(email: String) {
        if (!isValidEmail(email)) { error = "Geçerli bir e-posta adresi girin."; return }
        launchAction {
            repository.sendPasswordReset(email)
            info = "Şifre sıfırlama bağlantısı $email adresine gönderildi. Gelen kutunuzu (ve spam klasörünü) kontrol edin."
        }
    }
}
