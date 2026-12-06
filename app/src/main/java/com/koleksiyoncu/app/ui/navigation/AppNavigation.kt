package com.koleksiyoncu.app.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.koleksiyoncu.app.data.model.AppUser
import com.koleksiyoncu.app.data.model.OrderStatus
import com.koleksiyoncu.app.ui.admin.AdminDashboardScreen
import com.koleksiyoncu.app.ui.admin.AdminOrdersScreen
import com.koleksiyoncu.app.ui.admin.AdminProductsScreen
import com.koleksiyoncu.app.ui.admin.AdminUsersScreen
import com.koleksiyoncu.app.ui.admin.AdminViewModel
import com.koleksiyoncu.app.ui.admin.CollectMessages
import com.koleksiyoncu.app.ui.admin.ProductEditScreen
import com.koleksiyoncu.app.ui.admin.ProductEditViewModel
import com.koleksiyoncu.app.ui.admin.UserEditScreen
import com.koleksiyoncu.app.ui.admin.UserEditViewModel
import com.koleksiyoncu.app.ui.profile.ProfileScreen
import com.koleksiyoncu.app.ui.shop.CartScreen
import com.koleksiyoncu.app.ui.shop.CheckoutScreen
import com.koleksiyoncu.app.ui.shop.CurrencyScreen
import com.koleksiyoncu.app.ui.shop.HomeScreen
import com.koleksiyoncu.app.ui.shop.MyOrdersScreen
import com.koleksiyoncu.app.ui.shop.ProductDetailScreen
import com.koleksiyoncu.app.ui.shop.ShopViewModel
import com.koleksiyoncu.app.ui.shop.UiState

/** Ekran rotaları (adresleri) */
object Routes {
    // User
    const val HOME = "home"
    const val DETAIL = "detail/{productId}"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val ORDERS = "orders"
    const val CURRENCY = "currency"
    const val PROFILE = "profile"
    fun detail(id: String) = "detail/$id"

    // Admin
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ADMIN_PRODUCTS = "admin_products"
    const val ADMIN_PRODUCT_EDIT = "admin_product_edit?productId={productId}"
    const val ADMIN_USERS = "admin_users"
    const val ADMIN_USER_EDIT = "admin_user_edit/{uid}"
    const val ADMIN_ORDERS = "admin_orders"
    fun productEdit(id: String?) = if (id == null) "admin_product_edit" else "admin_product_edit?productId=$id"
    fun userEdit(uid: String) = "admin_user_edit/$uid"
}

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

/** Alt gezinme çubuğundaki sekmeler arasında geçiş: sekmeler yığına üst üste eklenmez. */
private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(nav: NavHostController, items: List<BottomItem>, badgeFor: (String) -> Int = { 0 }) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    // Sadece sekme ekranlarında alt çubuk gösterilir (detay/düzenleme ekranlarında gizlenir)
    if (items.none { it.route == current }) return
    NavigationBar {
        items.forEach { item ->
            NavigationBarItem(
                selected = current == item.route,
                onClick = { nav.switchTab(item.route) },
                icon = {
                    val count = badgeFor(item.route)
                    if (count > 0) {
                        BadgedBox(badge = { Badge { Text(count.toString()) } }) { Icon(item.icon, item.label) }
                    } else {
                        Icon(item.icon, item.label)
                    }
                },
                label = { Text(item.label) }
            )
        }
    }
}

// ===========================================================================
// USER (müşteri) arayüzü
// ===========================================================================
@Composable
fun UserApp(user: AppUser) {
    val nav = rememberNavController()
    val shopVm: ShopViewModel = viewModel()
    val snackbar = remember { SnackbarHostState() }
    val cart by shopVm.cart.collectAsStateWithLifecycle()

    LaunchedEffect(user.uid) { shopVm.bindUser(user) }
    LaunchedEffect(Unit) { shopVm.messages.collect { snackbar.showSnackbar(it) } }

    val tabs = listOf(
        BottomItem(Routes.HOME, "Ürünler", Icons.Filled.Storefront),
        BottomItem(Routes.CURRENCY, "Döviz", Icons.Filled.CurrencyExchange),
        BottomItem(Routes.CART, "Sepet", Icons.Filled.ShoppingCart),
        BottomItem(Routes.ORDERS, "Siparişler", Icons.Filled.Receipt),
        BottomItem(Routes.PROFILE, "Profil", Icons.Filled.Person)
    )

    Scaffold(
        bottomBar = {
            BottomBar(nav, tabs, badgeFor = { if (it == Routes.CART) cart.sumOf { c -> c.quantity } else 0 })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        // Üst boşluğu her ekranın kendi TopAppBar'ı yönetir; dış Scaffold sadece alt çubuğu ayırır.
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Routes.HOME) {
                HomeScreen(shopVm, onProductClick = { nav.navigate(Routes.detail(it)) })
            }
            composable(
                Routes.DETAIL,
                arguments = listOf(navArgument("productId") { type = NavType.StringType })
            ) { entry ->
                ProductDetailScreen(
                    productId = entry.arguments?.getString("productId").orEmpty(),
                    shopVm = shopVm,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Routes.CART) {
                CartScreen(
                    shopVm,
                    onCheckout = { nav.navigate(Routes.CHECKOUT) },
                    onBrowse = { nav.switchTab(Routes.HOME) }
                )
            }
            composable(Routes.CHECKOUT) {
                CheckoutScreen(
                    user, shopVm,
                    onBack = { nav.popBackStack() },
                    onDone = {
                        nav.navigate(Routes.ORDERS) { popUpTo(Routes.HOME) }
                    }
                )
            }
            composable(Routes.ORDERS) { MyOrdersScreen(user.uid) }
            composable(Routes.CURRENCY) { CurrencyScreen() }
            composable(Routes.PROFILE) { ProfileScreen(user) }
        }
    }
}

// ===========================================================================
// ADMIN arayüzü
// ===========================================================================
@Composable
fun AdminApp(admin: AppUser) {
    val nav = rememberNavController()
    val adminVm: AdminViewModel = viewModel()
    val snackbar = remember { SnackbarHostState() }
    val orders by adminVm.orders.collectAsStateWithLifecycle()
    CollectMessages(adminVm, snackbar)

    val tabs = listOf(
        BottomItem(Routes.ADMIN_DASHBOARD, "Panel", Icons.Filled.Dashboard),
        BottomItem(Routes.ADMIN_PRODUCTS, "Ürünler", Icons.Filled.Inventory2),
        BottomItem(Routes.ADMIN_USERS, "Kullanıcılar", Icons.Filled.People),
        BottomItem(Routes.ADMIN_ORDERS, "Siparişler", Icons.Filled.Receipt),
        BottomItem(Routes.PROFILE, "Profil", Icons.Filled.Person)
    )
    val pendingCount = (orders as? UiState.Success)?.data
        ?.count { it.status == OrderStatus.PENDING } ?: 0

    Scaffold(
        bottomBar = {
            BottomBar(nav, tabs, badgeFor = { if (it == Routes.ADMIN_ORDERS) pendingCount else 0 })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        NavHost(nav, startDestination = Routes.ADMIN_DASHBOARD, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Routes.ADMIN_DASHBOARD) {
                AdminDashboardScreen(admin, adminVm, onNavigate = { nav.switchTab(it) })
            }
            composable(Routes.ADMIN_PRODUCTS) {
                AdminProductsScreen(
                    adminVm,
                    onAdd = { nav.navigate(Routes.productEdit(null)) },
                    onEdit = { nav.navigate(Routes.productEdit(it)) }
                )
            }
            composable(
                Routes.ADMIN_PRODUCT_EDIT,
                arguments = listOf(navArgument("productId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { entry ->
                val vm: ProductEditViewModel = viewModel()
                CollectMessages(vm, snackbar)
                ProductEditScreen(
                    productId = entry.arguments?.getString("productId"),
                    vm = vm,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Routes.ADMIN_USERS) {
                AdminUsersScreen(adminVm, onUserClick = { nav.navigate(Routes.userEdit(it)) })
            }
            composable(
                Routes.ADMIN_USER_EDIT,
                arguments = listOf(navArgument("uid") { type = NavType.StringType })
            ) { entry ->
                val vm: UserEditViewModel = viewModel()
                CollectMessages(vm, snackbar)
                UserEditScreen(
                    uid = entry.arguments?.getString("uid").orEmpty(),
                    currentAdmin = admin,
                    vm = vm,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Routes.ADMIN_ORDERS) { AdminOrdersScreen(adminVm) }
            composable(Routes.PROFILE) { ProfileScreen(admin) }
        }
    }
}
