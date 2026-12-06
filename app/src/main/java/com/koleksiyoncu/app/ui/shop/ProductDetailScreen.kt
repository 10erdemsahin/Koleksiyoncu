package com.koleksiyoncu.app.ui.shop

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.koleksiyoncu.app.data.model.Product
import com.koleksiyoncu.app.data.remote.dto.WikiSummaryDto
import com.koleksiyoncu.app.data.repository.RatesResult
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.InfoRow
import com.koleksiyoncu.app.ui.components.LoadingBox
import com.koleksiyoncu.app.ui.components.MessageBox
import com.koleksiyoncu.app.ui.components.PrimaryButton
import com.koleksiyoncu.app.ui.components.ProductImage
import com.koleksiyoncu.app.ui.components.StatusChip
import com.koleksiyoncu.app.ui.theme.SuccessGreen
import com.koleksiyoncu.app.ui.theme.WarningAmber
import com.koleksiyoncu.app.util.format2
import com.koleksiyoncu.app.util.toTl

// ---------------------------------------------------------------------------
// EKRAN: Ürün Detay — Firestore'dan ürün + Frankfurter (döviz) + Wikipedia (menşe ülke)
// ---------------------------------------------------------------------------
@Composable
fun ProductDetailScreen(
    productId: String,
    shopVm: ShopViewModel,
    onBack: () -> Unit,
    vm: ProductDetailViewModel = viewModel()
) {
    LaunchedEffect(productId) { vm.load(productId) }

    Scaffold(topBar = { AppTopBar("Ürün Detayı", onBack = onBack) }) { padding ->
        Box(Modifier.padding(padding)) {
            when (val s = vm.product) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> MessageBox(s.message)
                is UiState.Success -> {
                    val product = s.data
                    if (product == null || !product.onSale) {
                        MessageBox("Bu ürün artık satışta değil.", actionLabel = "Geri dön", onAction = onBack)
                    } else {
                        DetailContent(
                            product = product,
                            rates = vm.rates,
                            country = vm.country,
                            busy = shopVm.busy,
                            onRetryCountry = { vm.loadCountry(product.country) },
                            onAddToCart = { shopVm.addToCart(product) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailContent(
    product: Product,
    rates: RatesResult?,
    country: UiState<WikiSummaryDto>,
    busy: Boolean,
    onRetryCountry: () -> Unit,
    onAddToCart: () -> Unit
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        ProductImage(
            product.imageBase64, product.category,
            Modifier.fillMaxWidth().height(280.dp), iconSize = 96.dp
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(product.category, MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                if (product.stock <= 2) StatusChip("Son ${product.stock} adet!", WarningAmber)
                else StatusChip("Stokta: ${product.stock}", SuccessGreen)
            }
            Text(product.name, style = MaterialTheme.typography.headlineSmall)
            Text(product.price.toTl(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

            // 1. API: fiyatın döviz karşılıkları
            if (rates != null) {
                val usd = rates.tryToForeign["USD"]?.let { product.price * it }
                val eur = rates.tryToForeign["EUR"]?.let { product.price * it }
                Text(
                    buildString {
                        append("≈ ")
                        if (usd != null) append("\$${usd.format2()}")
                        if (usd != null && eur != null) append("  ·  ")
                        if (eur != null) append("€${eur.format2()}")
                        append("  (${rates.date} kuru)")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow("Ülke", product.country.ifBlank { "-" })
            InfoRow("Yıl", if (product.year > 0) product.year.toString() else "-")
            InfoRow("Kondisyon", product.condition.ifBlank { "-" })
            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            Text("Açıklama", style = MaterialTheme.typography.titleMedium)
            Text(product.description.ifBlank { "Açıklama girilmemiş." }, style = MaterialTheme.typography.bodyLarge)

            PrimaryButton(
                text = "Sepete Ekle",
                onClick = onAddToCart,
                loading = busy,
                modifier = Modifier.padding(top = 8.dp)
            )

            if (product.country.isNotBlank()) {
                CountryCard(country, onRetryCountry)
            }
        }
    }
}

/** 2. API: Wikipedia'dan menşe ülkenin bayrağı ve kısa tanıtımı */
@Composable
private fun CountryCard(state: UiState<WikiSummaryDto>, onRetry: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Public, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Menşe Ülke", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            when (state) {
                UiState.Loading -> CircularProgressIndicator(Modifier.size(24.dp))
                is UiState.Error -> {
                    Text(state.message, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onRetry) { Text("Tekrar dene") }
                }
                is UiState.Success -> {
                    val info = state.data
                    Row {
                        info.thumbnail?.source?.let { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = "Bayrak / görsel",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 72.dp, height = 48.dp).clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column {
                            Text(info.title.orEmpty(), style = MaterialTheme.typography.titleMedium)
                            info.description?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        info.extract.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Kaynak: Vikipedi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}
