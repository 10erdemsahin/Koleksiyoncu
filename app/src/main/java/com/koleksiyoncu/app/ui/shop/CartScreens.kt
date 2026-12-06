package com.koleksiyoncu.app.ui.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.CartItem
import com.koleksiyoncu.app.ui.components.AppTextField
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.InfoRow
import com.koleksiyoncu.app.ui.components.MessageBox
import com.koleksiyoncu.app.ui.components.PrimaryButton
import com.koleksiyoncu.app.util.toTl

// ---------------------------------------------------------------------------
// EKRAN: Sepet — ekleme/çıkarma, adet değiştirme, toplam tutar
// ---------------------------------------------------------------------------
@Composable
fun CartScreen(vm: ShopViewModel, onCheckout: () -> Unit, onBrowse: () -> Unit) {
    val cart by vm.cart.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { AppTopBar("Sepetim") },
        bottomBar = {
            if (cart.isNotEmpty()) {
                Surface(tonalElevation = 3.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Toplam (${cart.sumOf { it.quantity }} ürün)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                vm.cartTotal(cart).toTl(),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        PrimaryButton("Siparişi Tamamla", onClick = onCheckout, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    ) { padding ->
        if (cart.isEmpty()) {
            MessageBox(
                "Sepetiniz boş.",
                Modifier.padding(padding),
                icon = Icons.Filled.ShoppingCart,
                actionLabel = "Ürünlere göz at",
                onAction = onBrowse
            )
        } else {
            LazyColumn(
                Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cart, key = { it.productId }) { item ->
                    CartRow(
                        item = item,
                        onMinus = { vm.changeQuantity(item, item.quantity - 1) },
                        onPlus = { vm.changeQuantity(item, item.quantity + 1) },
                        onRemove = { vm.removeFromCart(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CartRow(item: CartItem, onMinus: () -> Unit, onPlus: () -> Unit, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text("Birim: ${item.price.toTl()}", style = MaterialTheme.typography.bodySmall)
                Text(item.lineTotal.toTl(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onMinus) { Icon(Icons.Filled.Remove, "Azalt") }
            Text(item.quantity.toString(), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onPlus) { Icon(Icons.Filled.Add, "Artır") }
            IconButton(onClick = onRemove) { Icon(Icons.Filled.Delete, "Sepetten çıkar", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN: Sipariş Onayı (adres + telefon + özet)
// ---------------------------------------------------------------------------
@Composable
fun CheckoutScreen(user: AppUser, vm: ShopViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val cart by vm.cart.collectAsStateWithLifecycle()
    var address by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }

    Scaffold(topBar = { AppTopBar("Siparişi Tamamla", onBack = onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Sipariş Özeti", style = MaterialTheme.typography.titleLarge)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    cart.forEach { item ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("${item.quantity} × ${item.name}", Modifier.weight(1f))
                            Text(item.lineTotal.toTl())
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text("Toplam", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text(vm.cartTotal(cart).toTl(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Text("Teslimat Bilgileri", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            InfoRow("Alıcı", user.fullName)
            InfoRow("E-posta", user.email)
            AppTextField(address, { address = it }, "Teslimat adresi", singleLine = false, minLines = 3, leadingIcon = Icons.Filled.Home)
            AppTextField(phone, { phone = it }, "Telefon", keyboardType = KeyboardType.Phone, leadingIcon = Icons.Filled.Phone)
            Text(
                "Ödeme kapıda yapılır. Siparişiniz admin onayından sonra kargoya verilir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.size(4.dp))
            PrimaryButton(
                "Siparişi Onayla",
                onClick = { vm.placeOrder(user, address, phone, onSuccess = onDone) },
                loading = vm.busy,
                enabled = cart.isNotEmpty()
            )
        }
    }
}
