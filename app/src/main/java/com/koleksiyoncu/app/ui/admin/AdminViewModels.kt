package com.koleksiyoncu.app.ui.admin

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.Order
import com.koleksiyoncu.app.data.model.Product
import com.koleksiyoncu.app.data.repository.BackupRepository
import com.koleksiyoncu.app.data.repository.OrderRepository
import com.koleksiyoncu.app.data.repository.ProductInput
import com.koleksiyoncu.app.data.repository.ProductRepository
import com.koleksiyoncu.app.data.repository.SeedRepository
import com.koleksiyoncu.app.data.repository.UserRepository
import com.koleksiyoncu.app.ui.shop.UiState
import com.koleksiyoncu.app.ui.shop.asUiState
import com.koleksiyoncu.app.util.ImageUtils
import com.koleksiyoncu.app.util.toUserMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Admin ekranlarının ortak tabanı: meşgul durumu + tek seferlik mesajlar */
abstract class BaseAdminViewModel : ViewModel() {
    var busy by mutableStateOf(false)
        protected set

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /** İşlem sonucuna göre oluşan mesajı ekrana (Snackbar) gönderir. */
    protected suspend fun showMessage(message: String) = _messages.send(message)

    protected fun launchAction(success: String?, onSuccess: () -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            try {
                block()
                success?.let { _messages.send(it) }
                onSuccess()
            } catch (e: Exception) {
                _messages.send(e.toUserMessage())
            } finally {
                busy = false
            }
        }
    }
}

/** Admin paneli: tüm koleksiyonları dinler, istatistik üretir, örnek veri ve yedekleme işlemleri */
class AdminViewModel : BaseAdminViewModel() {
    private val productRepository = ProductRepository()
    private val userRepository = UserRepository()
    private val orderRepository = OrderRepository()
    private val seedRepository = SeedRepository()
    private val backupRepository = BackupRepository()

    val products: StateFlow<UiState<List<Product>>> = productRepository.observeProducts().asUiState(this)
    val users: StateFlow<UiState<List<AppUser>>> = userRepository.observeAllUsers().asUiState(this)
    val orders: StateFlow<UiState<List<Order>>> = orderRepository.observeAllOrders().asUiState(this)

    // ----- Ürün yönetimi -----
    fun toggleOnSale(product: Product, onSale: Boolean) =
        launchAction(if (onSale) "Ürün satışa sunuldu." else "Ürün satıştan kaldırıldı.") {
            productRepository.setOnSale(product, onSale)
        }

    fun deleteProduct(product: Product) =
        launchAction("\"${product.name}\" silindi.") { productRepository.deleteProduct(product.id) }

    // ----- Sipariş takibi -----
    fun approve(order: Order) = launchAction("Sipariş onaylandı.") { orderRepository.approveOrder(order.id) }

    fun reject(order: Order) = launchAction("Sipariş reddedildi, ürünler stoğa geri eklendi.") {
        orderRepository.rejectOrder(order)
    }

    // ----- Örnek veri ve yedekleme -----
    fun seedProducts() = launchAction(null) {
        val count = seedRepository.seedProducts()
        showMessage("$count örnek ürün eklendi.")
    }

    fun seedUsers(context: Context) = launchAction(null) {
        val count = seedRepository.seedUsers(context.applicationContext)
        showMessage(
            if (count == 0) "Demo kullanıcılar zaten mevcut."
            else "$count demo kullanıcı oluşturuldu (şifre: ${SeedRepository.DEMO_PASSWORD})."
        )
    }

    fun exportBackup(context: Context, uri: Uri) = launchAction(null) {
        val count = backupRepository.exportToJson(context.applicationContext, uri)
        showMessage("Yedek alındı: $count kayıt JSON dosyasına yazıldı.")
    }
}

/** Ürün ekleme / güncelleme formu */
class ProductEditViewModel : BaseAdminViewModel() {
    private val repository = ProductRepository()

    var loaded by mutableStateOf(false)
        private set
    var original by mutableStateOf<Product?>(null)
        private set
    /** Formdaki güncel fotoğraf (Base64). Boş metin = fotoğraf yok. */
    var imageBase64 by mutableStateOf("")
        private set

    fun load(productId: String?) {
        if (loaded) return
        if (productId == null) {
            loaded = true
            return
        }
        viewModelScope.launch {
            try {
                val product = repository.getProduct(productId)
                original = product
                imageBase64 = product?.imageBase64.orEmpty()
            } finally {
                loaded = true
            }
        }
    }

    /** Galeriden seçilen fotoğrafı arka planda sıkıştırır */
    fun pickImage(context: Context, uri: Uri) = launchAction(null) {
        imageBase64 = withContext(Dispatchers.Default) { ImageUtils.uriToBase64(context, uri) }
    }

    fun removeImage() {
        imageBase64 = ""
    }

    fun save(input: ProductInput, onDone: () -> Unit) {
        val id = original?.id
        launchAction(if (id == null) "Ürün eklendi." else "Ürün güncellendi.", onSuccess = onDone) {
            if (id == null) repository.addProduct(input, imageBase64)
            else repository.updateProduct(id, input, imageBase64)
        }
    }
}

/** Kullanıcı düzenleme ekranı */
class UserEditViewModel : BaseAdminViewModel() {
    private val repository = UserRepository()

    var user by mutableStateOf<AppUser?>(null)
        private set
    var loaded by mutableStateOf(false)
        private set

    fun load(uid: String) {
        if (loaded) return
        viewModelScope.launch {
            try {
                user = repository.getUser(uid)
            } finally {
                loaded = true
            }
        }
    }

    fun save(name: String, surname: String, role: String) {
        val u = user ?: return
        launchAction("Kullanıcı güncellendi.") {
            repository.updateUser(u.uid, name, surname, role)
            user = repository.getUser(u.uid)
        }
    }

    fun setActive(active: Boolean) {
        val u = user ?: return
        launchAction(if (active) "Hesap aktifleştirildi." else "Hesap donduruldu.") {
            repository.setActive(u.uid, active)
            user = repository.getUser(u.uid)
        }
    }

    fun delete(onDone: () -> Unit) {
        val u = user ?: return
        launchAction("Kullanıcı silindi.", onSuccess = onDone) { repository.deleteUser(u.uid) }
    }
}
