package com.example.studentmarket.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.studentmarket.model.Product
import com.example.studentmarket.ui.screens.admin.AdminMainScreen
import com.example.studentmarket.ui.screens.admin.ReportsScreen
import com.example.studentmarket.ui.screens.auth.LoginScreen
import com.example.studentmarket.ui.screens.auth.RegisterScreen
import com.example.studentmarket.ui.screens.customer.*
import com.example.studentmarket.viewmodel.AuthViewModel
import com.example.studentmarket.viewmodel.CartViewModel
import com.example.studentmarket.viewmodel.ProductViewModel
import com.example.studentmarket.viewmodel.TransactionViewModel
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = viewModel(),
    productViewModel: ProductViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel()
) {
    val navController = rememberNavController()
    val currentUser by authViewModel.currentUser.collectAsState()
    val approvedProducts by productViewModel.approvedProducts.collectAsState()
    val cartItems by cartViewModel.cartItems.collectAsState()
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedSellerId by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        authViewModel.checkCurrentUser()
    }

    LaunchedEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (!uid.isNullOrBlank()) {
            cartViewModel.loadCart(uid)
        }
    }

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate("register") },
                onLoginSuccess = { role ->
                    val dest = if (role == "admin") "admin_dashboard" else "customer_main"
                    navController.navigate(dest) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("register") {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate("customer_main") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        // Giao diện chính của Sinh viên gồm 5 Tab BottomBar
        composable("customer_main") {
            val context = LocalContext.current
            var currentTab by remember { mutableIntStateOf(0) }
            val uid = currentUser?.uid ?: ""

            Scaffold(
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1565C0),
                                selectedTextColor = Color(0xFF1565C0),
                                indicatorColor = Color(0xFFE3F2FD),
                                unselectedIconColor = Color(0xFF607D8B),
                                unselectedTextColor = Color(0xFF607D8B)
                            ),
                            selected = currentTab == 0,
                            onClick = { currentTab = 0 },
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text("Chợ") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1565C0),
                                selectedTextColor = Color(0xFF1565C0),
                                indicatorColor = Color(0xFFE3F2FD),
                                unselectedIconColor = Color(0xFF607D8B),
                                unselectedTextColor = Color(0xFF607D8B)
                            ),
                            selected = currentTab == 1,
                            onClick = { currentTab = 1 },
                            icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                            label = { Text("Yêu thích") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1565C0),
                                selectedTextColor = Color(0xFF1565C0),
                                indicatorColor = Color(0xFFE3F2FD),
                                unselectedIconColor = Color(0xFF607D8B),
                                unselectedTextColor = Color(0xFF607D8B)
                            ),
                            selected = currentTab == 2,
                            onClick = { currentTab = 2 },
                            icon = { Icon(Icons.Default.AddCircle, contentDescription = null) },
                            label = { Text("Đăng bán") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1565C0),
                                selectedTextColor = Color(0xFF1565C0),
                                indicatorColor = Color(0xFFE3F2FD),
                                unselectedIconColor = Color(0xFF607D8B),
                                unselectedTextColor = Color(0xFF607D8B)
                            ),
                            selected = currentTab == 3,
                            onClick = { currentTab = 3 },
                            icon = { Icon(Icons.Default.ShoppingBag, contentDescription = null) },
                            label = { Text("Giao dịch") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1565C0),
                                selectedTextColor = Color(0xFF1565C0),
                                indicatorColor = Color(0xFFE3F2FD),
                                unselectedIconColor = Color(0xFF607D8B),
                                unselectedTextColor = Color(0xFF607D8B)
                            ),
                            selected = currentTab == 4,
                            onClick = { currentTab = 4 },
                            icon = { Icon(Icons.Default.Person, contentDescription = null) },
                            label = { Text("Hồ sơ") }
                        )
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (currentTab) {
                        0 -> HomeScreen(
                            currentUserId = uid,
                            onNotices = { navController.navigate("notices") },
                            cartCount = cartItems.sumOf { it.quantity },
                            onCartClick = { navController.navigate("cart") },
                            productViewModel = productViewModel,
                            onAddToCartClick = { item ->
                                cartViewModel.addToCart(uid, item) { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onProductClick = { productId ->
                                selectedProduct = approvedProducts.find { it.productId == productId }
                                if (selectedProduct != null) navController.navigate("product_detail")
                            }
                        )
                        1 -> FavoritesScreen(
                            currentUserId = uid,
                            productViewModel = productViewModel,
                            onProductClick = { productId ->
                                selectedProduct = approvedProducts.find { it.productId == productId }
                                if (selectedProduct != null) navController.navigate("product_detail")
                            }
                        )
                        2 -> CreateProductScreen(
                            currentUserId = uid,
                            productViewModel = productViewModel,
                            onPostSuccess = { navController.navigate("my_posts") }
                        )
                        3 -> {
                            val tradeVm: TransactionViewModel = viewModel(key = "trades_$uid")
                            TransactionScreen(uid, tradeVm) { productViewModel.loadMarketplaceData(uid) }
                        }
                        4 -> ProfileScreen(
                            currentUser = currentUser,
                            productViewModel = productViewModel,
                            onUserUpdated = { authViewModel.checkCurrentUser() },
                            onMyPosts = { navController.navigate("my_posts") },
                            onReports = { navController.navigate("my_reports") },
                            onNotices = { navController.navigate("notices") },
                            onLogout = {
                                authViewModel.logout()
                                navController.navigate("login") { popUpTo(0) }
                            }
                        )
                    }
                }
            }
        }

        composable("cart") {
            val uid = currentUser?.uid ?: ""
            val tradeVm: TransactionViewModel = viewModel(key = "cart_trades_$uid")
            CartScreen(
                currentUserId = uid,
                cartViewModel = cartViewModel,
                transactionViewModel = tradeVm,
                onBack = { navController.popBackStack() },
                onProductClick = { productId ->
                    selectedProduct = approvedProducts.find { it.productId == productId }
                    if (selectedProduct != null) navController.navigate("product_detail")
                },
                onCheckoutSuccess = {
                    productViewModel.loadMarketplaceData(uid)
                    navController.popBackStack()
                }
            )
        }

        composable("notices") {
            ActivityNoticeScreen { navController.popBackStack() }
        }

        composable("my_posts") {
            Scaffold(topBar = { TextButton(onClick = { navController.popBackStack() }) { Text("← Quay lại") } }) { padding ->
                Box(Modifier.padding(padding)) {
                    MyPostsScreen(currentUserId = currentUser?.uid ?: "", productViewModel = productViewModel)
                }
            }
        }

        composable("product_detail") {
            val context = LocalContext.current
            val product = selectedProduct
            if (product != null) {
                val tradeVm: TransactionViewModel = viewModel()
                val uid = currentUser?.uid ?: ""

                ProductDetailScreen(
                    product = product,
                    currentUserId = uid,
                    productViewModel = productViewModel,
                    onBack = { navController.popBackStack() },
                    onAddToCartClick = {
                        cartViewModel.addToCart(uid, product) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onSellerClick = { sellerId ->
                        if (sellerId.isNotBlank()) {
                            selectedSellerId = sellerId
                            navController.navigate("seller_profile")
                        }
                    },
                    onRequestBuyClick = { item, paymentMethod, meetLocation, offeredPrice ->
                        tradeVm.request(item.productId) {
                            if (uid.isNotBlank()) {
                                FirebaseFirestore.getInstance()
                                    .collection("transactions")
                                    .whereEqualTo("productId", item.productId)
                                    .whereEqualTo("buyerId", uid)
                                    .get()
                                    .addOnSuccessListener { snap ->
                                        snap.documents.lastOrNull()?.reference?.update(
                                            mapOf(
                                                "agreedPrice" to offeredPrice,
                                                "paymentMethod" to paymentMethod,
                                                "meetLocation" to meetLocation
                                            )
                                        )
                                    }
                            }

                            val methodLabel = when (paymentMethod) {
                                "qr" -> "Quét mã QR"
                                "card" -> "Quẹt thẻ"
                                else -> "Tiền mặt"
                            }
                            Toast.makeText(
                                context,
                                "Đã gửi yêu cầu mua ($methodLabel) thành công!",
                                Toast.LENGTH_SHORT
                            ).show()

                            productViewModel.loadMarketplaceData(uid)
                            navController.popBackStack()
                        }
                    }
                )
            }
        }

        composable("seller_profile") {
            val context = LocalContext.current
            val uid = currentUser?.uid ?: ""
            SellerProfileScreen(
                sellerId = selectedSellerId,
                currentUserId = uid,
                productViewModel = productViewModel,
                onBack = { navController.popBackStack() },
                onProductClick = { productId ->
                    selectedProduct = approvedProducts.find { it.productId == productId }
                    if (selectedProduct != null) navController.navigate("product_detail")
                },
                onAddToCartClick = { item ->
                    cartViewModel.addToCart(uid, item) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        composable("my_reports") {
            if (currentUser?.role == "customer" && currentUser?.status == "active") ReportsScreen(false) { navController.popBackStack() }
            else LaunchedEffect(Unit) { navController.popBackStack() }
        }
        composable("admin_reports") {
            if (currentUser?.role == "admin" && currentUser?.status == "active") ReportsScreen(true) { navController.popBackStack() }
            else LaunchedEffect(Unit) { navController.popBackStack() }
        }

        composable("admin_dashboard") {
            val admin = currentUser
            if (admin != null && admin.role == "admin" && admin.status == "active") {
                AdminMainScreen(
                    currentUser = admin,
                    onReports = { navController.navigate("admin_reports") },
                    productViewModel = productViewModel,
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate("login") { popUpTo(0) }
                    }
                )
            } else {
                LaunchedEffect(admin) {
                    authViewModel.logout()
                    navController.navigate("login") { popUpTo(0) }
                }
            }
        }
    }
}