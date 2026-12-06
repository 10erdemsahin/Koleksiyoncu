package com.koleksiyoncu.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koleksiyoncu.app.ui.SessionState
import com.koleksiyoncu.app.ui.SessionViewModel
import com.koleksiyoncu.app.ui.auth.AuthNavHost
import com.koleksiyoncu.app.ui.navigation.AdminApp
import com.koleksiyoncu.app.ui.navigation.UserApp
import com.koleksiyoncu.app.ui.theme.KoleksiyoncuTheme

/**
 * Uygulamanın tek Activity'si. Tüm ekranlar Jetpack Compose ile çizilir.
 * Hangi arayüzün gösterileceği oturum durumuna ve kullanıcının rolüne göre seçilir:
 *   - Oturum yok      -> Giriş / Kayıt ekranları
 *   - Rol = "admin"   -> Admin arayüzü
 *   - Rol = "user"    -> Müşteri (alışveriş) arayüzü
 */
class MainActivity : ComponentActivity() {

    private val sessionViewModel: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoleksiyoncuTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val session by sessionViewModel.state.collectAsStateWithLifecycle()
                    when (val s = session) {
                        SessionState.Loading -> SplashScreen()
                        SessionState.LoggedOut -> AuthNavHost()
                        is SessionState.LoggedIn ->
                            if (s.user.isAdmin) AdminApp(s.user) else UserApp(s.user)
                    }
                }
            }
        }
    }
}

/** Oturum bilgisi Firebase'den okunurken gösterilen açılış ekranı */
@Composable
private fun SplashScreen() {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.Toll, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(12.dp))
        Text("Koleksiyoncu", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator()
    }
}
