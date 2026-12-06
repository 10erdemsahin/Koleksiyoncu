package com.koleksiyoncu.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.koleksiyoncu.app.ui.components.AppTextField
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.PasswordField
import com.koleksiyoncu.app.ui.components.PrimaryButton

/** Oturum açılmamışken gösterilen ekranlar: Giriş, Kayıt, Şifremi Unuttum */
@Composable
fun AuthNavHost() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "login") {
        composable("login") {
            LoginScreen(
                onRegister = { nav.navigate("register") },
                onForgot = { nav.navigate("forgot") }
            )
        }
        composable("register") { RegisterScreen(onBack = { nav.popBackStack() }) }
        composable("forgot") { ForgotPasswordScreen(onBack = { nav.popBackStack() }) }
    }
}

@Composable
private fun ErrorAndInfo(error: String?, info: String? = null) {
    if (error != null) {
        Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 6.dp))
    }
    if (info != null) {
        Text(info, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(vertical = 6.dp))
    }
}

// ---------------------------------------------------------------------------
// EKRAN 1: Giriş
// ---------------------------------------------------------------------------
@Composable
fun LoginScreen(onRegister: () -> Unit, onForgot: () -> Unit, vm: AuthViewModel = viewModel()) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    if (vm.askReactivate) {
        AlertDialog(
            onDismissRequest = vm::cancelReactivate,
            title = { Text("Hesabınız pasif") },
            text = { Text("Hesabınızı daha önce pasifleştirdiniz. Yeniden etkinleştirmek ister misiniz?") },
            confirmButton = { TextButton(onClick = vm::reactivate) { Text("Etkinleştir") } },
            dismissButton = { TextButton(onClick = vm::cancelReactivate) { Text("Vazgeç") } }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(32.dp))
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(96.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Toll, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(60.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Koleksiyoncu", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            "Eski para ve pul alım satım platformu",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        AppTextField(
            email, { email = it; vm.clearMessages() }, "E-posta",
            keyboardType = KeyboardType.Email, leadingIcon = Icons.Filled.Email
        )
        PasswordField(password, { password = it; vm.clearMessages() }, leadingIcon = Icons.Filled.Lock)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgot) { Text("Şifremi unuttum") }
        }
        ErrorAndInfo(vm.error)
        PrimaryButton("Giriş Yap", onClick = { vm.login(email, password) }, loading = vm.loading)

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hesabınız yok mu?")
            TextButton(onClick = onRegister) { Text("Kayıt olun") }
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN 2: Kayıt
// ---------------------------------------------------------------------------
@Composable
fun RegisterScreen(onBack: () -> Unit, vm: AuthViewModel = viewModel()) {
    var name by rememberSaveable { mutableStateOf("") }
    var surname by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var password2 by rememberSaveable { mutableStateOf("") }

    Scaffold(topBar = { AppTopBar("Kayıt Ol", onBack = onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text("Koleksiyonunuzu büyütmeye başlayın.", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            AppTextField(name, { name = it }, "Ad", leadingIcon = Icons.Filled.Person)
            AppTextField(surname, { surname = it }, "Soyad", leadingIcon = Icons.Filled.Badge)
            AppTextField(email, { email = it }, "E-posta", keyboardType = KeyboardType.Email, leadingIcon = Icons.Filled.Email)
            PasswordField(password, { password = it }, "Şifre (en az 6 karakter)", leadingIcon = Icons.Filled.Lock)
            PasswordField(password2, { password2 = it }, "Şifre (tekrar)", leadingIcon = Icons.Filled.Lock)
            ErrorAndInfo(vm.error)
            PrimaryButton(
                "Kayıt Ol",
                onClick = { vm.register(name, surname, email, password, password2) },
                loading = vm.loading
            )
            // Kayıt başarılı olunca Firebase oturumu otomatik açar; SessionViewModel ana ekrana geçirir.
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN 3: Şifremi Unuttum (e-posta ile güvenli sıfırlama)
// ---------------------------------------------------------------------------
@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, vm: AuthViewModel = viewModel()) {
    var email by rememberSaveable { mutableStateOf("") }
    Scaffold(topBar = { AppTopBar("Şifre Sıfırlama", onBack = onBack) }) { padding ->
        Column(Modifier.padding(padding).padding(24.dp)) {
            Text(
                "Hesabınıza kayıtlı e-posta adresini girin. Size şifrenizi yenilemeniz için güvenli bir bağlantı göndereceğiz.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(16.dp))
            AppTextField(email, { email = it; vm.clearMessages() }, "E-posta", keyboardType = KeyboardType.Email, leadingIcon = Icons.Filled.Email)
            ErrorAndInfo(vm.error, vm.info)
            PrimaryButton("Bağlantı Gönder", onClick = { vm.sendReset(email) }, loading = vm.loading)
        }
    }
}
