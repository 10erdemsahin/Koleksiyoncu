package com.koleksiyoncu.app.ui.shop

import android.content.Context
import android.hardware.SensorManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koleksiyoncu.app.data.model.Categories
import com.koleksiyoncu.app.data.model.Product
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.LoadingBox
import com.koleksiyoncu.app.ui.components.MessageBox
import com.koleksiyoncu.app.ui.components.ProductImage
import com.koleksiyoncu.app.util.ShakeDetector
import com.koleksiyoncu.app.util.toTl

// ---------------------------------------------------------------------------
// EKRAN: Ürün Listesi (ana sayfa) — arama, kategori filtresi, Salla-Keşfet
// ---------------------------------------------------------------------------
@Composable
fun HomeScreen(
    vm: ShopViewModel,
    onProductClick: (String) -> Unit
) {
    val state by vm.filteredProducts.collectAsStateWithLifecycle()
    val allProducts by vm.products.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val category by vm.category.collectAsStateWithLifecycle()

    // Sensör: telefon sallanınca satıştaki ürünlerden rastgele biri açılır
    val context = LocalContext.current
    val currentProducts by rememberUpdatedState(allProducts)
    val currentOnClick by rememberUpdatedState(onProductClick)
    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val detector = ShakeDetector {
            val list = (currentProducts as? UiState.Success)?.data.orEmpty()
            if (list.isNotEmpty()) currentOnClick(list.random().id)
        }
        detector.start(sensorManager)
        onDispose { detector.stop(sensorManager) }
    }

    Scaffold(topBar = { AppTopBar("Koleksiyoncu") }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { vm.query.value = it },
                placeholder = { Text("Ürün, ülke veya yıl ara…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(selected = category == null, onClick = { vm.category.value = null }, label = { Text("Tümü") })
                }
                items(Categories.all) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { vm.category.value = if (category == cat) null else cat },
                        label = { Text(cat) }
                    )
                }
            }
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Vibration, null, Modifier.padding(end = 6.dp), tint = MaterialTheme.colorScheme.secondary)
                Text(
                    "İpucu: Telefonu sallayın, size rastgele bir parça önerelim!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (val s = state) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> MessageBox(s.message)
                is UiState.Success -> if (s.data.isEmpty()) {
                    MessageBox("Aradığınız kriterlere uygun ürün bulunamadı.", icon = Icons.Filled.Inventory2)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(s.data, key = { it.id }) { product ->
                            ProductCard(product, onClick = { onProductClick(product.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCard(product: Product, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        ProductImage(
            product.imageBase64, product.category,
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
        )
        Column(Modifier.padding(10.dp)) {
            Text(
                product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(40.dp)
            )
            Text(
                "${product.country} · ${product.year}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(product.price.toTl(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
