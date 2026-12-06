package com.koleksiyoncu.app.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.OrderStatus
import com.koleksiyoncu.app.data.model.Product
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.ConfirmDialog
import com.koleksiyoncu.app.ui.components.LoadingBox
import com.koleksiyoncu.app.ui.components.MessageBox
import com.koleksiyoncu.app.ui.components.ProductImage
import com.koleksiyoncu.app.ui.components.StatusChip
import com.koleksiyoncu.app.ui.shop.OrderCard
import com.koleksiyoncu.app.ui.shop.UiState
import com.koleksiyoncu.app.ui.theme.SuccessGreen
import com.koleksiyoncu.app.ui.theme.WarningAmber
import com.koleksiyoncu.app.util.toTl
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Admin ViewModel mesajlarını ortak Snackbar'a yönlendirir */
@Composable
fun CollectMessages(vm: BaseAdminViewModel, snackbar: SnackbarHostState) {
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }
}

// ---------------------------------------------------------------------------
// EKRAN: Admin Paneli — özet istatistikler, örnek veri yükleme, veritabanı yedeği
// ---------------------------------------------------------------------------
@Composable
fun AdminDashboardScreen(admin: AppUser, vm: AdminViewModel, onNavigate: (String) -> Unit) {
    val products by vm.products.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Yedek dosyasının nereye kaydedileceğini kullanıcıya sorar (Storage Access Framework)
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) vm.exportBackup(context, uri) }

    val productList = (products as? UiState.Success)?.data.orEmpty()
    val userList = (users as? UiState.Success)?.data.orEmpty()
    val orderList = (orders as? UiState.Success)?.data.orEmpty()
    val pending = orderList.count { it.status == OrderStatus.PENDING }
    val revenue = orderList.filter { it.status == OrderStatus.APPROVED }.sumOf { it.total }

    Scaffold(topBar = { AppTopBar("Admin Paneli") }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Hoş geldiniz, ${admin.name}", style = MaterialTheme.typography.headlineSmall)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Ürün", productList.size.toString(), Icons.Filled.Inventory2, Modifier.weight(1f)) { onNavigate("admin_products") }
                StatCard("Kullanıcı", userList.size.toString(), Icons.Filled.People, Modifier.weight(1f)) { onNavigate("admin_users") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Bekleyen Sipariş", pending.toString(), Icons.Filled.Receipt, Modifier.weight(1f)) { onNavigate("admin_orders") }
                StatCard("Onaylı Ciro", revenue.toTl(), Icons.AutoMirrored.Filled.TrendingUp, Modifier.weight(1f)) { onNavigate("admin_orders") }
            }
            val outOfStock = productList.count { it.stock == 0 }
            if (outOfStock > 0) {
                Card(colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.12f))) {
                    Text(
                        "$outOfStock ürünün stoğu bitti. Stok girmeden satışa sunulamaz.",
                        Modifier.padding(12.dp), color = WarningAmber
                    )
                }
            }

            Text("Veri İşlemleri", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            ActionButton("Örnek ürünleri yükle (14 kayıt)", Icons.AutoMirrored.Filled.PlaylistAdd, vm.busy) { vm.seedProducts() }
            ActionButton("Demo kullanıcıları oluştur (10 kayıt)", Icons.Filled.GroupAdd, vm.busy) { vm.seedUsers(context) }
            ActionButton("Veritabanı yedeği al (JSON)", Icons.Filled.Backup, vm.busy) {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                backupLauncher.launch("koleksiyoncu_yedek_$stamp.json")
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ActionButton(text: String, icon: ImageVector, busy: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, null)
        Spacer(Modifier.width(8.dp))
        Text(text, Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------------------
// EKRAN: Admin Ürün Yönetimi — listeleme, satışa sunma/kaldırma, silme
// ---------------------------------------------------------------------------
@Composable
fun AdminProductsScreen(vm: AdminViewModel, onAdd: () -> Unit, onEdit: (String) -> Unit) {
    val state by vm.products.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Product?>(null) }

    toDelete?.let { product ->
        ConfirmDialog(
            title = "Ürünü sil",
            text = "\"${product.name}\" kalıcı olarak silinecek. Emin misiniz?",
            confirmLabel = "Sil",
            onConfirm = { vm.deleteProduct(product) },
            onDismiss = { toDelete = null }
        )
    }

    Scaffold(
        topBar = { AppTopBar("Ürün Yönetimi") },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Filled.Add, "Yeni ürün") }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (val s = state) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> MessageBox(s.message)
                is UiState.Success -> if (s.data.isEmpty()) {
                    MessageBox("Henüz ürün yok. + ile ekleyin veya panelden örnek ürünleri yükleyin.", icon = Icons.Filled.Inventory2)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(s.data, key = { it.id }) { product ->
                            AdminProductRow(
                                product = product,
                                onToggle = { vm.toggleOnSale(product, it) },
                                onEdit = { onEdit(product.id) },
                                onDelete = { toDelete = product }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminProductRow(product: Product, onToggle: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductImage(product.imageBase64, product.category, Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)), iconSize = 28.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${product.price.toTl()} · Stok: ${product.stock}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                when {
                    product.stock == 0 -> StatusChip("Stok yok", MaterialTheme.colorScheme.error)
                    product.onSale -> StatusChip("Satışta", SuccessGreen)
                    else -> StatusChip("Satışta değil", WarningAmber)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(checked = product.onSale, onCheckedChange = onToggle)
                Row {
                    IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Düzenle") }
                    IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Sil", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN: Admin Kullanıcı Yönetimi — tüm kullanıcıları görüntüleme ve arama
// ---------------------------------------------------------------------------
@Composable
fun AdminUsersScreen(vm: AdminViewModel, onUserClick: (String) -> Unit) {
    val state by vm.users.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    Scaffold(topBar = { AppTopBar("Kullanıcı Yönetimi") }) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Ad, soyad veya e-posta ara…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp, 8.dp)
            )
            when (val s = state) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> MessageBox(s.message)
                is UiState.Success -> {
                    val list = s.data.filter {
                        query.isBlank() || it.fullName.contains(query, true) || it.email.contains(query, true)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text("${list.size} kullanıcı", style = MaterialTheme.typography.labelLarge)
                        }
                        items(list, key = { it.uid }) { user ->
                            Card(Modifier.fillMaxWidth().clickable { onUserClick(user.uid) }) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                                        Text(user.email, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (user.isAdmin) {
                                        StatusChip("Admin", MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    if (user.active) StatusChip("Aktif", SuccessGreen)
                                    else StatusChip("Pasif", MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN: Admin Sipariş Takibi — tüm siparişler, durum filtresi, onay/ret
// ---------------------------------------------------------------------------
@Composable
fun AdminOrdersScreen(vm: AdminViewModel) {
    val state by vm.orders.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf<String?>(OrderStatus.PENDING) }
    val filters = listOf(null, OrderStatus.PENDING, OrderStatus.APPROVED, OrderStatus.REJECTED)

    Scaffold(topBar = { AppTopBar("Sipariş Takibi") }) { padding ->
        Column(Modifier.padding(padding)) {
            LazyRow(
                contentPadding = PaddingValues(16.dp, 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f ?: "Tümü") })
                }
            }
            when (val s = state) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> MessageBox(s.message)
                is UiState.Success -> {
                    val list = s.data.filter { filter == null || it.status == filter }
                    if (list.isEmpty()) {
                        MessageBox("Bu durumda sipariş yok.", icon = Icons.Filled.Receipt)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(list, key = { it.id }) { order ->
                                OrderCard(order, showCustomer = true) {
                                    if (order.status == OrderStatus.PENDING) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(top = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(onClick = { vm.reject(order) }, enabled = !vm.busy, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Filled.Close, null, tint = MaterialTheme.colorScheme.error)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Reddet", color = MaterialTheme.colorScheme.error)
                                            }
                                            Button(
                                                onClick = { vm.approve(order) }, enabled = !vm.busy, modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Check, null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Onayla", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
