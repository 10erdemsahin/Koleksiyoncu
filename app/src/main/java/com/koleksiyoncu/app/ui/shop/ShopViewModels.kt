package com.koleksiyoncu.app.ui.shop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.CartItem
import com.koleksiyoncu.app.data.model.Order
import com.koleksiyoncu.app.data.model.Product
import com.koleksiyoncu.app.data.remote.dto.WikiSummaryDto
import com.koleksiyoncu.app.data.repository.ApiRepository
import com.koleksiyoncu.app.data.repository.CartRepository
import com.koleksiyoncu.app.data.repository.OrderRepository
import com.koleksiyoncu.app.data.repository.ProductRepository
import com.koleksiyoncu.app.data.repository.RatePoint
import com.koleksiyoncu.app.data.repository.RatesResult
import com.koleksiyoncu.app.util.toUserMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Liste/yükleme durumları için genel UI durumu */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/** Bir Flow'u UiState'e çevirip ViewModel ömrü boyunca paylaşır. */
fun <T> Flow<T>.asUiState(vm: ViewModel): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.toUserMessage())) }
        .stateIn(vm.viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

/**
 * Kullanıcı tarafının paylaşılan ViewModel'i: ürün listesi, sepet ve sipariş verme.
 * UserApp seviyesinde bir kez oluşturulur; böylece alt bardaki sepet rozeti,
 * ürün listesi ve sepet ekranı aynı veriyi görür.
 */
class ShopViewModel : ViewModel() {
    private val productRepository = ProductRepository()
    private val cartRepository = CartRepository()
    private val orderRepository = OrderRepository()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    var busy by mutableStateOf(false)
        private set

    /** Kullanıcılar sadece satışta olan ürünleri görür. */
    val products: StateFlow<UiState<List<Product>>> = productRepository.observeProducts()
        .map { list -> list.filter { it.onSale } }
        .asUiState(this)

    // Arama ve kategori filtresi
    val query = MutableStateFlow("")
    val category = MutableStateFlow<String?>(null)

    val filteredProducts: StateFlow<UiState<List<Product>>> =
        combine(products, query, category) { state, q, cat -> applyFilter(state, q, cat) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Arama metni ad, ülke veya yılda geçiyorsa ve kategori uyuyorsa ürün listede kalır. */
    private fun applyFilter(state: UiState<List<Product>>, q: String, cat: String?): UiState<List<Product>> {
        if (state !is UiState.Success) return state
        return UiState.Success(state.data.filter { p ->
            (cat == null || p.category == cat) &&
                (q.isBlank() || p.name.contains(q, true) || p.country.contains(q, true) ||
                    p.year.toString().contains(q))
        })
    }

    private var uid: String? = null
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart

    /** Oturumdaki kullanıcının sepetini dinlemeye başlar. */
    fun bindUser(user: AppUser) {
        if (uid == user.uid) return
        uid = user.uid
        viewModelScope.launch {
            cartRepository.observeCart(user.uid)
                .catch { _messages.send(it.toUserMessage()) }
                .collect { _cart.value = it }
        }
    }

    fun cartTotal(items: List<CartItem>): Double = items.sumOf { it.lineTotal }

    private fun launchAction(success: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            try {
                block()
                if (success != null) _messages.send(success)
            } catch (e: Exception) {
                _messages.send(e.toUserMessage())
            } finally {
                busy = false
            }
        }
    }

    fun addToCart(product: Product) {
        val id = uid ?: return
        launchAction("\"${product.name}\" sepete eklendi.") { cartRepository.addToCart(id, product) }
    }

    fun changeQuantity(item: CartItem, newQuantity: Int) {
        val id = uid ?: return
        launchAction(null) {
            // Güncel stok bilgisi ile kontrol edilir
            val stock = productRepository.getProduct(item.productId)?.stock ?: 0
            cartRepository.setQuantity(id, item.productId, newQuantity, stock)
        }
    }

    fun removeFromCart(item: CartItem) {
        val id = uid ?: return
        launchAction("\"${item.name}\" sepetten çıkarıldı.") { cartRepository.removeFromCart(id, item.productId) }
    }

    fun placeOrder(user: AppUser, address: String, phone: String, onSuccess: () -> Unit) {
        launchAction("Siparişiniz alındı! Admin onayından sonra hazırlanacak.") {
            orderRepository.placeOrder(user, cart.value, address, phone)
            onSuccess()
        }
    }
}

/** Ürün detay ekranı: ürün + 2 Web API (döviz karşılığı ve menşe ülke bilgisi) */
class ProductDetailViewModel : ViewModel() {
    private val productRepository = ProductRepository()
    private val apiRepository = ApiRepository()

    private var productId: String? = null
    var product by mutableStateOf<UiState<Product?>>(UiState.Loading)
        private set
    var rates by mutableStateOf<RatesResult?>(null)
        private set
    var country by mutableStateOf<UiState<WikiSummaryDto>>(UiState.Loading)
        private set
    private var loadedCountry: String? = null

    fun load(id: String) {
        if (productId == id) return
        productId = id
        viewModelScope.launch {
            productRepository.observeProduct(id)
                .catch { product = UiState.Error(it.toUserMessage()) }
                .collect { p ->
                    product = UiState.Success(p)
                    if (p != null && p.country != loadedCountry) loadCountry(p.country)
                }
        }
        viewModelScope.launch {
            rates = runCatching { apiRepository.latestRates() }.getOrNull()
        }
    }

    fun loadCountry(name: String) {
        loadedCountry = name
        country = UiState.Loading
        viewModelScope.launch {
            country = try {
                UiState.Success(apiRepository.countrySummary(name))
            } catch (e: Exception) {
                UiState.Error(e.toUserMessage())
            }
        }
    }
}

/** Kullanıcının sipariş geçmişi */
class MyOrdersViewModel : ViewModel() {
    private val orderRepository = OrderRepository()
    private var bound: StateFlow<UiState<List<Order>>>? = null

    fun orders(uid: String): StateFlow<UiState<List<Order>>> =
        bound ?: orderRepository.observeMyOrders(uid).asUiState(this).also { bound = it }
}

/** Döviz kurları ekranı (Frankfurter API) */
class CurrencyViewModel : ViewModel() {
    private val apiRepository = ApiRepository()

    var rates by mutableStateOf<UiState<RatesResult>>(UiState.Loading)
        private set
    var selectedCode by mutableStateOf("USD")
        private set
    var history by mutableStateOf<UiState<List<RatePoint>>>(UiState.Loading)
        private set

    init {
        refresh(force = false)
    }

    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            rates = UiState.Loading
            rates = try {
                UiState.Success(apiRepository.latestRates(forceRefresh = force))
            } catch (e: Exception) {
                UiState.Error(e.toUserMessage())
            }
        }
        loadHistory(selectedCode)
    }

    fun select(code: String) {
        selectedCode = code
        loadHistory(code)
    }

    private fun loadHistory(code: String) {
        viewModelScope.launch {
            history = UiState.Loading
            history = try {
                UiState.Success(apiRepository.history(code))
            } catch (e: Exception) {
                UiState.Error(e.toUserMessage())
            }
        }
    }
}
