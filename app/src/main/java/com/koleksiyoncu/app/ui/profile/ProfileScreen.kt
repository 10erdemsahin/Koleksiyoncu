package com.koleksiyoncu.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.repository.AuthRepository
import com.koleksiyoncu.app.ui.components.AppTextField
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.ConfirmDialog
import com.koleksiyoncu.app.ui.components.PasswordField
import com.koleksiyoncu.app.ui.components.PrimaryButton
import com.koleksiyoncu.app.ui.components.StatusChip
import com.koleksiyoncu.app.util.isValidEmail
import com.koleksiyoncu.app.util.toDateText
import com.koleksiyoncu.app.util.toUserMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Profil ekranı ViewModel'i: hem User hem Admin kendi bilgilerini buradan yönetir. */
class ProfileViewModel : ViewModel() {
    private val repository = AuthRepository()

    var busy by mutableStateOf(false)
        private set

    // Tek seferlik mesajlar (Snackbar) için kanal
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private fun launchAction(success: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            try {
                block()
                _messages.send(success)
            } catch (e: Exception) {
                _messages.send(e.toUserMessage())
            } finally {
                busy = false
            }
        }
    }

    fun updateName(name: String, surname: String) {
        if (name.isBlank() || surname.isBlank()) {
            viewModelScope.launch { _messages.send("Ad ve soyad boş olamaz.") }; return
        }
        launchAction("Ad soyad güncellendi.") { repository.updateName(name, surname) }
    }

    fun changeEmail(currentPassword: String, newEmail: String) {
        if (!isValidEmail(newEmail) || currentPassword.isEmpty()) {
            viewModelScope.launch { _messages.send("Geçerli bir e-posta ve mevcut şifrenizi girin.") }; return
        }
        launchAction("Doğrulama bağlantısı $newEmail adresine gönderildi. Onayladıktan sonra yeni e-postanızla giriş yapın.") {
            repository.changeEmail(currentPassword, newEmail)
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        if (newPassword.length < 6 || currentPassword.isEmpty()) {
            viewModelScope.launch { _messages.send("Mevcut şifrenizi ve en az 6 karakterlik yeni şifreyi girin.") }; return
        }
        launchAction("Şifreniz değiştirildi.") { repository.changePassword(currentPassword, newPassword) }
    }

    fun sendReset(email: String) =
        launchAction("Şifre sıfırlama bağlantısı $email adresine gönderildi.") { repository.sendPasswordReset(email) }

    fun deactivate() = launchAction("Hesabınız pasifleştirildi.") { repository.deactivateSelf() }

    fun logout() = repository.logout()
}

// ---------------------------------------------------------------------------
// EKRAN: Profil (görüntüleme + güncelleme + şifre sıfırlama + pasifleştirme)
// ---------------------------------------------------------------------------
@Composable
fun ProfileScreen(user: AppUser, vm: ProfileViewModel = viewModel()) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    var name by rememberSaveable(user.name) { mutableStateOf(user.name) }
    var surname by rememberSaveable(user.surname) { mutableStateOf(user.surname) }
    var newEmail by rememberSaveable { mutableStateOf("") }
    var emailPassword by rememberSaveable { mutableStateOf("") }
    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmDeactivate by remember { mutableStateOf(false) }

    if (confirmDeactivate) {
        ConfirmDialog(
            title = "Üyeliği pasifleştir",
            text = "Hesabınız geçici olarak devre dışı kalacak ve oturumunuz kapanacak. Daha sonra giriş yaparak yeniden etkinleştirebilirsiniz.",
            confirmLabel = "Pasifleştir",
            onConfirm = vm::deactivate,
            onDismiss = { confirmDeactivate = false }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar("Profilim", actions = {
                IconButton(onClick = vm::logout) { Icon(Icons.AutoMirrored.Filled.Logout, "Çıkış yap") }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profil bilgilerini görüntüleme
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                user.name.take(1).uppercase() + user.surname.take(1).uppercase(),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user.fullName, style = MaterialTheme.typography.titleLarge)
                        Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Üyelik: ${user.createdAt.toDateText()}", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusChip(if (user.isAdmin) "Admin" else "Üye", MaterialTheme.colorScheme.primary)
                }
            }

            SectionCard("Ad Soyad Güncelle") {
                AppTextField(name, { name = it }, "Ad", leadingIcon = Icons.Filled.Person)
                AppTextField(surname, { surname = it }, "Soyad", leadingIcon = Icons.Filled.Badge)
                PrimaryButton("Kaydet", onClick = { vm.updateName(name, surname) }, loading = vm.busy)
            }

            SectionCard("E-posta Değiştir") {
                AppTextField(newEmail, { newEmail = it }, "Yeni e-posta", keyboardType = KeyboardType.Email, leadingIcon = Icons.Filled.Email)
                PasswordField(emailPassword, { emailPassword = it }, "Mevcut şifre", leadingIcon = Icons.Filled.Lock)
                PrimaryButton("Doğrulama Bağlantısı Gönder", onClick = { vm.changeEmail(emailPassword, newEmail) }, loading = vm.busy)
            }

            SectionCard("Şifre Değiştir") {
                PasswordField(currentPassword, { currentPassword = it }, "Mevcut şifre", leadingIcon = Icons.Filled.Lock)
                PasswordField(newPassword, { newPassword = it }, "Yeni şifre", leadingIcon = Icons.Filled.Lock)
                PrimaryButton("Şifreyi Değiştir", onClick = { vm.changePassword(currentPassword, newPassword) }, loading = vm.busy)
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Şifrenizi hatırlamıyor musunuz?", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { vm.sendReset(user.email) }) {
                    Icon(Icons.Filled.LockReset, null)
                    Spacer(Modifier.width(6.dp))
                    Text("E-posta ile şifre sıfırlama bağlantısı gönder")
                }
            }

            SectionCard("Hesap") {
                Text(
                    "Hesabınızı geçici olarak devre dışı bırakabilirsiniz. Verileriniz silinmez.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { confirmDeactivate = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PersonOff, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text("Üyeliğimi Pasifleştir", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
