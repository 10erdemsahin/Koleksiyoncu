package com.koleksiyoncu.app.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.Categories
import com.koleksiyoncu.app.data.model.Conditions
import com.koleksiyoncu.app.data.model.Roles
import com.koleksiyoncu.app.data.repository.ProductInput
import com.koleksiyoncu.app.ui.components.AppTextField
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.ConfirmDialog
import com.koleksiyoncu.app.ui.components.InfoRow
import com.koleksiyoncu.app.ui.components.LoadingBox
import com.koleksiyoncu.app.ui.components.MessageBox
import com.koleksiyoncu.app.ui.components.PrimaryButton
import com.koleksiyoncu.app.ui.components.ProductImage
import com.koleksiyoncu.app.ui.components.StatusChip
import com.koleksiyoncu.app.ui.theme.SuccessGreen
import com.koleksiyoncu.app.util.toDateText

// ---------------------------------------------------------------------------
// EKRAN: Ürün Ekle / Düzenle — ad, açıklama, adet, fiyat, fotoğraf, satış durumu
// ---------------------------------------------------------------------------
@Composable
fun ProductEditScreen(productId: String?, vm: ProductEditViewModel, onBack: () -> Unit) {
    LaunchedEffect(productId) { vm.load(productId) }

    Scaffold(topBar = { AppTopBar(if (productId == null) "Yeni Ürün" else "Ürünü Düzenle", onBack = onBack) }) { padding ->
        Box(Modifier.padding(padding)) {
            if (!vm.loaded) {
                LoadingBox()
            } else if (productId != null && vm.original == null) {
                MessageBox("Ürün bulunamadı.", actionLabel = "Geri dön", onAction = onBack)
            } else {
                ProductForm(vm, onBack)
            }
        }
    }
}

@Composable
private fun ProductForm(vm: ProductEditViewModel, onDone: () -> Unit) {
    val p = vm.original
    val context = LocalContext.current
    // Form alanları (ekran döndürülünce kaybolmaması için rememberSaveable)
    var name by rememberSaveable { mutableStateOf(p?.name.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(p?.description.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(p?.category ?: Categories.COIN) }
    var country by rememberSaveable { mutableStateOf(p?.country.orEmpty()) }
    var year by rememberSaveable { mutableStateOf(p?.year?.takeIf { it > 0 }?.toString().orEmpty()) }
    var condition by rememberSaveable { mutableStateOf(p?.condition ?: Conditions.all.first()) }
    var price by rememberSaveable { mutableStateOf(p?.price?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty()) }
    var stock by rememberSaveable { mutableStateOf(p?.stock?.toString() ?: "1") }
    var onSale by rememberSaveable { mutableStateOf(p?.onSale ?: true) }

    // Android'in sistem fotoğraf seçicisi (izin gerektirmez)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.pickImage(context.applicationContext, uri)
    }

    Column(
        Modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Fotoğraf ekleme / güncelleme / silme
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ProductImage(
                    vm.imageBase64, category,
                    Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)), iconSize = 72.dp
                )
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !vm.busy
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (vm.imageBase64.isEmpty()) "Fotoğraf Ekle" else "Değiştir")
                    }
                    if (vm.imageBase64.isNotEmpty()) {
                        OutlinedButton(onClick = vm::removeImage) {
                            Icon(Icons.Filled.HideImage, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("Kaldır", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        AppTextField(name, { name = it }, "Ürün adı")
        AppTextField(description, { description = it }, "Açıklama", singleLine = false, minLines = 3)

        Text("Kategori", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Categories.all.forEach { c ->
                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
            }
        }

        AppTextField(country, { country = it }, "Ülke (ör. Türkiye, Almanya)")
        AppTextField(year, { year = it.filter(Char::isDigit).take(4) }, "Basım yılı", keyboardType = KeyboardType.Number)
        DropdownField("Kondisyon", condition, Conditions.all) { condition = it }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppTextField(price, { price = it }, "Fiyat (₺)", Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            AppTextField(stock, { stock = it.filter(Char::isDigit) }, "Adet", Modifier.weight(1f), keyboardType = KeyboardType.Number)
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Satışta", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Stok 0 ise ürün satışa sunulamaz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = onSale, onCheckedChange = { onSale = it })
        }

        PrimaryButton(
            text = if (p == null) "Ürünü Ekle" else "Değişiklikleri Kaydet",
            loading = vm.busy,
            onClick = {
                vm.save(
                    ProductInput(
                        name = name,
                        description = description,
                        category = category,
                        country = country,
                        year = year.toIntOrNull() ?: 0,
                        condition = condition,
                        price = price.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        stock = stock.toIntOrNull() ?: 0,
                        onSale = onSale
                    ),
                    onDone = onDone
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownField(label: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
            }
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN: Kullanıcı Düzenle — bilgileri güncelleme, rol, dondurma, silme
// ---------------------------------------------------------------------------
@Composable
fun UserEditScreen(uid: String, currentAdmin: AppUser, vm: UserEditViewModel, onBack: () -> Unit) {
    LaunchedEffect(uid) { vm.load(uid) }

    Scaffold(topBar = { AppTopBar("Kullanıcı Detayı", onBack = onBack) }) { padding ->
        Box(Modifier.padding(padding)) {
            val user = vm.user
            when {
                !vm.loaded -> LoadingBox()
                user == null -> MessageBox("Kullanıcı bulunamadı.", actionLabel = "Geri dön", onAction = onBack)
                else -> UserForm(user, isSelf = user.uid == currentAdmin.uid, vm = vm, onDeleted = onBack)
            }
        }
    }
}

@Composable
private fun UserForm(user: AppUser, isSelf: Boolean, vm: UserEditViewModel, onDeleted: () -> Unit) {
    var name by rememberSaveable(user.uid) { mutableStateOf(user.name) }
    var surname by rememberSaveable(user.uid) { mutableStateOf(user.surname) }
    var role by rememberSaveable(user.uid) { mutableStateOf(user.role) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Kullanıcıyı sil",
            text = "${user.fullName} adlı kullanıcının hesabı ve sepeti silinecek. Bu işlem geri alınamaz.",
            confirmLabel = "Sil",
            onConfirm = { vm.delete(onDeleted) },
            onDismiss = { confirmDelete = false }
        )
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(user.fullName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (user.active) StatusChip("Aktif", SuccessGreen)
                    else StatusChip(if (user.deactivatedBy == "self") "Pasif (kendisi)" else "Donduruldu", MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(6.dp))
                InfoRow("E-posta", user.email)
                InfoRow("Kayıt tarihi", user.createdAt.toDateText())
                InfoRow("Kullanıcı ID", user.uid.take(12) + "…")
            }
        }
        Spacer(Modifier.height(12.dp))

        Text("Bilgileri Güncelle", style = MaterialTheme.typography.titleMedium)
        AppTextField(name, { name = it }, "Ad")
        AppTextField(surname, { surname = it }, "Soyad")
        Text("Rol", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = role == Roles.USER, onClick = { role = Roles.USER }, label = { Text("User") }, enabled = !isSelf)
            FilterChip(selected = role == Roles.ADMIN, onClick = { role = Roles.ADMIN }, label = { Text("Admin") }, enabled = !isSelf)
        }
        PrimaryButton("Kaydet", onClick = { vm.save(name, surname, role) }, loading = vm.busy, modifier = Modifier.padding(top = 8.dp))

        if (isSelf) {
            Text(
                "Kendi hesabınızı donduramaz, silemez veya rolünüzü değiştiremezsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )
        } else {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { vm.setActive(!user.active) }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
                Icon(if (user.active) Icons.Filled.AcUnit else Icons.Filled.LockOpen, null)
                Spacer(Modifier.width(8.dp))
                Text(if (user.active) "Hesabı Dondur" else "Hesabı Aktifleştir")
            }
            OutlinedButton(onClick = { confirmDelete = true }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("Kullanıcıyı Sil", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
