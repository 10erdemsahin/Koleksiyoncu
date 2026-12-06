package com.koleksiyoncu.app.ui.shop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koleksiyoncu.app.data.model.Order
import com.koleksiyoncu.app.data.model.OrderStatus
import com.koleksiyoncu.app.data.repository.ApiRepository
import com.koleksiyoncu.app.data.repository.RatePoint
import com.koleksiyoncu.app.ui.components.AppTopBar
import com.koleksiyoncu.app.ui.components.LoadingBox
import com.koleksiyoncu.app.ui.components.MessageBox
import com.koleksiyoncu.app.ui.components.StatusChip
import com.koleksiyoncu.app.ui.theme.SuccessGreen
import com.koleksiyoncu.app.ui.theme.WarningAmber
import com.koleksiyoncu.app.util.format2
import com.koleksiyoncu.app.util.format4
import com.koleksiyoncu.app.util.toDateText
import com.koleksiyoncu.app.util.toTl

/** Sipariş durumuna göre renkli rozet (admin ekranında da kullanılır) */
@Composable
fun OrderStatusChip(status: String) {
    val color = when (status) {
        OrderStatus.APPROVED -> SuccessGreen
        OrderStatus.REJECTED -> MaterialTheme.colorScheme.error
        else -> WarningAmber
    }
    StatusChip(status, color)
}

/** Sipariş kartı: kullanıcı ve admin ekranlarında ortak kullanılır */
@Composable
fun OrderCard(order: Order, showCustomer: Boolean = false, actions: @Composable () -> Unit = {}) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Sipariş #${order.id.take(6).uppercase()}", style = MaterialTheme.typography.titleMedium)
                    Text(order.createdAt.toDateText(), style = MaterialTheme.typography.bodySmall)
                }
                OrderStatusChip(order.status)
            }
            if (showCustomer) {
                Spacer(Modifier.height(6.dp))
                Text("${order.userName} · ${order.userEmail}", style = MaterialTheme.typography.bodyMedium)
                Text("Tel: ${order.phone}", style = MaterialTheme.typography.bodySmall)
                Text("Adres: ${order.address}", style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            order.items.forEach { item ->
                Row(Modifier.fillMaxWidth()) {
                    Text("${item.quantity} × ${item.name}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text((item.price * item.quantity).toTl(), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text("Toplam", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(order.total.toTl(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            actions()
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN: Siparişlerim
// ---------------------------------------------------------------------------
@Composable
fun MyOrdersScreen(uid: String, vm: MyOrdersViewModel = viewModel()) {
    val state by vm.orders(uid).collectAsStateWithLifecycle()
    Scaffold(topBar = { AppTopBar("Siparişlerim") }) { padding ->
        Box(Modifier.padding(padding)) {
            when (val s = state) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> MessageBox(s.message)
                is UiState.Success -> if (s.data.isEmpty()) {
                    MessageBox("Henüz siparişiniz yok.", icon = Icons.Filled.Receipt)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(s.data, key = { it.id }) { OrderCard(it) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// EKRAN: Döviz Kurları (1. Web API: Frankfurter) — kur listesi, çevirici, 30 günlük grafik
// ---------------------------------------------------------------------------
private val currencyNames = mapOf(
    "USD" to "ABD Doları", "EUR" to "Euro", "GBP" to "İngiliz Sterlini", "CHF" to "İsviçre Frangı",
    "JPY" to "Japon Yeni", "CAD" to "Kanada Doları", "AUD" to "Avustralya Doları"
)

@Composable
fun CurrencyScreen(vm: CurrencyViewModel = viewModel()) {
    var amountText by rememberSaveable { mutableStateOf("1000") }

    Scaffold(
        topBar = {
            AppTopBar("Döviz Kurları", actions = {
                IconButton(onClick = { vm.refresh() }) { Icon(Icons.Filled.Refresh, "Yenile") }
            })
        }
    ) { padding ->
        when (val s = vm.rates) {
            UiState.Loading -> LoadingBox(Modifier.padding(padding))
            is UiState.Error -> MessageBox(s.message, Modifier.padding(padding), actionLabel = "Tekrar dene", onAction = { vm.refresh() })
            is UiState.Success -> {
                val rates = s.data
                val amount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                LazyColumn(
                    Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            "Koleksiyon değerinizi farklı para birimlerinde görün. Kaynak: Avrupa Merkez Bankası (${rates.date})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("Tutar (₺)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item { HistoryCard(vm.selectedCode, vm.history) }
                    items(ApiRepository.CURRENCIES) { code ->
                        val perTl = rates.tryToForeign[code] ?: return@items
                        val tlPerUnit = rates.foreignToTry(code) ?: 0.0
                        val selected = code == vm.selectedCode
                        Card(
                            onClick = { vm.select(code) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(code, style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(64.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(currencyNames[code] ?: code, style = MaterialTheme.typography.titleMedium)
                                    Text("1 $code = ${tlPerUnit.format4()} ₺", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    (amount * perTl).format2() + " $code",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Seçili kurun son 30 günlük değişimini çizgi grafikle gösterir (Canvas ile çizilir). */
@Composable
private fun HistoryCard(code: String, state: UiState<List<RatePoint>>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("$code / TRY — son 30 gün", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            when (state) {
                UiState.Loading -> Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val points = state.data
                    if (points.size < 2) {
                        Text("Grafik için yeterli veri yok.")
                    } else {
                        val first = points.first().value
                        val last = points.last().value
                        val change = (last - first) / first * 100
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${last.format4()} ₺", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                (if (change >= 0) "▲ %" else "▼ %") + kotlin.math.abs(change).format2(),
                                color = if (change >= 0) MaterialTheme.colorScheme.error else SuccessGreen,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LineChart(points.map { it.value }, Modifier.fillMaxWidth().height(140.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(points.first().date, style = MaterialTheme.typography.labelSmall)
                            Text(points.last().date, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineChart(values: List<Double>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    Canvas(modifier) {
        val min = values.min()
        val max = values.max()
        val range = (max - min).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1)

        // Yatay kılavuz çizgileri
        for (i in 0..3) {
            val y = size.height * i / 3f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        // Veri noktalarını birleştiren çizgi
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - min) / range * size.height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }
}
